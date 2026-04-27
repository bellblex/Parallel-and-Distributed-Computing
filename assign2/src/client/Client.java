import java.io.*;
import java.net.*;

public class Client {

    public static void main(String[] args) throws Exception {
        String hostname = args[0];
        int port = Integer.parseInt(args[1]);

        //Socket abstracts the TCP socket used for data exchange
        Socket socket = new Socket(hostname, port);
        BufferedReader serverIn  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter    serverOut = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader stdin     = new BufferedReader(new InputStreamReader(System.in));

        //autenticacao do user
        System.out.print("Username: ");
        String username = stdin.readLine();
        System.out.print("Password: ");
        String password = stdin.readLine();

        serverOut.println("AUTH " + username + " " + password);
        String response = serverIn.readLine();

        if (response.startsWith("ERROR")) {
            System.out.println("Login failed: " + response);
            socket.close();
            return;
        }

        String token = response.substring(3); 
        System.out.println("Logged in!");

        //apos autencicacao mostra a lista dos chat rooms disponiveis e/ou cria o ai chat room

        // serverOut.println("LIST");
        // String rooms = serverIn.readLine(); 
        // System.out.println("Available rooms: " + rooms.substring(6));
        // System.out.print("Enter room name: ");
        // String roomName = stdin.readLine();
        // serverOut.println("JOIN " + roomName);

        Thread.ofVirtual().start(() -> {
            try {
                String line;
                while ((line = serverIn.readLine()) != null) {
                    System.out.println(line);
                }
            } catch (IOException e) {
                System.out.println("Disconnected from server.");
            }
        });

        // String line;
        // while ((line = stdin.readLine()) != null) {
        //     if (line.startsWith("/join ")) {
        //         serverOut.println("JOIN " + line.substring(6));
        //     } else if (line.equals("/list")) {
        //         serverOut.println("LIST");
        //     } else if (line.equals("/quit")) {
        //         break;
        //     } else {
        //         serverOut.println("MSG " + line);
        //     }
        // }

        socket.close();
    }
}