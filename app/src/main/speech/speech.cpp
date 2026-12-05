#include <jni.h>
#include <whisper.h>
#include <vector>
#include <string>
#include <memory>
extern "C" JNIEXPORT jbyteArray JNICALL Java_com_mfdoomed_zeena_Listen_decode(JNIEnv* e,jclass,jstring path,jshortArray audio){
 if(!path||!audio)return nullptr;
 int n=e->GetArrayLength(audio);if(n<=0||n>16000*30)return nullptr;
 try {
 const char* p=e->GetStringUTFChars(path,nullptr); if(!p)return nullptr;
 auto cp=whisper_context_default_params(); cp.use_gpu=false;
 whisper_context* loaded=nullptr;
 try{loaded=whisper_init_from_file_with_params(p,cp);}catch(...){e->ReleaseStringUTFChars(path,p);throw;}
 e->ReleaseStringUTFChars(path,p);
 std::unique_ptr<whisper_context,decltype(&whisper_free)> owner(loaded,&whisper_free);auto* ctx=owner.get();
 if(!ctx)return nullptr;
 std::vector<jshort> raw(n); e->GetShortArrayRegion(audio,0,n,raw.data());if(e->ExceptionCheck())return nullptr;
 std::vector<float> samples(n); for(int i=0;i<n;i++)samples[i]=raw[i]/32768.f;
 auto params=whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
 params.n_threads=3; params.language="en"; params.translate=false; params.no_context=true;
 params.initial_prompt="The assistant is named Zeena. Hey Zeena, hello Zeena.";
 params.print_progress=false;params.print_realtime=false;params.print_timestamps=false;params.print_special=false;
 std::string result; int rc=whisper_full(ctx,params,samples.data(),n);
 if(rc==0)for(int i=0;i<whisper_full_n_segments(ctx);i++)result+=whisper_full_get_segment_text(ctx,i);
 if(rc!=0||result.size()>65536)return nullptr;
 auto out=e->NewByteArray(result.size()); if(out)e->SetByteArrayRegion(out,0,result.size(),reinterpret_cast<const jbyte*>(result.data()));return out;
 }catch(...){return nullptr;}
}
