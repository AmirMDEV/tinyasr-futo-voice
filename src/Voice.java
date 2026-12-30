package local.tinyvoice;
import android.inputmethodservice.InputMethodService;
import android.view.*;
import android.view.inputmethod.*;
import android.media.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import java.util.concurrent.*;
import java.io.*;
import java.util.zip.GZIPInputStream;
import org.json.*;
import static android.Manifest.permission.RECORD_AUDIO;

public class Voice extends InputMethodService {
    static { System.loadLibrary("voice"); }
    static native long load(String path,String vad);
    static native long begin(long model,String lang);
    static native byte[] feed(long session,short[] pcm,int n);
    static native void closeSession(long session);
    static native void unload(long model);
    static final String[] codes={"en","ja","zh-Hans","zh-Hant"};
    static final String[] names={"EN","日本語","简体","繁體"};
    static final String[] files={"en-ru-uk.tzf","ja.tzf","zh.tzf","zh.tzf"};
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Handler ui=new Handler(Looper.getMainLooper());
    long model;
    String loaded;
    int selected;
    volatile int generation;
    volatile boolean finishing;
    boolean active;
    TextView preview;
    Button main;
    Button[] tabs=new Button[4];
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout row(LinearLayout parent){
        LinearLayout l=new LinearLayout(this);
        parent.addView(l,-1,dp(54));return l;
    }
    Button button(LinearLayout row,String title,View.OnClickListener action){
        Button b=new Button(this);
        b.setAllCaps(false);b.setText(title);b.setTextSize(15);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(0,0,0,0);
        b.setOnClickListener(action);
        row.addView(b,new LinearLayout.LayoutParams(0,-1,1));return b;
    }
    public boolean onEvaluateFullscreenMode(){return false;}
    public View onCreateInputView(){
        selected=getSharedPreferences("prefs",0).getInt("lang",0);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(1);root.setBackgroundColor(0xff10252d);
        root.setPadding(dp(10),dp(6),dp(10),dp(10));
        LinearLayout langs=row(root);
        for(int i=0;i<4;i++){
            final int choice=i;
            tabs[i]=button(langs,names[i],v->{
                selected=choice;
                getSharedPreferences("prefs",0).edit().putInt("lang",choice).apply();
                idle("Tap Record to speak");
            });
        }
        preview=new TextView(this);preview.setTextSize(18);preview.setTextColor(0xffe6f7fa);
        preview.setGravity(Gravity.CENTER);preview.setMaxLines(3);
        preview.setEllipsize(android.text.TextUtils.TruncateAt.START);
        root.addView(preview,-1,dp(86));
        LinearLayout actions=row(root);
        button(actions,"Cancel",v->{reset();back();}).setTextColor(0xffffffff);
        main=button(actions,"Record",v->toggle());
        main.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff76edca));
        main.setTextColor(0xff10252d);
        idle("Tap Record to speak");
        return root;
    }
    void back(){
        if(!switchToPreviousInputMethod())getSystemService(InputMethodManager.class).showInputMethodPicker();
    }
    void idle(String message){
        active=false;main.setEnabled(true);main.setText("Record");preview.setText(message);
        for(int i=0;i<4;i++){
            tabs[i].setEnabled(true);
            tabs[i].setTextColor(i==selected?0xff76edca:0xfff0f7fa);
            tabs[i].setBackgroundTintList(android.content.res.ColorStateList.valueOf(i==selected?0xff24534f:0xff20363f));
        }
    }
    void reset(){generation++;if(main!=null)idle("Tap Record to speak");}
    public void onStartInput(EditorInfo info,boolean restart){super.onStartInput(info,restart);reset();}
    public void onFinishInputView(boolean end){reset();super.onFinishInputView(end);}
    public void onFinishInput(){reset();super.onFinishInput();}
    public void onWindowHidden(){reset();super.onWindowHidden();}
    public void onDestroy(){
        reset();worker.execute(()->{if(model!=0)unload(model);});worker.shutdown();super.onDestroy();
    }
    void toggle(){
        if(active){finishing=true;main.setEnabled(false);main.setText("Finishing…");return;}
        if(checkSelfPermission(RECORD_AUDIO)!=0){
            startActivity(new Intent(this,Setup.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;
        }
        active=true;finishing=false;
        int id=++generation, choice=selected;
        for(Button b:tabs)b.setEnabled(false);
        main.setEnabled(false);main.setText("Loading…");preview.setText("Preparing "+names[choice]+"…");
        worker.execute(()->listen(id,choice));
    }
    String extract(String name)throws IOException{
        File dst=new File(getNoBackupFilesDir(),"v1-"+name);
        if(!dst.isFile()){
            File tmp=new File(dst+".tmp");
            try(InputStream in=new GZIPInputStream(getAssets().open(name+".gz"),65536);
                OutputStream out=new FileOutputStream(tmp)){
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))!=-1)out.write(buf,0,n);
            }
            if(!tmp.renameTo(dst))throw new IOException("Unable to save model");
        }
        return dst.getAbsolutePath();
    }
    static void append(StringBuilder text,JSONArray words)throws JSONException{
        if(words==null)return;
        for(int i=0;i<words.length();i++){
            JSONObject w=words.getJSONObject(i);
            if(text.length()>0&&!w.optBoolean("join"))text.append(' ');
            text.append(w.getString("text"));
        }
    }
    void post(int id,Runnable job){ui.post(()->{if(id==generation)job.run();});}
    void listen(int id,int choice){
        AudioRecord mic=null;long session=0;
        try{
            if(!files[choice].equals(loaded)){
                if(model!=0)unload(model);
                loaded=null;model=0;
                model=load(extract(files[choice]),extract("silero_vad.onnx"));
                loaded=files[choice];
            }
            if(id!=generation)return;
            session=begin(model,codes[choice]);
            int channel=AudioFormat.CHANNEL_IN_MONO, format=AudioFormat.ENCODING_PCM_16BIT;
            mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,channel,format,
                Math.max(64000,AudioRecord.getMinBufferSize(16000,channel,format)*2));
            if(id!=generation)return;
            mic.startRecording();
            if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException("Microphone unavailable");
            post(id,()->{main.setEnabled(true);main.setText("Insert");preview.setText("Listening…");});
            short[] pcm=new short[1600];
            StringBuilder committed=new StringBuilder();
            while(id==generation){
                boolean end=finishing;
                int n=end?0:mic.read(pcm,0,pcm.length);
                if(!end&&n<=0)throw new IOException("Microphone interrupted");
                if(end)mic.stop();
                byte[] bytes=feed(session,pcm,n);
                if(bytes==null)throw new IOException("Recognition failed");
                JSONArray events=new JSONArray(new String(bytes,"UTF-8"));
                StringBuilder display=null;
                for(int i=0;i<events.length();i++){
                    JSONObject event=events.getJSONObject(i);
                    String type=event.getString("type");
                    if(type.equals("commit")||type.equals("replace")){
                        if(type.equals("replace"))committed.setLength(0);
                        append(committed,event.getJSONArray("words"));display=committed;
                    }else if(type.equals("partial")){
                        display=new StringBuilder(committed);
                        append(display,event.optJSONArray("open"));append(display,event.optJSONArray("tail"));
                    }
                }
                if(end){
                    String result=committed.toString().trim();
                    post(id,()->{
                        if(result.isEmpty()){idle("No speech detected. Try again.");return;}
                        InputConnection ic=getCurrentInputConnection();
                        if(ic!=null&&ic.commitText(result,1)){reset();back();}
                        else idle("Could not insert text. Reopen the field.");
                    });
                    return;
                }
                if(display!=null){
                    String text=display.toString();
                    post(id,()->preview.setText(text.isEmpty()?"Listening…":text));
                }
            }
        }catch(Exception e){
            post(id,()->idle("Check microphone access and storage. "+e.getMessage()));
        }finally{
            if(mic!=null)mic.release();
            if(session!=0)closeSession(session);
        }
    }
}
