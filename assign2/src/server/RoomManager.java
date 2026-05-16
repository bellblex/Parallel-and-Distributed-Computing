package server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.*;

public class RoomManager {
    private final Map<String, Room> rooms = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public RoomManager() {
        rooms.put("General", new Room("General"));
        rooms.put("Random", new Room("Random"));
    }

    public Room getOrCreate(String name) {
        lock.writeLock().lock();
        try {
            return rooms.computeIfAbsent(name, Room::new);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Room createIfAbsent(String name) {
        lock.writeLock().lock();
        try {
            if (rooms.containsKey(name)) return null;
            Room room = new Room(name);
            rooms.put(name, room);
            return room;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<String> listNames() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(rooms.keySet());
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
}
