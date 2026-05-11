import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final RoomManager roomManager;
    private final UserManager userManager;

    private String username;
    private String token;
    private Room currentRoom;
    private PrintWriter out;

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

            // Authentication
            username = authenticate(in, out);
            if (username == null) return; 

            // Room choice
            while (currentRoom == null) {
                out.println("Available rooms:");
                for (String name : roomManager.listNames()) {
                    out.println("  - " + name);
                }
                out.println("Enter room name (or a new name to create): ");

                String roomName = in.readLine();
                if (roomName == null) return;
                if (roomName.isBlank()) continue;

                if (roomManager.exists(roomName)) {
                    currentRoom = roomManager.getOrCreate(roomName);
                    currentRoom.join(this);
                    currentRoom.sendHistory(this);
                } else {
                    out.println("Room '" + roomName + "' does not exist. Create it? (Y/N)");
                    String answer = in.readLine();
                    if (answer == null) return;
                    if (answer.equalsIgnoreCase("Y")) {
                        currentRoom = roomManager.getOrCreate(roomName);
                        out.println("Room '" + roomName + "' created!");
                        currentRoom.join(this);
                    } else {
                        out.println("OK, choose another room.");
                    }
                }
            }

            // Chat
            out.println("Commands: <message> | QUIT");
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equals("QUIT")) break;
                else handleMsg(line);
            }

        } catch (IOException e) {
            System.out.println("Client disconnected: " + username);
        } finally {
            if (currentRoom != null) currentRoom.leave(this);
        }
    }

    /**
     * Protocolo:
     *   client sends:  LOGIN <user> <pass>
     *                   REGISTER <user> <pass>
     *                   TOKEN <token>
     *   server responds: AUTH_OK <token>
     *                      AUTH_FAIL <motivo>
     */
    private String authenticate(BufferedReader in, PrintWriter out) throws IOException {
        out.println("AUTH_REQUIRED — send: LOGIN <user> <pass> | REGISTER <user> <pass> | TOKEN <token>");

        for (int attempts = 0; attempts < 5; attempts++) {
            String line = in.readLine();
            if (line == null) return null;

            String[] parts = line.split(" ", 3);
            String cmd = parts[0].toUpperCase();

            switch (cmd) {
                case "REGISTER" -> {
                    if (parts.length < 3) { out.println("AUTH_FAIL missing arguments"); continue; }
                    if (userManager.register(parts[1], parts[2])) {
                        token = userManager.login(parts[1], parts[2]);
                        out.println("AUTH_OK " + token);
                        return parts[1];
                    } else {
                        out.println("AUTH_FAIL username already taken");
                    }
                }
                case "LOGIN" -> {
                    if (parts.length < 3) { out.println("AUTH_FAIL missing arguments"); continue; }
                    token = userManager.login(parts[1], parts[2]);
                    if (token != null) {
                        out.println("AUTH_OK " + token);
                        return parts[1];
                    } else {
                        out.println("AUTH_FAIL invalid credentials");
                    }
                }
                case "TOKEN" -> {
                    if (parts.length < 2) { out.println("AUTH_FAIL missing token"); continue; }
                    String user = userManager.validateToken(parts[1]);
                    if (user != null) {
                        token = parts[1]; 
                        out.println("AUTH_OK " + token);
                        return user;
                    } else {
                        out.println("AUTH_FAIL invalid or expired token");
                    }
                }
                default -> out.println("AUTH_FAIL unknown command");
            }
        }

        out.println("AUTH_FAIL too many attempts");
        return null;
    }

    private void handleMsg(String text) {
        if (currentRoom == null) { out.println("ERROR not in a room"); return; }
        currentRoom.broadcast(username + ": " + text);
    }

    public void send(String message) { out.println(message); }
    public String getUsername() { return username; }
}