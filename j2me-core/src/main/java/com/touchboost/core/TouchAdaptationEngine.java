package com.touchboost.core;

import java.util.HashMap;
import java.util.Map;

public class TouchAdaptationEngine {
    private final J2meKeyMapper keyMapper;
    private final J2meRuntimeBridge runtimeBridge;
    private final Map<Integer, ControlButton> activePointers = new HashMap<>();

    public TouchAdaptationEngine(J2meKeyMapper keyMapper, J2meRuntimeBridge runtimeBridge) {
        this.keyMapper = keyMapper;
        this.runtimeBridge = runtimeBridge;
    }

    public boolean handle(TouchAction action, TouchPointer pointer, ControlLayout layout) {
        switch (action) {
            case DOWN:
                return press(pointer, layout);
            case MOVE:
                return move(pointer, layout);
            case UP:
            case CANCEL:
                return release(pointer.id);
            default:
                return false;
        }
    }

    private boolean press(TouchPointer pointer, ControlLayout layout) {
        ControlButton button = layout.find(pointer.x, pointer.y);
        if (button == null) {
            return false;
        }

        activePointers.put(pointer.id, button);
        runtimeBridge.onKeyDown(keyMapper.toRuntimeCode(button.key));
        return true;
    }

    private boolean move(TouchPointer pointer, ControlLayout layout) {
        ControlButton oldButton = activePointers.get(pointer.id);
        ControlButton newButton = layout.find(pointer.x, pointer.y);

        if (oldButton == newButton) {
            return oldButton != null;
        }

        if (oldButton != null) {
            runtimeBridge.onKeyUp(keyMapper.toRuntimeCode(oldButton.key));
            activePointers.remove(pointer.id);
        }

        if (newButton != null) {
            activePointers.put(pointer.id, newButton);
            runtimeBridge.onKeyDown(keyMapper.toRuntimeCode(newButton.key));
        }

        return oldButton != null || newButton != null;
    }

    private boolean release(int pointerId) {
        ControlButton button = activePointers.remove(pointerId);
        if (button == null) {
            return false;
        }

        runtimeBridge.onKeyUp(keyMapper.toRuntimeCode(button.key));
        return true;
    }
}
