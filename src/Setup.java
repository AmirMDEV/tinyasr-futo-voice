package local.tinyvoice;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.net.Uri;
import static android.Manifest.permission.RECORD_AUDIO;

public class Setup extends Activity {
    Button mic, enable;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout box;
    void line(String s,int size,int color){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(14),0,dp(9));box.addView(t);
    }
    Button button(View.OnClickListener click){
        Button b=new Button(this);b.setAllCaps(false);b.setOnClickListener(click);
        box.addView(b,-1,dp(60));return b;
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xff10252d);
        box=new LinearLayout(this);box.setOrientation(1);
        box.setPadding(dp(24),dp(48),dp(24),dp(48));scroll.addView(box);
        line("TinyASR Voice",30,0xff76edca);
        line("Offline dictation for FUTO Keyboard",18,-1);
        line("English   /   日本語   /   简体中文   /   繁體中文",15,0xffb6d2d7);
        mic=button(v->{
            if(checkSelfPermission(RECORD_AUDIO)!=0 && (!getPreferences(0).getBoolean("asked",false)||shouldShowRequestPermissionRationale(RECORD_AUDIO))){
                getPreferences(0).edit().putBoolean("asked",true).apply();
                requestPermissions(new String[]{RECORD_AUDIO},1);
            } else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
        });
        enable=button(v->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        line("3   Open FUTO Keyboard settings",19,-1);
        line("Under Voice Input, choose External engine and select TinyASR Voice. Keep FUTO as your default keyboard.",16,0xffc7dde1);
        line("Tap FUTO’s microphone, choose a language and tap Record. Tap Insert to send the text or Cancel to discard it.",16,0xffc7dde1);
        line("Models are included. Audio stays in memory. This app has no internet permission.",14,0xff76edca);
        setContentView(scroll);
    }
    public void onResume(){
        super.onResume();
        mic.setText(checkSelfPermission(RECORD_AUDIO)==0?"✓   Microphone allowed":"1   Allow microphone");
        boolean ok=false;
        for(InputMethodInfo i:getSystemService(InputMethodManager.class).getEnabledInputMethodList()) if(getPackageName().equals(i.getPackageName()))ok=true;
        enable.setText(ok?"✓   TinyASR enabled":"2   Enable TinyASR Voice in Android");
    }
}
