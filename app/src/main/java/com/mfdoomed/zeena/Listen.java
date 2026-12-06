package com.mfdoomed.zeena;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.Arrays;
import java.util.function.BooleanSupplier;
import java.nio.charset.StandardCharsets;

public final class Listen {
 private final Activity a; private final Appearance appearance; private final EditText input; private final BooleanSupplier blocked;private final Runnable stateChanged;
 private volatile AudioRecord recorder;
 private volatile boolean stop,cancelled,active; private LinearLayout panel; private final LinearLayout composer; private android.view.View[] hidden; private int[] visibility; private Button done;
 boolean recording(){return panel!=null;}
 private final File model;
 private String draft=""; private boolean inputEnabled;
 private static native byte[] decode(String path,short[] audio);
 Listen(Activity a,Appearance appearance,EditText input,LinearLayout composer,BooleanSupplier blocked,Runnable stateChanged){this.a=a;this.appearance=appearance;this.input=input;this.composer=composer;this.blocked=blocked;this.stateChanged=stateChanged;model=new File(a.getFilesDir(),"whisper-tiny.en.bin");}
 boolean active(){return active;}
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 void pick(){if(active)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{a.startActivityForResult(i,604);}catch(Exception e){toast("File picker unavailable");}}
 void importModel(Uri uri){if(active)return;active=true;new Thread(()->{File tmp=new File(model.getPath()+".tmp");String msg;
 try{
 if(a.getFilesDir().getUsableSpace()<96L*1024*1024)throw new IOException("Insufficient space for speech model");
 try(InputStream in=a.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){
 if(in==null)throw new IOException("No file");byte[] b=new byte[65536];long total=0;int n;while((n=in.read(b))!=-1){total+=n;if(total>40L*1024*1024)throw new IOException("Choose Whisper Tiny English");out.write(b,0,n);}out.getFD().sync();if(total<1000000)throw new IOException("Invalid model size");
 try(DataInputStream check=new DataInputStream(new FileInputStream(tmp))){if(check.readInt()!=0x6c6d6767)throw new IOException("Not a Whisper GGML model");}
 }
 Guardian.verify(tmp,Guardian.WHISPER_HASH,32166155L);Guardian.invalidate(model);
 if(!tmp.renameTo(model))throw new IOException("Cannot save model");msg="Speech model imported";
 }catch(Exception e){msg="Speech import failed: "+e.getMessage();}finally{tmp.delete();}final String m=msg;a.runOnUiThread(()->{active=false;if(!a.isDestroyed())toast(m);});}).start();}
 void open(){if(active||blocked.getAsBoolean())return;if(!model.isFile()){GlassMotion.dialog(a,appearance).setTitle("Project Listen").setMessage("Install the offline speech model to talk to Zeena.").setPositiveButton("Automatic setup",(d,w)->((MainActivity)a).setupModels()).setNeutralButton("Import file",(d,w)->pick()).setNegativeButton("Cancel",null).show();return;}
 if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){a.requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},605);return;}
 active=true;stop=false;cancelled=false;
 draft=input.getText().toString();inputEnabled=input.isEnabled();hideComposer();input.setEnabled(false);
 android.view.inputmethod.InputMethodManager im=(android.view.inputmethod.InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);
 if(im!=null)im.hideSoftInputFromWindow(input.getWindowToken(),0);input.clearFocus();
 panel=new LinearLayout(a);panel.setGravity(android.view.Gravity.CENTER_VERTICAL);panel.setPadding(dp(6),dp(6),dp(6),dp(6));GlassMotion.material(panel,appearance,26,false);
 Button cancelButton=control("close","Cancel recording");done=control("check","Finish recording");
 LinearLayout centre=new LinearLayout(a);centre.setOrientation(1);centre.setGravity(android.view.Gravity.CENTER);
 TextView label=new TextView(a);label.setTextColor(appearance.controlAccent());label.setTextSize(12);label.setGravity(android.view.Gravity.CENTER);label.setText("Listening…");centre.addView(label);
 Wave meter=new Wave();centre.addView(meter,new LinearLayout.LayoutParams(-1,dp(34)));
 panel.addView(cancelButton,new LinearLayout.LayoutParams(dp(44),dp(44)));panel.addView(centre,new LinearLayout.LayoutParams(0,-2,1));panel.addView(done,new LinearLayout.LayoutParams(dp(44),dp(44)));
 LinearLayout parent=(LinearLayout)composer.getParent();LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-1,-2);layout.bottomMargin=dp(6);
 parent.addView(panel,parent.indexOfChild(composer),layout);stateChanged.run();cancelButton.setOnClickListener(v->cancel());done.setOnClickListener(v->{stop=true;label.setText("Transcribing…");done.setEnabled(false);});
 if(GlassMotion.canAnimate(a,appearance)){panel.setAlpha(0);panel.setTranslationY(dp(8));panel.animate().setStartDelay(0).alpha(1).translationY(0).setDuration(240).setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();}
 new Thread(()->record(label,meter)).start();}
 private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
 private Button control(String symbol,String desc){CrystalIcon b=new CrystalIcon(a,appearance,symbol);b.setContentDescription(desc);b.setBackground(appearance.glass(dp(22),dp(1),true));GlassMotion.bind(b,appearance);return b;}
 private void hideComposer(){int n=composer.getChildCount();hidden=new android.view.View[n];visibility=new int[n];for(int i=0;i<n;i++){hidden[i]=composer.getChildAt(i);visibility[i]=hidden[i].getVisibility();if(hidden[i]!=input)hidden[i].setVisibility(android.view.View.GONE);} }
 private void restore(){if(panel!=null){panel.animate().cancel();android.view.ViewParent p=panel.getParent();if(p instanceof android.view.ViewGroup)((android.view.ViewGroup)p).removeView(panel);panel=null;}if(hidden!=null){for(int i=0;i<hidden.length;i++)hidden[i].setVisibility(visibility[i]);hidden=null;}done=null;input.setEnabled(inputEnabled);stateChanged.run();}
 void cancel(){cancelled=true;stop=true;AudioRecord r=recorder;if(r!=null){try{r.stop();}catch(RuntimeException ignored){}}if(panel!=null){input.setText(draft);input.setSelection(input.length());restore();}}
 private final class Wave extends android.view.View {
  private final android.graphics.Paint paint=new android.graphics.Paint(3);
  private final float[] from=new float[25],target=new float[25];private long updated;
  private final FramePacer pacer=new FramePacer(this);
  Wave(){super(a);setContentDescription("Microphone audio level");}
  private float fraction(long now){return Math.max(0,Math.min(1,(now-updated)/100f));}
  void setProgress(float level){
   if(!isAttachedToWindow())return;
   long now=android.os.SystemClock.uptimeMillis();float t=Velocity.fps(a,appearance)>0?fraction(now):1f;
   for(int i=0;i<from.length;i++)from[i]+= (target[i]-from[i])*t;
   System.arraycopy(target,1,target,0,target.length-1);target[target.length-1]=Math.max(0f,Math.min(1f,level));updated=now;invalidate();
  }
  @Override protected void onDraw(android.graphics.Canvas c){
   super.onDraw(c);int fps=Velocity.fps(a,appearance);float t=fps>0?fraction(android.os.SystemClock.uptimeMillis()):1f;
   paint.setColor(appearance.controlAccent());float w=getWidth()/(float)target.length,mid=getHeight()/2f;
   for(int i=0;i<target.length;i++){float value=from[i]+(target[i]-from[i])*t;float h=Math.max(dp(1),value*mid*.92f);paint.setAlpha(Math.round(105+150*value));c.drawRoundRect(i*w+w*.24f,mid-h,i*w+w*.76f,mid+h,w*.26f,w*.26f,paint);}
   if(t<1 && fps>0)pacer.request(fps);else pacer.stop();
  }
  @Override protected void onDetachedFromWindow(){pacer.stop();super.onDetachedFromWindow();}
 }
 private void preview(String text){if(cancelled||stop||a.isDestroyed()||panel==null||text.isEmpty())return;input.setText(draft.isEmpty()?text:draft+" "+text);input.setSelection(input.length());}
 private String transcribe(short[] samples)throws IOException{Guardian.verifyOnce(model,Guardian.WHISPER_HASH,32166155L);System.loadLibrary("zeena_speech");byte[] bytes=decode(model.getAbsolutePath(),samples);if(bytes==null)throw new IOException("Whisper could not decode audio or load model");return new String(bytes,StandardCharsets.UTF_8).trim();}
 private void record(TextView label,Wave meter){AudioRecord r=null;String result="",error=null;
 java.util.concurrent.ExecutorService decoder=java.util.concurrent.Executors.newSingleThreadExecutor();
 java.util.concurrent.Future<?> partial=null;int lastPreview=0;double peak=500;long ticket=0;
 try{ticket=Guardian.begin(a,"speech recognition");Guardian.verifyOnce(model,Guardian.WHISPER_HASH,32166155L);if(cancelled)throw new IOException("Recording cancelled");int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)throw new IOException("Microphone format unavailable");
 r=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));if(r.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Microphone unavailable");
 short[] data=new short[16000*30],chunk=new short[1600];int used=0,silent=0;boolean speech=false;recorder=r;if(cancelled)throw new IOException("Recording cancelled");r.startRecording();if(cancelled)r.stop();
 while(!stop && used+chunk.length<=data.length){int n=r.read(chunk,0,chunk.length);if(n<=0){if(stop)break;throw new IOException("Microphone read failed");}System.arraycopy(chunk,0,data,used,n);used+=n;double sum=0;for(int j=0;j<n;j++)sum+=(double)chunk[j]*chunk[j];double rms=Math.sqrt(sum/n);if(rms>450){speech=true;silent=0;}else silent+=n;peak=Math.max(500,Math.max(rms,peak*.97));float level=(float)Math.min(1,Math.log1p(rms/80)/Math.log1p(peak/80));a.runOnUiThread(()->{if(!cancelled&&!a.isDestroyed()&&panel!=null)meter.setProgress(level);});if(speech && used>=32000 && used-lastPreview>=32000 && (partial==null||partial.isDone())){lastPreview=used;short[] snapshot=Arrays.copyOf(data,used);partial=decoder.submit(()->{try{String text=transcribe(snapshot);a.runOnUiThread(()->preview(text));}catch(Exception|LinkageError ignored){}});}if(speech&&silent>=24000)break;if(!speech&&used>=160000)break;}
 try{r.stop();}catch(RuntimeException ignored){}recorder=null;r.release();r=null;if(!cancelled&&speech){a.runOnUiThread(()->{if(!cancelled&&!a.isDestroyed()&&panel!=null){label.setText("Transcribing…");if(done!=null)done.setEnabled(false);}});stop=true;if(partial!=null)partial.get();if(!cancelled)result=transcribe(Arrays.copyOf(data,used));}else if(!cancelled)error="No speech detected";
 }catch(Exception|LinkageError e){error="Speech recognition failed: "+e.getMessage();}finally{decoder.shutdown();if(partial!=null){try{partial.get();}catch(Exception ignored){}}recorder=null;if(r!=null){try{r.stop();}catch(Exception ignored){}r.release();}Guardian.end(a,ticket);}
 final String text=result,err=error;a.runOnUiThread(()->{active=false;if(a.isDestroyed())return;if(cancelled){stateChanged.run();return;}restore();input.setText(draft);input.setSelection(input.length());if(err!=null){toast(err);return;}if(text.isEmpty()){toast("No words recognised");return;}String prior=input.getText().toString();input.setText(prior.isEmpty()?text:prior+" "+text);input.setSelection(input.length());});}
}
