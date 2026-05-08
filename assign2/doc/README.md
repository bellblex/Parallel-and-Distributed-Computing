
compile Client and Server: 
-> cd assign2/src/client
-> javac Client.java

-> cd assign2/src/server
-> javac Server.java ClientHandler.java Room.java RoomManager.java

to run
(on src/server)
-> java Server 8080
(on src/client)
-> java Client localhost 8080