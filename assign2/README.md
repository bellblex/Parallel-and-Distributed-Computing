# CPD Chat — Distributed Systems Assignment 2025/2026


## Requirements

- Java SE 21 or newer
- Linux terminal recommended for the client, because the client uses `stty` for raw terminal input and masked password input

Check Java version:

```bash
java --version
```

## Project structure

```text
assign2/
├── README.md
├── .gitignore
├── data/
│   └── users.txt
├── ssl/
│   └── server.keystore
├── src/
│   ├── client/
│   │   └── Client.java
│   └── server/
│       ├── Server.java
│       ├── ClientHandler.java
│       ├── Room.java
│       ├── RoomManager.java
│       └── UserManager.java
└── doc/
    └── README.md
```


The `src/` directory contains only Java source code.

The `data/` directory contains runtime data, namely the user database.

The `ssl/` directory contains the TLS keystore used by the server and trusted by the client.

Compiled `.class` files are generated into `out/` and should not be committed.

---


## How to compile

From the `assign2/` directory:

```bash
javac -d out $(find src -name "*.java")
```

This compiles the source files into the `out/` directory according to their Java packages.

---

## How to run

### Start the server

From the `assign2/` directory:

```bash
java -cp out server.Server 12345
```

This uses the default keystore path:

```text
ssl/server.keystore
```

You may also provide the keystore path explicitly:

```bash
java -cp out server.Server 12345 ssl/server.keystore
```

On first run, if the keystore does not exist, the server generates a self-signed TLS certificate automatically using `keytool`.

### Start a client

Open another terminal in the `assign2/` directory:

```bash
java -cp out client.Client localhost 12345
```

This uses the default truststore path:

```text
ssl/server.keystore
```

You may also provide the truststore path explicitly:

```bash
java -cp out client.Client localhost 12345 ssl/server.keystore
```
---

## Cleaning compiled files

To remove compiled files:

```bash
rm -rf out
```

To remove accidentally generated `.class` files inside `src/`:

```bash
find src -name "*.class" -delete
```
---

## Implementation checklist (Needs revision)

### Core client-server system

- [x] Java SE 21 project
- [x] TCP-based client-server architecture
- [x] TLS communication using `javax.net.ssl`
- [x] Server accepts multiple client connections
- [x] Server uses one virtual thread per client connection
- [x] Text-based client-server protocol
- [x] Client has a separate virtual thread for receiving server messages
- [x] Client can display incoming room messages while the user is not typing
- [x] Client can display state of user typing/ not typing

### Authentication and users

- [x] User login with username and password
- [x] User registration
- [x] Passwords are not stored in plain text
- [x] Passwords are hashed with SHA-256 before being stored
- [x] User data is persisted in `data/users.txt`
- [x] Server returns an authentication token after successful login or registration
- [x] Client has a manual “Reconnect with token” option
- [x] Server validates tokens
- [x] Tokens have an expiration time
- [ ] Password hashes use per-user salts
- [ ] Client automatically reuses the token after a broken connection

### Rooms and chat

- [x] Server lists available rooms after authentication
- [x] Users can join an existing room
- [x] Users can create a new room by entering a room name not yet in use
- [x] Messages are shown as a timeline
- [x] Messages include the sender name
- [x] Room entry messages are broadcast
- [x] Room leave messages are broadcast
- [x] Room history is stored in memory
- [x] New users receive the room history when joining
- [x] Users can send messages to everyone in the room
- [x] Users can quit the chat
- [x] Users can list rooms using `/rooms`
- [x] Users can switch rooms using `/join <room>`
- [x] Users can leave the current room using `/leave`
- [ ] AI rooms with prompt support
- [ ] Connection to local LLM/Ollama
- [ ] Bot responses added to AI rooms

### Concurrency

- [x] Shared room state is protected with locks
- [x] Shared room manager state is protected with locks
- [x] Shared user credential state is protected with locks
- [x] Shared token state is protected with locks
- [x] Uses `ReentrantReadWriteLock`
- [x] Uses `ReentrantLock` and `Condition`
- [x] Avoids Java thread-safe collection classes from `java.util.concurrent`
- [x] Custom outgoing message queue implemented for each client handler
- [x] Room broadcasts copy the member list before sending messages
- [x] Room broadcasts do not write to sockets while holding the room lock
- [x] Per-client writer virtual thread handles socket output
- [x] Slow client socket writes are isolated from room locks
- [ ] Full backpressure/queue size limit for very slow clients

### Fault tolerance

- [x] Server issues tokens after authentication
- [x] Token-based authentication command exists
- [x] Client can manually reconnect with a token
- [x] Tokens expire after a defined time
- [ ] Client automatically reconnects when the TCP connection breaks
- [ ] Client stores and automatically resends the token on reconnect
- [ ] Server keeps user session state independently from `ClientHandler`
- [ ] Server rebinds a new TCP connection to an existing session
- [ ] Reconnected client resumes the previous room automatically
- [ ] Missed messages are replayed after reconnect

### Security

- [x] TLS sockets are used instead of plain sockets
- [x] Server uses a keystore
- [x] Server can generate a self-signed certificate automatically
- [x] Client uses the server keystore as truststore
- [x] Client masks password input in the terminal
- [x] Client does not need the password when using token authentication
- [ ] Production-grade certificate validation
- [ ] Salted password hashing

### Project organization

- [x] Source code separated into `src/client` and `src/server`
- [x] Java packages configured as `client` and `server`
- [x] Runtime user data separated into `data/`
- [x] TLS keystore separated into `ssl/`
- [x] Compiled files generated into `out/`
- [x] `.class` files removed from `src/`
- [x] `.gitignore` added for generated files
- [x] README includes compile instructions
- [x] README includes run instructions for server and client
- [ ] AI/Ollama setup instructions added to README