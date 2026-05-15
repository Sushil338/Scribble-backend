package com.whiteboard.Scribble.Controllers;

import com.whiteboard.Scribble.DTO.CanvasUpdateDTO;
import com.whiteboard.Scribble.DTO.ChatMessage;
import com.whiteboard.Scribble.Models.Scribble;
import com.whiteboard.Scribble.Models.User;
import com.whiteboard.Scribble.DTO.DrawingAction;
import com.whiteboard.Scribble.Repository.UserRepository;
import com.whiteboard.Scribble.Services.ScribbleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/scribbles")
public class ScribbleController {

    @Autowired
    private ScribbleService scribbleService;

    @Autowired
    private UserRepository userRepository;

    // REST: Create a new Scribble Room
    @PostMapping("/create")
    public ResponseEntity<?> createScribble(@RequestBody Scribble scribble, Principal principal) {
        User user = getCurrentUser(principal);
        Scribble savedScribble = scribbleService.createScribble(scribble, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(buildScribbleResponse(savedScribble));
    }

    // REST: Fetch all scribbles for the logged-in user
    @GetMapping("/mine")
    public ResponseEntity<?> getMyScribbles(Principal principal) {
        User user = getCurrentUser(principal);
        List<Map<String, Object>> scribbles = scribbleService.getAccessibleScribbles(user)
                .stream()
                .map(this::buildScribbleResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(scribbles);
    }

    // REST: Kept for frontend code that already calls /user/{userId}
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserScribbles(@PathVariable Long userId, Principal principal) {
        User user = getCurrentUser(principal);

        if (!user.getId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error("You can only view your own scribbles"));
        }

        List<Map<String, Object>> scribbles = scribbleService.getScribblesByOwner(user)
                .stream()
                .map(this::buildScribbleResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(scribbles);
    }

    // REST: On page refresh, load the last saved canvas for the room
    @GetMapping("/room/{roomCode}")
    public ResponseEntity<?> getScribbleByRoomCode(@PathVariable String roomCode, Principal principal) {
        User user = getCurrentUser(principal);
        Scribble scribble = scribbleService.getScribbleByRoomCode(roomCode);

        if (!scribbleService.canAccessScribble(scribble, user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error("You do not have access to this scribble"));
        }

        return ResponseEntity.ok(buildScribbleResponse(scribble));
    }

    @PostMapping("/join/{roomCode}")
    public ResponseEntity<?> joinScribble(@PathVariable String roomCode, Principal principal) {
        User user = getCurrentUser(principal);
        Scribble scribble = scribbleService.joinScribble(roomCode, user);
        return ResponseEntity.ok(buildScribbleResponse(scribble));
    }

    @PostMapping("/quit/{roomCode}")
    public ResponseEntity<?> quitScribble(@PathVariable String roomCode, Principal principal) {
        User user = getCurrentUser(principal);
        scribbleService.quitScribble(roomCode, user);
        return ResponseEntity.ok(success("Left room successfully"));
    }

    @DeleteMapping("/{roomCode}")
    public ResponseEntity<?> deleteScribble(@PathVariable String roomCode, Principal principal) {
        User user = getCurrentUser(principal);
        scribbleService.deleteScribble(roomCode, user);
        return ResponseEntity.ok(success("Room deleted successfully"));
    }

    // WEBSOCKET: Real-time broadcast only. Drawing lines are not saved here.
    @MessageMapping("/draw/{roomCode}")
    @SendTo("/topic/room/{roomCode}")
    public DrawingAction broadcastDrawing(@DestinationVariable String roomCode, DrawingAction action) {
        return action;
    }

    @MessageMapping("/chat/{roomCode}")
    @SendTo("/topic/chat/{roomCode}")
    public ChatMessage broadcastChat(@DestinationVariable String roomCode, ChatMessage message, Principal principal) {
        message.setRoomCode(roomCode);
        message.setUsername(principal != null ? principal.getName() : message.getUsername());
        message.setSentAt(System.currentTimeMillis());
        return message;
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<?> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error(ex.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDeniedException(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error(ex.getMessage()));
    }

    private User getCurrentUser(Principal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Unauthorized");
        }

        return userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @PostMapping("/{roomCode}/canvas")
    public ResponseEntity<?> updateCanvas(
            @PathVariable String roomCode,
            @RequestBody CanvasUpdateDTO dto, // Use the DTO here
            Principal principal) {

        User user = getCurrentUser(principal);
        try {
            // Use dto.getCanvasData() instead of manual parsing
            Scribble updated = scribbleService.updateScribbleCanvas(roomCode, dto.getCanvasData(), user);
            return ResponseEntity.ok(buildScribbleResponse(updated));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error(e.getMessage()));
        }
    }

    @PutMapping("/save/{roomCode}")
    public ResponseEntity<?> saveScribble(
            @PathVariable String roomCode,
            @RequestBody CanvasUpdateDTO dto,
            Principal principal) {
        return updateCanvas(roomCode, dto, principal);
    }

    private Map<String, Object> buildScribbleResponse(Scribble scribble) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", scribble.getId());
        response.put("title", scribble.getTitle());
        response.put("roomCode", scribble.getRoomCode());
        response.put("canvasData", scribble.getCanvasData());
        response.put("ownerId", scribble.getOwner() != null ? scribble.getOwner().getId() : null);
        return response;
    }

    private Map<String, String> success(String message) {
        Map<String, String> success = new HashMap<>();
        success.put("message", message);
        return success;
    }

    private Map<String, String> error(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("message", message);
        return error;
    }
}
