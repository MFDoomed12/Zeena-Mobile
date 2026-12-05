package com.mfdoomed.zeena;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
public final class HashiraOutline {
 private Bitmap bitmap,eyes; private int eyeKey=-1; private long eyeStamp=-1; private int key=-1; private long stamp=-1;
 private final Paint p=new Paint(3); private final RectF dst=new RectF();
 private final Paint edgeMask=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final PorterDuffXfermode edgeMode=new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
 private LinearGradient sideFade,bottomFade;
 private float maskLeft=Float.NaN,maskTop,maskRight,maskBottom;
 private void prepareFade(){
  if(maskLeft==dst.left && maskTop==dst.top && maskRight==dst.right && maskBottom==dst.bottom)return;
  maskLeft=dst.left;maskTop=dst.top;maskRight=dst.right;maskBottom=dst.bottom;
  sideFade=new LinearGradient(dst.left,0,dst.right,0,
    new int[]{0x00ffffff,0xffffffff,0xffffffff,0x00ffffff},new float[]{0f,.075f,.925f,1f},Shader.TileMode.CLAMP);
  bottomFade=new LinearGradient(0,dst.top,0,dst.bottom,
    new int[]{0xffffffff,0xffffffff,0x00ffffff},new float[]{0f,.82f,1f},Shader.TileMode.CLAMP);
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
  int k=a.demon();File f=file(ctx,k);long modified=f.lastModified();
  if(k!=key||modified!=stamp){key=k;stamp=modified;bitmap=modified==0?null:BitmapFactory.decodeFile(f.getPath());}
  if(bitmap==null)return;
  File ef=eyeFile(ctx,k);long em=ef.lastModified();
  if(k!=eyeKey||em!=eyeStamp){eyeKey=k;eyeStamp=em;eyes=em==0?null:BitmapFactory.decodeFile(ef.getPath());}
  float bh=h*.82f,bw=bh*bitmap.getWidth()/bitmap.getHeight();if(bw>w*.95f){bw=w*.95f;bh=bw*bitmap.getHeight()/bitmap.getWidth();}
  float left=(w-bw)*a.outlinePosition()/2f,top=h-bh;dst.set(left,top,left+bw,top+bh);
  prepareFade();
  // Isolate only the portrait and its glow; never mask the atmosphere or UI.
  int layer=c.saveLayer(dst.left,dst.top,dst.right,dst.bottom,null);
  int color=k==6?0xffbbbbbb:a.accent();float pulse=a.outlineBreathing()?(float)(.9+.1*Math.sin(t*1.4)):1;
  int alpha=(int)(255*a.outlineOpacity()/100f*pulse*(dim?.55f:1));
  p.setColorFilter(new PorterDuffColorFilter(color,PorterDuff.Mode.SRC_IN));
  float spread=ctx.getResources().getDisplayMetrics().density*2;
  p.setAlpha(alpha*a.outlineGlow()/400);for(int i=0;i<8&&a.outlineGlow()>0;i++){c.save();c.translate((float)Math.cos(i*Math.PI/4)*spread,(float)Math.sin(i*Math.PI/4)*spread);c.drawBitmap(bitmap,null,dst,p);c.restore();}
  p.setAlpha(alpha);c.drawBitmap(bitmap,null,dst,p);p.setColorFilter(null);
  if(eyes!=null && eyes.getWidth()==bitmap.getWidth() && eyes.getHeight()==bitmap.getHeight() && a.outlineOpacity()>0){p.setAlpha((int)(255*a.eyeOpacity()/100f*(dim?.55f:1)));c.drawBitmap(eyes,null,dst,p);}
  edgeMask.setXfermode(edgeMode);
  edgeMask.setShader(sideFade);c.drawRect(dst,edgeMask);
  edgeMask.setShader(bottomFade);c.drawRect(dst,edgeMask);
  edgeMask.setShader(null);edgeMask.setXfermode(null);
  c.restoreToCount(layer);
 }
}
