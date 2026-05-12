package server;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.locks.*;

public class UserManager {

    private record TokenInfo(String username, Instant expiry) {}

    // username -> hashed password
    private final Map<String, String> credentials = new HashMap<>();
    // token -> TokenInfo
    private final Map<String, TokenInfo> tokens = new HashMap<>();

    private final ReadWriteLock credLock = new ReentrantReadWriteLock();
    private final ReadWriteLock tokenLock = new ReentrantReadWriteLock();

    private final String usersFilePath;
    private static final long TOKEN_HOURS = 24;

    public UserManager(String usersFilePath) {
        this.usersFilePath = usersFilePath;
        loadUsers();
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
        tokenLock.readLock().lock();
        try {
            TokenInfo info = tokens.get(token);
            if (info == null) return null;
            if (Instant.now().isAfter(info.expiry())) {
                // expired token -> delete
                tokenLock.readLock().unlock();
                tokenLock.writeLock().lock();
                try {
                    tokens.remove(token);
                    return null;
                } finally {
                    tokenLock.writeLock().unlock();
                    tokenLock.readLock().lock();
                }
            }
            return info.username();
        } finally {
            tokenLock.readLock().unlock();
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
            List<String> lines = new ArrayList<>();
            for (var entry : credentials.entrySet()) {
                lines.add(entry.getKey() + ":" + entry.getValue());
            }
            Files.write(Path.of(usersFilePath), lines);
        } catch (IOException e) {
            System.err.println("Error saving users: " + e.getMessage());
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
}