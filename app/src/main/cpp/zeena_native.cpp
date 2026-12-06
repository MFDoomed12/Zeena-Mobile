#include <jni.h>
#include "llama.h"
#include <string>
#include <vector>
#include <algorithm>
#include <mutex>
#include <atomic>
#include <thread>
#include <chrono>
#include <android/log.h>
#include <memory>
#include <stdexcept>
#include <climits>

static std::mutex engine_mutex;

static std::atomic<bool> cancellation_requested{false};

static bool guardian_abort(void *) {
    return cancellation_requested.load();
}

static bool guardian_progress(float, void *) {
    return !cancellation_requested.load();
}

static void guardian_check() {
    if(cancellation_requested.load()) {
        throw std::runtime_error(
            "SNT-104: Inference cancelled by Guardian");
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_mfdoomed_zeena_NativeEngine_requestCancellation(
    JNIEnv *, jclass
) {
    cancellation_requested.store(true);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_mfdoomed_zeena_NativeEngine_resetCancellation(
    JNIEnv *, jclass
) {
    cancellation_requested.store(false);
}

static llama_model *model = nullptr;
static llama_context *context = nullptr;
static bool backend_ready = false;

static std::vector<llama_token> cached_tokens;

struct CacheTransaction {
    bool committed=false;

    ~CacheTransaction(){
        if(!committed)cached_tokens.clear();
    }
};

static void release_model() {
    cached_tokens.clear();
    if (context) {
        llama_free(context);
        context = nullptr;
    }

    if (model) {
        llama_model_free(model);
        model = nullptr;
    }
}

static void initialise_backend() {
    if (!backend_ready) {
        llama_backend_init();
        backend_ready = true;
    }
}

static void throw_error(JNIEnv *env, const char *message) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls) env->ThrowNew(cls, message);
}

static std::string read_bytes(
    JNIEnv *env, jbyteArray input
) {
    if (!input) {
        throw std::runtime_error("Missing input");
    }

    jsize size = env->GetArrayLength(input);
    std::string result(size, '\0');

    if (size > 0) {
        env->GetByteArrayRegion(
            input, 0, size,
            reinterpret_cast<jbyte *>(result.data())
        );
    }

    return result;
}

static jbyteArray write_bytes(
    JNIEnv *env, const std::string &value
) {
    jbyteArray result = env->NewByteArray(value.size());

    if (result && !value.empty()) {
        env->SetByteArrayRegion(
            result, 0, value.size(),
            reinterpret_cast<const jbyte *>(value.data())
        );
    }

    return result;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_mfdoomed_zeena_NativeEngine_probe(
    JNIEnv *env, jclass
) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    initialise_backend();

    const char *info = llama_print_system_info();

    return env->NewStringUTF(
        info ? info : "Native engine ready"
    );
}

extern "C"
JNIEXPORT void JNICALL
Java_com_mfdoomed_zeena_NativeEngine_loadNative(
    JNIEnv *env, jclass, jbyteArray path
) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    try {
        initialise_backend();
        release_model();

        std::string filename = read_bytes(env, path);

        auto mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        mp.progress_callback = guardian_progress;
        mp.progress_callback_user_data = nullptr;

        guardian_check();

        model = llama_model_load_from_file(
            filename.c_str(), mp
        );

        if (!model) {
            guardian_check();
            throw std::runtime_error("GGUF model loading failed");
        }

        auto cp = llama_context_default_params();

        cp.n_ctx = 2048;
        cp.n_batch = 512;
        cp.n_ubatch = 256;
        unsigned int cores=std::thread::hardware_concurrency();
        if(cores==0)cores=4;

        cp.n_threads=static_cast<int>(
            std::max(1u,std::min(6u,cores-1u))
        );

        cp.n_threads_batch=static_cast<int>(
            std::max(1u,std::min(8u,cores))
        );
        cp.n_seq_max = 1;
        cp.no_perf = false;
        cp.abort_callback = guardian_abort;
        cp.abort_callback_data = nullptr;

        context = llama_init_from_model(model, cp);

        if (!context) {
            throw std::runtime_error("Context allocation failed");
        }

    } catch (const std::exception &e) {
        release_model();
        throw_error(env, e.what());
    } catch (...) {
        release_model();
        throw_error(env, "Unknown model loading failure");
    }
}

