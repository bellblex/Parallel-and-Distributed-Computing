import java.io.*;
import java.net.*;

public class Server {

    private ServerSocket serverSocket;
    private final int port;

    private final RoomManager roomManager = new RoomManager();

    public Server(int port) {
        this.port = port;
    }

    public void run() {
        // ServerSocket abstracts the TCP socket used for listening to for connection requests
        try {
            
            serverSocket = new ServerSocket(port);
            System.out.println("Chat server is listening on port " + port);

            while (true) {
                Socket socket = serverSocket.accept();
                Thread.ofVirtual().start(new ClientHandler(socket,roomManager));
            }

        } catch (IOException ex) {
            System.out.println("Server exception: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(args[0]);
        new Server(port).run();
        
        // TO DO: libertar o port 
    }
}