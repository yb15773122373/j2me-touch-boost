package com.touchboost.j2me;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

import com.touchboost.core.ControlButton;
import com.touchboost.core.ControlLayout;
import com.touchboost.core.GameTouchProfile;
import com.touchboost.core.J2meKey;
import com.touchboost.core.J2meKeyMapper;
import com.touchboost.core.J2meRuntimeBridge;
import com.touchboost.core.TouchAction;
import com.touchboost.core.TouchAdaptationEngine;
import com.touchboost.core.TouchGestureEngine;
import com.touchboost.core.TouchPointer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TouchControlOverlay {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TouchAdaptationEngine adaptationEngine;
    private final TouchGestureEngine gestureEngine;
    private ControlLayout layout = new ControlLayout(new ArrayList<ControlButton>());
    private GameTouchProfile gameTouchProfile;
    private final Map<Integer, ControlButton> visualPointers = new HashMap<>();

    public TouchControlOverlay(J2meKeyMapper keyMapper, J2meRuntimeBridge runtimeBridge) {
        this.adaptationEngine = new TouchAdaptationEngine(keyMapper, runtimeBridge);
        this.gestureEngine = new TouchGestureEngine(keyMapper, runtimeBridge);
    }

    public void layout(int width, int height, RectF gameFrame) {
        List<ControlButton> buttons = new ArrayList<>();

        float pad = Math.min(width, height) * 0.05f;
        float dpad = Math.min(width, height) * 0.15f;
        float action = Math.min(width, height) * 0.13f;
        float small = Math.min(width, height) * 0.09f;

        float left = pad;
        float bottom = height - pad;
        buttons.add(new ControlButton("dpad_up", "UP", J2meKey.UP, left + dpad, bottom - dpad * 3f, dpad));
        buttons.add(new ControlButton("dpad_left", "LEFT", J2meKey.LEFT, left, bottom - dpad * 2f, dpad));
        buttons.add(new ControlButton("fire", "OK", J2meKey.FIRE, left + dpad, bottom - dpad * 2f, dpad));
        buttons.add(new ControlButton("dpad_right", "RIGHT", J2meKey.RIGHT, left + dpad * 2f, bottom - dpad * 2f, dpad));
        buttons.add(new ControlButton("dpad_down", "DOWN", J2meKey.DOWN, left + dpad, bottom - dpad, dpad));

        float right = width - pad;
        buttons.add(new ControlButton("game_a", "A", J2meKey.GAME_A, right - action * 2.2f, bottom - action * 1.85f, action));
        buttons.add(new ControlButton("game_b", "B", J2meKey.GAME_B, right - action, bottom - action * 2.8f, action));
        buttons.add(new ControlButton("left_soft", "L", J2meKey.LEFT_SOFT, width * 0.36f, pad, small));
        buttons.add(new ControlButton("right_soft", "R", J2meKey.RIGHT_SOFT, width * 0.57f, pad, small));

        layout = new ControlLayout(buttons);
        gameTouchProfile = new GameTouchProfile(
                gameFrame.left,
                gameFrame.top,
                gameFrame.right,
                gameFrame.bottom,
                Math.min(width, height) * 0.055f
        );
        visualPointers.clear();
    }

    public void draw(Canvas canvas) {
        for (ControlButton button : layout.buttons()) {
            drawButton(canvas, button);
        }
    }

    public boolean onTouch(MotionEvent event) {
        int action = event.getActionMasked();
        int pointerIndex = event.getActionIndex();
        int pointerId = event.getPointerId(pointerIndex);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                return handle(TouchAction.DOWN, pointerId, event.getX(pointerIndex), event.getY(pointerIndex));
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                return handle(TouchAction.UP, pointerId, event.getX(pointerIndex), event.getY(pointerIndex));
            case MotionEvent.ACTION_MOVE:
                boolean handled = false;
                for (int i = 0; i < event.getPointerCount(); i++) {
                    handled |= handle(TouchAction.MOVE, event.getPointerId(i), event.getX(i), event.getY(i));
                }
                return handled;
            default:
                return false;
        }
    }

    private boolean handle(TouchAction action, int pointerId, float x, float y) {
        if (gameTouchProfile != null) {
            boolean gestureHandled = gestureEngine.handle(action, new TouchPointer(pointerId, x, y), gameTouchProfile);
            if (gestureHandled) {
                return true;
            }
        }

        ControlButton currentButton = layout.find(x, y);
        boolean handled = adaptationEngine.handle(action, new TouchPointer(pointerId, x, y), layout);

        if (action == TouchAction.DOWN && currentButton != null) {
            visualPointers.put(pointerId, currentButton);
        } else if (action == TouchAction.UP || action == TouchAction.CANCEL) {
            visualPointers.remove(pointerId);
        } else if (action == TouchAction.MOVE) {
            if (currentButton == null) {
                visualPointers.remove(pointerId);
            } else {
                visualPointers.put(pointerId, currentButton);
            }
        }
        return handled;
    }

    private void drawButton(Canvas canvas, ControlButton button) {
        RectF bounds = new RectF(button.x, button.y, button.x + button.size, button.y + button.size);
        boolean pressed = visualPointers.containsValue(button);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(pressed ? Color.argb(190, 45, 212, 191) : Color.argb(122, 226, 232, 240));
        canvas.drawOval(bounds, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setColor(Color.argb(190, 255, 255, 255));
        canvas.drawOval(bounds, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(bounds.width() * 0.30f);
        paint.setFakeBoldText(true);
        paint.setColor(Color.rgb(4, 8, 12));
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = bounds.centerY() - (metrics.ascent + metrics.descent) / 2f;
        canvas.drawText(button.label, bounds.centerX(), baseline, paint);
        paint.setFakeBoldText(false);
    }
}
