package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;

/** Import only fixed, paired artwork assets. Never extract arbitrary ZIP paths. */
final class ArtworkPack {
    private static final long MIB=1024L*1024L, MAX_ARCHIVE=64*MIB, MAX_IMAGE=8*MIB;
    static final class Result {
        final int installed, skipped;
        Result(int installed,int skipped){this.installed=installed;this.skipped=skipped;}
    }
    private static String name(int k,boolean eyes){return "hashira_"+(eyes?"eyes_":"outline_")+k+".png";}
    private static long copy(InputStream in,File target,long limit,CRC32 crc)throws IOException{
        long count=0;byte[] buffer=new byte[32768];
        try(FileOutputStream out=new FileOutputStream(target)){
            int n;while((n=in.read(buffer))!=-1){
                if(n==0)continue;count+=n;if(count>limit)throw new IOException("Artwork pack exceeds size limit");
                out.write(buffer,0,n);if(crc!=null)crc.update(buffer,0,n);
            }
            out.getFD().sync();
        }
        return count;
    }
    private static int[] validate(File file)throws IOException{
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getPath(),o);
        if(!"image/png".equals(o.outMimeType)||o.outWidth<1||o.outHeight<1||o.outWidth>1600||o.outHeight>1600)throw new IOException("Use PNG artwork no larger than 1600 pixels per side");
        int w=o.outWidth,h=o.outHeight;Bitmap b=null;
        try{
            b=BitmapFactory.decodeFile(file.getPath());if(b==null||!b.hasAlpha())throw new IOException("Artwork requires transparency");
            int[] row=new int[w];boolean transparent=false,visible=false;
            for(int y=0;y<h&&!(transparent&&visible);y++){
                b.getPixels(row,0,w,0,y,w,1);
                for(int pixel:row){int alpha=pixel>>>24;transparent|=alpha<255;visible|=alpha>0;}
            }
            if(!transparent||!visible)throw new IOException("Artwork must contain visible and transparent pixels");
            return new int[]{w,h};
        }finally{if(b!=null)b.recycle();}
    }
    static Result install(Context context,Uri uri)throws IOException{
        Context c=context.getApplicationContext();
        synchronized(HashiraOutline.class){
            if(Guardian.lowMemory(c))throw new IOException("Android reports low memory; try again later");
            if(c.getFilesDir().getUsableSpace()<192*MIB)throw new IOException("At least 192 MiB free storage is required");
            File stage=Files.createTempDirectory(c.getFilesDir().toPath(),"artpack-").toFile();
            ArrayList<File> created=new ArrayList<>();
            try{
                File archive=new File(stage,"pack.zip");
                try(InputStream in=c.getContentResolver().openInputStream(uri)){
                    if(in==null)throw new IOException("Cannot open artwork pack");copy(in,archive,MAX_ARCHIVE,null);
                }
                Set<String> allowed=new HashSet<>();for(int k=0;k<8;k++){allowed.add(name(k,false));allowed.add(name(k,true));}
                Set<String> seen=new HashSet<>();long total=0;
                try(ZipFile zip=new ZipFile(archive)){
                    if(zip.size()!=16)throw new IOException("Expected exactly 16 PNG files");
                    Enumeration<? extends ZipEntry> entries=zip.entries();
                    while(entries.hasMoreElements()){
                        ZipEntry e=entries.nextElement();String n=e.getName();
                        if(e.isDirectory()||!allowed.contains(n)||!seen.add(n))throw new IOException("Unexpected or duplicate artwork filename");
                        if(e.getSize()<1||e.getSize()>MAX_IMAGE||e.getSize()>MAX_ARCHIVE-total)throw new IOException("Artwork exceeds size limit");
                        CRC32 crc=new CRC32();long count;
                        try(InputStream in=zip.getInputStream(e)){count=copy(in,new File(stage,n),Math.min(MAX_IMAGE,MAX_ARCHIVE-total),crc);}
                        if(count!=e.getSize()||crc.getValue()!=e.getCrc())throw new IOException("Damaged artwork archive");total+=count;
                    }
                }
                if(!seen.equals(allowed))throw new IOException("Incomplete artwork pack");
                for(int k=0;k<8;k++){
                    int[] a=validate(new File(stage,name(k,false))),b=validate(new File(stage,name(k,true)));
                    if(!Arrays.equals(a,b))throw new IOException("Portrait and eyes have different dimensions for character "+(k+1));
                }
                // No existing pair is overwritten, even if only one image is present.
                int installed=0,skipped=0;
                for(int k=0;k<8;k++){
                    File outline=HashiraOutline.file(c,k),eyes=HashiraOutline.eyeFile(c,k);
                    if(outline.exists()||eyes.exists()){skipped++;continue;}
                    Files.move(new File(stage,name(k,false)).toPath(),outline.toPath());created.add(outline);
                    Files.move(new File(stage,name(k,true)).toPath(),eyes.toPath());created.add(eyes);
                    installed++;
                }
                return new Result(installed,skipped);
            }catch(IOException|RuntimeException|OutOfMemoryError e){
                for(File file:created)if(!file.delete())android.util.Log.w("Zeena","Artwork rollback incomplete");
                throw new IOException("Artwork pack rejected: "+(e instanceof IOException?e.getMessage():e.getClass().getSimpleName()),e);
            }finally{
                File[] children=stage.listFiles();if(children!=null)for(File f:children)f.delete();stage.delete();
            }
        }
    }
}
