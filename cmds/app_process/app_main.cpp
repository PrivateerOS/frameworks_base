/*
 * Main entry of app process.
 *
 * Starts the interpreted runtime, then starts up the application.
 *
 */

#define LOG_TAG "appproc"

#include <binder/IPCThreadState.h>
#include <binder/ProcessState.h>
#include <utils/Log.h>
#include <cutils/process_name.h>
#include <cutils/memory.h>
#include <android_runtime/AndroidRuntime.h>

#include <stdio.h>
#include <unistd.h>

//#if defined(PROFILING)
#include <sys/stat.h>
#include <sys/types.h>
#include <fcntl.h>
#include <signal.h>
#include <errno.h>
#include <string.h>
#include <stdlib.h>

#include <pthread.h>

#include <private/android_filesystem_config.h>
//#endif



namespace android {
//#if defined(PROFILING)
// Below struct should match with definitions in dlmalloc_profile.cc(bionic/libc/bionic)
extern "C" {
struct malloc_latency_ {
   unsigned long secs;
   unsigned long nano_secs;
};
typedef struct malloc_latency_ malloc_latency;

extern unsigned long long dlmalloc_released_memory();
extern malloc_latency dlmalloc_total_latency();
extern size_t get_mparams(int);
extern int dlmallopt(int param_number, int value);
extern struct mallinfo dlmallinfo();

// Malloc_statistic_thread dedicated thread to dump malloc_statistics. 
void CreateDlmallocStatisticThread();
static void* thread_start_func(void* arg);
static int pipe_fd[2];
static pthread_t malloc_statistic_thread;

extern void initializeMallocFreeStruct();

struct DlMallocVariance {
    int max_count; // Maximum count for a size reached.
    int cur_count; // Current count, i.e free would decrememt this but not max_count.
};

struct  DlMallocFreePattern {
    DlMallocVariance malloc_pat[512];
};

typedef struct DlMallocFreePattern  DlMallocFreePattern;
typedef struct DlMallocVariance DlMallocVariance;
extern DlMallocFreePattern* dlmalloc_get_size_pattern();

void sig_handler(int sig_no);
void setup_profile_signal_handler();
void dump_mallinfo();

static struct mallinfo mallinfo_at_fork;
static malloc_latency latency_at_fork;

static unsigned long long memory_yield_to_os_at_fork;
void dlmalloc_profile_setup();

struct malloc_intern_params {
    int trim_threshold;
    int granularity;
    int mmap_threshold;
};
typedef struct malloc_intern_params malloc_intern_params;
int malloc_dir_setup() ;
int read_dlmalloc_params(malloc_intern_params* params) ;

long elapseMillisTimeSinceAppMain();

}
static struct timeval gAppMainInitTime;

#define M_TRIM_THRESHOLD   -1  // deafult  2*1024*1024   any   (MAX_SIZE_T disables)
#define M_GRANULARITY      -2  // default page size   any power of 2 >= page size
#define M_MMAP_THRESHOLD   -3  // defualt 256*1024   any   (or 0 if no MMAP support)

#define MALLOC_PROFILE_DIR  "/data/data/malloc_profile"
// Note: data in file should be in one line seprated by comma(,) with max char 256.
//       on 32 bit machine(4GB Virtual address)no of chars per parmeter <=10.
// (M_TRIM_THRESHOLD, M_GRANULARITY,M_MMAP_THRESHOLD): ex (1048576,8192,32768)
//                                                         (1MB, 8K, 32K).
// TODO(Gajen): make it configurable. 
#define MALLOC_PROFILE_FILE_NAME "/data/data/malloc_profile/malloc_param"

//TODO(Gajen): make it configurable through "adb shell setprop" to get process nice name.
//             For chromium browser it would be tricky.
static const char *process_names[] = { 
                                         "com.android.browser",
                                         "com.android.chrome",
                                         "com.android.chrome:sandboxed_process",
                                         "com.android.chrome:sandboxed_process0",
                                         "com.android.chrome:sandboxed_process1",
                                         "com.android.chrome:sandboxed_process2",
                                         "com.android.chrome:sandboxed_process3",
                                         "com.android.chrome:sandboxed_process4",
                                         "system_server"
                                       };
                                       

int malloc_dir_setup() {
    char dir_name[256];
   
    struct stat sb;
    // delete if dir already exists.
    if ( !stat(MALLOC_PROFILE_DIR, &sb) ) {
      if( remove(MALLOC_PROFILE_DIR) ) {
        LOGE("MemoryAnalysis:Error:rmdir:: Cannot remove dir %s, ERRONO %s", MALLOC_PROFILE_DIR, strerror(errno));
        return 0;
      }
    }

    if (mkdir(MALLOC_PROFILE_DIR, 0777)) {
        LOGE("MemoryAnalysis:Error:mkdir:: Cannot create dir %s, ERRNO, %s", MALLOC_PROFILE_DIR, strerror(errno));
        return 0;
      }
    if (chown(MALLOC_PROFILE_DIR, AID_APP, AID_APP)) {
        LOGE("MemoryAnalysis:Error:Chown:: Cannot Change permissions on Dir %s, ERRONO, %s", MALLOC_PROFILE_DIR, strerror(errno));
        return 0;
    }
      // chrome addition
     //TODO: through Error/Warnings when Android SDK version changes or chrome porcesses name get
     //      changed, below code needs to be chaged.
     // Note: Though this can be created when actual chrome process is created but renderer processes
     //       are being destroyed and re-spwaned which fails malloc_profiling dumping form same 
     //       nice name process but with different PID, hence create in parent process.
     for(int i = 0; i < sizeof(process_names)/sizeof(process_names[0]); ++i) {
         memset(dir_name, '\0', 256);
         sprintf(dir_name, "%s/", MALLOC_PROFILE_DIR);
         sprintf(dir_name+strlen(dir_name), "%s", process_names[i]);
    
         if (mkdir(dir_name, 0777) ) {
            LOGE("MemoryAnalysis:Error;mkdir:: Cannot create dir %s, ERRNO, %s", dir_name, strerror(errno));
            return 0;
         }
         if (chown(dir_name, AID_APP, AID_APP) ) {
             LOGE("MemoryAnalysis:Error:chown:: on dir %s, ERRNO, %s", dir_name, strerror(errno));
             return 0;
         }
      }
 return 1;

} 

int read_dlmalloc_params(malloc_intern_params* params_value)
{
    struct stat sb;
    int fd, index, param;
    char buf[256];
    char sub_buf[32];
    char* sub_str;
    char* next_str;

    //TODO: check for regular file.
    if (stat(MALLOC_PROFILE_FILE_NAME, &sb) < 0) goto format_error;

    fd = open(MALLOC_PROFILE_FILE_NAME, O_RDONLY);
    if (fd < 0) goto format_error;
    memset(buf, '\0', 256);
    if (read(fd, buf, 256) < 0) goto format_error;

    memset(sub_buf, '\0', 32);
    sub_str = strchr(buf, ',');
    if (!sub_str) goto format_error;
    index = sub_str-buf;
    strncpy(sub_buf, buf, index);
    param = atoi(sub_buf);

    params_value->trim_threshold = param;
    LOGE("MemoryAnalysis: TRIM_THRESHOLD %d", param);

    index = 0;
    param =0;
    next_str = sub_str+1;
    memset(sub_buf, '\0', 32);
    sub_str = strchr(next_str, ',');
    if (!sub_str) goto format_error;
    index = sub_str - next_str;
    strncpy(sub_buf, next_str, index);
    param = atoi(sub_buf);
    params_value->granularity= param;
    LOGE("MemoryAnalysis: Granularity %d", param);

    param = atoi(sub_str+1);
    params_value->mmap_threshold= param;
    LOGE("MemoryAnalysis: MMAP-THRESHOLD %d", param);

    return 1;

format_error:
       LOGE("MemoryAnalysis: file /data/data/malloc_profile/malloc_param, deosn't exist OR invalid format");
       return 0;
}

long elapseMillisTimeSinceAppMain()
{
    struct timeval tv;
    gettimeofday(&tv, NULL);
    return  (  (tv.tv_sec * 1000LL + (tv.tv_usec/1000)) - ( gAppMainInitTime.tv_sec * 1000LL + ( gAppMainInitTime.tv_usec/1000 )) );
}

/* A dedicated thread per process to dump mallinfo and other statistics to avoid deadlock in dlmalloc's routines. */
/* Accessing dlmalloc routines in signal handler may cause deadlock if lock is being held by process and singal 
/* handler tries to access the dlmalloc mutex.
/* TODO: checkout the feasibilty of having this thread creation on demand when signal is sent to dump the statistics. 
*/
static void* thread_start_func(void* args) {
   int retval = -1;
   fd_set rdfds;
   FD_ZERO(&rdfds);
   FD_SET(pipe_fd[0], &rdfds);

   LOGE("MemoryAnalysis::Inside thread start function\n");
    // waiting for dump message from main thread.

     while(1){
 
       LOGE("MemoryAnalysis:: Waiting for message on pipe \n");
       retval = select(pipe_fd[0]+1, &rdfds, NULL, NULL, NULL);
       if(retval < 0) {
          LOGE("\n MemoryAnalysis:: Error: Select error on pipe");
       } else if(retval) {
           char msg[1];
           if(read(pipe_fd[0], msg, 1)) {
              LOGE("\n MemoryAnalysis:: Success: Malloc_statistic_thread receive message code(1)");
              dump_mallinfo();
            } else {
              LOGE("\n MemoryAnalysis:: Error: Read erro from pipe, hence no dumping of malloc Statistics.");
            }
       }
       FD_ZERO(&rdfds);
       FD_SET(pipe_fd[0], &rdfds);
    }
  return NULL;
}

void CreateDlmallocStatisticThread() {
 if( pthread_create(&malloc_statistic_thread, NULL, thread_start_func, NULL) ) {
       LOGE("MemoryAnalysis: Error: Couldn't create malloc_statistic_Thread");
       return;
 }
 
}

/**
*  This intended to be called when a new process is forked by Zygote,
*  resets all dlmalloc profiling statistics(latency/size allocation/memory
*  yield to OS, except the mallinfo which cannot be reset, hence records it
*  for dumping.
*/
void dlmalloc_profile_setup()
{
 __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Dlmalloc stat reset just after fork of process:: %s\n", get_process_name());

    mallinfo_at_fork = mallinfo();
    latency_at_fork = dlmalloc_total_latency();
    memory_yield_to_os_at_fork = dlmalloc_released_memory();
    // Wipe out other statistics.
    initializeMallocFreeStruct();
    //TODO:
    //dlmalloc_reset_latency();
    //TODO:
    //dlmalloc_reset_released_memory();

   // Check Zygote spwaned bootup time. Currently in emulator com.android.mms is the last boot up process launched by system-server.
   if(!strcmp(get_process_name(), "com.android.mms") )
   {
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Time elapsed from Zygote->com.android.mms:: %ld\n", elapseMillisTimeSinceAppMain());
   }
   if(!strcmp(get_process_name(), "com.android.launcher") )
   {
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Time elapsed from Zygote->com.android.launcher:: %ld\n", elapseMillisTimeSinceAppMain());
   }

    // Set dlmalloc's mallopt.
 
   // Register Handler for android browser, system_server, chrome browser process but not NO Renderer process.

   const char* process_name = get_process_name();
   if(!strcmp(process_name, "com.android.browser") || !strcmp(process_name, "com.android.chrome") || !strcmp(process_name, "system_server")
      || !strncmp(process_name, "com.android.chrome", strlen("com.android.chrome")))
    {
       malloc_intern_params params;
       // Set Signalhandler only for browser process. 
       setup_profile_signal_handler();
       if (read_dlmalloc_params(&params)) {
         dlmallopt(M_TRIM_THRESHOLD, params.trim_threshold);
         dlmallopt(M_GRANULARITY, params.granularity);
         dlmallopt(M_MMAP_THRESHOLD, params.mmap_threshold);
       }
       // Make sure the values are set.
       LOGE("MemoryAnalysis  DlMalloc Internal parameters:");
       __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "DlMalloc- TRIM_THRESHOLD: %lu \n", get_mparams(M_TRIM_THRESHOLD));
       __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "DlMalloc- GRANULARITY: %lu \n", get_mparams(M_GRANULARITY));
       __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "DlMalloc- M_MMAP_THRESHOLD: %lu \n", get_mparams(M_MMAP_THRESHOLD));
     
     // Spawn mallinfo thread per process to avoid Deadlock on calling dlmallinfo(), which also try to access lock.
     // Deadlock prevention: Dumping mallinfo in signal handler sometime casues Deadlock, when some thread holds lock of
     // dlmalloc's malloc_stats's lock. 
     CreateDlmallocStatisticThread();

    }

