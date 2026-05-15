package com.whiteboard.Scribble.DTO;

import lombok.Data;

@Data
public class DrawingAction {
    private String type;
    private double x;
    private double y;
    private double x2;
    private double y2;
    private String color;
    private int brushSize;
    private String userId;
    private int pageIndex;
    /** For type SHAPE: line | rect | ellipse */
    private String shape;
    private boolean filled;
}
