import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RoomManager {

    private final Map<String, Room> rooms = new HashMap<>();

    public RoomManager() {
        rooms.put("General", new Room("General"));
        rooms.put("Random", new Room("Random"));
    }

    public Room getOrCreate(String name) {
        return rooms.computeIfAbsent(name, Room::new);
    }

    public List<String> listNames() {
        return new ArrayList<>(rooms.keySet());
    }

    public boolean exists(String name) {
        return rooms.containsKey(name);
    }
}