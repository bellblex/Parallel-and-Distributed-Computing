import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class Client {

    // shared between the main thread and the server-listener thread
    private static final Object ioLock = new Object();
    // What the user has typed so far (reprinted after incoming messages)
    private static volatile String inputBuf = "";

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java Client <host> <port>");
            return;
        }
        
        //Socket abstracts the TCP socket used for data exchan
        Socket socket = new Socket(args[0], Integer.parseInt(args[1]));
        BufferedReader serverIn  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter   serverOut  = new PrintWriter(socket.getOutputStream(), true);

        Runtime.getRuntime().addShutdownHook(new Thread(Client::restoreTerminal));

        // Before chat mode, messages are queued for the main thread to handle.
        // After chat mode begins, they are printed directly with line management.
        AtomicBoolean inChat = new AtomicBoolean(false);
        BlockingQueue<String> msgQueue = new LinkedBlockingQueue<>();

        // Server-listener virtual thread
        Thread.ofVirtual().start(() -> {
            try {
                String line;
                while ((line = serverIn.readLine()) != null) {
                    if (inChat.get()) {
                        synchronized (ioLock) {
                            // erase the current input line, print the message, reprint prompt
                            System.out.print("\r\033[2K");
                            System.out.println(line);
                            System.out.print("> " + inputBuf);
                            System.out.flush();
                        }
                    } else {
                        try {
                            msgQueue.put(line);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            } catch (IOException e) {
                System.out.println("\n[Server disconnected]");
            }
        });

        msgQueue.take();

        // auth phase
        String username = doAuth(serverOut, msgQueue);
        if (username == null) {
            socket.close();
            return;
        }

        // room-selection phase
        doRoomSelection(serverOut, msgQueue);

        // chat phase
        inChat.set(true);
        setRawMode();

        synchronized (ioLock) {
            System.out.print("> ");
            System.out.flush();
        }
        doChat(serverOut);

        restoreTerminal();
        socket.close();
    }

    // authentication 

    private static String doAuth(PrintWriter serverOut, BlockingQueue<String> queue)
            throws Exception {
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));

        for (int attempts = 0; attempts < 5; attempts++) {
            System.out.println();
            System.out.println("  Chatting Room - Authentication Required");
            System.out.println("  1. Login");
            System.out.println("  2. Register");
            System.out.println("  3. Reconnect with token");
            System.out.print("  Choice: ");
            System.out.flush();

            String choice = stdin.readLine();
            if (choice == null) return null;

            switch (choice.trim()) {
                case "1" -> {
                    System.out.print("  Username: ");
                    System.out.flush();
                    String user = stdin.readLine();
                    if (user == null || user.isBlank()) continue;
                    char[] pass = readMasked("  Password: ");
                    serverOut.println("LOGIN " + user + " " + new String(pass));
                    Arrays.fill(pass, '\0');
                    String resp = queue.take();
                    if (resp.startsWith("AUTH_OK")) {
                        System.out.println("  Welcome, " + user + "!");
                        return user;
                    }
                    System.out.println("  Login failed.");
                }
                case "2" -> {
                    System.out.print("  Username: ");
                    System.out.flush();
                    String user = stdin.readLine();
                    if (user == null || user.isBlank()) continue;
                    System.out.println("  Password rules: 8+ chars, uppercase, lowercase, digit, special char (!@#$...)");
                    char[] pass1, pass2;
                    while (true) {
                        pass1 = readMasked("  Password: ");
                        String err = validatePassword(pass1);
                        if (err != null) {
                            Arrays.fill(pass1, '\0');
                            System.out.println("  " + err);
                            continue;
                        }
                        pass2 = readMasked("  Confirm password: ");
                        if (Arrays.equals(pass1, pass2)) break;
                        Arrays.fill(pass1, '\0');
                        Arrays.fill(pass2, '\0');
                        System.out.println("  Passwords do not match, try again.");
                    }

                    serverOut.println("REGISTER " + user + " " + new String(pass1));
                    Arrays.fill(pass1, '\0');
                    Arrays.fill(pass2, '\0');

                    String resp = queue.take();
                    if (resp.startsWith("AUTH_OK")) {
                        System.out.println("  Registered and logged in as " + user + "!");
                        return user;
                    }
                    System.out.println("  Registration failed: " + resp);
                }
                case "3" -> {
                    System.out.print("  Token: ");
                    System.out.flush();
                    String token = stdin.readLine();
                    if (token == null || token.isBlank()) continue;
                    serverOut.println("TOKEN " + token.trim());
                    String resp = queue.take();
                    if (resp.startsWith("AUTH_OK")) {
                        String user = resp.split(" ", 2).length > 1 ? resp.split(" ", 2)[1] : "?";
                        System.out.println("  Reconnected!");
                        return user;
                    }
                    System.out.println("  Token rejected: " + resp);
                }
                default -> System.out.println("  Invalid choice, enter 1, 2 or 3.");
            }
        }
        System.out.println("  Too many failed attempts.");
        return null;
    }

    // Room selection

    private static void doRoomSelection(PrintWriter serverOut, BlockingQueue<String> queue)
            throws Exception {
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));

        while (true) {
            // Block until the server sends at least one message
            String first = queue.take();
            if ("CHAT_READY".equals(first)) return;
            System.out.println(first);

            String msg;
            while ((msg = queue.poll(400, TimeUnit.MILLISECONDS)) != null) {
                if ("CHAT_READY".equals(msg)) return;
                System.out.println(msg);
            }
            System.out.flush();

            System.out.print("> ");
            System.out.flush();
            String input = stdin.readLine();
            if (input == null) return;
            serverOut.println(input);
        }
    }

    // Chat

    private static void doChat(PrintWriter serverOut) throws IOException {
        StringBuilder buf = new StringBuilder();
        int c;
        while ((c = System.in.read()) != -1) {
            if (c == '\n' || c == '\r') {
                String line = buf.toString().trim();
                buf.setLength(0);
                inputBuf = "";
                synchronized (ioLock) {
                    System.out.print("\r\033[2K");
                    System.out.flush();
                }
                if (line.equalsIgnoreCase("QUIT")) {
                    serverOut.println("QUIT");
                    return;
                }
                if (!line.isEmpty()) {
                    serverOut.println(line);
                }
                synchronized (ioLock) {
                    System.out.print("> ");
                    System.out.flush();
                }
            } else if (c == 127 || c == 8) { // delete
                if (buf.length() > 0) {
                    buf.deleteCharAt(buf.length() - 1);
                    inputBuf = buf.toString();
                    synchronized (ioLock) {
                        System.out.print("\b \b");
                        System.out.flush();
                    }
                }
            } else if (c == 3) { // Ctrl+C
                serverOut.println("QUIT");
                return;
            } else if (c >= 32 && c < 127) { // printable ASCII
                buf.append((char) c);
                inputBuf = buf.toString();
                synchronized (ioLock) {
                    System.out.print((char) c);
                    System.out.flush();
                }
            }
        }
    }

    // helpers

    //password -> echoing '*' for each char

    private static char[] readMasked(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        try {
            stty("-echo -icanon min 1 time 0");
            StringBuilder sb = new StringBuilder();
            int c;
            while ((c = System.in.read()) != -1) {
                if (c == '\n' || c == '\r') break;
                if (c == 127 || c == 8) { // delete
                    if (sb.length() > 0) {
                        sb.deleteCharAt(sb.length() - 1);
                        System.out.print("\b \b");
                        System.out.flush();
                    }
                } else if (c == 3) { // Ctrl+C
                    System.out.println();
                    stty("echo icanon");
                    System.exit(0);
                } else if (c >= 32) {
                    sb.append((char) c);
                    System.out.print('*');
                    System.out.flush();
                }
            }
            System.out.println();
            return sb.toString().toCharArray();
        } catch (Exception e) {
            return new char[0];
        } finally {
            try { stty("echo icanon"); } catch (Exception ignored) {}
        }
    }

    //returns a error if the password fails any rule
    //rules: 8+ chars, uppercase, lowercase, digit, special character

    private static String validatePassword(char[] pass) {
        String p = new String(pass);
        if (p.length() < 8)                    return "Password must be at least 8 characters.";
        if (!p.matches(".*[A-Z].*"))            return "Password must contain at least one uppercase letter.";
        if (!p.matches(".*[a-z].*"))            return "Password must contain at least one lowercase letter.";
        if (!p.matches(".*[0-9].*"))            return "Password must contain at least one digit.";
        if (!p.matches(".*[^A-Za-z0-9].*"))     return "Password must contain at least one special character.";
        return null;
    }

    private static void setRawMode() {
        try { stty("-echo -icanon min 1 time 0"); } catch (Exception ignored) {}
    }

    private static void restoreTerminal() {
        try { stty("echo icanon"); } catch (Exception ignored) {}
    }

    private static void stty(String args) throws Exception {
        new ProcessBuilder("sh", "-c", "stty " + args + " </dev/tty")
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
            .waitFor();
    }
}
