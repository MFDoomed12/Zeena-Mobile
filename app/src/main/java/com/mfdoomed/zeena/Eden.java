package com.mfdoomed.zeena;
import android.graphics.*;

/** Nature collection renderer. Fixed palettes, cached sprites, shared time. */
public final class Eden {
    public static final String[] NAMES={"Purple butterflies","Red roses","Ocean bubbles","Green leaves","Pink roses","Autumn leaves","Raven feathers","White snowflakes"};
    private final Bitmap[] sprites=new Bitmap[8];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF();
    private final Path path=new Path();
    private void color(int c){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(c);}
    private void line(Canvas c,float x,float y,float xx,float yy,int col,float width){color(col);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,xx,yy,p);}
    private Bitmap sprite(int k){
        if(sprites[k]!=null)return sprites[k];
        Bitmap b=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888); Canvas c=new Canvas(b);c.translate(64,64);c.scale(52,52);
        if(k==0){
            for(int side:new int[]{-1,1}){c.save();c.scale(side,1);path.reset();path.moveTo(0,0);path.cubicTo(.15f,-.9f,1.15f,-1.1f,.93f,-.22f);path.cubicTo(.8f,.1f,.35f,.18f,0,0);path.close();color(0xffa855f7);c.drawPath(path,p);
            path.reset();path.moveTo(0,0);path.cubicTo(.9f,-.1f,.95f,.85f,.45f,.72f);path.cubicTo(.12f,.65f,.05f,.25f,0,0);path.close();color(0xff7e22ce);c.drawPath(path,p);line(c,.05f,0,.7f,-.55f,0xffd8b4fe,.035f);c.restore();}
            line(c,0,-.35f,0,.45f,0xff581c87,.08f);line(c,0,-.3f,.16f,-.55f,0xffc084fc,.025f);line(c,0,-.3f,-.16f,-.55f,0xffc084fc,.025f);
        }else if(k==1||k==4){
            int dark=k==1?0xff7f1d1d:0xff9d174d,mid=k==1?0xffdc2626:0xffec4899,light=k==1?0xfff87171:0xfffbcfe8;
            color(dark);c.drawCircle(0,0,.82f,p);
            for(int ring=0;ring<3;ring++){int n=7-ring;float r=.56f-ring*.18f;for(int j=0;j<n;j++){c.save();c.rotate(j*360f/n+ring*24);color(ring==0?mid:ring==1?light:mid);c.drawOval(-.35f,-r-.25f,.35f,-r+.19f,p);c.restore();}}
            color(dark);c.drawCircle(0,0,.12f,p);
        }else if(k==2){
            color(0xff38bdf8);p.setShader(new RadialGradient(0,0,1,new int[]{0x0038bdf8,0x1038bdf8,0x8838bdf8,0x2038bdf8},new float[]{0,.7f,.92f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,1,p);color(0xffbae6fd);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.045f);c.drawArc(-.8f,-.8f,.8f,.8f,200,65,false,p);
        }else if(k==7){
            for(int j=0;j<6;j++){c.save();c.rotate(j*60);line(c,0,0,0,-.94f,0xffffffff,.045f);for(float y:new float[]{-.45f,-.72f}){line(c,0,y,-.23f,y+.19f,0xffe2e8f0,.035f);line(c,0,y,.23f,y+.19f,0xffffffff,.035f);}c.restore();}
        }else if(k==6){
            path.reset();path.moveTo(0,.92f);path.cubicTo(-.8f,.1f,-.52f,-.75f,.24f,-1);path.cubicTo(.75f,-.35f,.38f,.35f,0,.92f);path.close();color(0xff151515);c.drawPath(path,p);p.setStyle(Paint.Style.STROKE);p.setColor(0xff777777);p.setStrokeWidth(.025f);c.drawPath(path,p);line(c,0,.95f,.24f,-.92f,0xffaaaaaa,.035f);for(int j=0;j<7;j++){float y=-.65f+j*.2f;line(c,.13f,y,-.27f,y-.17f,0xff555555,.025f);line(c,.13f,y,.4f,y-.23f,0xff666666,.025f);}
        }else{
            path.reset();path.moveTo(0,.9f);
            if(k==5){path.lineTo(-.18f,.35f);path.lineTo(-.8f,.2f);path.lineTo(-.55f,-.05f);path.lineTo(-.8f,-.48f);path.lineTo(-.25f,-.4f);path.lineTo(0,-1);path.lineTo(.25f,-.4f);path.lineTo(.8f,-.48f);path.lineTo(.55f,-.05f);path.lineTo(.8f,.2f);path.lineTo(.18f,.35f);}else{path.cubicTo(-1,.3f,-.65f,-.65f,0,-1);path.cubicTo(.8f,-.65f,.85f,.3f,0,.9f);}path.close();color(k==5?0xfff59e0b:0xff10b981);c.drawPath(path,p);int vein=k==5?0xffc2410c:0xff065f46;line(c,0,.95f,0,-.85f,vein,.045f);for(int j=0;j<3;j++){float y=.35f-j*.3f;line(c,0,y,-.36f,y-.25f,vein,.025f);line(c,0,y,.36f,y-.25f,vein,.025f);}
        }
        p.setShader(null);sprites[k]=b;return b;
    }
    public void draw(Canvas c,int k,float x,float y,float r,double t,float phase,int opacity){
        Bitmap b=sprite(k);c.save();c.translate(x,y);
        if(k!=2)c.rotate((float)(Math.sin(t*.55+phase)*32+(k==7?t*9:0)));
        if(k==0)c.scale(.38f+.62f*(float)Math.abs(Math.cos(t*3+phase)),1);
        if(k==3||k==5||k==6)c.scale(.65f+.35f*(float)Math.abs(Math.cos(t*.7+phase)),1);
        bounds.set(-r,-r,r,r);color(Color.WHITE);p.setAlpha(Math.round(255*opacity/100f));c.drawBitmap(b,null,bounds,p);c.restore();
    }
}
