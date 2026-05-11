import java.io.*;
import java.net.*;

public class Client {

    public static void main(String[] args) throws Exception {
        String hostname = args[0];
        int port = Integer.parseInt(args[1]);

        //Socket abstracts the TCP socket used for data exchange
        Socket socket = new Socket(hostname, port);
        BufferedReader serverIn  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));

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

        String line;
        while ((line = stdin.readLine()) != null) {
            serverOut.println(line);
        }
        
        socket.close();
    }
}