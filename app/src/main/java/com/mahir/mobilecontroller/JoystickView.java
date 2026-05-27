// Built by Mahir Malhotra — First Year IT Student, NIT Kurukshetra
// Built with assistance from AI tools for learning and prototyping
// GitHub: github.com/MahirMalhotra297

package com.mahir.mobilecontroller;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

// JoystickView is a custom View that draws a joystick on screen
// and tracks where the user's thumb is pressing
public class JoystickView extends View {

    // Paint is like a "brush" for drawing on screen
    private Paint outerCirclePaint;  // the big outer ring
    private Paint innerCirclePaint;  // the movable thumb stick
    private Paint glowPaint;         // neon green glow ring

    // Center of the joystick on screen
    private float centerX, centerY;

    // Current position of the thumb (where user is pressing)
    private float thumbX, thumbY;

    // Size of the circles
    private float outerRadius;
    private float innerRadius;

    // These store the joystick values (-1.0 to 1.0)
    // 0.0 means center, -1.0 means full left/up, 1.0 means full right/down
    private float valueX = 0f;
    private float valueY = 0f;

    // This is a "listener" - it tells MainActivity when the joystick moves
    // Think of it like a callback function in Python
    public interface JoystickListener {
        void onJoystickMoved(float x, float y);
    }
    private JoystickListener listener;

    // This constructor is called when the view is created from XML
    public JoystickView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    // This constructor is called when the view is created from code
    public JoystickView(Context context) {
        super(context);
        init();
    }

    // Set up all the paint brushes
    private void init() {
        // Outer ring - dark background with green border
        outerCirclePaint = new Paint();
        outerCirclePaint.setColor(Color.parseColor("#111111"));
        outerCirclePaint.setStyle(Paint.Style.FILL);
        outerCirclePaint.setAntiAlias(true); // makes edges smooth

        // Glow ring - neon green outline
        glowPaint = new Paint();
        glowPaint.setColor(Color.parseColor("#39ff14"));
        glowPaint.setStyle(Paint.Style.STROKE); // only the outline
        glowPaint.setStrokeWidth(2f);
        glowPaint.setAntiAlias(true);

        // Inner thumb - darker with green outline
        innerCirclePaint = new Paint();
        innerCirclePaint.setColor(Color.parseColor("#1a1a1a"));
        innerCirclePaint.setStyle(Paint.Style.FILL);
        innerCirclePaint.setAntiAlias(true);
    }

    // This is called when Android figures out how big this view is
    // We use it to calculate the center and radius
    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        centerX = w / 2f;
        centerY = h / 2f;
        thumbX = centerX;
        thumbY = centerY;
        outerRadius = Math.min(w, h) / 2f - 10f;
        innerRadius = outerRadius * 0.38f;
        // This clips drawing to the view boundary so circle never gets cut
        setClipToOutline(true);
    }

    // This is called every time the screen needs to be redrawn
    @Override
    protected void onDraw(Canvas canvas) {
        canvas.clipRect(0, 0, getWidth(), getHeight());
        super.onDraw(canvas);

        // Draw the outer dark circle
        canvas.drawCircle(centerX, centerY, outerRadius, outerCirclePaint);

        // Draw the neon green glow ring on top
        canvas.drawCircle(centerX, centerY, outerRadius, glowPaint);

        // Draw the inner thumb at current position
        canvas.drawCircle(thumbX, thumbY, innerRadius, innerCirclePaint);

        // Draw neon green outline on thumb too
        Paint thumbGlow = new Paint(glowPaint);
        thumbGlow.setStrokeWidth(1.5f);
        canvas.drawCircle(thumbX, thumbY, innerRadius, thumbGlow);
    }

    // This is called every time the user touches or moves their finger
    @Override
    public boolean onTouchEvent(MotionEvent event) {

        float touchX = event.getX();
        float touchY = event.getY();

        if (event.getAction() == MotionEvent.ACTION_UP) {
            // User lifted finger - snap back to center
            thumbX = centerX;
            thumbY = centerY;
            valueX = 0f;
            valueY = 0f;

        } else {
            // User is pressing or dragging
            // Calculate distance from center
            float dx = touchX - centerX;
            float dy = touchY - centerY;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance <= outerRadius) {
                // Finger is inside the circle - move thumb there
                thumbX = touchX;
                thumbY = touchY;
            } else {
                // Finger went outside the circle
                // Clamp the thumb to the edge of the circle
                float angle = (float) Math.atan2(dy, dx);
                thumbX = centerX + outerRadius * (float) Math.cos(angle);
                thumbY = centerY + outerRadius * (float) Math.sin(angle);
            }

            // Convert pixel position to -1.0 to 1.0 range
            valueX = (thumbX - centerX) / outerRadius;
            valueY = (thumbY - centerY) / outerRadius;
        }

        // Tell MainActivity the new joystick values
        if (listener != null) {
            listener.onJoystickMoved(valueX, valueY);
        }

        // Redraw the joystick in new position
        invalidate();
        return true;
    }

    // MainActivity calls this to get current X value
    public float getValueX() { return valueX; }

    // MainActivity calls this to get current Y value
    public float getValueY() { return valueY; }

    // MainActivity calls this to register itself as a listener
    public void setJoystickListener(JoystickListener listener) {
        this.listener = listener;
    }
}