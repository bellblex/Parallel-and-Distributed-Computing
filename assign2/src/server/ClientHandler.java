package server;

import java.io.*;
import java.net.*;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.*;

public class ClientHandler implements Runnable {

    private static final int MAX_OUTGOING_MESSAGES = 256;
    private static final String ROOM_NAME_PATTERN = "[A-Za-z0-9_ -]{1,32}";
    private static final Set<ClientHandler> lobbyClients = new HashSet<>();
    private static final Lock lobbyLock = new ReentrantLock();

    private final Socket socket;
    private final RoomManager roomManager;
    private final UserManager userManager;

    private String username;
    private String token;
    private Room currentRoom;
    private PrintWriter out;

    private final MessageQueue outgoing = new MessageQueue();
    private volatile boolean running     = true;
    private volatile boolean gracefulQuit = false;
    private volatile boolean replacedByReconnect = false;

    public ClientHandler(Socket socket, RoomManager roomManager, UserManager userManager) {
        this.socket      = socket;
        this.roomManager = roomManager;
        this.userManager = userManager;
    }

    @Override
    public void run() {
        try (
            BufferedReader in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter    out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            this.out = out;
            startWriterThread();

            // ── Authentication ────────────────────────────────────────────────
            username = authenticate(in);
            if (username == null) return;

            // ── Session restore / connection rebind ───────────────────────────
            // The session belongs to the token, not to this ClientHandler. If a new
            // connection arrives before the old socket has noticed the break, detach
            // the old handler and bind this connection to the existing room.
            UserManager.SessionBinding binding = userManager.bindConnection(token, username, this);
            ClientHandler previousHandler = binding.previousHandler();
            if (previousHandler != null && previousHandler != this) previousHandler.detachForReconnect();

            String savedRoomName = binding.roomName();
            boolean sessionRestored = savedRoomName != null && !savedRoomName.isBlank();
            if (sessionRestored) {
                if (roomManager.exists(savedRoomName)) {
                    currentRoom = roomManager.getOrCreate(savedRoomName);
                    if (previousHandler != null && previousHandler != this) currentRoom.quietLeave(previousHandler);
                    currentRoom.rejoin(this);  // replays history and broadcasts reconnect
                    send("RECONNECTED to room '" + savedRoomName + "'");
                    send("CHAT_READY");
                } else {
                    userManager.updateCurrentRoom(token, this, null);
                    sessionRestored = false;
                    send("Saved room '" + savedRoomName + "' no longer exists.");
                }
            }

            // ── Room selection + chat loop ────────────────────────────────────
            outerLoop:
            while (true) {

                if (!sessionRestored) {
                    // Room selection phase
                    currentRoom = null;
                    enterLobby();
                    while (currentRoom == null) {
                        handleList();
                        String cmd = in.readLine();
                        if (cmd == null) break outerLoop;
                        cmd = cmd.trim();
                        if (cmd.isBlank()) continue;

                        if (cmd.startsWith("/join ")) {
                            String name = cmd.substring(6).trim();
                            if (!isValidRoomName(name)) { sendInvalidRoomName(); continue; }
                            if (roomManager.exists(name)) {
                                currentRoom = roomManager.getOrCreate(name);
                                currentRoom.join(this);
                                userManager.updateCurrentRoom(token, this, currentRoom.getName());
                            } else {
                                send("Room '" + name + "' does not exist. Use /create <room> to create it.");
                            }
                        } else if (cmd.startsWith("/createai ")) {
                            String args = cmd.substring(10).trim();
                            RoomPrompt roomPrompt = parseRoomPrompt(args);
                            if (roomPrompt == null) {
                                send("ERROR: use /createai <room> \"<prompt>\"");
                                continue;
                            }
                            String name = roomPrompt.roomName();
                            String prompt = roomPrompt.prompt();
                            if (!isValidRoomName(name)) { sendInvalidRoomName(); continue; }
                            if (prompt.isBlank()) { send("ERROR: AI prompt cannot be empty"); continue; }
                            currentRoom = roomManager.createAiIfAbsent(name, prompt, username);
                            if (currentRoom == null) {
                                send("Room '" + name + "' already exists. Use /join <room> to join it.");
                            } else {
                                send("AI room '" + name + "' created!");
                                refreshLobbyExcept(this);
                                leaveLobby();
                                currentRoom.join(this);
                                userManager.updateCurrentRoom(token, this, currentRoom.getName());
                            }
                        } else if (cmd.startsWith("/create ")) {
                            String name = cmd.substring(8).trim();
                            if (!isValidRoomName(name)) { sendInvalidRoomName(); continue; }
                            currentRoom = roomManager.createIfAbsent(name, username);
                            if (currentRoom == null) {
                                send("Room '" + name + "' already exists. Use /join <room> to join it.");
                            } else {
                                send("Room '" + name + "' created!");
                                refreshLobbyExcept(this);
                                leaveLobby();
                                currentRoom.join(this);
                                userManager.updateCurrentRoom(token, this, currentRoom.getName());
                            }
                        } else if (cmd.startsWith("/delete ")) {
                            String name = cmd.substring(8).trim();
                            if (!isValidRoomName(name)) { sendInvalidRoomName(); continue; }
                            RoomManager.DeleteResult result = roomManager.deleteIfOwner(name, username);
                            switch (result) {
                                case DELETED -> {
                                    send("Room '" + name + "' deleted.");
                                    refreshLobbyExcept(this);
                                }
                                case NOT_FOUND -> send("Room '" + name + "' does not exist.");
                                case NOT_OWNER -> send("ERROR: only the room creator can delete '" + name + "'.");
                                case ROOM_IN_USE -> send("ERROR: room '" + name + "' still has connected users. Try again when it is empty.");
                            }
                        } else if (cmd.equalsIgnoreCase("QUIT")) {
                            gracefulQuit = true;
                            break outerLoop;
                        } else if (cmd.equalsIgnoreCase("/leave")) {
                            send("ERROR: /leave only works after joining a room. Use QUIT to exit.");
                        } else {
                            send("Unknown command. Use /join <room>, /create <room>, /createai <room> <prompt>, /delete <room>, or QUIT.");
                        }
                    }
                    leaveLobby();

                    send("CHAT_READY");
                }
                sessionRestored = false; // only skip room selection on the first pass

                // Chat phase
                String line;
                while ((line = in.readLine()) != null) {
                    if (line.equalsIgnoreCase("QUIT")) {
                        gracefulQuit = true;
                        currentRoom.leave(this);
                        currentRoom = null;
                        userManager.endSession(token, this);
                        break outerLoop;
                    } else if (line.startsWith("/create ") || line.startsWith("/createai ") || line.startsWith("/delete ")) {
                        send("ERROR: room management commands only work outside a room. Use /leave first.");
                    } else if (line.startsWith("/join ")) {
                        send("ERROR: /join only works outside a room. Use /leave first.");
                    } else if (line.equalsIgnoreCase("/drop")) {
                        socket.close();
                        break outerLoop;
                    } else if (line.equalsIgnoreCase("/leave")) {
                        currentRoom.leave(this);
                        currentRoom = null;
                        userManager.updateCurrentRoom(token, this, null);
                        break; // back to room selection
                    } else {
                        handleMsg(line);
                    }
                }
                if (currentRoom != null) break outerLoop; // connection lost mid-chat
            }

        } catch (IOException e) {
            System.out.println("Client disconnected: " + username);
        } finally {
            running = false;
            leaveLobby();
            outgoing.put("__CLOSE__");

            if (replacedByReconnect) {
                if (currentRoom != null) currentRoom.quietLeave(this);
            } else if (gracefulQuit) {
                // User typed QUIT — broadcast the leave event normally.
                if (currentRoom != null) currentRoom.leave(this);
                if (token != null) userManager.endSession(token, this);
            } else if (currentRoom != null && token != null) {
                // Unexpected disconnect while in a room — save the session so the
                // client can reconnect and resume without re-authenticating or re-joining.
                userManager.markDisconnected(token, this, currentRoom.getName());
                currentRoom.disconnected(this);
            }

            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private void startWriterThread() {
        Thread.ofVirtual().start(() -> {
            try {
                while (running) {
                    String message = outgoing.take();
                    if ("__CLOSE__".equals(message)) break;

                    PrintWriter writer = out;
                    if (writer == null) continue;

                    writer.println(message);
                    if (writer.checkError()) break;
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private void detachForReconnect() {
        replacedByReconnect = true;
        PrintWriter writer = out;
        if (writer != null) {
            writer.println("SESSION_REPLACED");
            writer.flush();
        }
        running = false;
        outgoing.put("__CLOSE__");
        try { socket.close(); } catch (IOException ignored) {}
    }

    private String authenticate(BufferedReader in) throws IOException {
        send("AUTH_REQUIRED — send: LOGIN <user> <pass> | REGISTER <user> <pass> | TOKEN <token>");

        for (int attempts = 0; attempts < 5; attempts++) {
            String line = in.readLine();
            if (line == null) return null;

            String[] parts = line.split(" ", 3);
            String cmd = parts[0].toUpperCase();

            switch (cmd) {
                case "REGISTER" -> {
                    if (parts.length < 3) { send("AUTH_FAIL missing arguments"); continue; }
                    if (!UserManager.isValidUsername(parts[1])) {
                        send("AUTH_FAIL username must be 3-20 letters, digits, or underscores");
                        continue;
                    }
                    if (userManager.register(parts[1], parts[2])) {
                        token = userManager.login(parts[1], parts[2]);
                        send("AUTH_OK " + token);
                        return parts[1];
                    } else {
                        send("AUTH_FAIL username already taken");
                    }
                }
                case "LOGIN" -> {
                    if (parts.length < 3) { send("AUTH_FAIL missing arguments"); continue; }
                    if (!UserManager.isValidUsername(parts[1])) {
                        send("AUTH_FAIL invalid credentials");
                        continue;
                    }
                    token = userManager.login(parts[1], parts[2]);
                    if (token != null) {
                        send("AUTH_OK " + token);
                        return parts[1];
                    } else {
                        send("AUTH_FAIL invalid credentials");
                    }
                }
                case "TOKEN" -> {
                    if (parts.length < 2) { send("AUTH_FAIL missing token"); continue; }
                    String user = userManager.validateToken(parts[1]);
                    if (user != null) {
                        token = parts[1];
                        send("AUTH_OK " + token);
                        return user;
                    } else {
                        send("AUTH_FAIL invalid or expired token");
                    }
                }
                default -> send("AUTH_FAIL unknown command");
            }
        }

        send("AUTH_FAIL too many attempts");
        return null;
    }

    private boolean isValidRoomName(String name) {
        return name != null && name.equals(name.trim()) && name.matches(ROOM_NAME_PATTERN) && !name.isBlank();
    }

    private void sendInvalidRoomName() {
        send("ERROR: room name must be 1-32 letters, digits, spaces, underscores, or hyphens");
    }

    private RoomPrompt parseRoomPrompt(String args) {
        if (args == null || args.isBlank()) return null;

        int quoteStart = args.indexOf('"');
        if (quoteStart >= 0) {
            String roomName = args.substring(0, quoteStart).trim();
            StringBuilder prompt = new StringBuilder();
            boolean escaped = false;
            for (int i = quoteStart + 1; i < args.length(); i++) {
                char c = args.charAt(i);
                if (escaped) {
                    prompt.append(c);
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    String trailing = args.substring(i + 1).trim();
                    if (roomName.isBlank() || prompt.isEmpty() || !trailing.isBlank()) return null;
                    return new RoomPrompt(roomName, prompt.toString().trim());
                } else {
                    prompt.append(c);
                }
            }
            return null;
        }

        int split = args.indexOf(' ');
        if (split <= 0 || split == args.length() - 1) return null;
        return new RoomPrompt(args.substring(0, split).trim(), args.substring(split + 1).trim());
    }

    private void handleMsg(String text) {
        if (currentRoom == null) { send("ERROR not in a room"); return; }
        if (!text.isBlank()) currentRoom.broadcastUserMessage(username, text);
    }

    private void handleList() {
        sendRoomList();
    }

    public void send(String message) {
        if (message != null && running) outgoing.put(message);
    }

    public String getUsername() { return username; }

    private void enterLobby() {
        lobbyLock.lock();
        try {
            lobbyClients.add(this);
        } finally {
            lobbyLock.unlock();
        }
    }

    private void leaveLobby() {
        lobbyLock.lock();
        try {
            lobbyClients.remove(this);
        } finally {
            lobbyLock.unlock();
        }
    }

    private void sendRoomList() {
        send("Available rooms:");
        for (String name : roomManager.listNames()) send("  - " + name);
        send("Commands outside a room: /join <room>  |  /create <room>  |  /createai <room> <prompt>  |  /delete <room>  |  QUIT");
        send("Inside a room: /leave leaves the room, QUIT exits the client");
    }

    private static void refreshLobbyExcept(ClientHandler excluded) {
        List<ClientHandler> snapshot;
        lobbyLock.lock();
        try {
            snapshot = new LinkedList<>(lobbyClients);
        } finally {
            lobbyLock.unlock();
        }

        for (ClientHandler client : snapshot) {
            if (client != excluded) client.sendRoomList();
        }
    }

    private static class MessageQueue {
        private final LinkedList<String> queue = new LinkedList<>();
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notEmpty = lock.newCondition();

        void put(String msg) {
            lock.lock();
            try {
                if (queue.size() >= MAX_OUTGOING_MESSAGES) {
                    queue.removeFirst();
                }
                queue.addLast(msg);
                notEmpty.signal();
            }
            finally { lock.unlock(); }
        }

        String take() throws InterruptedException {
            lock.lock();
            try {
                while (queue.isEmpty()) notEmpty.await();
                return queue.removeFirst();
            } finally { lock.unlock(); }
        }
    }

    private record RoomPrompt(String roomName, String prompt) {}
}
