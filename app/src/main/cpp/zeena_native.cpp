#include <jni.h>
#include "llama.h"

extern "C"
JNIEXPORT jstring JNICALL
Java_com_mfdoomed_zeena_NativeEngine_probe(
    JNIEnv *env,
    jclass
) {
    llama_backend_init();

    const char *info = llama_print_system_info();

    jstring result = env->NewStringUTF(
        info ? info : "Native engine initialised"
    );

    llama_backend_free();

    return result;
}
