package com.mfdoomed.zeena;
import android.graphics.*;
public final class Nichirin {
 public static final String[] NAMES={"Shinobu Kocho","Tanjiro Kamado","Sanemi Shinazugawa","Muichiro Tokito","Mitsuri Kanroji","Tengen Uzui","Gyomei Himejima","Obanai Iguro"};
 public static final int[] ACCENTS={0,1,3,2,4,1,6,7};
 public static final String[] STYLES={"Insect","Sun","Wind","Mist","Love","Sound","Stone","Serpent"};
 private final int[] colors={0xffa855f7,0xffef4444,0xff22c55e,0xff38bdf8,0xffec4899,0xffdc2626,0xff777777,0xffeeeeee};
 private final Paint p=new Paint(3);private final Path path=new Path();private final Eden eden=new Eden();
 public void draw(Canvas c,int k,float x,float y,float r,double t,float phase,int opacity){
 if(k==0){eden.draw(c,0,x,y,r,t,phase,opacity);return;}
 c.save();c.translate(x,y);c.scale(r,r);p.setColor(colors[k]);p.setAlpha(opacity*255/100);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.09f);p.setStrokeCap(Paint.Cap.ROUND);path.reset();
 switch(k){case 1:p.setStyle(Paint.Style.FILL);path.moveTo(0,1);path.cubicTo(-1,.4f,-.4f,-.4f,.15f,-1);path.cubicTo(-.1f,-.1f,1,.3f,0,1);path.close();break;
 case 2:for(int j=0;j<3;j++){float z=j*.3f;path.moveTo(-1,z);path.quadTo(0,-.7f+z,1,z);}break;
 case 3:p.setStrokeWidth(.22f);for(int j=0;j<3;j++){float z=j*.3f;path.moveTo(-1,z);path.cubicTo(-.4f,z-.2f,.4f,z+.2f,1,z);}break;
 case 4:p.setStyle(Paint.Style.FILL);path.moveTo(0,.8f);path.cubicTo(-1.8f,-.4f,-.5f,-1,0,-.35f);path.cubicTo(.5f,-1,1.8f,-.4f,0,.8f);path.close();break;
 case 5:float q=.2f+.75f*(float)((t+phase)%1);c.drawCircle(0,0,q,p);p.setColor(0xfffcd34d);p.setAlpha(opacity*255/100);c.drawCircle(0,0,.12f,p);break;
 case 6:p.setStyle(Paint.Style.FILL);path.moveTo(-.7f,-.3f);path.lineTo(.1f,-.9f);path.lineTo(.8f,.1f);path.lineTo(.3f,.8f);path.lineTo(-.6f,.5f);path.close();break;
 case 7:for(int j=0;j<=20;j++){float xx=j/10f-1,yy=.35f*(float)Math.sin(j*.45+t+phase);if(j==0)path.moveTo(xx,yy);else path.lineTo(xx,yy);}break;}
 c.drawPath(path,p);c.restore();
 }
}
