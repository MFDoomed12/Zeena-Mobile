
package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.*;
import android.view.View;

public final class CrystalSphere extends View {

    private final Paint paint=
        new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int color;
    private final boolean selected;

    private Shader material;
    private Shader glow;

    public CrystalSphere(
        Context context,int color,
        boolean selected
    ) {
        super(context);
        this.color=color;
        this.selected=selected;
    }

    private int tint(int c,int a) {
        return Color.argb(a,
            Color.red(c),
            Color.green(c),
            Color.blue(c));
    }

    @Override
    protected void onSizeChanged(
        int w,int h,int ow,int oh
    ) {
        float x=w/2f;
        float y=h/2f;
        float r=Math.min(w,h)*.34f;

        if(r<=0) return;

        material=new RadialGradient(
            x-r*.35f,y-r*.42f,r*1.65f,
            new int[]{
                Appearance.mix(color,Color.WHITE,.85f),
                color,
                tint(color,85),
                tint(color,190)
            },
            new float[]{0,.27f,.72f,1},
            Shader.TileMode.CLAMP);

        glow=new RadialGradient(
            x,y,r*1.4f,
            new int[]{
                tint(color,65),
                tint(color,18),
                tint(color,0)
            },
            null,Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {

        if(material==null) return;

        float x=getWidth()/2f;
        float y=getHeight()/2f;
        float r=Math.min(
            getWidth(),getHeight())*.34f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setShader(glow);

        canvas.drawCircle(x,y,r*1.4f,paint);

        paint.setShader(material);
        canvas.drawCircle(x,y,r,paint);

        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r*.035f);
        paint.setColor(tint(color,210));

        canvas.drawCircle(x,y,r,paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(160,255,255,255));

        canvas.save();
        canvas.translate(x-r*.32f,y-r*.55f);
        canvas.rotate(-30);

        canvas.drawOval(
            -r*.36f,-r*.09f,
            r*.36f,r*.09f,paint);

        canvas.restore();

        if(selected) {

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r*.065f);
            paint.setColor(color);

            canvas.drawCircle(
                x,y,r*1.25f,paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);

            canvas.drawCircle(
                x+r*.87f,y+r*.87f,
                r*.29f,paint);

            paint.setColor(Color.rgb(20,22,26));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r*.075f);
            paint.setStrokeCap(Paint.Cap.ROUND);

            float bx=x+r*.87f;
            float by=y+r*.87f;

            canvas.drawLine(
                bx-r*.13f,by,
                bx-r*.035f,by+r*.10f,paint);

            canvas.drawLine(
                bx-r*.035f,by+r*.10f,
                bx+r*.15f,by-r*.12f,paint);
        }

        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
    }
}
