package server;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.locks.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UserManager {

    private record TokenInfo(String username, Instant expiry) {}

    public record SessionBinding(String roomName, ClientHandler previousHandler) {}

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_KEY_BITS = 256;
    private static final String PBKDF2_PREFIX = "pbkdf2";
    private static final String USERNAME_PATTERN = "[A-Za-z0-9_]{3,20}";

    private final Map<String, String> credentials = new HashMap<>();
    private final Map<String, TokenInfo> tokens = new HashMap<>();
    private final Map<String, SessionState> sessions = new HashMap<>();

    private final ReadWriteLock credLock    = new ReentrantReadWriteLock();
    private final ReadWriteLock tokenLock   = new ReentrantReadWriteLock();
    private final ReadWriteLock sessionLock = new ReentrantReadWriteLock();

    private final String usersFilePath;
    private final String tokensFilePath;
    private static final long TOKEN_HOURS = 24;

    public UserManager(String usersFilePath) {
        this.usersFilePath = usersFilePath;
        this.tokensFilePath = Path.of(usersFilePath).resolveSibling("tokens.txt").toString();
        loadUsers();
        loadTokensAndSessions();
    }

    public boolean register(String username, String password) {
        if (!isValidUsername(username)) return false;
        credLock.writeLock().lock();
        try {
            if (credentials.containsKey(username)) return false;
            credentials.put(username, hashPassword(password));
        } finally {
            credLock.writeLock().unlock();
        }
        saveUsers();
        return true;
    }

    public String login(String username, String password) {
        if (!isValidUsername(username)) return null;

        boolean upgradeHash = false;
        credLock.writeLock().lock();
        try {
            String stored = credentials.get(username);
            if (stored == null || !verifyPassword(password, stored)) return null;
            if (!isPbkdf2Hash(stored)) {
                credentials.put(username, hashPassword(password));
                upgradeHash = true;
            }
        } finally {
            credLock.writeLock().unlock();
        }
        if (upgradeHash) saveUsers();
        return issueToken(username);
    }

    public String validateToken(String token) {
    String tokenKey = tokenKey(token);
    String username = null;
    boolean expired = false;

    tokenLock.writeLock().lock();
        try {
            TokenInfo info = tokens.get(tokenKey);
            if (info == null) return null;
            if (Instant.now().isAfter(info.expiry())) {
                tokens.remove(tokenKey);
                expired = true;
            } else {
                username = info.username();
            }
        } finally {
            tokenLock.writeLock().unlock();
        }

        if (expired) {
            removeSession(tokenKey);      
            saveTokensAndSessions();
            return null;
        }
        return username;
    }

    public SessionBinding bindConnection(String token, String username, ClientHandler handler) {
        String tokenKey = tokenKey(token);
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.computeIfAbsent(tokenKey, t -> new SessionState(username));
            ClientHandler previous = state.handler;
            String roomName = state.roomName;
            state.username = username;
            state.handler = handler;
            state.connected = true;
            return new SessionBinding(roomName, previous);
        } finally {
            sessionLock.writeLock().unlock();
        }
    }

    public void updateCurrentRoom(String token, ClientHandler handler, String roomName) {
        String tokenKey = tokenKey(token);
        boolean changed = false;
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.get(tokenKey);
            if (state != null && state.handler == handler) {
                state.roomName = roomName;
                changed = true;
            }
        } finally {
            sessionLock.writeLock().unlock();
        }
        if (changed) saveTokensAndSessions();
    }

    public void markDisconnected(String token, ClientHandler handler, String roomName) {
        String tokenKey = tokenKey(token);
        boolean changed = false;
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.get(tokenKey);
            if (state != null && state.handler == handler) {
                state.roomName = roomName;
                state.handler = null;
                state.connected = false;
                changed = true;
            }
        } finally {
            sessionLock.writeLock().unlock();
        }
        if (changed) saveTokensAndSessions();
    }

    public void endSession(String token, ClientHandler handler) {
        String tokenKey = tokenKey(token);
        boolean changed = false;
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.get(tokenKey);
            if (state != null && state.handler == handler) {
                sessions.remove(tokenKey);
                changed = true;
            }
        } finally {
            sessionLock.writeLock().unlock();
        }
        if (changed) saveTokensAndSessions();
    }

    private void removeSession(String tokenKey) {
        sessionLock.writeLock().lock();
        try {
            sessions.remove(tokenKey);
        } finally {
            sessionLock.writeLock().unlock();
        }
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.matches(USERNAME_PATTERN);
    }

    private void loadUsers() {
        Path path = Path.of(usersFilePath);
        if (!Files.exists(path)) return;
        credLock.writeLock().lock();
        try {
            for (String line : Files.readAllLines(path)) {
                String[] parts = line.split(":", 2);
                if (parts.length == 2) credentials.put(parts[0], parts[1]);
            }
        } catch (IOException e) {
            System.err.println("Error loading users: " + e.getMessage());
        } finally {
            credLock.writeLock().unlock();
        }
    }

    private void saveUsers() {
        try {
            Path path = Path.of(usersFilePath);
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);

            List<String> lines = new ArrayList<>();
            for (var entry : credentials.entrySet()) {
                lines.add(entry.getKey() + ":" + entry.getValue());
            }
            Files.write(path, lines);
        } catch (IOException e) {
            System.err.println("Error saving users: " + e.getMessage());
        }
    }

    private void loadTokensAndSessions() {
        Path path = Path.of(tokensFilePath);
        if (!Files.exists(path)) return;

        //Lock order: tokenLock always before sessionLock
        tokenLock.writeLock().lock();
        sessionLock.writeLock().lock();
        try {
            Instant now = Instant.now();
            for (String line : Files.readAllLines(path)) {
                String[] parts = line.split("\t", 4);
                if (parts.length < 3) continue;

                Instant expiry;
                try {
                    expiry = Instant.parse(parts[2]);
                } catch (DateTimeException e) {
                    continue;
                }
                if (now.isAfter(expiry)) continue;

                String token = tokenKey(parts[0]);
                String username = parts[1];
                tokens.put(token, new TokenInfo(username, expiry));

                if (parts.length == 4 && !parts[3].isBlank()) {
                    SessionState state = new SessionState(username);
                    state.roomName = decode(parts[3]);
                    state.connected = false;
                    sessions.put(token, state);
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading tokens: " + e.getMessage());
        } finally {
            sessionLock.writeLock().unlock();
            tokenLock.writeLock().unlock();
        }
    }

    private void saveTokensAndSessions() {
        try {
            Path path = Path.of(tokensFilePath);
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);

            List<String> lines = new ArrayList<>();
            Instant now = Instant.now();
            tokenLock.readLock().lock();
            sessionLock.readLock().lock();
            try {
                for (var entry : tokens.entrySet()) {
                    String token = entry.getKey();
                    TokenInfo info = entry.getValue();
                    if (now.isAfter(info.expiry())) continue;

                    SessionState state = sessions.get(token);
                    String roomName = state == null ? null : state.roomName;
                    lines.add(token + "\t" + info.username() + "\t" + info.expiry() + "\t" + encode(roomName));
                }
            } finally {
                sessionLock.readLock().unlock();
                tokenLock.readLock().unlock();
            }
            Files.write(path, lines);
        } catch (IOException e) {
            System.err.println("Error saving tokens: " + e.getMessage());
        }
    }

    private String issueToken(String username) {
        String token = UUID.randomUUID().toString();
        String tokenKey = tokenKey(token);
        Instant expiry = Instant.now().plusSeconds(TOKEN_HOURS * 3600);
        tokenLock.writeLock().lock();
        try {
            tokens.put(tokenKey, new TokenInfo(username, expiry));
        } finally {
            tokenLock.writeLock().unlock();
        }
        saveTokensAndSessions();
        return token;
    }

    private String hashPassword(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
        return PBKDF2_PREFIX
                + "$" + PBKDF2_ITERATIONS
                + "$" + Base64.getUrlEncoder().withoutPadding().encodeToString(salt)
                + "$" + Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }

    private boolean verifyPassword(String password, String stored) {
        if (isPbkdf2Hash(stored)) {
            String[] parts = stored.split("\\$", 4);
            if (parts.length != 4) return false;
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getUrlDecoder().decode(parts[2]);
                byte[] expected = Base64.getUrlDecoder().decode(parts[3]);
                byte[] actual = pbkdf2(password.toCharArray(), salt, iterations, expected.length * 8);
                return MessageDigest.isEqual(expected, actual);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }

        return MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                sha256Hex(password).getBytes(StandardCharsets.UTF_8));
    }

    private boolean isPbkdf2Hash(String stored) {
        return stored != null && stored.startsWith(PBKDF2_PREFIX + "$");
    }

    private byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyBits) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyBits);
            try {
                return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String tokenKey(String token) {
        if (token != null && token.matches("[0-9a-fA-F]{64}")) return token.toLowerCase();
        return sha256Hex(token);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private static String encode(String value) {
        if (value == null || value.isBlank()) return "";
        return Base64.getUrlEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static class SessionState {
        String username;
        String roomName;
        ClientHandler handler;
        boolean connected;

        SessionState(String username) {
            this.username = username;
        }
    }
}
