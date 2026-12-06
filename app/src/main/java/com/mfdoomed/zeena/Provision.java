package com.mfdoomed.zeena;
import android.content.Context;
import android.app.ActivityManager;
import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.util.function.BooleanSupplier;

/** Fixed, hash-verified model catalogue. No user prompts or chat data enter this downloader. */
final class Provision {
 static final long G=1073741824L;
 static long ram(Context c){ActivityManager a=(ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);if(a==null)return 0;ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();a.getMemoryInfo(m);return m.totalMem;}
 static boolean arm(){for(String abi:android.os.Build.SUPPORTED_ABIS)if("arm64-v8a".equals(abi))return true;return false;}
 static final class Spec {
  final File file;final String url,hash;final long size;
  Spec(File f,String u,String h,long n){file=f;url="https://huggingface.co/"+u;hash=h;size=n;}
 }
 static Spec language(Context c,String model){return "gemma".equals(model)?new Spec(GemmaModelManager.modelFile(c),"litert-community/gemma-4-E2B-it-litert-lm/resolve/6e5c4f1e395deb959c494953478fa5cec4b8008f/gemma-4-E2B-it.litertlm",GemmaModelManager.EXPECTED_HASH,GemmaModelManager.EXPECTED_SIZE):new Spec(ModelManager.modelFile(c),"ggml-org/Qwen3-1.7B-GGUF/resolve/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf",ModelManager.EXPECTED_HASH,ModelManager.EXPECTED_SIZE);}
 static Spec speech(Context c){return new Spec(new File(c.getFilesDir(),"whisper-tiny.en.bin"),"ggerganov/whisper.cpp/resolve/main/ggml-tiny.en-q5_1.bin",Guardian.WHISPER_HASH,32166155L);}
 static boolean allowed(URL u){String h=u.getHost().toLowerCase(java.util.Locale.ROOT);return "https".equals(u.getProtocol())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&(h.equals("huggingface.co")||h.equals("cdn-lfs.huggingface.co")||h.equals("cdn-lfs.hf.co")||h.endsWith(".hf.co")||h.endsWith(".huggingface.co"));}
 private static HttpsURLConnection connect(Spec s,long offset)throws IOException{
  URL u=new URL(s.url);
  for(int i=0;i<8;i++){
   if(!allowed(u))throw new IOException("HRZ-101: Untrusted download redirect");
   HttpsURLConnection h=(HttpsURLConnection)u.openConnection();h.setInstanceFollowRedirects(false);h.setConnectTimeout(20000);h.setReadTimeout(30000);h.setRequestProperty("Accept-Encoding","identity");if(offset>0)h.setRequestProperty("Range","bytes="+offset+"-");
   try{int code=h.getResponseCode();if(code==301||code==302||code==303||code==307||code==308){String next=h.getHeaderField("Location");if(next==null)throw new IOException("Missing redirect");u=new URL(u,next);h.disconnect();continue;}return h;}catch(IOException e){h.disconnect();throw e;}
  }throw new IOException("Too many redirects");
 }
 interface Progress {void update(String message,int percent);}
 static final class Paused extends InterruptedIOException {Paused(){super("Download paused; downloaded data has been retained");}}
 static void ensureRunning(BooleanSupplier paused)throws Paused{if(paused.getAsBoolean()||Thread.currentThread().isInterrupted())throw new Paused();}
 static File partial(Spec s){return new File(s.file.getParentFile(),s.file.getName()+".download");}
 static long remaining(Spec s){if(s.file.isFile()&&s.file.length()==s.size)return 0;long n=partial(s).length();return s.size-(n<=s.size?n:0);}
 static synchronized void install(Spec s,Progress progress,BooleanSupplier paused)throws IOException{
  ensureRunning(paused);
  if(s.file.isFile()){
        progress.update("Verifying existing "+s.file.getName()+"…",-1);
        boolean valid=false;
        try{
            Guardian.verifyOnce(s.file,s.hash,s.size);
            valid=true;
        }catch(IOException invalid){
            // Preserve old model until replacement is verified.
        }
        ensureRunning(paused);
        if(valid)return;
    }
  File dir=s.file.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create model directory");
  File part=partial(s);long offset=part.isFile()?part.length():0;
  if(offset>s.size){if(!part.delete())throw new IOException("Cannot reset partial download");offset=0;}
  if(dir.getUsableSpace()<s.size-offset+536870912L)throw new IOException("Not enough storage for setup");
  if(offset<s.size){ensureRunning(paused);HttpsURLConnection h=connect(s,offset);try{
   int code=h.getResponseCode();if(code==200)offset=0;else if(code==206){String range=h.getHeaderField("Content-Range");if(!("bytes "+offset+"-"+(s.size-1)+"/"+s.size).equals(range))throw new IOException("HRZ-102: Unexpected download range");}else throw new IOException("Model server returned HTTP "+code);
   if(dir.getUsableSpace()<s.size-offset+536870912L)throw new IOException("Not enough storage for setup");
   long total=offset;
    long initialOffset=offset;
    long started=android.os.SystemClock.elapsedRealtime();
    long lastUpdate=0;
    int prev=-1;try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(part,offset>0)){
    byte[] buf=new byte[262144];int n;while((n=in.read(buf))!=-1){ensureRunning(paused);total+=n;if(total>s.size)throw new IOException("HRZ-103: Unexpected model size");out.write(buf,0,n);int pct=(int)(total*100/s.size);long now=android.os.SystemClock.elapsedRealtime();
    if(lastUpdate==0 || now-lastUpdate>=750 ||
       (pct==100 && prev!=100)){
        lastUpdate=now;
        prev=pct;
        double elapsed=Math.max(0.001,(now-started)/1000.0);
        double speed=(total-initialOffset)/elapsed;
        String eta="Calculating...";
        if(elapsed>=2 && speed>0){
            long seconds=(long)Math.ceil((s.size-total)/speed);
            eta=(seconds/60)+"m "+(seconds%60)+"s";
        }
        progress.update(String.format(
            java.util.Locale.UK,
            "Downloading model\n%d%% | %.2f / %.2f GB\n%.1f MB/s | ETA: %s",
            pct,total/1e9,s.size/1e9,speed/1e6,eta),pct);
    }}out.getFD().sync();
   }if(total!=s.size)throw new IOException("HRZ-104: Incomplete download; retry to resume");
  }finally{h.disconnect();}}
  ensureRunning(paused);progress.update("Verifying downloaded model…",-1);try{Guardian.verify(part,s.hash,s.size);}catch(IOException e){part.delete();throw e;}ensureRunning(paused);Guardian.invalidate(s.file);if(!part.renameTo(s.file))throw new IOException("HRZ-105: Cannot activate verified model");
 }

    static String recommended(Context c){
        return ram(c)>=7*G?"gemma":"qwen";
    }

    static String profile(Context c){
        long memory=ram(c);
        if(memory<3*G)return "Unsupported";
        if(memory<4*G)return "Conservative";
        if(memory<7*G)return "Qwen Balanced";
        return "Gemma Balanced";
    }

    private Provision(){}

}
