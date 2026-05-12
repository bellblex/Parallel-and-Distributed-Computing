package server;

import java.io.*;
import java.net.*;
import java.util.LinkedList;
import java.util.concurrent.locks.*;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final RoomManager roomManager;
    private final UserManager userManager;

    private String username;
    private String token;
    private Room currentRoom;
    private PrintWriter out;

    // Outgoing queue: other threads enqueue messages here.
    // Only the writer thread writes to the socket.
    private final MessageQueue outgoing = new MessageQueue();
    private volatile boolean running = true;
    private volatile boolean gracefulQuit = false;

    public ClientHandler(Socket socket, RoomManager roomManager, UserManager userManager) {
        this.socket = socket;
        this.roomManager = roomManager;
        this.userManager = userManager;
    }

    @Override
    public void run() {
        try (
            BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            this.out = out;

            startWriterThread();

            // Authentication
            username = authenticate(in);
            if (username == null) return;

            // Room choice
            while (currentRoom == null) {
                handleList();

                String roomName = in.readLine();
                if (roomName == null) return;
                if (roomName.isBlank()) continue;

                if (roomManager.exists(roomName)) {
                    currentRoom = roomManager.getOrCreate(roomName);
                    currentRoom.join(this);
                } else {
                    send("Room '" + roomName + "' does not exist. Create it? (Y/N)");
                    String answer = in.readLine();
                    if (answer == null) return;

                    if (answer.equalsIgnoreCase("Y")) {
                        currentRoom = roomManager.getOrCreate(roomName);
                        send("Room '" + roomName + "' created!");
                        currentRoom.join(this);
                    } else {
                        send("OK, choose another room.");
                    }
                }
            }

            // Signal client that chat phase starts
            send("CHAT_READY");

            // Chat
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equalsIgnoreCase("QUIT")) {
                    gracefulQuit = true;
                    break;
                } else if (line.equalsIgnoreCase("/rooms")) {
                    handleList();
                } else if (line.startsWith("/join ")) {
                    switchRoom(line.substring(6).trim());
                } else if (line.equalsIgnoreCase("/leave")) {
                    leaveCurrentRoom();
                } else {
                    handleMsg(line);
                }
            }

        } catch (IOException e) {
            System.out.println("Client disconnected: " + username);
        } finally {
            running = false;
            outgoing.put("__CLOSE__");

            if (currentRoom != null && gracefulQuit) {
                currentRoom.leave(this);
            }

            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void startWriterThread() {
        Thread.ofVirtual().start(() -> {
            try {
                while (running) {
                    String message = outgoing.take();

                    if ("__CLOSE__".equals(message)) {
                        break;
                    }

                    PrintWriter writer = out;
                    if (writer == null) {
                        continue;
                    }

                    writer.println(message);

                    if (writer.checkError()) {
                        break;
                    }
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        });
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
                    if (parts.length < 3) {
                        send("AUTH_FAIL missing arguments");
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
                    if (parts.length < 3) {
                        send("AUTH_FAIL missing arguments");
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
                    if (parts.length < 2) {
                        send("AUTH_FAIL missing token");
                        continue;
                    }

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

    private void handleMsg(String text) {
        if (currentRoom == null) {
            send("ERROR not in a room");
            return;
        }

        if (text.isBlank()) {
            return;
        }

        currentRoom.broadcast(username + ": " + text);
    }

    private void handleList() {
        send("Available rooms:");

        for (String name : roomManager.listNames()) {
            send("  - " + name);
        }

        send("Enter room name, /join <room>, /rooms, /leave, or QUIT:");
    }

    private void switchRoom(String roomName) {
        if (roomName == null || roomName.isBlank()) {
            send("ERROR room name cannot be empty");
            return;
        }

        if (currentRoom != null) {
            currentRoom.leave(this);
        }

        currentRoom = roomManager.getOrCreate(roomName);
        currentRoom.join(this);
        send("Joined room '" + roomName + "'");
    }

    private void leaveCurrentRoom() {
        if (currentRoom == null) {
            send("ERROR not in a room");
            return;
        }

        currentRoom.leave(this);
        currentRoom = null;
        send("You left the room.");
        handleList();
    }

    public void send(String message) {
        if (message != null && running) {
            outgoing.put(message);
        }
    }

    public String getUsername() {
        return username;
    }

    private static class MessageQueue {
        private final LinkedList<String> queue = new LinkedList<>();
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notEmpty = lock.newCondition();

        void put(String msg) {
            lock.lock();
            try {
                queue.addLast(msg);
                notEmpty.signal();
            } finally {
                lock.unlock();
            }
        }

        String take() throws InterruptedException {
            lock.lock();
            try {
                while (queue.isEmpty()) {
                    notEmpty.await();
                }
                return queue.removeFirst();
            } finally {
                lock.unlock();
            }
        }
    }
}