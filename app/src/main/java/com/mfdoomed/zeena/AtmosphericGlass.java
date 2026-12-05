
package com.mfdoomed.zeena;

import android.graphics.*;
import android.graphics.drawable.Drawable;

public final class AtmosphericGlass extends Drawable {

    private final Appearance appearance;
    private final Paint paint = new Paint(
        Paint.ANTI_ALIAS_FLAG
    );

    public AtmosphericGlass(Appearance appearance) {
        this.appearance = appearance;
    }

    private int tint(int alpha) {
        int c = appearance.accent();

        return Color.argb(alpha,
            Color.red(c),
            Color.green(c),
            Color.blue(c));
    }

    @Override
    public void draw(Canvas canvas) {

        Rect b = getBounds();

        float w = b.width();
        float h = b.height();

        if(w<=0 || h<=0) return;

        canvas.save();
        canvas.translate(b.left,b.top);

        paint.setShader(null);
        paint.setColor(appearance.surface());
        canvas.drawRect(0,0,w,h,paint);

        paint.setShader(new RadialGradient(
            w*0.12f,h*0.10f,
            Math.max(w,h)*0.65f,
            new int[]{tint(38),tint(9),tint(0)},
            new float[]{0f,0.45f,1f},
            Shader.TileMode.CLAMP
        ));

        canvas.drawRect(0,0,w,h,paint);

        paint.setShader(new RadialGradient(
            w*0.95f,h*0.80f,
            Math.max(w,h)*0.45f,
            new int[]{tint(24),tint(0)},
            null,Shader.TileMode.CLAMP
        ));

        canvas.drawRect(0,0,w,h,paint);

        paint.setShader(null);
        canvas.restore();
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(ColorFilter filter) {}

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
