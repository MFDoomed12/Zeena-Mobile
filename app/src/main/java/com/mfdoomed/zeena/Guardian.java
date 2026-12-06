package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Private, local recovery journal. Never stores audio, prompts or exception messages. */
final class Guardian {
    static final String WHISPER_HASH="c77c5766f1cef09b6b7d47f21b546cbddd4157886b3b5d6d4f709e91e66c7c2b";
    private static volatile String incident="";
    private static long nextTicket, activeTicket;
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("zeena_guardian",Context.MODE_PRIVATE);}
    static void initialise(Context c){
        try{
            SharedPreferences p=prefs(c);
            String pending=p.getString("operation", "");
            incident=pending.isEmpty()?p.getString("recovery", ""):pending;
            if(!pending.isEmpty())p.edit().putString("recovery",pending).remove("operation").commit();
        }catch(RuntimeException e){incident="recovery journal unavailable";}
    }
    static boolean recovering(){return !incident.isEmpty();}
    static synchronized long begin(Context c,String operation)throws IOException{
        if(activeTicket!=0)throw new IOException("Another protected operation is still running");
        if(!prefs(c).edit().putString("operation",operation).commit())throw new IOException("Cannot write recovery journal; check free storage");
        activeTicket=++nextTicket;return activeTicket;
    }
    static synchronized void end(Context c,long ticket){
        if(ticket==0||ticket!=activeTicket)return;
        activeTicket=0;
        if(!prefs(c).edit().remove("operation").commit()) {
            incident="recovery journal write failed";
        }
    }
    static synchronized void recovered(Context c){
        if(prefs(c).edit().remove("recovery").commit())incident="";
    }
    static String report(Throwable error){
        StringBuilder out=new StringBuilder("ZEENA GUARDIAN RECOVERY\nException: ").append(error.getClass().getName()).append('\n');
        StackTraceElement[] frames=error.getStackTrace();
        for(int i=0;i<Math.min(32,frames.length);i++)out.append("at ").append(frames[i].getClassName()).append('.').append(frames[i].getMethodName()).append(':').append(frames[i].getLineNumber()).append('\n');
        return out.toString();
    }
    static void crash(Context c,Throwable error){
        try{prefs(c).edit().putString("operation","uncaught exception").commit();}catch(Exception ignored){}
        AtomicFile file=new AtomicFile(new File(c.getFilesDir(),"guardian_report_v2.txt"));FileOutputStream stream=null;
        try{stream=file.startWrite();stream.write(report(error).getBytes(StandardCharsets.UTF_8));file.finishWrite(stream);}
        catch(Exception e){if(stream!=null)file.failWrite(stream);}
    }
    static String diagnostics(Context c){
        String status="ZEENA GUARDIAN\nRecovery: "+(recovering()?"Active":"Inactive")+"\nLocal diagnostics only. No chat or audio data.\n";
        AtomicFile file=new AtomicFile(new File(c.getFilesDir(),"guardian_report_v2.txt"));
        try(InputStream in=file.openRead()){
            byte[] data=new byte[16384];int total=0,n;
            while(total<data.length&&(n=in.read(data,total,data.length-total))>0)total+=n;
            return status+new String(data,0,total,StandardCharsets.UTF_8);
        }catch(IOException e){return status+"No stored Guardian exception report.";}
    }
    static void verify(File file,String expected,long size)throws IOException{
        if(!file.isFile()||(size>0&&file.length()!=size))throw new IOException("Missing or incorrect model size; import the verified model again");
        try{
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            byte[] buffer=new byte[1024*1024];
            try(InputStream in=new BufferedInputStream(new FileInputStream(file))){int n;while((n=in.read(buffer))!=-1)hash.update(buffer,0,n);}
            StringBuilder actual=new StringBuilder(64);for(byte b:hash.digest())actual.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(!expected.equals(actual.toString()))throw new IOException("Model integrity check failed; import the verified model again");
        }catch(java.security.NoSuchAlgorithmException e){throw new IOException("SHA-256 unavailable",e);}
    }
    // Cache only successful checks in this process. Re-check on replacement or next process start.
    private static final java.util.Map<String,String> verified=new java.util.HashMap<>();
    static synchronized void invalidate(File file){verified.remove(file.getAbsolutePath());}
    static synchronized void verifyOnce(File file,String expected,long size)throws IOException{
        String key=file.getAbsolutePath(),fingerprint=file.length()+":"+file.lastModified()+":"+expected+":"+size;
        if(!fingerprint.equals(verified.get(key))){verify(file,expected,size);verified.put(key,fingerprint);}
    }
    static boolean lowMemory(Context c){
        android.app.ActivityManager am=(android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);
        if(am==null)return false;
        android.app.ActivityManager.MemoryInfo info=new android.app.ActivityManager.MemoryInfo();am.getMemoryInfo(info);return info.lowMemory;
    }

    static int thermalStatus(Context c) {
        if(android.os.Build.VERSION.SDK_INT < 29) return -1;
        android.os.PowerManager power =
            (android.os.PowerManager)c.getSystemService(
                Context.POWER_SERVICE);
        return power == null ? -1 : power.getCurrentThermalStatus();
    }

    static void checkDevice(Context c) throws IOException {
        if(lowMemory(c)) {
            throw new IOException(
                "SNT-101: Low memory. Close other apps and retry.");
        }

        if(thermalStatus(c) >= 3) {
            throw new IOException(
                "SNT-102: Device is too warm. Allow it to cool before continuing.");
        }

        android.os.BatteryManager battery =
            (android.os.BatteryManager)c.getSystemService(
                Context.BATTERY_SERVICE);

        if(battery != null) {
            int level = battery.getIntProperty(
                android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);

            if(level >= 0 && level <= 5 && !battery.isCharging()) {
                throw new IOException(
                    "SNT-103: Battery critically low. Connect a charger.");
            }
        }
    }

    private Guardian(){}

}
