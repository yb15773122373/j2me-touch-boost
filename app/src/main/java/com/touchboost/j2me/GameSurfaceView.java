package com.touchboost.j2me;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.touchboost.core.J2meKeyMapper;
import com.touchboost.core.J2mePackage;
import com.touchboost.core.J2meRuntimeBridge;

public class GameSurfaceView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TouchControlOverlay overlay;
    private final J2mePackage j2mePackage;
    private final RectF gameFrame = new RectF();

    public GameSurfaceView(Context context, J2meRuntimeBridge runtimeBridge) {
        this(context, runtimeBridge, null);
    }

    public GameSurfaceView(Context context, J2meRuntimeBridge runtimeBridge, J2mePackage j2mePackage) {
        super(context);
        this.j2mePackage = j2mePackage;
        this.overlay = new TouchControlOverlay(new J2meKeyMapper(), runtimeBridge);
        setFocusable(true);
        setKeepScreenOn(true);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float targetAspect = 240f / 320f;
        float frameHeight = height * 0.92f;
        float frameWidth = frameHeight * targetAspect;

        if (frameWidth > width * 0.52f) {
            frameWidth = width * 0.52f;
            frameHeight = frameWidth / targetAspect;
        }

        float left = (width - frameWidth) / 2f;
        float top = (height - frameHeight) / 2f;
        gameFrame.set(left, top, left + frameWidth, top + frameHeight);
        overlay.layout(width, height, gameFrame);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawBackdrop(canvas);
        drawGamePlaceholder(canvas);
        overlay.draw(canvas);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        boolean handled = overlay.onTouch(event);
        if (handled) {
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void drawBackdrop(Canvas canvas) {
        canvas.drawColor(Color.rgb(6, 8, 12));

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(18, 25, 33));
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
    }

    private void drawGamePlaceholder(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(8, 10, 13));
        canvas.drawRoundRect(gameFrame, 6f, 6f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(Color.rgb(67, 78, 92));
        canvas.drawRoundRect(gameFrame, 6f, 6f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(Color.rgb(220, 230, 238));
        paint.setTextSize(26f);
        canvas.drawText(title(), gameFrame.centerX(), gameFrame.centerY() - 30f, paint);

        paint.setTextSize(16f);
        paint.setColor(Color.rgb(138, 151, 166));
        canvas.drawText(subtitle(), gameFrame.centerX(), gameFrame.centerY() + 2f, paint);

        paint.setTextSize(14f);
        canvas.drawText("runtime bridge placeholder", gameFrame.centerX(), gameFrame.centerY() + 30f, paint);
    }

    private String title() {
        return j2mePackage == null ? "J2ME SCREEN" : j2mePackage.name;
    }

    private String subtitle() {
        if (j2mePackage == null) {
            return "no game selected";
        }
        return j2mePackage.vendor + " · " + j2mePackage.version;
    }
}