// Zygote is not able to delete the dir hence calling here too.
   if(!strcmp(process_name, "system_server")) {
       malloc_dir_setup(); 
   }

}
#define NANOSECS_IN_ONE_MILLISEC 1000000
#define MILLISECS_IN_ONE_SEC     1000

void dump_mallinfo()
{
   static bool malloc_intern_flag = false;
   static int  fd = -1;
   static char file_name[256];
   char malloc_stats[256];
   memset(malloc_stats, '\0', 256);
   struct mallinfo info = mallinfo();

    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", " TRIM_THRESHOLD: %lu \n", get_mparams(M_TRIM_THRESHOLD));
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", " GRANULARITY: %lu \n", get_mparams(M_GRANULARITY));
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", " M_MMAP_THRESHOLD: %lu \n", get_mparams(M_MMAP_THRESHOLD));

    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "mallinfo at process FORK");
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Heap Size: %lu", mallinfo_at_fork.arena + mallinfo_at_fork.hblkhd);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Max allocated space: %lu", mallinfo_at_fork.usmblks);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Brk Heap Size: %lu", mallinfo_at_fork.arena);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "MMap Heap Size: %lu", mallinfo_at_fork.hblkhd);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Allocated Heap Size: %lu", mallinfo_at_fork.uordblks);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Free Size: %lu", mallinfo_at_fork.fordblks);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Releaseable Size: %lu \n", mallinfo_at_fork.keepcost);
    // Dump total releaseable memory.
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Total Memory yield to OS: %llu \n", memory_yield_to_os_at_fork);
    // Dump dlmalloc latency.
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "dlmalloc_total_latency: secs: %lu  nano_secs: %lu", latency_at_fork.secs, latency_at_fork.nano_secs);
    //__android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis------------------------------------------");
    LOGE("MemoryAnalysis------------------------------------------");

    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Current mallinfo");
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Heap Size: %lu", info.arena + info.hblkhd);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Max allocated space: %lu", info.usmblks);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Brk Heap Size: %lu", info.arena);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "MMap Heap Size: %lu", info.hblkhd);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Allocated Heap Size: %lu", info.uordblks);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Free Size: %lu", info.fordblks);
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Releaseable Size: %lu \n", info.keepcost);
    // Dump total releaseable memory.
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "Total Memory yield to OS: %llu \n", dlmalloc_released_memory());
    // Dump dlmalloc latency.
    __android_log_print(ANDROID_LOG_ERROR, "MemoryAnalysis", "dlmalloc_total_latency: secs: %lu  nano_secs: %lu", dlmalloc_total_latency().secs, dlmalloc_total_latency().nano_secs);
  
    // -------------------- Malloc stats file dump ---------------------------------
    // Dump info in CSV(comma seperated values) file fromat for OpenOffice Bar graph
    // representation, each dump would add 4 comma separated values as below.
    // max_allocated_space, total_heap_size, total_yield_memory,malloc_latency
    // malloc_latency is in milli seconds, rest are in Killo bytes.
    //
    // File Name format: Info is dumped into file name with "trimsize_pagesize_mmapsize.stat"
    //                   with current values under MALLOC_PROFILE_DIR 
    //
    if (malloc_intern_flag == false) {
      const char* process_name = get_process_name();
      char process_dir_name[256];
      memset(process_dir_name, '\0', 256);
      sprintf(process_dir_name, "%s/", MALLOC_PROFILE_DIR);
      sprintf(process_dir_name+strlen(process_dir_name), "%s", process_name);
    

        memset(file_name, '\0', 256);
        sprintf(file_name, "%s/", process_dir_name);
        sprintf(file_name+strlen(file_name), "%dm_%dk_%dk.csv",get_mparams(M_TRIM_THRESHOLD)/(1024*1024), get_mparams(M_GRANULARITY)/1024, get_mparams(M_MMAP_THRESHOLD)/1024);
        LOGE("MemoryAnalysis: file name %s:", file_name);

       struct stat sb;
       if (stat(MALLOC_PROFILE_DIR, &sb) < 0) {
          LOGE("MemoryAnalysis: Stat failed on DIR :%s", MALLOC_PROFILE_DIR);
          return;
       }

       //NOTE: Chrome's renderer process may have same nice name but different PIDs, so let them append into file.
       //TODO: For chromium's renderes file is being opened in appned mode, hence stale data of previous profiling
       //      would be added, This needs to be taken care when very 1st renderer is created, just delete satle data.
       //      So before profiling user needs to manually clean up all data under MALLOC_PROFILE_DIR.
       if( strcmp(process_name, "com.android.chrome")
           && !strncmp(process_name, "com.android.chrome", strlen("com.android.chrome")) ) {
           fd = open(file_name, O_CREAT|O_APPEND|O_RDWR, S_IRWXG|S_IRWXU);
           if (fd < 0) {
             LOGE("MemoryAnalysis: Open failed on file: %s, ERRONO: %s", file_name, strerror(errno) );
             return;
           }
       } else {
           // IF file exist delete it for fresh data.
           if ( !stat(file_name, &sb) ) {
             if(unlink(file_name)) {
                LOGE("MemoryAnalysis: Error: cannot delete file: %s, ERRONO: %s", file_name, strerror(errno) );
             }
           }

           fd = open(file_name, O_CREAT|O_RDWR);
           if (fd < 0) {
             LOGE("MemoryAnalysis: Open failed on file: %s, ERRONO: %s", file_name, strerror(errno) );
             return;
           }
       }
       //(TODO) Zgygote needs to delete this file , so change ownership.

       char column_names[128];
       memset(column_names, '\0', 128);

       sprintf(column_names, "%s%s,%s,%s,%s,%s\n", "Process:", get_process_name(), "Max-heap(KB)", "heap-size(KB)", "Relased-memory(KB)", "malloc-latency(Milli-Secs)");
       sprintf(malloc_stats, " ,%lu,%lu,%llu,%lu\n", info.usmblks/(1024), (info.arena + info.hblkhd)/(1024), dlmalloc_released_memory()/(1024),
                                                  ((dlmalloc_total_latency().secs *MILLISECS_IN_ONE_SEC)+ ((dlmalloc_total_latency().nano_secs)/NANOSECS_IN_ONE_MILLISEC)) );
       if (write(fd, column_names, strlen(column_names)) < 0) {
          LOGE("MemoryAnalysis: write failed on file: %s, ERRONO: %s", file_name, strerror(errno) );
          return;
       }else {
          if (write(fd, malloc_stats, strlen(malloc_stats)) < 0) {
             LOGE("MemoryAnalysis: write failed on file: %s, ERRONO: %s", file_name, strerror(errno) );
             return;
          }
       }

       LOGE("MemoryAnalysis: 1st malloc stat %s:", malloc_stats);

       malloc_intern_flag = true;
       return;
    }

    if (fd >= 0 ) {
       sprintf(malloc_stats, " ,%lu,%lu,%llu,%lu\n", info.usmblks/(1024), (info.arena + info.hblkhd)/(1024), dlmalloc_released_memory()/(1024),
                                                  ((dlmalloc_total_latency().secs *MILLISECS_IN_ONE_SEC)+ ((dlmalloc_total_latency().nano_secs)/NANOSECS_IN_ONE_MILLISEC)) );
       
        // TODO: what if some writes get failed, data interpretation may go for toss..
        //       Lets delete the file created so far, so that profiler collector may get a hint.
        if (write(fd, malloc_stats, strlen(malloc_stats)) < 0) {
           unlink(file_name);
           fd = -1;
        }
    }
    return;
}

