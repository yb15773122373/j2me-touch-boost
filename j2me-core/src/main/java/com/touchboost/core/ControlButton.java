package com.touchboost.core;

public class ControlButton {
    public final String id;
    public final String label;
    public final J2meKey key;
    public final float x;
    public final float y;
    public final float size;

    public ControlButton(String id, String label, J2meKey key, float x, float y, float size) {
        this.id = id;
        this.label = label;
        this.key = key;
        this.x = x;
        this.y = y;
        this.size = size;
    }

    public boolean contains(float pointX, float pointY) {
        return pointX >= x && pointX <= x + size && pointY >= y && pointY <= y + size;
    }
}
