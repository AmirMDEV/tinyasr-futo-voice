const fs=require("fs"),z=require("zlib");
const mod=new WebAssembly.Module(fs.readFileSync("tinyasr/web/tinyasr.wasm"));
for(const [lang,file] of Object.entries({en:'en-ru-uk',ja:'ja','zh-Hans':'zh','zh-Hant':'zh'})){
 const x=new WebAssembly.Instance(mod,{env:{now:()=>performance.now()/1000}}).exports;
 function put(b){let p=x.tinyasr_alloc(b.length);new Uint8Array(x.memory.buffer,p,b.length).set(b);return p}
 function str(p){let b=Buffer.from(x.memory.buffer);return b.toString("utf8",p,b.indexOf(0,p))}
 const read=f=>z.gunzipSync(fs.readFileSync("assets/"+f+".gz"));
 let a=read(file+".tzf"),v=read("silero_vad.onnx"),err=x.tinyasr_alloc(512);
 let m=x.tinyasr_load(put(a),a.length,put(v),v.length,err,512);
 if(!m)throw Error(str(err));
 let s=x.tinyasr_session_new(m,put(Buffer.from(lang+"\0")),0,4,0,err,512);
 if(!s) throw Error(str(err));
 let b=fs.readFileSync((lang=='en'?'hello':lang.slice(0,2))+'.wav');b=b.subarray(b.indexOf('data')+8);
 let f=Float32Array.from(new Int16Array(b.buffer,b.byteOffset,b.length/2),i=>i/32768);
 let p=put(new Uint8Array(f.buffer));
 let events=[];
 for(let i=0;i<f.length;i+=1600)events.push(...JSON.parse(str(x.tinyasr_session_push(s,p+4*i,Math.min(f.length-i,1600)))));
 events.push(...JSON.parse(str(x.tinyasr_session_finish(s))));
 console.log(lang,events.filter(e=>e.type=='commit').flatMap(e=>e.words.map(w=>(w.join?'':' ')+w.text)).join(''));
 x.tinyasr_session_free(s);x.tinyasr_free(m);
}

