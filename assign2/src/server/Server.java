package server;
import java.io.*;
import java.net.*;
import java.security.*;
import javax.net.ssl.*;

public class Server {

    private static final char[] KS_PASSWORD = "chatapp".toCharArray();

    private final int port;
    private final String keystorePath;
    private final RoomManager roomManager = new RoomManager();
    private final UserManager userManager = new UserManager("data/users.txt");

    public Server(int port, String keystorePath) {
        this.port = port;
        this.keystorePath = keystorePath;
    }

    public void run() throws Exception {
        ensureKeystoreExists();
        try (ServerSocket serverSocket = createTLSServerSocket()) {
            System.out.println("Chat server (TLS) listening on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                Thread.ofVirtual().start(new ClientHandler(socket, roomManager, userManager));
            }
        }
    }

    private void ensureKeystoreExists() throws Exception {
        if (new File(keystorePath).exists()) return;
        System.out.println("No keystore found — generating self-signed certificate at: " + keystorePath);
        int exit = new ProcessBuilder(
                "keytool", "-genkeypair",
                "-alias",     "chatserver",
                "-keyalg",    "RSA",
                "-keysize",   "2048",
                "-storetype", "PKCS12",
                "-keystore",  keystorePath,
                "-storepass", new String(KS_PASSWORD),
                "-keypass",   new String(KS_PASSWORD),
                "-dname",     "CN=localhost, OU=CPD, O=FEUP, L=Porto, ST=Porto, C=PT",
                "-validity",  "365"
        ).inheritIO().start().waitFor();
        if (exit != 0) throw new RuntimeException("keytool failed — make sure the JDK is installed.");
        System.out.println("Certificate generated.");
    }

    private ServerSocket createTLSServerSocket() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(keystorePath)) {
            ks.load(fis, KS_PASSWORD);
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, KS_PASSWORD);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(kmf.getKeyManagers(), null, null);
        return ctx.getServerSocketFactory().createServerSocket(port);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: java -cp out server.Server <port> [keystore.p12]");
            return;
        }
        String keystore = args.length > 1 ? args[1] : "ssl/server.p12";
        new Server(Integer.parseInt(args[0]), keystore).run();
    }
}
