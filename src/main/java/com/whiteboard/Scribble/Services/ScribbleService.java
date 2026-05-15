package com.whiteboard.Scribble.Services;

import com.whiteboard.Scribble.Models.Room;
import com.whiteboard.Scribble.Models.Scribble;
import com.whiteboard.Scribble.Models.User;
import com.whiteboard.Scribble.Repository.RoomRepository;
import com.whiteboard.Scribble.Repository.ScribbleRepository;
import com.whiteboard.Scribble.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class ScribbleService {

    @Autowired
    private ScribbleRepository scribbleRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    public Scribble createScribble(Scribble scribble, User owner) {
        User managedOwner = userRepository.findById(owner.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        scribble.setId(null);
        scribble.setOwner(managedOwner);
        scribble.setRoomCode(generateRoomCode());

        if (isBlank(scribble.getTitle())) {
            scribble.setTitle("Untitled Scribble");
        }

        if (scribble.getCanvasData() == null) {
            scribble.setCanvasData("");
        }

        Scribble savedScribble = scribbleRepository.save(scribble);

        Room room = new Room();
        room.setRoomCode(savedScribble.getRoomCode());
        room.setScribble(savedScribble);
        room.setOwner(managedOwner);
        roomRepository.save(room);

        return savedScribble;
    }

    @Transactional(readOnly = true)
    public List<Scribble> getScribblesByOwner(User owner) {
        return scribbleRepository.findByOwnerId(owner.getId());
    }

    @Transactional(readOnly = true)
    public List<Scribble> getAccessibleScribbles(User user) {
        Map<Long, Scribble> scribbles = new LinkedHashMap<>();

        for (Room room : roomRepository.findAccessibleByUserId(user.getId())) {
            scribbles.put(room.getScribble().getId(), room.getScribble());
        }

        for (Scribble scribble : scribbleRepository.findAccessibleByUserId(user.getId())) {
            scribbles.put(scribble.getId(), scribble);
        }

        return List.copyOf(scribbles.values());
    }

    @Transactional(readOnly = true)
    public Scribble getScribbleByRoomCode(String roomCode) {
        return scribbleRepository.findByRoomCode(roomCode)
                .orElseThrow(() -> new RuntimeException("Scribble room not found"));
    }

    public Scribble updateScribbleCanvas(String roomCode, String canvasData, User user) {
        Scribble scribble = getScribbleByRoomCode(roomCode);

        if (!canAccessScribble(scribble, user)) {
            throw new AccessDeniedException("You do not have access to this scribble");
        }

        scribble.setCanvasData(canvasData == null ? "" : canvasData);
        return scribbleRepository.save(scribble);
    }

    public Scribble joinScribble(String roomCode, User user) {
        Room room = getOrCreateRoom(roomCode);
        User managedUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (room.getOwner().getId().equals(managedUser.getId())) {
            return room.getScribble();
        }

        room.getMembers().add(managedUser);
        return roomRepository.save(room).getScribble();
    }

    public void quitScribble(String roomCode, User user) {
        Room room = getOrCreateRoom(roomCode);

        if (room.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("Creator cannot quit the room. Delete it instead.");
        }

        room.getMembers().removeIf(member -> member.getId().equals(user.getId()));
        roomRepository.save(room);
    }

    public void deleteScribble(String roomCode, User user) {
        Room room = getOrCreateRoom(roomCode);

        if (!room.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("Only the creator can delete this room");
        }

        roomRepository.delete(room);
    }

    public boolean canAccessScribble(Scribble scribble, User user) {
        Room room = getOrCreateRoom(scribble.getRoomCode());

        if (room.getOwner().getId().equals(user.getId())) {
            return true;
        }

        return room.getMembers() != null
                && room.getMembers().stream().anyMatch(member -> member.getId().equals(user.getId()));
    }

    private Room getOrCreateRoom(String roomCode) {
        return roomRepository.findByRoomCode(roomCode)
                .orElseGet(() -> createRoomForExistingScribble(roomCode));
    }

    private Room createRoomForExistingScribble(String roomCode) {
        Scribble scribble = getScribbleByRoomCode(roomCode);

        if (scribble.getOwner() == null) {
            throw new RuntimeException("Scribble room has no creator");
        }

        Room room = new Room();
        room.setRoomCode(scribble.getRoomCode());
        room.setScribble(scribble);
        room.setOwner(scribble.getOwner());
        room.getMembers().addAll(scribble.getCollaborators());

        return roomRepository.save(room);
    }

    private String generateRoomCode() {
        String roomCode;
        do {
            roomCode = UUID.randomUUID().toString().substring(0, 8);
        } while (scribbleRepository.findByRoomCode(roomCode).isPresent());
        return roomCode;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