static void process_tokens(
    llama_batch_ext *batch,
    const llama_token *tokens,
    int count,
    int position,
    bool output
) {
    llama_batch_ext_clear(batch);

    for (int i = 0; i < count; ++i) {
        int index = llama_batch_ext_add_token(
            batch, 0, tokens[i]
        );

        if (index < 0) {
            throw std::runtime_error("Batch allocation failed");
        }

        llama_pos pos = position + i;

        if (!llama_batch_ext_set_pos(batch, index, &pos)) {
            throw std::runtime_error("Invalid token position");
        }

        if (!llama_batch_ext_set_output_logits(
                batch, index, output && i == count - 1)) {
            throw std::runtime_error("Logit configuration failed");
        }
    }

    guardian_check();

    int result = llama_process(
        context,
        LLAMA_PROCESS_TYPE_DECODE,
        batch
    );

    guardian_check();

    if (result != 0) {
        throw std::runtime_error(
            "Inference error: " + std::to_string(result)
        );
    }
}

extern "C"
JNIEXPORT jbyteArray JNICALL
Java_com_mfdoomed_zeena_NativeEngine_generateNative(
    JNIEnv *env, jclass,
    jbyteArray prompt_bytes,
    jint requested_tokens, jobject callback
) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    try {
        if (!model || !context) {
            throw std::runtime_error("Model is not loaded");
        }

        std::string prompt = read_bytes(env, prompt_bytes);

        if (prompt.empty() || prompt.size() > 65536) {
            throw std::runtime_error("Invalid prompt length");
        }

        const llama_vocab *vocab =
            llama_model_get_vocab(model);

        int count = llama_tokenize(
            vocab, prompt.data(), prompt.size(),
            nullptr, 0, true, true
        );

        if (count == INT_MIN || count >= 0) {
            throw std::runtime_error("Tokenisation failed");
        }

        count = -count;

        int limit = std::max(
            1, std::min(256, (int)requested_tokens)
        );

        if (count + limit > (int)llama_n_ctx(context)) {
            throw std::runtime_error(
                "Conversation exceeds context capacity"
            );
        }

        std::vector<llama_token> tokens(count);

        int actual = llama_tokenize(
            vocab, prompt.data(), prompt.size(),
            tokens.data(), count, true, true
        );

        if (actual <= 0) {
            throw std::runtime_error("Prompt tokenisation failed");
        }

        count = actual;

        CacheTransaction transaction;

        auto inference_start=
            std::chrono::steady_clock::now();

        auto memory=llama_get_memory(context);

        int reused=0;

        int maximum=std::min(
            count-1,
            static_cast<int>(cached_tokens.size())
        );

        while(reused<maximum &&
              cached_tokens[reused]==tokens[reused]){
            ++reused;
        }

        if(reused==0 ||
           !llama_memory_seq_rm(
               memory,0,reused,-1
           )){
            llama_memory_clear(memory,true);
            reused=0;
        }

        cached_tokens.resize(reused);
        cached_tokens.reserve(count+limit);

        guardian_check();

        std::unique_ptr<
            llama_batch_ext,
            decltype(&llama_batch_ext_free)
        > batch(
            llama_batch_ext_init(context),
            llama_batch_ext_free
        );

        if (!batch) {
            throw std::runtime_error("Batch creation failed");
        }

        std::unique_ptr<
            llama_sampler,
            decltype(&llama_sampler_free)
        > sampler(
            llama_sampler_chain_init(
                llama_sampler_chain_default_params()
            ),
            llama_sampler_free
        );

        if (!sampler) {
            throw std::runtime_error("Sampler creation failed");
        }

        llama_sampler_chain_add(
            sampler.get(), llama_sampler_init_top_k(40)
        );

        llama_sampler_chain_add(
            sampler.get(), llama_sampler_init_top_p(0.9f, 1)
        );

        llama_sampler_chain_add(
            sampler.get(), llama_sampler_init_temp(0.45f)
        );

        llama_sampler_chain_add(
            sampler.get(), llama_sampler_init_dist(LLAMA_DEFAULT_SEED)
        );

        int position = reused;
        int batch_size = std::min(
            512, (int)llama_n_batch(context)
        );

        if (batch_size <= 0) {
            throw std::runtime_error("Invalid batch size");
        }

        while (position < count) {
            guardian_check();
            int size = std::min(
                batch_size, count - position
            );

            process_tokens(
                batch.get(),
                tokens.data() + position,
                size,
                position,
                position + size == count
            );

            cached_tokens.insert(
                cached_tokens.end(),
                tokens.begin()+position,
                tokens.begin()+position+size
            );

            position += size;
        }

        auto prompt_finished=
            std::chrono::steady_clock::now();

        int generated=0;

        std::string answer;
        answer.reserve(2048);

        jmethodID publish=nullptr;

        if(callback){
            jclass cls=env->GetObjectClass(callback);
            if(!cls)return nullptr;

            publish=env->GetMethodID(
                cls,"accept","(Ljava/lang/Object;)V"
            );

            env->DeleteLocalRef(cls);
            if(!publish)return nullptr;
        }

        auto last_update=
            std::chrono::steady_clock::now();

        size_t published=0;

        for (int i = 0; i < limit; ++i) {
            guardian_check();
            llama_token token = llama_sampler_sample(
                sampler.get(), context, -1
            );

            if (llama_vocab_is_eog(vocab, token)) {
                break;
            }

            ++generated;

            char piece[256];

            int size = llama_token_to_piece(
                vocab, token, piece,
                sizeof(piece), 0, false
            );

            if (size >= 0) {
                answer.append(piece, size);
            } else {
                std::vector<char> buffer(-size);

                int n = llama_token_to_piece(
                    vocab, token, buffer.data(),
                    buffer.size(), 0, false
                );

                if (n < 0) {
                    throw std::runtime_error("Token conversion failed");
                }

                answer.append(buffer.data(), n);
            }

            if(callback && publish &&
               answer.size()>published){

                auto now=
                    std::chrono::steady_clock::now();

                auto elapsed=
                    std::chrono::duration_cast<
                        std::chrono::milliseconds
                    >(now-last_update).count();

                if(published==0 || elapsed>=100){
                    guardian_check();

                    jbyteArray partial=
                        write_bytes(env,answer);

                    if(!partial)return nullptr;

                    env->CallVoidMethod(
                        callback,publish,partial
                    );

                    env->DeleteLocalRef(partial);

                    if(env->ExceptionCheck())
                        return nullptr;

                    published=answer.size();
                    last_update=now;
                }
            }

            if (i + 1 < limit) {
                process_tokens(
                    batch.get(), &token, 1,
                    position++, true
                );

                cached_tokens.push_back(token);
            }
        }

        guardian_check();
        auto finished=
            std::chrono::steady_clock::now();

        double prompt_ms=
            std::chrono::duration<double,std::milli>(
                prompt_finished-inference_start
            ).count();

        double generation_ms=
            std::chrono::duration<double,std::milli>(
                finished-prompt_finished
            ).count();

        __android_log_print(
            ANDROID_LOG_INFO,"ZeenaVelocity",
            "prompt=%d reused=%d prompt_ms=%.1f "
            "generated=%d generation_ms=%.1f "
            "tokens_per_sec=%.2f",
            count,reused,prompt_ms,
            generated,generation_ms,
            generated*1000.0/
                std::max(1.0,generation_ms)
        );

        jbyteArray result=write_bytes(env,answer);

        if(result && !env->ExceptionCheck()){
            transaction.committed=true;
        }

        return result;

    } catch (const std::exception &e) {
        throw_error(env, e.what());
        return nullptr;
    } catch (...) {
        throw_error(env, "Unknown inference failure");
        return nullptr;
    }
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_mfdoomed_zeena_NativeEngine_isReady(
    JNIEnv *, jclass
) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    return model && context ? JNI_TRUE : JNI_FALSE;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_mfdoomed_zeena_NativeEngine_unload(
    JNIEnv *, jclass
) {
    std::lock_guard<std::mutex> lock(engine_mutex);
    release_model();
}
