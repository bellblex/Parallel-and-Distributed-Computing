package server;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.*;

public class Room {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("HH:mm");
    private static final String OLLAMA_URL = System.getenv().getOrDefault(
            "OLLAMA_URL", "http://localhost:11434/api/generate");
    private static final String OLLAMA_MODEL = System.getenv().getOrDefault(
            "OLLAMA_MODEL", "llama3");
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private final String name;
    private final boolean aiRoom;
    private final String aiPrompt;
    private final String owner;
    private final Runnable onChange;
    private final List<ClientHandler> members = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final ReentrantLock aiLock = new ReentrantLock();

    public Room(String name) {
        this(name, false, null);
    }

    public Room(String name, boolean aiRoom, String aiPrompt) {
        this(name, aiRoom, aiPrompt, null, List.of(), () -> {});
    }

    public Room(String name, boolean aiRoom, String aiPrompt, String owner, Runnable onChange) {
        this(name, aiRoom, aiPrompt, owner, List.of(), onChange);
    }

    public Room(String name, boolean aiRoom, String aiPrompt, List<String> history, Runnable onChange) {
        this(name, aiRoom, aiPrompt, null, history, onChange);
    }

    public Room(String name, boolean aiRoom, String aiPrompt, String owner, List<String> history, Runnable onChange) {
        this.name = name;
        this.aiRoom = aiRoom;
        this.aiPrompt = aiPrompt;
        this.owner = owner;
        this.onChange = onChange == null ? () -> {} : onChange;
        this.history.addAll(history);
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

    public String getOwner() {
        return owner;
    }

    public boolean isOwnedBy(String username) {
        return owner != null && owner.equals(username);
    }

    public boolean hasMembers() {
        lock.readLock().lock();
        try {
            return !members.isEmpty();
        } finally {
            lock.readLock().unlock();
        }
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
        onChange.run();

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
        onChange.run();

        for (ClientHandler m : existingMembers) m.send(msg);
        for (String h : historySnapshot) client.send(h);
    }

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
        onChange.run();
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
        onChange.run();

        for (ClientHandler m : snapshot) m.send(msg);
    }

    public void broadcastUserMessage(String username, String text) {
        String stamped = broadcast(username + ": " + text);
        if (aiRoom) {
            List<String> context;
            lock.readLock().lock();
            try {
                context = new ArrayList<>(history);
            } finally {
                lock.readLock().unlock();
            }
            Thread.ofVirtual().start(() -> requestBotReply(stamped, context));
        }
    }

    private String broadcast(String message) {
        String stamped = "[" + ts() + "] " + message;
        List<ClientHandler> snapshot;
        lock.writeLock().lock();
        try {
            history.add(stamped);
            snapshot = new ArrayList<>(members);
        } finally {
            lock.writeLock().unlock();
        }
        onChange.run();
        for (ClientHandler m : snapshot) m.send(stamped);
        return stamped;
    }

    private void broadcastControl(String message) {
        List<ClientHandler> snapshot;
        lock.readLock().lock();
        try {
            snapshot = new ArrayList<>(members);
        } finally {
            lock.readLock().unlock();
        }
        for (ClientHandler m : snapshot) m.send(message);
    }

    public List<String> historySnapshot() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(history);
        } finally {
            lock.readLock().unlock();
        }
    }

    private void requestBotReply(String triggeringMessage, List<String> context) {
        boolean acquired;
        try {
            acquired = aiLock.tryLock(30, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        if (!acquired) {
            broadcast("Bot: [AI is busy, try again later]");
            return;
        }

        boolean stopped = false;
        try {
            broadcastControl("AI_THINKING_START");

            String reply;
            try {
                reply = askOllama(context, triggeringMessage);
            } catch (Exception e) {
                reply = "[AI unavailable: " + e.getMessage() + "]";
            }

            if (reply != null && !reply.isBlank()) {
                broadcastControl("AI_THINKING_STOP");
                stopped = true;
                broadcast("Bot: " + reply.trim());
            }
        } finally {
            if (!stopped) broadcastControl("AI_THINKING_STOP");
            aiLock.unlock();
        }
    }

    private String askOllama(List<String> context, String triggeringMessage) throws IOException, InterruptedException {
        String system = "You are Bot, an assistant inside a chat room. "
                + "Follow the room instruction and the latest user message. "
                + "Previous Bot replies are context only and may be wrong sometimes. "
                + "Reply with one concise helpful message and do not prefix it with Bot.";

        StringBuilder prompt = new StringBuilder();
        prompt.append("Room: ").append(name).append('\n');
        prompt.append("Room instruction: ").append(aiPrompt).append("\n\n");
        prompt.append("Latest user message that triggered this reply:\n");
        prompt.append(cleanTimelineLine(triggeringMessage)).append("\n\n");
        prompt.append("Conversation timeline, oldest to newest:\n");
        for (String line : context) {
            String cleaned = cleanTimelineLine(line);
            if (!cleaned.isBlank()) prompt.append(cleaned).append('\n');
        }

        String body = "{"
                + "\"model\":\"" + jsonEscape(OLLAMA_MODEL) + "\","
                + "\"system\":\"" + jsonEscape(system) + "\","
                + "\"prompt\":\"" + jsonEscape(prompt.toString()) + "\","
                + "\"stream\":false"
                + "}";

        HttpRequest request = HttpRequest.newBuilder(URI.create(OLLAMA_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Ollama HTTP " + response.statusCode());
        }

        String text = extractJsonString(response.body(), "response");
        if (text == null) throw new IOException("missing response field from Ollama");
        return text;
    }

    private static String cleanTimelineLine(String line) {
        int endTime = line.indexOf("] ");
        if (endTime >= 0 && endTime + 2 < line.length()) {
            line = line.substring(endTime + 2);
        }
        if (line.startsWith("[") && line.endsWith("]")) return "";
        if (line.startsWith("Bot:")) {
            return "Previous Bot reply: " + line.substring(4).trim();
        }
        return line;
    }

    private static String jsonEscape(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.toString();
    }

    private static String extractJsonString(String json, String key) throws IOException {
        String pattern = "\"" + key + "\"";
        int keyIndex = json.indexOf(pattern);
        if (keyIndex < 0) return null;

        int colon = json.indexOf(':', keyIndex + pattern.length());
        if (colon < 0) return null;

        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length() || json.charAt(start) != '"') return null;
        start++;

        StringBuilder out = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') return out.toString();
            if (c != '\\') {
                out.append(c);
                continue;
            }
            if (++i >= json.length()) throw new IOException("invalid JSON escape");
            char esc = json.charAt(i);
            switch (esc) {
                case '"', '\\', '/' -> out.append(esc);
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'u' -> {
                    if (i + 4 >= json.length()) throw new IOException("invalid unicode escape");
                    String hex = json.substring(i + 1, i + 5);
                    out.append((char) Integer.parseInt(hex, 16));
                    i += 4;
                }
                default -> throw new IOException("invalid JSON escape");
            }
        }
        return null;
    }

    private static String ts() {
        return LocalTime.now().format(TS);
    }
}
