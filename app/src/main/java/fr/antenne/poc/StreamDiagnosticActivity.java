package fr.antenne.poc;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.DecoderCounters;
import androidx.media3.ui.PlayerView;

@androidx.media3.common.util.UnstableApi
public final class StreamDiagnosticActivity extends Activity {
    private static final String TAG="AntenneLive";
    private static final String PREF="stream_checks";
    private static final String LOCAL="http://localhost:18765/live.m3u8";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private ExoPlayer player;
    private PlayerView view;
    private TextView report;
    private Button start;
    private MediaItem item;
    private boolean lab,needsDrm,keys,frame,live;
    private String label;
    private long started,firstFrame,playingSince,playingTotal;
    private int interruptions,initialFrames;
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(player==null)return;
            long now=SystemClock.elapsedRealtime();
            if(!frame&&now-started>=30000){finish("ÉCHEC · aucune image en 30 s");return;}
            if(frame&&now-started-firstFrame>=StreamCheck.OBSERVATION_MS){
                int height=player.getVideoSize().height;
                boolean pass=StreamCheck.passed(player.isCurrentMediaItemLive()&&live,playingMs(now),
                    frameCount(),needsDrm,keys,height,lab);
                finish(pass?"OK · direct stable":"NON VALIDÉ · critères non atteints");return;
            }
            report.setText(metrics(now));handler.postDelayed(this,500);
        }
    };
    static Intent lab(Context context){return new Intent(context,StreamDiagnosticActivity.class);}
    static Intent channel(Context context,Source source){
        if(!source.playable())throw new IllegalArgumentException();
        return new Intent(context,StreamDiagnosticActivity.class).putExtra("channel",source.label())
            .putExtra("manifest",source.manifest()).putExtra("license",source.license());
    }
    static String last(Context context,String channel){
        return context.getSharedPreferences(PREF,MODE_PRIVATE).getString(channel,"");
    }
    static void invalidate(Context context,String channel){
        context.getSharedPreferences(PREF,MODE_PRIVATE).edit().remove(channel).apply();
    }
    @Override public void onCreate(Bundle bundle){
        super.onCreate(bundle);
        label=getIntent().getStringExtra("channel");
        lab=label==null;
        if(lab){
            label="Mire Full HD";
            item=new MediaItem.Builder().setUri(LOCAL).setMimeType(MimeTypes.APPLICATION_M3U8).build();
        }else{
            Source source=new Source(label,getIntent().getStringExtra("manifest"),
                getIntent().getStringExtra("license"),true);
            if(!source.playable()){finish();return;}
            needsDrm=source.license()!=null&&!source.license().trim().isEmpty();
            item=MediaItems.authorized(source);
        }
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24),dp(12),dp(24),dp(12));root.setBackgroundColor(0xff11151b);
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("Retour");back.setOnClickListener(v->finish());bar.addView(back);
        TextView title=text(label+" · Diagnostic direct",20,0xffdfbe82);
        title.setPadding(dp(12),0,dp(8),0);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        start=new Button(this);start.setText("Tester 45 s");start.setOnClickListener(v->begin());bar.addView(start);
        root.addView(bar);
        root.addView(text(lab?"Démarrer scripts/live-lab.py sur le Mac · mire sans son":
            "Source autorisée configurée · vérifier le direct et la stabilité",13,0xffcbd1d9));
        LinearLayout body=new LinearLayout(this);body.setGravity(Gravity.CENTER_VERTICAL);
        view=new PlayerView(this);view.setUseController(false);view.setFocusable(false);
        body.addView(view,new LinearLayout.LayoutParams(0,-1,3));
        report=text("Prêt pour le test.",16,0xffffffff);report.setPadding(dp(20),0,0,0);
        body.addView(report,new LinearLayout.LayoutParams(0,-2,2));
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);start.requestFocus();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;
    }
    private void begin(){
        release();started=SystemClock.elapsedRealtime();firstFrame=-1;playingSince=-1;
        playingTotal=0;interruptions=0;initialFrames=0;keys=false;frame=false;live=false;
        start.setEnabled(false);report.setText("Connexion…");
        if(!lab)invalidate(this,label);
        try{
            ExoPlayer active=new ExoPlayer.Builder(this).build();player=active;view.setPlayer(active);
            if(lab)active.setVolume(0f);
            active.addAnalyticsListener(new AnalyticsListener(){
                @Override public void onDrmKeysLoaded(EventTime time){if(player==active)keys=true;}
            });
            active.addListener(new Player.Listener(){
                @Override public void onRenderedFirstFrame(){
                    if(player!=active||frame)return;
                    long now=SystemClock.elapsedRealtime();frame=true;firstFrame=now-started;
                    initialFrames=renderedFrames();live=active.isCurrentMediaItemLive();
                    if(active.isPlaying())playingSince=now;
                }
                @Override public void onIsPlayingChanged(boolean playing){
                    if(player!=active||!frame)return;
                    long now=SystemClock.elapsedRealtime();
                    if(playing){if(playingSince<0)playingSince=now;}
                    else if(playingSince>=0){playingTotal+=now-playingSince;playingSince=-1;}
                }
                @Override public void onPlaybackStateChanged(int state){
                    if(player!=active)return;
                    if(frame&&state==Player.STATE_BUFFERING)interruptions++;
                    if(state==Player.STATE_ENDED)finish("NON VALIDÉ · le flux s'est terminé");
                }
                @Override public void onPlayerError(PlaybackException error){
                    if(player==active)finish("ÉCHEC · "+error.getErrorCodeName());
                }
            });
            active.setMediaItem(item);active.prepare();active.play();handler.post(tick);
        }catch(RuntimeException e){finish("ÉCHEC · initialisation du lecteur");}
    }
    private long playingMs(long now){return playingTotal+(playingSince>=0?now-playingSince:0);}
    private int renderedFrames(){
        if(player==null)return 0;
        DecoderCounters counters=player.getVideoDecoderCounters();
        if(counters==null)return 0;
        counters.ensureUpdated();return counters.renderedOutputBufferCount;
    }
    private int frameCount(){return Math.max(0,renderedFrames()-initialFrames);}
    private String metrics(long now){
        if(player==null)return "";
        long remaining=frame?Math.max(0,StreamCheck.OBSERVATION_MS-(now-started-firstFrame)):StreamCheck.OBSERVATION_MS;
        long offset=player.getCurrentLiveOffset();
        return "Première image : "+(frame?firstFrame+" ms":"—")+
            "\nDirect : "+(player.isCurrentMediaItemLive()?"oui":"non / inconnu")+
            "\nRésolution : "+player.getVideoSize().width+" × "+player.getVideoSize().height+
            "\nLecture active : "+playingMs(now)/1000+" s / 45 s"+
            "\nImages rendues : "+frameCount()+" · interruptions : "+interruptions+
            "\nRetard direct : "+(offset==C.TIME_UNSET?"inconnu":offset+" ms")+
            "\nWidevine : "+(needsDrm?(keys?"clés reçues":"clés non observées"):"non requis")+
            "\nTemps restant : "+((remaining+999)/1000)+" s";
    }
    private void finish(String result){
        String details=metrics(SystemClock.elapsedRealtime());
        report.setText(result+"\n\n"+details);
        if(!lab)getSharedPreferences(PREF,MODE_PRIVATE).edit().putString(label,result).apply();
        Log.i(TAG,(lab?"Mire Full HD":label)+" · "+result+" | "+details.replace('\n','|'));
        release();start.setEnabled(true);start.requestFocus();
    }
    private void release(){
        handler.removeCallbacksAndMessages(null);
        if(player!=null){ExoPlayer old=player;player=null;view.setPlayer(null);old.release();}
    }
    @Override protected void onStop(){release();if(start!=null)start.setEnabled(true);super.onStop();}
    @Override protected void onDestroy(){release();super.onDestroy();}
}
