package com.whiteboard.Scribble.Services;

import com.whiteboard.Scribble.Models.Scribble;
import com.whiteboard.Scribble.Models.User;
import com.whiteboard.Scribble.Repository.ScribbleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ScribbleService {

    @Autowired
    private ScribbleRepository scribbleRepository;

    public Scribble createScribble(Scribble scribble, User owner) {
        scribble.setId(null);
        scribble.setOwner(owner);
        scribble.setRoomCode(generateRoomCode());

        if (isBlank(scribble.getTitle())) {
            scribble.setTitle("Untitled Scribble");
        }

        if (scribble.getCanvasData() == null) {
            scribble.setCanvasData("");
        }

        return scribbleRepository.save(scribble);
    }

    @Transactional(readOnly = true)
    public List<Scribble> getScribblesByOwner(User owner) {
        return scribbleRepository.findByOwnerId(owner.getId());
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

    public boolean canAccessScribble(Scribble scribble, User user) {
        if (scribble.getOwner() != null && scribble.getOwner().getId().equals(user.getId())) {
            return true;
        }

        return scribble.getCollaborators() != null
                && scribble.getCollaborators().stream().anyMatch(collaborator -> collaborator.getId().equals(user.getId()));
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
