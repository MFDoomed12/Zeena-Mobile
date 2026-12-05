package com.mfdoomed.zeena;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
public final class HashiraOutline {
 private Bitmap bitmap,eyes; private int eyeKey=-1; private long eyeStamp=-1; private int key=-1; private long stamp=-1;
 private final Paint p=new Paint(3); private final RectF dst=new RectF();
 private Bitmap portraitCache,eyeCache;
 private int cacheW,cacheH,cacheColor,cacheGlow,cacheOpacity;
 private float cacheDensity;
 private boolean dirty=true;
 private long checkedAt=-10000;
 public void invalidateAssets(){checkedAt=-10000;}
 private Bitmap masked(Bitmap source,int w,int h,int color,int opacity,int glow,float spread,boolean eye){
  Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(out);Paint brush=new Paint(3);RectF area=new RectF(0,0,w,h);
  if(!eye){
   brush.setColorFilter(new PorterDuffColorFilter(color,PorterDuff.Mode.SRC_IN));
   brush.setAlpha(opacity*glow/400);
   if(glow>0)for(int i=0;i<8;i++){c.save();c.translate((float)Math.cos(i*Math.PI/4)*spread,(float)Math.sin(i*Math.PI/4)*spread);c.drawBitmap(source,null,area,brush);c.restore();}
  }
  brush.setAlpha(eye?255:opacity);c.drawBitmap(source,null,area,brush);brush.setColorFilter(null);
  Paint mask=new Paint(Paint.ANTI_ALIAS_FLAG);mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
  mask.setShader(new LinearGradient(0,0,w,0,new int[]{0x00ffffff,0xffffffff,0xffffffff,0x00ffffff},new float[]{0f,.075f,.925f,1f},Shader.TileMode.CLAMP));c.drawRect(area,mask);
  mask.setShader(new LinearGradient(0,0,0,h,new int[]{0xffffffff,0xffffffff,0x00ffffff},new float[]{0f,.82f,1f},Shader.TileMode.CLAMP));c.drawRect(area,mask);
  return out;
 }
 public static File file(Context c,int k){return new File(c.getFilesDir(),"hashira_outline_"+k+".png");}
 public static File eyeFile(Context c,int k){return new File(c.getFilesDir(),"hashira_eyes_"+k+".png");}
 public static void importPng(Context c,Uri uri,int k,boolean eye)throws IOException{
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  try(InputStream in=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
  if(o.outWidth<1||o.outHeight<1||!"image/png".equals(o.outMimeType))throw new IOException("Choose a transparent PNG");
  o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1600)o.inSampleSize*=2;o.inJustDecodeBounds=false;
  Bitmap b;try(InputStream in=c.getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,o);}
  if(b==null)throw new IOException("Invalid image");
  File dest=eye?eyeFile(c,k):file(c,k),tmp=File.createTempFile("outline", ".tmp",c.getFilesDir());
  try{try(FileOutputStream out=new FileOutputStream(tmp)){if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Write failed");}if(!tmp.renameTo(dest))throw new IOException("Save failed");}finally{b.recycle();tmp.delete();}
 }
 public void draw(Canvas c,Context ctx,Appearance a,float w,float h,double t,boolean dim){
  if(w<=0 || h<=0)return;
  int k=a.demon();long now=android.os.SystemClock.uptimeMillis();
  if(k!=key || now-checkedAt>=1000){
   checkedAt=now;File f=file(ctx,k);long modified=f.lastModified();
   if(k!=key||modified!=stamp){key=k;stamp=modified;bitmap=modified==0?null:BitmapFactory.decodeFile(f.getPath());dirty=true;}
   File ef=eyeFile(ctx,k);long em=ef.lastModified();
   if(k!=eyeKey||em!=eyeStamp){eyeKey=k;eyeStamp=em;eyes=em==0?null:BitmapFactory.decodeFile(ef.getPath());dirty=true;}
  }
  if(bitmap==null){portraitCache=null;eyeCache=null;return;}
  if(a.outlineOpacity()<=0)return;
  float bh=h*.82f,bw=bh*bitmap.getWidth()/bitmap.getHeight();if(bw>w*.95f){bw=w*.95f;bh=bw*bitmap.getHeight()/bitmap.getWidth();}
  float left=(w-bw)*a.outlinePosition()/2f,top=h-bh;dst.set(left,top,left+bw,top+bh);
  float scale=Math.min(1f,1024f/Math.max(bitmap.getWidth(),bitmap.getHeight()));int cw=Math.max(1,Math.round(bitmap.getWidth()*scale)),ch=Math.max(1,Math.round(bitmap.getHeight()*scale));
  int color=k==6?0xffbbbbbb:a.accent(),glow=a.outlineGlow(),opacity=Math.round(255*Math.max(0,Math.min(100,a.outlineOpacity()))/100f);
  float density=ctx.getResources().getDisplayMetrics().density*cw/Math.max(1f,ctx.getResources().getDisplayMetrics().widthPixels*.95f);
  if(dirty||portraitCache==null||cw!=cacheW||ch!=cacheH||color!=cacheColor||glow!=cacheGlow||opacity!=cacheOpacity||density!=cacheDensity){
   portraitCache=masked(bitmap,cw,ch,color,opacity,glow,density*2,false);
   eyeCache=eyes!=null&&eyes.getWidth()==bitmap.getWidth()&&eyes.getHeight()==bitmap.getHeight()?masked(eyes,cw,ch,0,255,0,0,true):null;
   cacheW=cw;cacheH=ch;cacheColor=color;cacheGlow=glow;cacheOpacity=opacity;cacheDensity=density;dirty=false;
  }
  float pulse=a.outlineBreathing()&&Velocity.motionRequested(a)?(float)(.9+.1*Math.sin(t*1.4)):1;
  p.setAlpha(Math.round(255*pulse*(dim?.55f:1f)));c.drawBitmap(portraitCache,null,dst,p);
  if(eyeCache!=null){p.setAlpha(Math.round(255*a.eyeOpacity()/100f*(dim?.55f:1f)));c.drawBitmap(eyeCache,null,dst,p);}
 }
}
