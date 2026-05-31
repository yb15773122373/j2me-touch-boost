package com.touchboost.core;

import java.util.HashMap;
import java.util.Map;

public class TouchGestureEngine {
    private final J2meKeyMapper keyMapper;
    private final J2meRuntimeBridge runtimeBridge;
    private final Map<Integer, GestureState> states = new HashMap<>();

    public TouchGestureEngine(J2meKeyMapper keyMapper, J2meRuntimeBridge runtimeBridge) {
        this.keyMapper = keyMapper;
        this.runtimeBridge = runtimeBridge;
    }

    public boolean handle(TouchAction action, TouchPointer pointer, GameTouchProfile profile) {
        switch (action) {
            case DOWN:
                if (!profile.contains(pointer.x, pointer.y)) {
                    return false;
                }
                states.put(pointer.id, new GestureState(pointer.x, pointer.y));
                return true;
            case MOVE:
                return move(pointer, profile);
            case UP:
                return release(pointer, profile, true);
            case CANCEL:
                return release(pointer, profile, false);
            default:
                return false;
        }
    }

    private boolean move(TouchPointer pointer, GameTouchProfile profile) {
        GestureState state = states.get(pointer.id);
        if (state == null) {
            return false;
        }

        J2meKey direction = directionFromSwipe(state.startX, state.startY, pointer.x, pointer.y, profile.swipeThreshold);
        if (direction == state.activeKey) {
            return true;
        }

        if (state.activeKey != null) {
            runtimeBridge.onKeyUp(keyMapper.toRuntimeCode(state.activeKey));
        }

        state.activeKey = direction;
        if (state.activeKey != null) {
            runtimeBridge.onKeyDown(keyMapper.toRuntimeCode(state.activeKey));
        }
        return true;
    }

    private boolean release(TouchPointer pointer, GameTouchProfile profile, boolean emitTap) {
        GestureState state = states.remove(pointer.id);
        if (state == null) {
            return false;
        }

        if (state.activeKey != null) {
            runtimeBridge.onKeyUp(keyMapper.toRuntimeCode(state.activeKey));
            return true;
        }

        if (emitTap) {
            J2meKey tapKey = profile.keyForTap(pointer.x, pointer.y);
            int runtimeCode = keyMapper.toRuntimeCode(tapKey);
            runtimeBridge.onKeyDown(runtimeCode);
            runtimeBridge.onKeyUp(runtimeCode);
        }
        return true;
    }

    private J2meKey directionFromSwipe(float startX, float startY, float x, float y, float threshold) {
        float dx = x - startX;
        float dy = y - startY;
        if (Math.abs(dx) < threshold && Math.abs(dy) < threshold) {
            return null;
        }

        if (Math.abs(dx) > Math.abs(dy)) {
            return dx < 0 ? J2meKey.LEFT : J2meKey.RIGHT;
        }
        return dy < 0 ? J2meKey.UP : J2meKey.DOWN;
    }

    private static final class GestureState {
        final float startX;
        final float startY;
        J2meKey activeKey;

        GestureState(float startX, float startY) {
            this.startX = startX;
            this.startY = startY;
        }
    }
}
