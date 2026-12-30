#include <jni.h>
#include <stdint.h>
#include <string.h>
#include "tinyasr.h"
#define API(name) Java_local_tinyvoice_Voice_##name
JNIEXPORT jlong JNICALL API(load)(JNIEnv *e,jclass c,jstring path,jstring vad){
 const char *a=(*e)->GetStringUTFChars(e,path,0), *v=(*e)->GetStringUTFChars(e,vad,0);
 char err[512]={0};
 tinyasr_models *m=tinyasr_load_file(a,v,err,sizeof err);
 (*e)->ReleaseStringUTFChars(e,path,a);
 (*e)->ReleaseStringUTFChars(e,vad,v);
 if(!m) (*e)->ThrowNew(e,(*e)->FindClass(e,"java/lang/IllegalStateException"),err);
 else tinyasr_set_threads(m,2);
 return (jlong)m;
}
JNIEXPORT jlong JNICALL API(begin)(JNIEnv *e,jclass c,jlong m,jstring language){
 const char *l=(*e)->GetStringUTFChars(e,language,0);
 char err[512]={0};
 tinyasr_session *s=tinyasr_session_new((void*)m,l,NULL,4,0,err,sizeof err);
 (*e)->ReleaseStringUTFChars(e,language,l);
 if(!s) (*e)->ThrowNew(e,(*e)->FindClass(e,"java/lang/IllegalStateException"),err);
 return (jlong)s;
}
JNIEXPORT jbyteArray JNICALL API(feed)(JNIEnv *e,jclass c,jlong s,jshortArray data,jint n){
 jshort raw[2048];
 float f[2048];
 if(n<0 || n>2048) return NULL;
 if(n) {
  (*e)->GetShortArrayRegion(e,data,0,n,raw);
  if((*e)->ExceptionCheck(e)) return NULL;
  for(int i=0;i<n;i++) f[i]=raw[i]/32768.f;
 }
 const char *p=n?tinyasr_session_push((void*)s,f,n):tinyasr_session_finish((void*)s);
 if(!p) return NULL;
 jsize len=strlen(p);
 jbyteArray out=(*e)->NewByteArray(e,len);
 if(out) (*e)->SetByteArrayRegion(e,out,0,len,(const jbyte*)p);
 return out;
}
JNIEXPORT void JNICALL API(closeSession)(JNIEnv *e,jclass c,jlong s){tinyasr_session_free((void*)s);}
JNIEXPORT void JNICALL API(unload)(JNIEnv *e,jclass c,jlong m){tinyasr_free((void*)m);}
