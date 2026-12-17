package dungeonzero.dungeon;

import java.util.Collections;
import java.util.List;

/**
 * Um andar da masmorra: suas salas conectadas, a sala inicial e a sala de saída.
 */
public class Floor {

    private final int number;
    private final List<Room> rooms;
    private final Room startRoom;
    private final Room exitRoom;

    /**
     * @param exitRoom sala de saída; pode ser nula no andar final, que termina no chefe
     */
    public Floor(int number, List<Room> rooms, Room startRoom, Room exitRoom) {
        if (rooms == null || rooms.isEmpty() || !rooms.contains(startRoom)) {
            throw new IllegalArgumentException("Andar precisa de salas e de uma sala inicial válida");
        }
        if (exitRoom != null && !rooms.contains(exitRoom)) {
            throw new IllegalArgumentException("Sala de saída não pertence ao andar");
        }
        this.number = number;
        this.rooms = Collections.unmodifiableList(rooms);
        this.startRoom = startRoom;
        this.exitRoom = exitRoom;
    }

    public int getNumber() {
        return number;
    }

    public List<Room> getRooms() {
        return rooms;
    }

    public Room getStartRoom() {
        return startRoom;
    }

    public Room getExitRoom() {
        return exitRoom;
    }

    public boolean hasExit() {
        return exitRoom != null;
    }

    /** Arena do chefe do andar, ou null. */
    public Room getBossRoom() {
        for (Room room : rooms) {
            if (room.getType() == RoomType.BOSS) {
                return room;
            }
        }
        return null;
    }

    /** Santuário do Abismo do andar, ou null. */
    public Room getSafeZone() {
        for (Room room : rooms) {
            if (room.getType() == RoomType.SAFE_ZONE) {
                return room;
            }
        }
        return null;
    }

    /** Andar concluído quando todas as salas de combate foram limpas. */
    public boolean isCleared() {
        for (Room room : rooms) {
            if (!room.isCleared()) {
                return false;
            }
        }
        return true;
    }

    public int getCombatRoomCount() {
        int count = 0;
        for (Room room : rooms) {
            if (room.getType() == RoomType.COMBAT) {
                count++;
            }
        }
        return count;
    }

    public int getClearedCombatRoomCount() {
        int count = 0;
        for (Room room : rooms) {
            if (room.getType() == RoomType.COMBAT && room.isCleared()) {
                count++;
            }
        }
        return count;
    }
}
