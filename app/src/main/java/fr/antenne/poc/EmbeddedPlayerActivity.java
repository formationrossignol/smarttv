package fr.antenne.poc;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;

/** Standard YouTube player, visible controls/ads/branding unchanged. No stream extraction. */
public final class EmbeddedPlayerActivity extends Activity {
    private WebView web;
    private LinearLayout root;
    private TextView status;
    private Button retry;
    private String currentVideo;
    private int generation;
    private final java.util.concurrent.ExecutorService network=java.util.concurrent.Executors.newSingleThreadExecutor();

    @android.annotation.SuppressLint("SetJavaScriptEnabled") // Official player requires JS; no native bridge.
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(20),dp(8),dp(20),dp(12));
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("Retour");back.setOnClickListener(v->finish());
        bar.addView(back);
        status=new TextView(this);status.setText("France 24 · Lecteur officiel YouTube");
        status.setTextColor(0xffdfbe82);status.setTextSize(17);status.setPadding(dp(16),0,dp(12),0);
        bar.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        Button external=new Button(this);external.setText("Ouvrir YouTube");
        external.setOnClickListener(v->external(OfficialPlayer.CHANNEL));
        bar.addView(external);
        retry=new Button(this);retry.setText("Réessayer");retry.setOnClickListener(v->load());
        bar.addView(retry);
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);
        back.requestFocus();
        try{
            web=new WebView(this);
            web.setBackgroundColor(Color.BLACK);
            web.setFocusable(true);
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setDomStorageEnabled(true);
            web.getSettings().setAllowFileAccess(false);
            web.getSettings().setAllowContentAccess(false);
            web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            web.getSettings().setMediaPlaybackRequiresUserGesture(true);
            web.setWebViewClient(new WebViewClient(){
                @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
                    if(!r.isForMainFrame())return false;
                    Uri url=r.getUrl();
                    if("https".equals(url.getScheme())&&"www.youtube.com".equals(url.getHost())
                        &&currentVideo!=null&&("/embed/"+currentVideo).equals(url.getPath()))return false;
                    if(r.hasGesture()&&"https".equals(url.getScheme()))external(url.toString());
                    return true;
                }
                @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
                    if(r.isForMainFrame())status.setText("Lecteur indisponible · ouvrir YouTube");
                }
                @Override public void onReceivedHttpError(WebView w,WebResourceRequest r,WebResourceResponse e){
                    if(r.isForMainFrame())status.setText("Lecteur HTTP "+e.getStatusCode()+" · ouvrir YouTube");
                }
            });
            root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
            load();
        }catch(RuntimeException e){
            status.setText("WebView indisponible · ouvrir YouTube");
        }
    }
    private void load(){
        if(web==null)return;
        if(network.isShutdown())return;
        int request=++generation;
        currentVideo=null;
        web.stopLoading();
        web.loadUrl("about:blank");
        status.setText("Recherche du direct officiel…");
        retry.setEnabled(false);
        network.execute(()->{
            String id=OfficialPlayer.resolveLive();
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()||web==null||request!=generation)return;
                retry.setEnabled(true);
                if(id==null){
                    status.setText("Direct non résolu · ouvrir YouTube");
                    return;
                }
                currentVideo=id;
                status.setText("France 24 · Lecteur officiel YouTube");
                web.loadUrl(OfficialPlayer.embedUrl(id),Collections.singletonMap("Referer","https://"+getPackageName()));
            });
        });
    }
    private void external(String url){
        if(!Source.https(url))return;
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
            finish();
        }catch(android.content.ActivityNotFoundException|SecurityException e){
            Toast.makeText(this,"Aucune application compatible pour ouvrir ce lien",Toast.LENGTH_LONG).show();
        }
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    @Override protected void onStop(){
        super.onStop();
        // Never allow embedded playback in the background. Returning starts a fresh session.
        release();
        finish();
    }
    @Override protected void onDestroy(){++generation;network.shutdownNow();release();super.onDestroy();}
    private void release(){
        if(web==null)return;
        WebView old=web;web=null;
        old.stopLoading();old.onPause();root.removeView(old);old.destroy();
    }
}
