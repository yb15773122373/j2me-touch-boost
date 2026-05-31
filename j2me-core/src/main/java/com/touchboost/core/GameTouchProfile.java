package com.touchboost.core;

public class GameTouchProfile {
    public final float left;
    public final float top;
    public final float right;
    public final float bottom;
    public final float swipeThreshold;

    public GameTouchProfile(float left, float top, float right, float bottom, float swipeThreshold) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.swipeThreshold = swipeThreshold;
    }

    public boolean contains(float x, float y) {
        return x >= left && x <= right && y >= top && y <= bottom;
    }

    public J2meKey keyForTap(float x, float y) {
        float width = right - left;
        float localX = x - left;
        if (localX < width * 0.28f) {
            return J2meKey.LEFT;
        }
        if (localX > width * 0.72f) {
            return J2meKey.RIGHT;
        }
        return J2meKey.FIRE;
    }
}
