import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final RoomManager roomManager;

    private String username;
    private Room currentRoom;
    private PrintWriter out;

    public ClientHandler(Socket socket,RoomManager roomManager) {
        this.socket = socket;
        this.roomManager =roomManager;
    }

    @Override
public void run() {
    try (
        BufferedReader in = new BufferedReader(
            new InputStreamReader(socket.getInputStream()));
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
    ) {
        this.out = out;

        out.println("Enter your username: ");
        username = in.readLine();
        if (username == null) return;
        out.println("Welcome " + username + "!\n");

        //room choice
        while (currentRoom == null) {
            out.println("Available rooms:");
            for (String name : roomManager.listNames()) {
                out.println("  - " + name);
            }
            out.println("Enter room name: ");

            String roomName = in.readLine();
            if (roomName == null) return;
            if (roomName.isBlank()) continue;

            if (roomName.equals("LIST")) {
                continue;
            }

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
                    out.println("Current Room: " + roomName);
                    currentRoom.join(this);
                } else {
                    out.println("OK, choose another room.");
                }
            }
        }

        out.println("Commands: <message> | QUIT");

        String line;
        while ((line = in.readLine()) != null) {
            if (line.startsWith("")) {
                handleMsg(line.substring(0));
            } else if (line.equals("QUIT")) {
                break;
            } else {
                out.println("ERROR unknown command");
            }
        }

    } catch (IOException e) {
        System.out.println("Client disconnected: " + username);
    } finally {
        if (currentRoom != null) currentRoom.leave(this);
    }
}

    private void handleJoin(String roomName) {
        if (currentRoom != null) currentRoom.leave(this);
        currentRoom = roomManager.getOrCreate(roomName);
        currentRoom.join(this);
        currentRoom.sendHistory(this);
    }

    private void handleMsg(String text) {
        if (currentRoom == null) {
            out.println("ERROR you are not in a room");
            return;
        }
        currentRoom.broadcast(username + ": " + text);
    }

    private void handleList() {
        out.println("ROOMS " + roomManager.listNames());
    }

    public void send(String message) {
        out.println(message);
    }

    public String getUsername() {
        return username;
    }
}