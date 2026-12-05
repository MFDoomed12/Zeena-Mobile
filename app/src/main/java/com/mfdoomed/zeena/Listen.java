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
 private final Activity a; private final Appearance appearance; private final EditText input; private final BooleanSupplier blocked;
 private volatile boolean stop,cancelled,active; private LinearLayout panel; private final LinearLayout composer; private android.view.View[] hidden; private int[] visibility; private Button done;
 boolean recording(){return panel!=null;}
 private final File model;
 private String draft=""; private boolean inputEnabled;
 private static native byte[] decode(String path,short[] audio);
 Listen(Activity a,Appearance appearance,EditText input,LinearLayout composer,BooleanSupplier blocked){this.a=a;this.appearance=appearance;this.input=input;this.composer=composer;this.blocked=blocked;model=new File(a.getFilesDir(),"whisper-tiny.en.bin");}
 boolean active(){return active;}
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 void pick(){if(active)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{a.startActivityForResult(i,604);}catch(Exception e){toast("File picker unavailable");}}
 void importModel(Uri uri){if(active)return;active=true;new Thread(()->{File tmp=new File(model.getPath()+".tmp");String msg;
 try(InputStream in=a.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){
 if(in==null)throw new IOException("No file");byte[] b=new byte[65536];long total=0;int n;while((n=in.read(b))!=-1){total+=n;if(total>200L*1024*1024)throw new IOException("Choose Whisper Tiny English");out.write(b,0,n);}out.getFD().sync();if(total<1000000)throw new IOException("Invalid model size");
 try(DataInputStream check=new DataInputStream(new FileInputStream(tmp))){if(check.readInt()!=0x6c6d6767)throw new IOException("Not a Whisper GGML model");}
 if(!tmp.renameTo(model))throw new IOException("Cannot save model");msg="Speech model imported";
 }catch(Exception e){msg="Speech import failed: "+e.getMessage();}finally{tmp.delete();}final String m=msg;a.runOnUiThread(()->{active=false;if(!a.isDestroyed())toast(m);});}).start();}
 void open(){if(active||blocked.getAsBoolean())return;if(!model.isFile()){new AlertDialog.Builder(a).setTitle("Project Listen").setMessage("Import the Whisper Tiny English GGML model first.").setPositiveButton("Import",(d,w)->pick()).setNegativeButton("Cancel",null).show();return;}
 if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){a.requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},605);return;}
 active=true;stop=false;cancelled=false;
 draft=input.getText().toString();inputEnabled=input.isEnabled();hideComposer();input.setEnabled(false);
 panel=new LinearLayout(a);panel.setGravity(android.view.Gravity.CENTER_VERTICAL);
 Button cancelButton=control("×","Cancel recording");done=control("✓","Finish recording");
 LinearLayout centre=new LinearLayout(a);centre.setOrientation(1);centre.setGravity(android.view.Gravity.CENTER);
 TextView label=new TextView(a);label.setTextColor(android.graphics.Color.WHITE);label.setTextSize(12);label.setGravity(android.view.Gravity.CENTER);label.setText("Listening…");centre.addView(label);
 Wave meter=new Wave();centre.addView(meter,new LinearLayout.LayoutParams(-1,dp(28)));
 panel.addView(cancelButton,new LinearLayout.LayoutParams(dp(44),dp(44)));panel.addView(centre,new LinearLayout.LayoutParams(0,-2,1));panel.addView(done,new LinearLayout.LayoutParams(dp(44),dp(44)));
 composer.addView(panel,new LinearLayout.LayoutParams(0,-2,1));cancelButton.setOnClickListener(v->cancel());done.setOnClickListener(v->{stop=true;label.setText("Transcribing…");done.setEnabled(false);});
 if(appearance.motion()){panel.setAlpha(0);panel.animate().alpha(1).setDuration(180).start();}
 new Thread(()->record(label,meter)).start();}
 private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
 private Button control(String text,String desc){Button b=new Button(a);b.setText(text);b.setContentDescription(desc);b.setTextColor(android.graphics.Color.WHITE);b.setTextSize(22);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(0,0,0,0);b.setBackground(appearance.glass(dp(22),dp(1),true));GlassMotion.bind(b,appearance);return b;}
 private void hideComposer(){int n=composer.getChildCount();hidden=new android.view.View[n];visibility=new int[n];for(int i=0;i<n;i++){hidden[i]=composer.getChildAt(i);visibility[i]=hidden[i].getVisibility();if(hidden[i]!=input)hidden[i].setVisibility(android.view.View.GONE);} }
 private void restore(){if(panel!=null){composer.removeView(panel);panel=null;}if(hidden!=null){for(int i=0;i<hidden.length;i++)hidden[i].setVisibility(visibility[i]);hidden=null;}done=null;input.setEnabled(inputEnabled);}
 void cancel(){cancelled=true;stop=true;if(panel!=null){input.setText(draft);input.setSelection(input.length());restore();}}
 private final class Wave extends android.view.View {
  private final android.graphics.Paint paint=new android.graphics.Paint(3);private final float[] bars=new float[25];
  Wave(){super(a);setContentDescription("Microphone audio level");}
  void setProgress(float level){System.arraycopy(bars,1,bars,0,bars.length-1);bars[bars.length-1]=Math.max(0f,Math.min(1f,level));postInvalidateOnAnimation();}
  protected void onDraw(android.graphics.Canvas c){super.onDraw(c);paint.setColor(appearance.accent());float w=getWidth()/(float)bars.length,mid=getHeight()/2f;for(int i=0;i<bars.length;i++){float h=Math.max(dp(2),bars[i]*mid*.9f);c.drawRoundRect(i*w+w*.25f,mid-h,i*w+w*.75f,mid+h,w*.25f,w*.25f,paint);}}
 }
 private void preview(String text){if(cancelled||stop||a.isDestroyed()||panel==null||text.isEmpty())return;input.setText(draft.isEmpty()?text:draft+" "+text);input.setSelection(input.length());}
 private String transcribe(short[] samples)throws IOException{System.loadLibrary("zeena_speech");byte[] bytes=decode(model.getAbsolutePath(),samples);if(bytes==null)throw new IOException("Whisper could not decode audio or load model");return new String(bytes,StandardCharsets.UTF_8).trim();}
 private void record(TextView label,Wave meter){AudioRecord r=null;String result="",error=null;
 java.util.concurrent.ExecutorService decoder=java.util.concurrent.Executors.newSingleThreadExecutor();
 java.util.concurrent.Future<?> partial=null;int lastPreview=0;double peak=500;
 try{int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)throw new IOException("Microphone format unavailable");
 r=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));if(r.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Microphone unavailable");
 short[] data=new short[16000*30],chunk=new short[1600];int used=0,silent=0;boolean speech=false;r.startRecording();
 while(!stop && used+chunk.length<=data.length){int n=r.read(chunk,0,chunk.length);if(n<=0)throw new IOException("Microphone read failed");System.arraycopy(chunk,0,data,used,n);used+=n;double sum=0;for(int j=0;j<n;j++)sum+=(double)chunk[j]*chunk[j];double rms=Math.sqrt(sum/n);if(rms>450){speech=true;silent=0;}else silent+=n;peak=Math.max(500,Math.max(rms,peak*.97));float level=(float)Math.min(1,Math.log1p(rms/80)/Math.log1p(peak/80));a.runOnUiThread(()->{if(!cancelled)meter.setProgress(level);});if(speech && used>=32000 && used-lastPreview>=32000 && (partial==null||partial.isDone())){lastPreview=used;short[] snapshot=Arrays.copyOf(data,used);partial=decoder.submit(()->{try{String text=transcribe(snapshot);a.runOnUiThread(()->preview(text));}catch(Exception|LinkageError ignored){}});}if(speech&&silent>=24000)break;if(!speech&&used>=160000)break;}
 r.stop();r.release();r=null;if(!cancelled&&speech){a.runOnUiThread(()->{label.setText("Transcribing…");if(done!=null)done.setEnabled(false);});stop=true;if(partial!=null)partial.get();if(!cancelled)result=transcribe(Arrays.copyOf(data,used));}else if(!cancelled)error="No speech detected";
 }catch(Exception|LinkageError e){error="Speech recognition failed: "+e.getMessage();}finally{decoder.shutdown();if(partial!=null){try{partial.get();}catch(Exception ignored){}}if(r!=null){try{r.stop();}catch(Exception ignored){}r.release();}}
 final String text=result,err=error;a.runOnUiThread(()->{active=false;if(cancelled||a.isDestroyed())return;restore();input.setText(draft);input.setSelection(input.length());if(err!=null){toast(err);return;}if(text.isEmpty()){toast("No words recognised");return;}String prior=input.getText().toString();input.setText(prior.isEmpty()?text:prior+" "+text);input.setSelection(input.length());});}
}
