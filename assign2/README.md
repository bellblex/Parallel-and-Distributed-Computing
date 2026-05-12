# CPD Chat — Distributed Systems Assignment 2025/2026

## How to compile
from assign 2 
javac -d out $(find src -name "*.java")

java -cp out server.Server 12345

java -cp out client.Client localhost 12345

**Server** (from `assign2/src/server`):
```
javac Server.java ClientHandler.java Room.java RoomManager.java UserManager.java
```

**Client** (from `assign2/src/client`):
```
javac Client.java
```

## How to run

**Start the server** (from `assign2/src/server`):
```
java Server 8080
```
On first run the server automatically generates the TLS certificate (`server.keystore`). No manual setup required.

**Connect a client** (from `assign2/src/client`):
```
java Client localhost 8080
```

---

## Project structure

```
assign2/
├── doc/
│   └── README.md
└── src/
    ├── client/
    │   └── Client.java
    └── server/
        ├── Server.java
        ├── ClientHandler.java
        ├── Room.java
        ├── RoomManager.java
        ├── UserManager.java
        └── users.txt
```

---

## Server-side classes

### `Server.java`
Entry point. Opens a `ServerSocket` on the given port and accepts incoming TCP connections in a loop. Each accepted connection is handed off to a new `ClientHandler` running on a **virtual thread** (`Thread.ofVirtual()`), so the server can handle many concurrent clients with minimal overhead.

### `ClientHandler.java`
Manages the full lifecycle of one connected client. Runs as a `Runnable` on a virtual thread. It drives three sequential phases:

1. **Authentication** — expects `LOGIN <user> <pass>`, `REGISTER <user> <pass>`, or `TOKEN <token>`. Delegates credential checking and token management to `UserManager`. Replies `AUTH_OK <token>` or `AUTH_FAIL <reason>`.
2. **Room selection** — calls `handleList()` to send the available rooms, reads the client's choice, and either joins an existing room or creates a new one via `RoomManager`. Loops until a room is successfully joined, then sends `CHAT_READY` to signal the client.
3. **Chat** — reads lines from the client in a loop. `QUIT` ends the session; anything else is forwarded to `Room.broadcast()`.

`send(String)` is `synchronized` so multiple threads (from concurrent broadcasts) can safely write to the same client socket.

### `Room.java`
Represents a single chat room. Holds the member list and the full message history. Uses a `ReentrantReadWriteLock` to protect both:

- `join()` — holds the **write lock** for the entire operation so that no broadcast can interleave while history is being replayed to the new member. Timestamps the entry message (`[HH:mm]`).
- `leave()` — holds the **write lock** only for the state update (remove member, add leave message to history), then sends the notification outside the lock.
- `broadcast()` — holds the **write lock** only to append to history and snapshot the member list, then sends to each member **outside the lock** so a slow client cannot block other broadcasts.

All messages (chat, join, leave) are prefixed with `[HH:mm]` timestamps.

### `RoomManager.java`
Maintains the map of all active rooms (`HashMap<String, Room>`). Protected by a `ReentrantReadWriteLock`:

- `getOrCreate()` uses the **write lock** for an atomic check-and-create (avoids a TOCTOU race between checking existence and inserting).
- `listNames()` and `exists()` use the **read lock**.

### `UserManager.java`
Handles user registration, login, and token validation. Credentials are stored as SHA-256 hashes and persisted to `users.txt` (`username:hashedPassword` per line). Tokens are UUID strings with a 24-hour expiry stored in memory.

Two independent `ReentrantReadWriteLock`s protect the credentials map and the token map separately, so login (read on credentials) and token validation (read on tokens) can proceed concurrently.

---

## Client-side class

### `Client.java`
Connects to the server via TCP and drives the user interaction through three phases, mirroring the server:

1. **Auth phase** — shows a menu (`Login / Register / Reconnect with token`). Passwords are read character-by-character with terminal echo disabled (`stty -echo -icanon`) and each keystroke is displayed as `*`. Registration requires the password to be entered twice and validates it against minimum rules (8+ chars, uppercase, lowercase, digit, special character).
2. **Room selection phase** — server messages are queued via a `LinkedBlockingQueue` and printed by the main thread. The client waits for `CHAT_READY` from the server before proceeding.
3. **Chat phase** — the terminal is put into raw mode (`stty -echo -icanon min 1 time 0`) and input is read character-by-character. A separate **virtual thread** listens for incoming server messages; when one arrives it erases the current input line (`\r\033[2K`), prints the message, and reprints the prompt with whatever the user had typed so far — eliminating the "duplicated text" artefact of line-buffered terminals.

The shutdown hook calls `stty echo icanon` to restore the terminal on exit regardless of how the JVM stops.
