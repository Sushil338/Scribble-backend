package com.whiteboard.Scribble.DTO;

import lombok.Data;

@Data
public class ChatMessage {
    private String roomCode;
    private String username;
    private String message;
    private long sentAt;
}
