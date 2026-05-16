package server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.*;

public class RoomManager {
    private final Map<String, Room> rooms = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final String roomsFilePath;

    public RoomManager() {
        this("data/rooms.txt");
    }

    public RoomManager(String roomsFilePath) {
        this.roomsFilePath = roomsFilePath;
        loadRooms();
        ensureDefaultRooms();
    }

    public Room getOrCreate(String name) {
        Room room;
        boolean changed = false;
        lock.writeLock().lock();
        try {
            room = rooms.get(name);
            if (room == null) {
                room = new Room(name, false, null, (String) null, this::saveRooms);
                rooms.put(name, room);
                changed = true;
            }
        } finally {
            lock.writeLock().unlock();
        }
        if (changed) saveRooms();
        return room;
    }

    public Room createIfAbsent(String name, String owner) {
        Room room;
        lock.writeLock().lock();
        try {
            if (rooms.containsKey(name)) return null;
            room = new Room(name, false, null, owner, this::saveRooms);
            rooms.put(name, room);
        } finally {
            lock.writeLock().unlock();
        }
        saveRooms();
        return room;
    }

    public Room createAiIfAbsent(String name, String prompt, String owner) {
        Room room;
        lock.writeLock().lock();
        try {
            if (rooms.containsKey(name)) return null;
            room = new Room(name, true, prompt, owner, this::saveRooms);
            rooms.put(name, room);
        } finally {
            lock.writeLock().unlock();
        }
        saveRooms();
        return room;
    }

    public List<String> listNames() {
        lock.readLock().lock();
        try {
            List<String> names = new ArrayList<>();
            for (Room room : rooms.values()) {
                names.add(room.isAiRoom() ? room.getName() + " [AI]" : room.getName());
            }
            return names;
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean exists(String name) {
        lock.readLock().lock();
        try {
            return rooms.containsKey(name);
        } finally {
            lock.readLock().unlock();
        }
    }

    public DeleteResult deleteIfOwner(String name, String username) {
        lock.writeLock().lock();
        try {
            Room room = rooms.get(name);
            if (room == null) return DeleteResult.NOT_FOUND;
            if (!room.isOwnedBy(username)) return DeleteResult.NOT_OWNER;
            if (room.hasMembers()) return DeleteResult.ROOM_IN_USE;
            rooms.remove(name);
        } finally {
            lock.writeLock().unlock();
        }
        saveRooms();
        return DeleteResult.DELETED;
    }

    private void ensureDefaultRooms() {
        boolean changed = false;
        lock.writeLock().lock();
        try {
            if (!rooms.containsKey("General")) {
                rooms.put("General", new Room("General", false, null, (String) null, this::saveRooms));
                changed = true;
            }
            if (!rooms.containsKey("Random")) {
                rooms.put("Random", new Room("Random", false, null, (String) null, this::saveRooms));
                changed = true;
            }
        } finally {
            lock.writeLock().unlock();
        }
        if (changed) saveRooms();
    }

    private void loadRooms() {
        Path path = Path.of(roomsFilePath);
        if (!Files.exists(path)) return;

        lock.writeLock().lock();
        try {
            String name = null;
            boolean aiRoom = false;
            String prompt = null;
            String owner = null;
            List<String> history = new ArrayList<>();

            for (String line : Files.readAllLines(path)) {
                String[] parts = line.split("\t", -1);
                if (parts.length == 0) continue;

                if ("ROOM".equals(parts[0]) && parts.length >= 4) {
                    if (name != null) {
                        rooms.put(name, new Room(name, aiRoom, prompt, owner, history, this::saveRooms));
                    }
                    name = decode(parts[1]);
                    aiRoom = Boolean.parseBoolean(parts[2]);
                    prompt = decode(parts[3]);
                    owner = parts.length >= 5 ? decode(parts[4]) : null;
                    history = new ArrayList<>();
                } else if ("MSG".equals(parts[0]) && parts.length >= 2 && name != null) {
                    history.add(decode(parts[1]));
                } else if ("END".equals(parts[0]) && name != null) {
                    rooms.put(name, new Room(name, aiRoom, prompt, owner, history, this::saveRooms));
                    name = null;
                    aiRoom = false;
                    prompt = null;
                    owner = null;
                    history = new ArrayList<>();
                }
            }

            if (name != null) {
                rooms.put(name, new Room(name, aiRoom, prompt, owner, history, this::saveRooms));
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Error loading rooms: " + e.getMessage());
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void saveRooms() {
        List<Room> snapshot;
        lock.readLock().lock();
        try {
            snapshot = new ArrayList<>(rooms.values());
        } finally {
            lock.readLock().unlock();
        }

        try {
            Path path = Path.of(roomsFilePath);
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);

            List<String> lines = new ArrayList<>();
            for (Room room : snapshot) {
                lines.add("ROOM\t" + encode(room.getName())
                        + "\t" + room.isAiRoom()
                        + "\t" + encode(room.getAiPrompt())
                        + "\t" + encode(room.getOwner()));
                for (String message : room.historySnapshot()) {
                    lines.add("MSG\t" + encode(message));
                }
                lines.add("END");
            }
            Files.write(path, lines);
        } catch (IOException e) {
            System.err.println("Error saving rooms: " + e.getMessage());
        }
    }

    private static String encode(String value) {
        if (value == null) return "";
        return Base64.getUrlEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        if (value == null || value.isBlank()) return null;
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    public enum DeleteResult {
        DELETED,
        NOT_FOUND,
        NOT_OWNER,
        ROOM_IN_USE
    }
}
