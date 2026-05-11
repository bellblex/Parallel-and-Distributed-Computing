import java.util.ArrayList;
import java.util.List;

public class Room{
    private final String name;
    private final List<ClientHandler> members = new ArrayList<>();
    private final List<String> history = new ArrayList<>();

    public Room(String name){
        this.name = name;
    } 

    public String getName(){
        return name;
    }

    public void join(ClientHandler client) {
        String msg = "[" + client.getUsername() + " entered the room]";
        history.add(msg);
        for (ClientHandler member : members) {
            member.send(msg);
        }
        members.add(client);
        sendHistory(client);
    }

    public void leave(ClientHandler client) {
    members.remove(client);
    broadcast("[" + client.getUsername() + " left the room]");
    }

    public void broadcast(String message) {
        history.add(message);
        for (ClientHandler member : members) {
            member.send(message);
        }
    }

    public void sendHistory(ClientHandler client) {
        for (String msg : history) {
            client.send(msg);
        }
    }

}