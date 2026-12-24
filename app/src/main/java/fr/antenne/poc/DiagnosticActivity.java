package fr.antenne.poc;

import android.app.Activity;
import android.graphics.Color;
import android.media.MediaDrm;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

/** Repeatable decoder/transport checks with a synthetic silent VOD fixture; not a broadcaster. */
@androidx.media3.common.util.UnstableApi
public final class DiagnosticActivity extends Activity {
    private static final String TAG="AntenneLab";
    private static final String LOCAL="asset:///lab-v1/";
    private static final String ONLINE="https://raw.githubusercontent.com/formationrossignol/smarttv/main/app/src/main/assets/lab-v1/";
    private final String[] names={"HLS local","DASH local","HLS HTTPS","DASH HTTPS"};
    private final String[] paths={LOCAL+"master.m3u8",LOCAL+"manifest.mpd",ONLINE+"master.m3u8",ONLINE+"manifest.mpd"};
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final String[] results=new String[4];
    private PlayerView view;
    private ExoPlayer player;
    private TextView report, state;
    private Button start;
    private Runnable timeout;
    private int index;
    private long started, firstFrame;
    private boolean running;
    private String drm;

    @Override public void onCreate(Bundle bundle){
        super.onCreate(bundle);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24),dp(10),dp(24),dp(12));
        root.setBackgroundColor(0xff11151b);
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("Retour");back.setOnClickListener(v->finish());
        bar.addView(back);
        TextView title=label("Diagnostic vidéo · Mire sans son",20,0xffdfbe82);
        title.setPadding(dp(14),0,dp(8),0);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        start=new Button(this);start.setText("Lancer les 4 tests");start.setOnClickListener(v->runTests());bar.addView(start);
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        state=label("HLS et DASH, local puis HTTPS · aucun programme TV",13,0xffd0d5df);
        root.addView(state);
        LinearLayout body=new LinearLayout(this);
        body.setGravity(Gravity.CENTER_VERTICAL);
        view=new PlayerView(this);
        view.setUseController(false);view.setFocusable(false);
        view.setBackgroundColor(Color.BLACK);
        body.addView(view,new LinearLayout.LayoutParams(0,-1,3));
        report=label("",15,Color.WHITE);
        report.setPadding(dp(20),0,0,0);
        body.addView(report,new LinearLayout.LayoutParams(0,-2,2));
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        drm=widevine();
        for(int i=0;i<results.length;i++)results[i]="À tester";
        updateReport();start.requestFocus();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView label(String text,int size,int color){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);return v;
    }
    private String widevine(){
        try{
            if(!MediaDrm.isCryptoSchemeSupported(C.WIDEVINE_UUID))return "non déclaré";
            MediaDrm md=new MediaDrm(C.WIDEVINE_UUID);
            try{return md.getPropertyString("securityLevel");}finally{md.close();}
        }catch(Exception e){return "indéterminé";}
    }
    private void runTests(){
        release();
        for(int i=0;i<results.length;i++)results[i]="En attente";
        index=0;running=true;start.setEnabled(false);
        Log.i(TAG,"START sdk="+Build.VERSION.SDK_INT+" widevine="+drm);
        runNext();
    }
    private void runNext(){
        if(!running||isFinishing()||isDestroyed())return;
        if(index==names.length){
            running=false;state.setText("Terminé · ces tests ne valident pas les chaînes TNT ni une licence DRM.");
            start.setEnabled(true);start.requestFocus();Log.i(TAG,"END "+String.join(" | ",results));return;
        }
        final int current=index;
        results[current]="En cours";updateReport();
        state.setText("Lecture de la mire · "+names[current]);
        firstFrame=-1;started=SystemClock.elapsedRealtime();
        try{
            ExoPlayer active=new ExoPlayer.Builder(this).build();
            player=active;view.setPlayer(active);
            active.setVolume(0f);
            active.addListener(new Player.Listener(){
                @Override public void onRenderedFirstFrame(){
                    if(player==active&&firstFrame<0)firstFrame=SystemClock.elapsedRealtime()-started;
                }
                @Override public void onPlaybackStateChanged(int state){
                    if(player!=active||state!=Player.STATE_ENDED)return;
                    VideoSize size=active.getVideoSize();
                    boolean complete=firstFrame>=0&&size.width>0&&size.height>0&&active.getCurrentPosition()>=5000;
                    finishCase(current,complete?"OK · "+firstFrame+" ms · "+size.width+"×"+size.height:"ÉCHEC · lecture incomplète");
                }
                @Override public void onPlayerError(PlaybackException error){
                    if(player==active)finishCase(current,"ÉCHEC · "+error.getErrorCodeName());
                }
            });
            active.setMediaItem(new MediaItem.Builder().setUri(paths[current])
                .setMimeType(current%2==0?MimeTypes.APPLICATION_M3U8:MimeTypes.APPLICATION_MPD).build());
            timeout=()->{if(player==active)finishCase(current,"ÉCHEC · délai dépassé (25 s)");};
            handler.postDelayed(timeout,25000);
            active.prepare();active.play();
        }catch(RuntimeException error){finishCase(current,"ÉCHEC · initialisation lecteur");}
    }
    private void finishCase(int current,String result){
        if(!running||current!=index)return;
        results[current]=result;Log.i(TAG,names[current]+": "+result);
        release();updateReport();index++;
        handler.postDelayed(this::runNext,300);
    }
    private void updateReport(){
        StringBuilder b=new StringBuilder("Android API "+Build.VERSION.SDK_INT+"\nWidevine déclaré : "+drm+"\n\n");
        for(int i=0;i<results.length;i++)b.append(names[i]).append("\n").append(results[i]).append("\n\n");
        report.setText(b.toString().trim());
    }
    private void release(){
        if(timeout!=null){handler.removeCallbacks(timeout);timeout=null;}
        if(player!=null){ExoPlayer old=player;player=null;view.setPlayer(null);old.release();}
    }
    @Override protected void onStop(){
        running=false;handler.removeCallbacksAndMessages(null);release();
        if(start!=null){start.setEnabled(true);state.setText("Test arrêté · relancer pour reprendre.");}
        super.onStop();
    }
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);release();super.onDestroy();}
}
