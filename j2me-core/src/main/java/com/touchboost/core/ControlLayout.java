package com.touchboost.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ControlLayout {
    private final List<ControlButton> buttons;

    public ControlLayout(List<ControlButton> buttons) {
        this.buttons = new ArrayList<>(buttons);
    }

    public List<ControlButton> buttons() {
        return Collections.unmodifiableList(buttons);
    }

    public ControlButton find(float x, float y) {
        for (ControlButton button : buttons) {
            if (button.contains(x, y)) {
                return button;
            }
        }
        return null;
    }
}
