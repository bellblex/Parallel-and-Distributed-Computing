package server;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.locks.*;

public class UserManager {

    private record TokenInfo(String username, Instant expiry) {}

    public record SessionBinding(String roomName, ClientHandler previousHandler) {}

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
        credLock.writeLock().lock();
        try {
            if (credentials.containsKey(username)) return false;
            credentials.put(username, hash(password));
            saveUsers();
            return true;
        } finally {
            credLock.writeLock().unlock();
        }
    }

    public String login(String username, String password) {
        credLock.readLock().lock();
        try {
            String stored = credentials.get(username);
            if (stored == null || !stored.equals(hash(password))) return null;
        } finally {
            credLock.readLock().unlock();
        }
        return issueToken(username);
    }

    public String validateToken(String token) {
        boolean changed = false;
        tokenLock.readLock().lock();
        try {
            TokenInfo info = tokens.get(token);
            if (info == null) return null;
            if (Instant.now().isAfter(info.expiry())) {
                tokenLock.readLock().unlock();
                tokenLock.writeLock().lock();
                try {
                    tokens.remove(token);
                    removeSession(token);
                    changed = true;
                    return null;
                } finally {
                    tokenLock.writeLock().unlock();
                    tokenLock.readLock().lock();
                }
            }
            return info.username();
        } finally {
            tokenLock.readLock().unlock();
            if (changed) saveTokensAndSessions();
        }
    }

    public SessionBinding bindConnection(String token, String username, ClientHandler handler) {
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.computeIfAbsent(token, t -> new SessionState(username));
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
        boolean changed = false;
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.get(token);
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
        boolean changed = false;
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.get(token);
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
        boolean changed = false;
        sessionLock.writeLock().lock();
        try {
            SessionState state = sessions.get(token);
            if (state != null && state.handler == handler) {
                sessions.remove(token);
                changed = true;
            }
        } finally {
            sessionLock.writeLock().unlock();
        }
        if (changed) saveTokensAndSessions();
    }

    private void removeSession(String token) {
        sessionLock.writeLock().lock();
        try {
            sessions.remove(token);
        } finally {
            sessionLock.writeLock().unlock();
        }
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

                String token = parts[0];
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
        Instant expiry = Instant.now().plusSeconds(TOKEN_HOURS * 3600);
        tokenLock.writeLock().lock();
        try {
            tokens.put(token, new TokenInfo(username, expiry));
        } finally {
            tokenLock.writeLock().unlock();
        }
        saveTokensAndSessions();
        return token;
    }

    private String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes());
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
