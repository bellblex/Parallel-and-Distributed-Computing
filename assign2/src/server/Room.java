package server;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.*;

public class Room {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("HH:mm");
    private final String name;
    private final boolean aiRoom;
    private final String aiPrompt;
    private final List<ClientHandler> members = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public Room(String name) {
        this(name, false, null);
    }

    public Room(String name, boolean aiRoom, String aiPrompt) {
        this.name = name;
        this.aiRoom = aiRoom;
        this.aiPrompt = aiPrompt;
    }

    public String getName() {
        return name;
    }

    public boolean isAiRoom() {
        return aiRoom;
    }

    public String getAiPrompt() {
        return aiPrompt;
    }

    public void join(ClientHandler client) {
        String msg = "[" + ts() + "] [" + client.getUsername() + " entered the room]";

        List<ClientHandler> existingMembers;
        List<String> historySnapshot;

        lock.writeLock().lock();
        try {
            history.add(msg);
            existingMembers = new ArrayList<>(members);
            members.add(client);
            historySnapshot = new ArrayList<>(history);
        } finally {
            lock.writeLock().unlock();
        }

        for (ClientHandler m : existingMembers) m.send(msg);
        if (aiRoom && aiPrompt != null && !aiPrompt.isBlank()) {
            client.send("[AI room prompt: " + aiPrompt + "]");
        }
        for (String h : historySnapshot)        client.send(h);
    }


    public void rejoin(ClientHandler client) {
        String msg = "[" + ts() + "] [" + client.getUsername() + " reconnected]";
        List<ClientHandler> existingMembers;
        List<String> historySnapshot;

        lock.writeLock().lock();
        try {
            existingMembers = new ArrayList<>(members);
            members.add(client);
            history.add(msg);
            historySnapshot = new ArrayList<>(history);
        } finally {
            lock.writeLock().unlock();
        }

        for (ClientHandler m : existingMembers) m.send(msg);
        for (String h : historySnapshot) client.send(h);
    }

    // Normal leave: broadcasts leave event to remaining members.
    public void leave(ClientHandler client) {
        String msg = "[" + ts() + "] [" + client.getUsername() + " left the room]";
        List<ClientHandler> snapshot;
        lock.writeLock().lock();
        try {
            members.remove(client);
            history.add(msg);
            snapshot = new ArrayList<>(members);
        } finally {
            lock.writeLock().unlock();
        }
        for (ClientHandler m : snapshot) m.send(msg);
    }

    public void quietLeave(ClientHandler client) {
        lock.writeLock().lock();
        try {
            members.remove(client);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void disconnected(ClientHandler client) {
        String msg = "[" + ts() + "] [" + client.getUsername() + " disconnected]";
        List<ClientHandler> snapshot;

        lock.writeLock().lock();
        try {
            members.remove(client);
            history.add(msg);
            snapshot = new ArrayList<>(members);
        } finally {
            lock.writeLock().unlock();
        }

        for (ClientHandler m : snapshot) m.send(msg);
    }

    public void broadcast(String message) {
        String stamped = "[" + ts() + "] " + message;
        List<ClientHandler> snapshot;
        lock.writeLock().lock();
        try {
            history.add(stamped);
            snapshot = new ArrayList<>(members);
        } finally {
            lock.writeLock().unlock();
        }
        for (ClientHandler m : snapshot) m.send(stamped);
    }

    private static String ts() {
        return LocalTime.now().format(TS);
    }
}
