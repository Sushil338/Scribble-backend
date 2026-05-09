package com.whiteboard.Scribble.DTO;

import lombok.Data;

@Data
public class DrawingAction {
    private String type;
    private double x;
    private double y;
    private String color;
    private int brushSize;
    private String userId;
}