void sig_handler(int sig_no)
{
  static unsigned int dump_counts = 0;
  if( SIGPROF == sig_no) {
    //send message to pipe.
    write(pipe_fd[1], "1", 1);
    LOGE("MemoryAnalysis::Success: (0xDEADBEAF)(%u): Received SIGPROF Signal", ++dump_counts);
  }
}

void setup_profile_signal_handler()
{

    // Set common signal handling.
    // TODO: All signals SIG_USR1/USR2 are occupied in android(dalvik/debugger..etc) so, SIGPROF is used, though this signal is also
    //       being used in CPU profiling of webkit's V8 but we expect both to be mutually exclusive.
    //       Can we use other linux signals(real-time signals).
    struct sigaction act;
    memset(&act, '\0', sizeof(act));
    act.sa_handler = &sig_handler;
    if(sigaction(SIGPROF, &act, 0) < 0) {
      LOGE("MemoryAnalysis::ERROR: could not set MOT_PROFILE signal");
    }

  //open pipe to pass SIGPROF signal received message to malloc_statistics_thread to dump statistics.
  if( pipe2(pipe_fd, O_NONBLOCK | O_CLOEXEC) ) {
      LOGE("MemoryAnalysis::ERROR: could not Open pipe2()");
  }
}
//#endif


