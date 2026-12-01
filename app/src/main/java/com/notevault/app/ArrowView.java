package com.notevault.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * Draws a crisp L-shaped bent arrow (down then right with arrowhead)
 * matching NoteVault's monochrome cyberdeck aesthetic.
 */
public class ArrowView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public ArrowView(Context context) {
        super(context);
        init();
    }

    public ArrowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ArrowView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(0xFF808086);
    }

    public void setArrowColor(int color) {
        paint.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float startX = 4f * density;
        float topY = 2f * density;
        float midY = h * 0.56f;
        float endX = w - 3f * density;
        float head = 3.5f * density;

        path.reset();
        // Vertical stem down, then horizontal arm right
        path.moveTo(startX, topY);
        path.lineTo(startX, midY);
        path.lineTo(endX, midY);

        // Crisp arrowhead
        path.moveTo(endX - head, midY - head);
        path.lineTo(endX, midY);
        path.lineTo(endX - head, midY + head);

        canvas.drawPath(path, paint);
    }
}
