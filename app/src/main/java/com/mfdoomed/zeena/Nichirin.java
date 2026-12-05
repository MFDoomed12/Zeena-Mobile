package com.mfdoomed.zeena;
import android.graphics.*;
public final class Nichirin {
 public static final String[] NAMES={"Shinobu Kocho","Tengen Uzui","Muichiro Tokito","Sanemi Shinazugawa","Mitsuri Kanroji","Kyojuro Rengoku","Gyomei Himejima","Obanai Iguro"};
 public static final String[] SHORT={"Shinobu","Tengen","Tokito","Sanemi","Mitsuri","Rengoku","Gyomei","Iguro"};
 public static final int[] ACCENTS={0,1,2,3,4,5,6,7};
 public static final String[] STYLES={"Insect","Sound","Mist","Wind","Love","Flame","Stone","Serpent"};
 private final int[] colors={0xffa855f7,0xffef4444,0xff38bdf8,0xff22c55e,0xffec4899,0xfff59e0b,0xff999999,0xffeeeeee};
 private final Paint p=new Paint(3); private final Path path=new Path(); private final Eden eden=new Eden();
 public void draw(Canvas c,int k,float x,float y,float r,double t,float phase,int opacity){
  float seed=(float)(.5+.5*Math.sin(phase*173.31)); int v=Math.min(2,(int)(seed*3));
  r*=.55f+seed*1.15f; int alpha=(int)(opacity*2.55f*(.55f+.45f*seed));
  if(k==0){c.save();c.translate(x,y);c.scale(.8f+seed*.5f,1.15f-seed*.35f);eden.draw(c,0,0,0,r,t*(.65+seed),phase,alpha*100/255);c.restore();return;}
  c.save();c.translate(x,y);c.rotate((seed-.5f)*70+(float)Math.sin(t*.4+phase)*12);c.scale(r,r);
  p.setColor(colors[k]);p.setAlpha(alpha);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.07f+seed*.09f);p.setStrokeCap(Paint.Cap.ROUND);path.reset();
  switch(k){
   case 1: if(v==0){float q=.25f+.8f*(float)((t*.6+phase)%1);c.drawCircle(0,0,q,p);c.drawCircle(0,0,q*.6f,p);}else{p.setColor(0xfffcd34d);p.setAlpha(alpha);p.setStyle(Paint.Style.FILL);path.moveTo(0,-1);path.lineTo(.25f,0);path.lineTo(0,1);path.lineTo(-.25f,0);path.close();}break;
   case 2: p.setStrokeWidth(.16f+seed*.3f);p.setAlpha(alpha/2);for(int j=0;j<=v;j++){float z=j*.25f;path.moveTo(-1,z);path.cubicTo(-.4f,z-.35f,.4f,z+.3f,1,z);}break;
   case 3: if(v==2){p.setStyle(Paint.Style.FILL);path.moveTo(-.8f,.5f);path.quadTo(-.7f,-.9f,.9f,-.5f);path.quadTo(.7f,.8f,-.8f,.5f);path.close();}else for(int j=0;j<=v;j++){float z=j*.3f;path.moveTo(-1,z);path.quadTo(0,-.7f+z,1,z);}break;
   case 4: p.setStyle(Paint.Style.FILL);if(v==2){path.moveTo(0,-1);path.quadTo(1,-.2f,0,1);path.quadTo(-1,-.2f,0,-1);}else{path.moveTo(0,.8f);path.cubicTo(-1.8f,-.4f,-.5f,-1,0,-.35f);path.cubicTo(.5f,-1,1.8f,-.4f,0,.8f);}path.close();break;
   case 5: p.setStyle(Paint.Style.FILL);if(v==0){p.setColor(0xffffd36a);p.setAlpha(alpha);c.drawCircle(0,0,.19f,p);}else{float flick=(float)Math.sin(t*3+phase)*.25f;path.moveTo(0,1);path.cubicTo(-1,.4f,-.4f,-.4f,.15f+flick,-1);path.cubicTo(-.1f,-.1f,1,.3f,0,1);path.close();}break;
   case 6: p.setStyle(Paint.Style.FILL);if(v==0){c.drawCircle(0,0,.16f,p);}else{int n=5+v;for(int j=0;j<n;j++){double a=j*6.283185/n;float d=.55f+.3f*(float)Math.sin(j*4.1+phase);float xx=d*(float)Math.cos(a),yy=d*(float)Math.sin(a);if(j==0)path.moveTo(xx,yy);else path.lineTo(xx,yy);}path.close();}break;
   case 7: for(int j=0;j<=20;j++){float xx=(j/10f-1)*(.65f+seed*.6f),yy=(.18f+seed*.25f)*(float)Math.sin(j*(.35+seed*.2)+t+phase);if(j==0)path.moveTo(xx,yy);else path.lineTo(xx,yy);}break;
  } c.drawPath(path,p);c.restore();
 }
}
