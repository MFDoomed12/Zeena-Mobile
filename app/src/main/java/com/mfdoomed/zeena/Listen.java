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
 private volatile boolean stop,cancelled,active; private AlertDialog dialog;
 private final File model;
 private static native byte[] decode(String path,short[] audio);
 Listen(Activity a,Appearance appearance,EditText input,BooleanSupplier blocked){this.a=a;this.appearance=appearance;this.input=input;this.blocked=blocked;model=new File(a.getFilesDir(),"whisper-tiny.en.bin");}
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
 LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setPadding(32,24,32,24);TextView label=new TextView(a);label.setText("Listening…");panel.addView(label);
 ProgressBar meter=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);meter.setMax(100);meter.setProgressTintList(android.content.res.ColorStateList.valueOf(appearance.accent()));panel.addView(meter);
 dialog=new AlertDialog.Builder(a).setTitle("Speak to Zeena").setView(panel).setPositiveButton("Done",null).setNegativeButton("Cancel",(d,w)->cancel()).create();dialog.setOnCancelListener(d->cancel());dialog.show();dialog.getButton(-1).setOnClickListener(v->{stop=true;label.setText("Transcribing…");v.setEnabled(false);});
 new Thread(()->record(label,meter)).start();}
 void cancel(){cancelled=true;stop=true;if(dialog!=null){dialog.dismiss();dialog=null;}}
 private void record(TextView label,ProgressBar meter){AudioRecord r=null;String result="",error=null;
 try{int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)throw new IOException("Microphone format unavailable");
 r=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));if(r.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Microphone unavailable");
 short[] data=new short[16000*30],chunk=new short[1600];int used=0,silent=0;boolean speech=false;r.startRecording();
 while(!stop && used+chunk.length<=data.length){int n=r.read(chunk,0,chunk.length);if(n<=0)throw new IOException("Microphone read failed");System.arraycopy(chunk,0,data,used,n);used+=n;double sum=0;for(int j=0;j<n;j++)sum+=(double)chunk[j]*chunk[j];double rms=Math.sqrt(sum/n);if(rms>450){speech=true;silent=0;}else silent+=n;int level=(int)Math.min(100,rms/100);a.runOnUiThread(()->{if(!cancelled)meter.setProgress(level);});if(speech&&silent>=24000)break;if(!speech&&used>=160000)break;}
 r.stop();r.release();r=null;if(!cancelled&&speech){a.runOnUiThread(()->{label.setText("Transcribing…");if(dialog!=null)dialog.getButton(-1).setEnabled(false);});System.loadLibrary("zeena_speech");byte[] bytes=decode(model.getAbsolutePath(),Arrays.copyOf(data,used));if(bytes==null)throw new IOException("Whisper could not decode audio or load model");result=new String(bytes,StandardCharsets.UTF_8).trim();}else if(!cancelled)error="No speech detected";
 }catch(Exception|LinkageError e){error="Speech recognition failed: "+e.getMessage();}finally{if(r!=null){try{r.stop();}catch(Exception ignored){}r.release();}}
 final String text=result,err=error;a.runOnUiThread(()->{active=false;if(dialog!=null){dialog.dismiss();dialog=null;}if(cancelled||a.isDestroyed())return;if(err!=null){toast(err);return;}if(text.isEmpty()){toast("No words recognised");return;}String prior=input.getText().toString();input.setText(prior.isEmpty()?text:prior+" "+text);input.setSelection(input.length());});}
}
