import java.io.*;
import java.net.*;

public class Server {

    private final int port;
    private final RoomManager roomManager = new RoomManager();
    private final UserManager userManager = new UserManager("users.txt"); 

    public Server(int port) {
        this.port = port;
    }

    public void run() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Chat server listening on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                Thread.ofVirtual().start(new ClientHandler(socket, roomManager, userManager));
            }
        } catch (IOException ex) {
            System.err.println("Server error: " + ex.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        new Server(Integer.parseInt(args[0])).run();
    }
}