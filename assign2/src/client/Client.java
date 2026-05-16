package client;

import java.io.*;
import java.net.*;
import java.security.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;
import javax.net.ssl.*;

public class Client {

    private static final char[] KS_PASSWORD = "chatapp".toCharArray();

    private static final Object ioLock = new Object();
    private static volatile String inputBuf = "";
    private static volatile int inputCursor = 0;
    private static volatile boolean aiIndicatorVisible = false;

    private static final int CHAT_QUIT         = 0;
    private static final int CHAT_LEFT         = 1; 
    private static final int CHAT_DISCONNECTED = 2; 
    private static final int RECONNECT_DELAY_MS = 2_000;

    private static final String DISCONNECT_LOST     = "CONNECTION_LOST";
    private static final String DISCONNECT_REPLACED = "SESSION_REPLACED";

    private record AuthResult(String username, String token) {}

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java -cp out client.Client <host> <port> [truststore.p12]");
            return;
        }
        String host       = args[0];
        int    port       = Integer.parseInt(args[1]);
        String truststore = args.length > 2 ? args[2] : "ssl/server.p12";

        Runtime.getRuntime().addShutdownHook(new Thread(Client::restoreTerminal));

        String savedToken = null;

        reconnectLoop:
        while (true) {

            // Connect 
            Socket socket;
            try {
                socket = createTLSSocket(host, port, truststore);
            } catch (Exception e) {
                if (savedToken == null) {
                    System.out.println("[Not connected to server: " + e.getMessage() + "]");
                    break;
                }
                System.out.println("[Connection lost. Reconnecting in 2s...]");
                Thread.sleep(RECONNECT_DELAY_MS);
                continue reconnectLoop;
            }

            BufferedReader serverIn  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter    serverOut = new PrintWriter(socket.getOutputStream(), true);

            AtomicBoolean inChat      = new AtomicBoolean(false);
            AtomicBoolean disconnected = new AtomicBoolean(false);
            AtomicBoolean aiThinking  = new AtomicBoolean(false);
            AtomicReference<String> disconnectReason = new AtomicReference<>(DISCONNECT_LOST);
            MessageQueue  msgQueue    = new MessageQueue();

            Thread.ofVirtual().start(() -> {
                int dots = 1;
                while (!disconnected.get()) {
                    if (inChat.get() && aiThinking.get()) {
                        synchronized (ioLock) {
                            redrawThinkingInputLine(".".repeat(dots));
                        }
                        dots = dots == 3 ? 1 : dots + 1;
                        sleepQuietly(400);
                    } else {
                        dots = 1;
                        sleepQuietly(100);
                    }
                }
            });

            Thread.ofVirtual().start(() -> {
                try {
                    String line;
                    while ((line = serverIn.readLine()) != null) {
                        if ("AI_THINKING_START".equals(line)) {
                            aiThinking.set(true);
                            continue;
                        }
                        if ("AI_THINKING_STOP".equals(line)) {
                            aiThinking.set(false);
                            if (inChat.get()) {
                                synchronized (ioLock) {
                                    clearThinkingIndicator();
                                    redrawInputLine("> ");
                                }
                            }
                            continue;
                        }
                        if ("SESSION_REPLACED".equals(line)) {
                            disconnectReason.set(DISCONNECT_REPLACED);
                            aiThinking.set(false);
                            if (inChat.get()) {
                                synchronized (ioLock) {
                                    System.out.print("\r\033[2K");
                                    System.out.println("[Session replaced by another connection. Reconnecting...]");
                                    System.out.flush();
                                }
                            } else {
                                msgQueue.put("__SESSION_REPLACED__");
                            }
                            break;
                        }
                        if (inChat.get()) {
                            aiThinking.set(false);
                            synchronized (ioLock) {
                                clearThinkingIndicator();
                                System.out.print("\r\033[2K");
                                System.out.println(line);
                                redrawInputLine("> ");
                            }
                        } else {
                            msgQueue.put(line);
                        }
                    }
                } catch (IOException ignored) {}

                disconnected.set(true);
                msgQueue.put("__DISCONNECTED__");
            });

            //Authenticate
            String banner = msgQueue.take();
            if ("__DISCONNECTED__".equals(banner) || "__SESSION_REPLACED__".equals(banner)) {
                try { socket.close(); } catch (IOException ignored) {}
                if (savedToken == null) {
                    System.out.println("[Connection lost during authentication. Try again later.]");
                    break;
                }
                Thread.sleep(RECONNECT_DELAY_MS);
                continue reconnectLoop;
            }

            if (savedToken != null) {

                serverOut.println("TOKEN " + savedToken);
                String resp = msgQueue.take();
                if ("__DISCONNECTED__".equals(resp) || "__SESSION_REPLACED__".equals(resp)) {
                    try { socket.close(); } catch (IOException ignored) {}
                    if (savedToken == null) {
                        System.out.println("[Connection lost during authentication. Try again later.]");
                        break;
                    }
                    Thread.sleep(RECONNECT_DELAY_MS);
                    continue reconnectLoop;
                }
                if (!resp.startsWith("AUTH_OK")) {
                  
                    savedToken = null;
                    AuthResult ar = doAuth(serverOut, msgQueue);
                    if (ar == null) { try { socket.close(); } catch (IOException ignored) {} break; }
                    savedToken = ar.token();
                } else {
                    savedToken = resp.split(" ", 2)[1].trim();
                }
            } else {
                AuthResult ar = doAuth(serverOut, msgQueue);
                if (ar == null) { try { socket.close(); } catch (IOException ignored) {} break; }
                savedToken = ar.token();
            }

            //Room selection
            AtomicBoolean intentionalQuit = new AtomicBoolean(false);

            sessionLoop:
            while (true) {
                boolean ready = doRoomSelection(serverOut, msgQueue, intentionalQuit);
                if (!ready) {
                    if (intentionalQuit.get()) break reconnectLoop; 
                    break sessionLoop;                          
                }

                inChat.set(true);
                setRawMode();
                synchronized (ioLock) { redrawInputLine("> "); }

                int result = doChat(serverOut, inChat, disconnected);
                restoreTerminal();
                inChat.set(false);
                aiThinking.set(false);
                synchronized (ioLock) { clearThinkingIndicator(); }

                switch (result) {
                    case CHAT_QUIT         -> { try { socket.close(); } catch (IOException ignored) {} break reconnectLoop; }
                    case CHAT_DISCONNECTED -> { break sessionLoop; }
                    case CHAT_LEFT         -> {} 
                }
            }

            try { socket.close(); } catch (IOException ignored) {}
            if (DISCONNECT_REPLACED.equals(disconnectReason.get())) {
                System.out.println("[Session replaced by another connection. Reconnecting in 2s...]");
            } else {
                System.out.println("[Connection lost. Reconnecting in 2s...]");
            }
            Thread.sleep(RECONNECT_DELAY_MS);
        }

        restoreTerminal();
    }

    private static AuthResult doAuth(PrintWriter serverOut, MessageQueue queue)
            throws Exception {
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));

        for (int attempts = 0; attempts < 5; attempts++) {
            System.out.println();
            System.out.println("  Chatting Room - Authentication Required");
            System.out.println("  1. Login");
            System.out.println("  2. Register");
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
                    if ("__DISCONNECTED__".equals(resp) || "__SESSION_REPLACED__".equals(resp)) {
                        System.out.println("[Connection lost during authentication. Try again later.]");
                        return null;
                    }
                    if (resp.startsWith("AUTH_OK")) {
                        String token = resp.split(" ", 2)[1].trim();
                        System.out.println("  Welcome, " + user + "!");
                        return new AuthResult(user, token);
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
                        if (err != null) { Arrays.fill(pass1, '\0'); System.out.println("  " + err); continue; }
                        pass2 = readMasked("  Confirm password: ");
                        if (Arrays.equals(pass1, pass2)) break;
                        Arrays.fill(pass1, '\0'); Arrays.fill(pass2, '\0');
                        System.out.println("  Passwords do not match, try again.");
                    }
                    serverOut.println("REGISTER " + user + " " + new String(pass1));
                    Arrays.fill(pass1, '\0'); Arrays.fill(pass2, '\0');
                    String resp = queue.take();
                    if ("__DISCONNECTED__".equals(resp) || "__SESSION_REPLACED__".equals(resp)) {
                        System.out.println("[Connection lost during authentication. Try again later.]");
                        return null;
                    }
                    if (resp.startsWith("AUTH_OK")) {
                        String token = resp.split(" ", 2)[1].trim();
                        System.out.println("  Registered and logged in as " + user + "!");
                        return new AuthResult(user, token);
                    }
                    System.out.println("  Registration failed: " + resp);
                }
                default -> System.out.println("  Invalid choice, enter 1 or 2.");
            }
        }
        System.out.println("  Too many failed attempts.");
        return null;
    }

    // room selection

    private static boolean doRoomSelection(PrintWriter serverOut, MessageQueue queue,
                                           AtomicBoolean intentionalQuit) throws Exception {
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));
        boolean promptShown = false;

        while (true) {
            String msg;
            while ((msg = queue.poll(100)) != null) {
                if ("CHAT_READY".equals(msg))       return true;
                if ("__DISCONNECTED__".equals(msg)) return false;
                if ("__SESSION_REPLACED__".equals(msg)) return false;
                System.out.println(msg);
                promptShown = false;
            }

            if (!promptShown) {
                System.out.print("> ");
                System.out.flush();
                promptShown = true;
            }

            if (stdin.ready()) {
                String input = stdin.readLine();
                if (input == null) return false;
                promptShown = false;
                if (input.trim().equalsIgnoreCase("QUIT")) {
                    intentionalQuit.set(true);
                    serverOut.println("QUIT");
                    return false;
                }
                serverOut.println(input);
            }
        }
    }

    // Chat

    private static int doChat(PrintWriter serverOut, AtomicBoolean inChat,
                               AtomicBoolean disconnected) throws IOException {
        StringBuilder buf = new StringBuilder();
        List<String> history = new ArrayList<>();
        int historyIndex = 0;
        int cursor = 0;
        inputBuf = "";
        inputCursor = 0;

        while (true) {
 
            if (disconnected.get()) return CHAT_DISCONNECTED;

            if (System.in.available() == 0) {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                continue;
            }

            int c = System.in.read();
            if (c == -1) return CHAT_DISCONNECTED;

            if (c == '\n' || c == '\r') {
                String line = buf.toString().trim();
                buf.setLength(0);
                inputBuf = "";
                inputCursor = 0;
                cursor = 0;
                historyIndex = history.size();
                synchronized (ioLock) { clearInputLine(); }

                if (disconnected.get()) return CHAT_DISCONNECTED;

                if (line.equalsIgnoreCase("QUIT")) {
                    serverOut.println("QUIT");
                    return CHAT_QUIT;
                }
                if (line.equalsIgnoreCase("/leave")) {
                 
                    inChat.set(false);
                    serverOut.println("/leave");
                    return CHAT_LEFT;
                }
                if (!line.isEmpty()) {
                    history.add(line);
                    historyIndex = history.size();
                    serverOut.println(line);
                    if (serverOut.checkError()) return CHAT_DISCONNECTED;
                }
                synchronized (ioLock) { redrawInputLine("> "); }

            } else if (c == 127 || c == 8) {
                if (cursor > 0) {
                    buf.deleteCharAt(cursor - 1);
                    cursor--;
                    inputBuf = buf.toString();
                    inputCursor = cursor;
                    synchronized (ioLock) { redrawInputLine("> "); }
                }
            } else if (c == 3) { 
                serverOut.println("QUIT");
                return CHAT_QUIT;
            } else if (c == 27) {
                int first = readEscapeByte();
                int second = readEscapeByte();
                if (first == '[') {
                    if (second == 'D' && cursor > 0) {
                        cursor--;
                        inputCursor = cursor;
                        synchronized (ioLock) { redrawInputLine("> "); }
                    } else if (second == 'C' && cursor < buf.length()) {
                        cursor++;
                        inputCursor = cursor;
                        synchronized (ioLock) { redrawInputLine("> "); }
                    } else if (second == 'A' && !history.isEmpty() && historyIndex > 0) {
                        historyIndex--;
                        buf.setLength(0);
                        buf.append(history.get(historyIndex));
                        cursor = buf.length();
                        inputBuf = buf.toString();
                        inputCursor = cursor;
                        synchronized (ioLock) { redrawInputLine("> "); }
                    } else if (second == 'B' && !history.isEmpty() && historyIndex < history.size()) {
                        historyIndex++;
                        buf.setLength(0);
                        if (historyIndex < history.size()) buf.append(history.get(historyIndex));
                        cursor = buf.length();
                        inputBuf = buf.toString();
                        inputCursor = cursor;
                        synchronized (ioLock) { redrawInputLine("> "); }
                    }
                }
            } else if (c >= 32 && c < 127) {
                buf.insert(cursor, (char) c);
                cursor++;
                inputBuf = buf.toString();
                inputCursor = cursor;
                historyIndex = history.size();
                synchronized (ioLock) { redrawInputLine("> "); }
            }
        }
    }

    // Helpers
    private static char[] readMasked(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        try {
            stty("-echo -icanon min 1 time 0");
            StringBuilder sb = new StringBuilder();
            int c;
            while ((c = System.in.read()) != -1) {
                if (c == '\n' || c == '\r') break;
                if (c == 127 || c == 8) {
                    if (sb.length() > 0) { sb.deleteCharAt(sb.length() - 1); System.out.print("\b \b"); System.out.flush(); }
                } else if (c == 3) {
                    System.out.println(); stty("echo icanon"); System.exit(0);
                } else if (c >= 32) {
                    sb.append((char) c); System.out.print('*'); System.out.flush();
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

    private static String validatePassword(char[] pass) {
        String p = new String(pass);
        if (p.length() < 8)                    return "Password must be at least 8 characters.";
        if (!p.matches(".*[A-Z].*"))            return "Password must contain at least one uppercase letter.";
        if (!p.matches(".*[a-z].*"))            return "Password must contain at least one lowercase letter.";
        if (!p.matches(".*[0-9].*"))            return "Password must contain at least one digit.";
        if (!p.matches(".*[^A-Za-z0-9].*"))     return "Password must contain at least one special character.";
        return null;
    }

    private static Socket createTLSSocket(String host, int port, String truststorePath) throws Exception {
        KeyStore ts = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(truststorePath)) {
            ts.load(fis, KS_PASSWORD);
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ts);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, tmf.getTrustManagers(), null);
        return ctx.getSocketFactory().createSocket(host, port);
    }

    private static void setRawMode()      { try { stty("-echo -icanon min 1 time 0"); } catch (Exception ignored) {} }
    private static void restoreTerminal() { try { stty("echo icanon");               } catch (Exception ignored) {} }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static int readEscapeByte() throws IOException {
        long deadline = System.currentTimeMillis() + 50;
        while (System.in.available() == 0 && System.currentTimeMillis() < deadline) {
            sleepQuietly(5);
        }
        return System.in.available() == 0 ? -1 : System.in.read();
    }

    private static void clearInputLine() {
        System.out.print("\r\033[2K");
        System.out.flush();
    }

    private static void redrawInputLine(String prefix) {
        clearInputLine();
        String text = inputBuf == null ? "" : inputBuf;
        int cursor = Math.max(0, Math.min(inputCursor, text.length()));
        System.out.print(prefix + text);
        int charsAfterCursor = text.length() - cursor;
        if (charsAfterCursor > 0) {
            System.out.print("\033[" + charsAfterCursor + "D");
        }
        System.out.flush();
    }

    private static void redrawThinkingInputLine(String dots) {
        if (aiIndicatorVisible) {
            System.out.print("\r\033[2K\033[1A\r\033[2K");
        } else {
            System.out.print("\r\033[2K");
            aiIndicatorVisible = true;
        }

        System.out.println(dots);
        printInputLine("> ");
    }

    private static void clearThinkingIndicator() {
        if (!aiIndicatorVisible) return;
        System.out.print("\r\033[2K\033[1A\r\033[2K");
        aiIndicatorVisible = false;
    }

    private static void printInputLine(String prefix) {
        String text = inputBuf == null ? "" : inputBuf;
        int cursor = Math.max(0, Math.min(inputCursor, text.length()));
        System.out.print(prefix + text);
        int charsAfterCursor = text.length() - cursor;
        if (charsAfterCursor > 0) {
            System.out.print("\033[" + charsAfterCursor + "D");
        }
        System.out.flush();
    }

    private static void stty(String args) throws Exception {
        new ProcessBuilder("sh", "-c", "stty " + args + " </dev/tty")
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start().waitFor();
    }

    private static class MessageQueue {
        private final LinkedList<String> queue = new LinkedList<>();
        private final ReentrantLock lock       = new ReentrantLock();
        private final Condition notEmpty       = lock.newCondition();

        void put(String msg) {
            lock.lock();
            try { queue.add(msg); notEmpty.signal(); }
            finally { lock.unlock(); }
        }

        String take() throws InterruptedException {
            lock.lock();
            try { while (queue.isEmpty()) notEmpty.await(); return queue.poll(); }
            finally { lock.unlock(); }
        }

        String poll(long timeoutMillis) throws InterruptedException {
            lock.lock();
            try {
                long nanos = timeoutMillis * 1_000_000L;
                while (queue.isEmpty()) {
                    if (nanos <= 0) return null;
                    nanos = notEmpty.awaitNanos(nanos);
                }
                return queue.poll();
            } finally { lock.unlock(); }
        }
    }
}