void app_usage()
{
    fprintf(stderr,
        "Usage: app_process [java-options] cmd-dir start-class-name [options]\n");
}

class AppRuntime : public AndroidRuntime
{
public:
    AppRuntime()
        : mParentDir(NULL)
        , mClassName(NULL)
        , mClass(NULL)
        , mArgC(0)
        , mArgV(NULL)
    {
    }

#if 0
    // this appears to be unused
    const char* getParentDir() const
    {
        return mParentDir;
    }
#endif

    const char* getClassName() const
    {
        return mClassName;
    }

    virtual void onVmCreated(JNIEnv* env)
    {
        if (mClassName == NULL) {
            return; // Zygote. Nothing to do here.
        }

        /*
         * This is a little awkward because the JNI FindClass call uses the
         * class loader associated with the native method we're executing in.
         * If called in onStarted (from RuntimeInit.finishInit because we're
         * launching "am", for example), FindClass would see that we're calling
         * from a boot class' native method, and so wouldn't look for the class
         * we're trying to look up in CLASSPATH. Unfortunately it needs to,
         * because the "am" classes are not boot classes.
         *
         * The easiest fix is to call FindClass here, early on before we start
         * executing boot class Java code and thereby deny ourselves access to
         * non-boot classes.
         */
        char* slashClassName = toSlashClassName(mClassName);
        mClass = env->FindClass(slashClassName);
        if (mClass == NULL) {
            ALOGE("ERROR: could not find class '%s'\n", mClassName);
        }
        free(slashClassName);

        mClass = reinterpret_cast<jclass>(env->NewGlobalRef(mClass));
    }

