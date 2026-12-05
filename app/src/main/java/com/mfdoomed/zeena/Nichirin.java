package com.mfdoomed.zeena;
import android.graphics.*;
public final class Nichirin {
 public static final String[] NAMES={"Shinobu Kocho","Tengen Uzui","Muichiro Tokito","Sanemi Shinazugawa","Mitsuri Kanroji","Kyojuro Rengoku","Gyomei Himejima","Obanai Iguro"};
 public static final String[] SHORT={"Shinobu","Tengen","Tokito","Sanemi","Mitsuri","Rengoku","Gyomei","Iguro"};
 public static final int[] ACCENTS={0,1,2,3,4,5,6,7};
 public static final String[] STYLES={"Insect","Sound","Mist","Wind","Love","Flame","Stone","Serpent"};
 private final Paint p=new Paint(3); private final Path path=new Path(); private final Eden eden=new Eden();
 private final RadialGradient fog=new RadialGradient(0,0,1,new int[]{0xffc9f5ff,0x8877cce5,0x0038bdf8},new float[]{0,.48f,1},Shader.TileMode.CLAMP);
 private final RadialGradient fireGlow=new RadialGradient(0,0,1,new int[]{0x99ffb23c,0x44ff5415,0x00ff5415},null,Shader.TileMode.CLAMP);
 private final LinearGradient fire=new LinearGradient(0,.95f,0,-1.45f,new int[]{0xffffe4a0,0xffff8c24,0x22ff3c12},null,Shader.TileMode.CLAMP);
 private void fill(int color,int a){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);p.setAlpha(a);}
 private void stroke(int color,int a,float width){fill(color,a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 private void polygon(Canvas c,float... xy){path.reset();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);path.close();c.drawPath(path,p);}
 private void flame(Canvas c,float bend,int a,int color){fill(color,a);path.reset();path.moveTo(-.65f,.65f);path.cubicTo(-1,.05f,-.55f,-.2f,-.55f,-.65f);path.cubicTo(-.2f,-.45f,-.35f,-.05f,-.12f,-.25f);path.cubicTo(.15f,-.6f,bend,-.95f,bend+.12f,-1.45f);path.cubicTo(.8f,-.8f,.35f,-.35f,.65f,-.48f);path.cubicTo(1.15f,.25f,.65f,.95f,0,.95f);path.cubicTo(-.35f,.95f,-.55f,.85f,-.65f,.65f);path.close();p.setShader(fire);c.drawPath(path,p);p.setShader(null);}
 public void draw(Canvas c,int k,float x,float y,float r,double t,float phase,int opacity){
 float seed=(float)(.5+.5*Math.sin(phase*173.31));int v=Math.min(2,(int)(seed*3));int a=Math.min(255,Math.max(0,(int)(opacity*2.55f*(.65f+.35f*seed))));r*=.65f+seed*1.25f;
 c.save();c.translate(x,y);c.scale(r,r);
 if(k==0){c.rotate((seed-.5f)*55);c.scale(.75f+seed*.5f,1.1f);eden.draw(c,0,0,0,1,t*(.65+seed),phase,a*100/255);c.restore();return;}
 switch(k){
 case 1:
 if(v==0){float q=.35f+1.2f*(float)((t*.55+phase)%1);stroke(0xffffb84c,a,.09f);c.drawCircle(0,0,q,p);stroke(0xffff5252,a/2,.07f);c.drawCircle(0,0,q*.72f,p);}
 else if(v==1){c.rotate((float)(t*24+phase*50));fill(0xffffdf8a,a);polygon(c,-.65f,-.45f,.25f,-.7f,.8f,-.1f,.35f,.7f,-.5f,.55f,-.8f,0);fill(0xffb45309,a);polygon(c,-.8f,0,0,.05f,.35f,.7f,-.5f,.55f);fill(0xfffff4d0,a);polygon(c,-.65f,-.45f,.25f,-.7f,0,.05f,-.8f,0);fill(0xffef4444,a);polygon(c,.25f,-.7f,.8f,-.1f,.35f,.7f,0,.05f);}
 else{stroke(0xffffdf8a,a,.10f);c.drawLine(-.55f,0,.55f,0,p);c.drawLine(0,-.55f,0,.55f,p);fill(0xfffff4d0,a);c.drawCircle(0,0,.13f,p);}break;
 case 2:
 for(int j=0;j<5;j++){double z=t*(.38+j*.07)+phase+j*1.7;float pulse=(float)(.75+.25*Math.sin(z));c.save();c.translate((j-2)*2.0f+(float)Math.sin(z*.7)*2.1f,(float)Math.sin(z)*1.1f);c.scale((3.7f+seed*2)*pulse,(1.5f+seed)*(.85f+.25f*(float)Math.cos(z)));p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setAlpha((int)(a*.24f*pulse));p.setShader(fog);c.drawCircle(0,0,1,p);c.restore();}p.setShader(null);break;
 case 3:
 c.rotate(-18+(seed-.5f)*65);c.scale(1.6f+seed,.85f);float curl=(float)Math.sin(t*1.3+phase)*.5f;
 for(int j=0;j<2;j++){float z=j*.36f;fill(j==0?0xffb9ffe0:0xff34d399,a/(3+j));path.reset();path.moveTo(-2,z);path.cubicTo(-.8f,z-.8f+curl,.9f,z+.7f,1.65f,z-.4f);path.cubicTo(2.05f,z-.95f,1.1f,z-1.05f,.95f,z-.65f);path.cubicTo(1.5f,z-1.05f,1.8f,z-.65f,1.4f,z-.4f);path.cubicTo(.5f,z+.5f,-.6f,z-.5f,-2,z);path.close();c.drawPath(path,p);}break;
 case 4:
 c.rotate((seed-.5f)*55);if(v==2){for(int j=0;j<2;j++){stroke(j==0?0xfff472b6:0xffbef264,a,.14f);path.reset();path.moveTo(-1.2f,j*.25f);path.cubicTo(-.6f,-.9f,.5f,.9f,1.2f,j*.25f-.3f);c.drawPath(path,p);}}else{fill(0xffec4899,a);path.reset();path.moveTo(0,.85f);path.cubicTo(-.2f,.55f,-1.1f,.05f,-.95f,-.45f);path.cubicTo(-.8f,-1.05f,-.15f,-.95f,0,-.4f);path.cubicTo(.15f,-.95f,.8f,-1.05f,.95f,-.45f);path.cubicTo(1.1f,.05f,.2f,.55f,0,.85f);path.close();c.drawPath(path,p);fill(0xffffc5e3,a);c.drawOval(-.72f,-.68f,-.35f,-.43f,p);}break;
 case 5:
 if(v==0){fill(0xffffd07a,a);c.drawOval(-.07f,-.22f,.07f,.22f,p);}else{float bend=(float)Math.sin(t*5+phase)*.45f;c.scale(.65f, .85f+seed*.45f);c.save();c.scale(1.5f,1.8f);fill(Color.WHITE,a/2);p.setShader(fireGlow);c.drawCircle(0,0,1,p);p.setShader(null);c.restore();flame(c,bend,a,0xffff8c24);c.translate(.06f,.22f);c.scale(.48f,.57f);flame(c,-bend*.5f,a/2,0xffffe4a0);}break;
 case 6:
 c.rotate((float)(t*13+phase*55));if(v==0){fill(0xffb0b0b0,a);c.drawCircle(0,0,.12f,p);}else{float z=(seed-.5f)*.4f;fill(0xff777777,a);polygon(c,-.9f,-.15f,-.45f,-.85f,.35f,-.7f,.9f,-.15f,.65f,.7f,-.25f,.85f,-.8f,.45f);fill(0xffb4b4b4,a);polygon(c,-.9f,-.15f,-.45f,-.85f,.35f,-.7f,z,-.1f);fill(0xff424242,a);polygon(c,z,-.1f,.35f,-.7f,.9f,-.15f,.65f,.7f);fill(0xff626262,a);polygon(c,-.9f,-.15f,z,-.1f,.65f,.7f,-.25f,.85f,-.8f,.45f);stroke(0xffd0d0d0,a/2,.035f);c.drawLine(-.45f,-.85f,z,-.1f,p);}break;
 case 7:
 c.rotate((seed-.5f)*65);float len=1.1f+seed*.65f,amp=.24f+seed*.18f;float lastX=-len,lastY=amp*(float)Math.sin(t*2+phase);for(int j=1;j<=24;j++){float xx=-len+2*len*j/24,yy=amp*(float)Math.sin(j*.32+t*2+phase);stroke(0xff8b929e,a,.04f+.23f*j/24);c.drawLine(lastX,lastY,xx,yy,p);stroke(0xfff5f5f5,a,.025f+.16f*j/24);c.drawLine(lastX,lastY,xx,yy,p);lastX=xx;lastY=yy;}c.translate(lastX,lastY);c.rotate((float)Math.toDegrees(Math.atan2(amp*.32*Math.cos(24*.32+t*2+phase),2*len/24)));fill(0xfff8fafc,a);c.drawOval(-.14f,-.19f,.43f,.19f,p);fill(0xff303038,a);c.drawCircle(.22f,-.105f,.045f,p);c.drawCircle(.22f,.105f,.045f,p);break;
 }p.setShader(null);c.restore();
 }
}
