package com.example.sololeveling;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** The scene has no input handlers. Compose owns the four accessible shop targets. */
public final class MarketSceneView extends View implements MarketMotion.Layer {
    private final Bitmap map;
    private final Bitmap[] cloth = new Bitmap[2];
    private final Paint fabric = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient[] halos = new RadialGradient[MarketMotion.COLORS.length];
    private final MarketMotion motion = new MarketMotion();
    private Canvas frame;
    private boolean visible = true;
    private long elapsed, lastFrame;

    public MarketSceneView(Context context, Bitmap map) {
        super(context);
        this.map = map;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        line.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < halos.length; i++) {
            int color = MarketMotion.COLORS[i];
            halos[i] = new RadialGradient(0,0,1,
                    new int[]{color, (color & 0x00ffffff) | 0x65000000, color & 0x00ffffff},
                    new float[]{0f,.44f,1f}, Shader.TileMode.CLAMP);
        }
        for (int i=0; i<cloth.length; i++) {
            MarketMotion.Awning a = motion.awnings[i];
            cloth[i] = Bitmap.createBitmap(map, a.left,a.top,a.width,a.height);
        }
    }

    @Override public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        visible = isVisible;
        lastFrame = 0;
        if (isVisible) invalidate();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        lastFrame = 0;
        if (focused) invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        boolean animate = visible && hasWindowFocus() && ValueAnimator.areAnimatorsEnabled();
        long now = SystemClock.uptimeMillis();
        if (animate && lastFrame != 0) elapsed += Math.min(100L,now-lastFrame);
        lastFrame = animate ? now : 0;
        canvas.save();
        canvas.scale(getWidth()/(float)map.getWidth(),getHeight()/(float)map.getHeight());
        canvas.drawBitmap(map,0,0,fabric);
        if (animate || elapsed>0) {
            frame = canvas;
            motion.draw(this, elapsed*.001);
            frame = null;
        }
        canvas.restore();
        // Use a modest frame rate. The view is detached when entering any shop.
        if (animate) postInvalidateDelayed(34L);
    }


    @Override public void canopy(int id, float[] vertices) {
        frame.drawBitmapMesh(cloth[id],MarketMotion.COLS,MarketMotion.ROWS,vertices,0,null,0,fabric);
    }
    @Override public void haze(int color,float x,float y,float rx,float ry,float alpha) {
        if (alpha<=.002f) return;
        light.setShader(halos[color]);
        light.setAlpha(Math.min(255,Math.round(alpha*255)));
        frame.save();
        frame.translate(x,y);
        frame.scale(rx,ry);
        frame.drawCircle(0,0,1,light);
        frame.restore();
    }
    @Override public void streak(int color,float x,float y,float dx,float dy,float width,float alpha) {
        if (alpha<=.002f) return;
        line.setColor(MarketMotion.COLORS[color]);
        line.setAlpha(Math.min(255,Math.round(alpha*255)));
        line.setStrokeWidth(width);
        frame.drawLine(x,y,x+dx,y+dy,line);
    }
}