    virtual void onStarted()
    {
        sp<ProcessState> proc = ProcessState::self();
        ALOGV("App process: starting thread pool.\n");
        proc->startThreadPool();

        AndroidRuntime* ar = AndroidRuntime::getRuntime();
        ar->callMain(mClassName, mClass, mArgC, mArgV);

        IPCThreadState::self()->stopProcess();
    }

    virtual void onZygoteInit()
    {
        sp<ProcessState> proc = ProcessState::self();
        ALOGV("App process: starting thread pool.\n");
        proc->startThreadPool();
//#if defined(PROFILING)
        dlmalloc_profile_setup();
//#endif
    }

    virtual void onExit(int code)
    {
        if (mClassName == NULL) {
            // if zygote
            IPCThreadState::self()->stopProcess();
        }

        AndroidRuntime::onExit(code);
    }


    const char* mParentDir;
    const char* mClassName;
    jclass mClass;
    int mArgC;
    const char* const* mArgV;
};

}

using namespace android;

/*
 * sets argv0 to as much of newArgv0 as will fit
 */
static void setArgv0(const char *argv0, const char *newArgv0)
{
    strlcpy(const_cast<char *>(argv0), newArgv0, strlen(argv0));
}

int main(int argc, const char* const argv[])
{
    // These are global variables in ProcessState.cpp
    mArgC = argc;
    mArgV = argv;

    mArgLen = 0;
    for (int i=0; i<argc; i++) {
        mArgLen += strlen(argv[i]) + 1;
    }
    mArgLen--;

    AppRuntime runtime;
    const char* argv0 = argv[0];

    // Process command line arguments
    // ignore argv[0]
    argc--;
    argv++;

    // Everything up to '--' or first non '-' arg goes to the vm

    int i = runtime.addVmArguments(argc, argv);

    // Parse runtime arguments.  Stop at first unrecognized option.
    bool zygote = false;
    bool startSystemServer = false;
    bool application = false;
    const char* parentDir = NULL;
    const char* niceName = NULL;
    const char* className = NULL;
    while (i < argc) {
        const char* arg = argv[i++];
        if (!parentDir) {
            parentDir = arg;
        } else if (strcmp(arg, "--zygote") == 0) {
            zygote = true;
            niceName = "zygote";
        } else if (strcmp(arg, "--start-system-server") == 0) {
            startSystemServer = true;
        } else if (strcmp(arg, "--application") == 0) {
            application = true;
        } else if (strncmp(arg, "--nice-name=", 12) == 0) {
            niceName = arg + 12;
        } else {
            className = arg;
            break;
        }
    }

    if (niceName && *niceName) {
        setArgv0(argv0, niceName);
        set_process_name(niceName);
    }

    runtime.mParentDir = parentDir;

    if (zygote) {
//#if defined(PROFILING)
        // Mark the zygote time. 
        gettimeofday(&gAppMainInitTime, NULL);
        malloc_dir_setup();
        //setup_profile_signal_handler();
//#endif

        runtime.start("com.android.internal.os.ZygoteInit",
                startSystemServer ? "start-system-server" : "");
    } else if (className) {
        // Remainder of args get passed to startup class main()
        runtime.mClassName = className;
        runtime.mArgC = argc - i;
        runtime.mArgV = argv + i;
        runtime.start("com.android.internal.os.RuntimeInit",
                application ? "application" : "tool");
    } else {
        fprintf(stderr, "Error: no class name or --zygote supplied.\n");
        app_usage();
        LOG_ALWAYS_FATAL("app_process: no class name or --zygote supplied.");
        return 10;
    }
}
