package fr.antenne.poc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.widget.ProgressBar;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.animation.DecelerateInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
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

public final class MainActivity extends Activity {
    private static final int BACK = Color.rgb(12,13,15);
    private static final int PANEL = Color.rgb(22,24,26);
    private static final int INK = Color.rgb(244,241,234);
    private static final int MUTED = Color.rgb(165,169,173);
    private static final int GOLD = Color.rgb(197,164,109);
    private static final int LINE = Color.rgb(47,48,50);
    private static final int RAIL = Color.rgb(16,17,19);
    private static final String CLEAR = "https://storage.googleapis.com/wvmedia/clear/h264/tears/tears.mpd";
    private static final String DRM = "https://storage.googleapis.com/wvmedia/cenc/h264/tears/tears.mpd";
    private static final String LICENSE = "https://proxy.uat.widevine.com/proxy?video_id=2015_tears&provider=widevine_test";
    private final java.util.List<ChannelCatalog.Channel> catalog = ChannelCatalog.ALL;
    private final Source[] channels = new Source[catalog.size()];
    private ExoPlayer player;
    private PlayerView playerView;
    private TextView title, status, metrics, placeholder, caption, mode, heroChannel;
    private Typeface uiRegular, uiBold, brandBold, editorialBold;
    private static final int BRAND_CYAN=0xff76dcf5;
    private View idleArt, header, lower, labPanel, guidePanel;
    private ImageView artworkImage;
    private TextView guideDetails;
    private ProgressBar guideProgress;
    private ProgrammeGuide guide;
    private final java.util.Map<Integer,String[]> logoCatalog = new java.util.HashMap<>();
    private final java.util.Map<Integer,Bitmap> offlineLogos = new java.util.HashMap<>();
    private boolean demoGuide = true;
    private String currentArtwork;
    private final java.util.concurrent.ExecutorService network = java.util.concurrent.Executors.newFixedThreadPool(3);
    private final android.os.Handler tickHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final android.util.LruCache<String, Bitmap> images = new android.util.LruCache<String, Bitmap>(12*1024*1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };
    private final Runnable guideTick = new Runnable() {
        @Override public void run() {
            if (player == null && !isDestroyed()) preview(focusedIndex);
            tickHandler.postDelayed(this, 30000);
        }
    };
    private final int[] accents = {0xff5d92ff,0xffff6e73,0xff3ab7ff,0xffad81ed,0xff56ce87,0xffedb45a,
        0xffff884e,0xff8e9de9,0xffe26dc6,0xff55cce0,0xff9d8aff,0xff8dda66,0xff75a9ff,
        0xffec6c70,0xff3cb8dc,0xffffd168,0xff73c5b7,0xffaa8dec,0xff7d9de5,0xff678cff,
        0xffff7e70,0xffdfa558,0xffc97cdb,0xff51b6e0,0xff66bd87,0xff5d9de5,0xffda9971};
    private int accent(int i) { return accents[i % accents.length]; }
    private FrameLayout stage;
    private LinearLayout.LayoutParams stageNormal;
    private Button fullscreen, sourceSettings, directTab, guideTab, watchButton;
    private int focusedIndex;
    private HorizontalScrollView channelScroll;
    private final java.util.ArrayList<Button> channelButtons = new java.util.ArrayList<>();
    private boolean labOpen, full;
    private long started;
    private boolean rendered;
    private int interruptions;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        uiRegular=getResources().getFont(R.font.manrope_regular);
        uiBold=getResources().getFont(R.font.manrope_bold);
        brandBold=getResources().getFont(R.font.space_grotesk_bold);
        editorialBold=getResources().getFont(R.font.playfair_bold);
        FrameLayout screen=new FrameLayout(this);
        screen.setBackgroundColor(BACK);
        FrameLayout artwork=new FrameLayout(this);
        idleArt=artwork;
        artworkImage=new ImageView(this);
        artworkImage.setImageResource(R.drawable.evening_alps);
        artworkImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        artworkImage.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        artwork.addView(artworkImage,new FrameLayout.LayoutParams(-1,-1));
        View horizontalScrim=new View(this);
        horizontalScrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xe6090c11,0x50090c11,0x08090c11}));
        artwork.addView(horizontalScrim,new FrameLayout.LayoutParams(-1,-1));
        View verticalScrim=new View(this);
        verticalScrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xb8090c11,0x08090c11,0xd8090c11,0xff090c11}));
        artwork.addView(verticalScrim,new FrameLayout.LayoutParams(-1,-1));
        screen.addView(artwork,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.TRANSPARENT);
        root.setPadding(dp(36), dp(12), dp(36), dp(14));
        screen.addView(root,new FrameLayout.LayoutParams(-1,-1));
        setContentView(screen);
        for (int i=0; i<catalog.size(); i++) channels[i] = new Source(catalog.get(i).name(), null, null, false);

        LinearLayout top = new LinearLayout(this);
        header = top;
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout identity=new LinearLayout(this);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        BrandMark mark=new BrandMark(this);
        LinearLayout.LayoutParams markParams=new LinearLayout.LayoutParams(dp(35),dp(35));
        markParams.rightMargin=dp(8);
        identity.addView(mark,markParams);
        TextView wordmark=text("Antenne.tv",32,INK);
        android.text.SpannableString brand=new android.text.SpannableString("Antenne.tv");
        brand.setSpan(new android.text.style.ForegroundColorSpan(BRAND_CYAN),7,10,0);
        wordmark.setText(brand);
        wordmark.setTypeface(brandBold);
        wordmark.setLetterSpacing(-0.055f);
        identity.addView(wordmark);
        top.addView(identity,new LinearLayout.LayoutParams(0,-2,1));
        mode = text("LABORATOIRE", 11, accent(0));
        mode.setLetterSpacing(.10f);
        mode.setPadding(0,0,dp(16),0);
        mode.setVisibility(View.GONE);
        top.addView(mode);
        LinearLayout navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(dp(4),dp(3),dp(4),dp(3));
        GradientDrawable navigationSurface = new GradientDrawable();
        navigationSurface.setColor(0xd91a222d);
        navigationSurface.setCornerRadius(dp(24));
        navigation.setBackground(navigationSurface);
        directTab = navButton("Direct", true, () -> channelButtons.get(focusedIndex).requestFocus());
        guideTab = navButton("Guide TV", false, this::showGuideOverview);
        navigation.addView(directTab,new LinearLayout.LayoutParams(dp(102),dp(40)));
        navigation.addView(guideTab,new LinearLayout.LayoutParams(dp(116),dp(40)));
        top.addView(navigation,new LinearLayout.LayoutParams(-2,-2));
        sourceSettings = navButton("Réglages",false,this::settingsMenu);
        sourceSettings.setText("");
        sourceSettings.setContentDescription("Réglages");
        sourceSettings.setCompoundDrawables(null,null,null,null);
        // Icon only: centred, using the same vector family.
        sourceSettings.setBackground(new SettingsSurface(getResources().getDisplayMetrics().density,false));
        sourceSettings.setOnFocusChangeListener((v,focused)->{
            sourceSettings.setBackground(new SettingsSurface(getResources().getDisplayMetrics().density,focused));
            sourceSettings.setScaleX(focused?1.04f:1f);sourceSettings.setScaleY(focused?1.04f:1f);
        });
        LinearLayout.LayoutParams settingsParams=new LinearLayout.LayoutParams(dp(46),dp(46));
        settingsParams.leftMargin=dp(12);
        top.addView(sourceSettings,settingsParams);
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(58)));

        stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.TRANSPARENT);
        stage.setClipToOutline(false);
        stage.setClipChildren(true);
        stage.setClipToPadding(true);
        stageNormal = new LinearLayout.LayoutParams(-1, 0, 1);
        stageNormal.topMargin = dp(8);
        root.addView(stage, stageNormal);
        playerView = new PlayerView(this);
        playerView.setUseController(false);
        playerView.setFocusable(false);
        stage.addView(playerView, new FrameLayout.LayoutParams(-1, -1));
        playerView.setVisibility(View.INVISIBLE);
        playerView.setShutterBackgroundColor(Color.TRANSPARENT);

        LinearLayout info = new LinearLayout(this);
        guidePanel = info;
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(0,dp(6),dp(8),dp(6));
        info.setBackgroundColor(Color.TRANSPARENT);
        info.setElevation(0);
        heroChannel=text("TF1",13,BRAND_CYAN);
        heroChannel.setTypeface(uiBold);
        heroChannel.setLetterSpacing(.08f);
        info.addView(heroChannel);
        placeholder = text("TF1", 36, INK);
        placeholder.setTypeface(editorialBold);
        placeholder.setMaxLines(2);
        info.addView(placeholder);
        guideDetails = text("", 13, 0xffc7d0dc);
        guideDetails.setMaxLines(2);
        info.addView(guideDetails);
        guideProgress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        guideProgress.setMax(100);
        guideProgress.setProgressBackgroundTintList(ColorStateList.valueOf(0x5593a0b0));
        LinearLayout.LayoutParams pg = new LinearLayout.LayoutParams(dp(310), dp(6));
        pg.topMargin=dp(10);
        info.addView(guideProgress,pg);
        watchButton = new Button(this);
        watchButton.setId(View.generateViewId());
        watchButton.setAllCaps(false);
        watchButton.setTextSize(14);
        watchButton.setTypeface(uiBold);
        watchButton.setGravity(Gravity.CENTER);
        watchButton.setPadding(dp(15),0,dp(15),0);
        watchButton.setStateListAnimator(null);
        watchButton.setOnClickListener(v -> selectChannel(focusedIndex));
        watchButton.setOnFocusChangeListener((v,f)->styleWatch(f));
        LinearLayout.LayoutParams watchParams=new LinearLayout.LayoutParams(-2,dp(40));
        watchParams.topMargin=dp(11);
        info.addView(watchButton,watchParams);
        styleWatch(false);
        FrameLayout.LayoutParams glassParams = new FrameLayout.LayoutParams(dp(450), -2, Gravity.BOTTOM | Gravity.START);
        glassParams.setMargins(dp(2),dp(8),dp(16),dp(14));
        stage.addView(info, glassParams);

        LinearLayout bottom = new LinearLayout(this);
        lower = bottom;
        bottom.setOrientation(LinearLayout.VERTICAL);
        root.addView(bottom, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout metadata = new LinearLayout(this);
        metadata.setGravity(Gravity.CENTER_VERTICAL);
        metadata.setPadding(0,dp(6),0,dp(5));
        LinearLayout now = new LinearLayout(this);
        now.setOrientation(LinearLayout.VERTICAL);
        title = text("Chaînes", 20, INK);
        title.setTypeface(uiBold);
        caption = text("25 chaînes de la TNT · 2 chaînes bonus", 12, MUTED);
        now.addView(title);
        now.addView(caption);
        metadata.addView(now, new LinearLayout.LayoutParams(0, -2, 1));
        status = text("Applications officielles", 13, GOLD);
        status.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        status.setMaxWidth(dp(230));
        metadata.addView(status);
        fullscreen = navButton("Plein écran", false, this::toggleFullscreen);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(148), dp(42));
        fp.leftMargin = dp(14);
        metadata.addView(fullscreen, fp);
        fullscreen.setEnabled(false);
        fullscreen.setVisibility(View.GONE);
        bottom.addView(metadata, new LinearLayout.LayoutParams(-1, -2));

        View rule = new View(this);
        rule.setBackgroundColor(0x28d9e3ed);
        bottom.addView(rule, new LinearLayout.LayoutParams(-1, dp(1)));

        channelScroll = new HorizontalScrollView(this);
        channelScroll.setHorizontalScrollBarEnabled(false);
        channelScroll.setFillViewport(false);
        channelScroll.setClipToPadding(false);
        LinearLayout rail = new LinearLayout(this);
        rail.setGravity(Gravity.CENTER_VERTICAL);
        rail.setClipChildren(false);
        rail.setClipToPadding(false);
        rail.setPadding(dp(4), dp(12), dp(6), dp(8));
        for (int i=0; i<catalog.size(); i++) {
            final int index = i;
            ChannelCatalog.Channel entry = catalog.get(i);
            Button tile = channelButton(entry.displayNumber(), entry.name(), accent(i), () -> selectChannel(index));
            tile.setOnLongClickListener(v -> { configure(index); return true; });
            tile.setOnFocusChangeListener((v, focused) -> {
                updateChannelFocus(tile, index, focused);
                if (focused) {
                    focusedIndex = index;
                    int left=tile.getLeft()-dp(8), right=tile.getRight()+dp(8);
                    int viewport=channelScroll.getWidth(), scroll=channelScroll.getScrollX();
                    if(viewport>0&&left<scroll)channelScroll.smoothScrollTo(Math.max(0,left),0);
                    else if(viewport>0&&right>scroll+viewport)channelScroll.smoothScrollTo(right-viewport,0);
                    if (player == null) preview(index);
                }
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(134), dp(90));
            cp.rightMargin = dp(12);
            rail.addView(tile, cp);
            channelButtons.add(tile);
            updateChannelFocus(tile, i, false);
        }
        channelScroll.addView(rail);
        bottom.addView(channelScroll, new LinearLayout.LayoutParams(-1, dp(114)));

        LinearLayout lab = new LinearLayout(this);
        labPanel = lab;
        lab.setOrientation(LinearLayout.VERTICAL);
        lab.setPadding(0, dp(10), 0, 0);
        LinearLayout tests = new LinearLayout(this);
        tests.setGravity(Gravity.CENTER_VERTICAL);
        Button clear = actionButton("DASH clair", () -> play(new Source("Démo DASH claire", CLEAR, null, true)));
        Button drm = actionButton("DASH Widevine", () -> play(new Source("Démo Widevine", DRM, LICENSE, true)));
        tests.addView(clear, new LinearLayout.LayoutParams(dp(154), dp(42)));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(170), dp(42));
        dl.leftMargin = dp(12);
        tests.addView(drm, dl);
        metrics = text("Première image —   |   Interruptions —   |   Résolution —", 12, MUTED);
        metrics.setPadding(dp(16), 0, 0, 0);
        tests.addView(metrics, new LinearLayout.LayoutParams(0, -2, 1));
        lab.addView(tests);
        bottom.addView(lab);
        lab.setVisibility(View.GONE);
        for (int i=0; i<channelButtons.size(); i++) {
            Button tile = channelButtons.get(i);
            if (i > 0) tile.setNextFocusLeftId(channelButtons.get(i-1).getId());
            if (i+1 < channelButtons.size()) tile.setNextFocusRightId(channelButtons.get(i+1).getId());
            tile.setNextFocusUpId(watchButton.getId());
        }
        directTab.setNextFocusRightId(guideTab.getId());
        guideTab.setNextFocusLeftId(directTab.getId());
        guideTab.setNextFocusRightId(sourceSettings.getId());
        sourceSettings.setNextFocusLeftId(guideTab.getId());
        directTab.setNextFocusDownId(watchButton.getId());
        guideTab.setNextFocusDownId(watchButton.getId());
        sourceSettings.setNextFocusDownId(watchButton.getId());
        watchButton.setNextFocusUpId(directTab.getId());
        watchButton.setNextFocusDownId(channelButtons.get(0).getId());
        loadLogoCatalog();
        refreshLogos();
        preview(0);
        channelButtons.get(0).requestFocus();
    }
    private void preview(int index) {
        ChannelCatalog.Channel c = catalog.get(index);
        int color=accent(index);
        mode.setTextColor(color);
        watchButton.setVisibility(View.VISIBLE);
        watchButton.setEnabled(true);
        watchButton.setText(channels[index].playable()?"Regarder":"Ouvrir "+c.service());
        watchButton.setNextFocusDownId(channelButtons.get(index).getId());
        setViewingFocus(false);
        styleWatch(watchButton.hasFocus());
        heroChannel.setVisibility(View.VISIBLE);
        heroChannel.setText(c.name()+"  ·  "+(channels[index].playable()?"Lecteur intégré":c.service()));
        heroChannel.setTextColor(color);
        title.setText("Chaînes");
        caption.setVisibility(View.GONE);
        status.setTextColor(0xffbac7d7);
        status.setText(catalog.size()+" chaînes");
        guidePanel.setBackgroundColor(Color.TRANSPARENT);
        guideProgress.setProgressTintList(ColorStateList.valueOf(color));
        long now=System.currentTimeMillis();
        ProgrammeGuide.Programme p=guide!=null?guide.current(c.name(),now):null;
        ProgrammeGuide.Programme next=guide!=null?guide.next(c.name(),now):null;
        guideDetails.setVisibility(View.VISIBLE);
        guideProgress.setVisibility(p!=null||demoGuide?View.VISIBLE:View.GONE);
        if(p!=null){
            placeholder.setText(p.title);
            String timing=clock(p.start)+" – "+clock(p.end)+" · "+p.progress(now)+" %";
            guideDetails.setText(timing+(next!=null?"  |  Ensuite : "+next.title:""));
            guideProgress.setProgress(p.progress(now),true);
            showArtwork(p.image);
            guideDetails.append(" · Aperçu illustratif");
        }else if(demoGuide){
            placeholder.setText("Horizons alpins");
            guideDetails.setText("DÉMONSTRATION · Programme fictif · 42 %");
            guideProgress.setProgress(42,true);
            showArtwork(null);
        }else{
            placeholder.setText(c.name());
            guideDetails.setText("Programme indisponible · Visuel d’ambiance");
            showArtwork(null);
        }
    }
    private String clock(long millis) {
        return java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.of("Europe/Paris"))
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }
    private GradientDrawable tintedGlass(int color,boolean focused,int radius) {
        int base=focused?0xff242e42:0xff171c24;
        int tint=blend(base,color,focused?.36f:.17f);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{tint,0xe8151921});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(focused?2:1),focused?color:blend(0xff303840,color,.26f));
        return d;
    }
    private int blend(int base,int color,float f) {
        return Color.rgb((int)(Color.red(base)*(1-f)+Color.red(color)*f),
                (int)(Color.green(base)*(1-f)+Color.green(color)*f),
                (int)(Color.blue(base)*(1-f)+Color.blue(color)*f));
    }
    private void updateChannelFocus(Button button,int index,boolean focused) {
        button.setBackground(new SoftSurface(blend(0xff171c24,accent(index),focused?.20f:.11f),accent(index),focused,getResources().getDisplayMetrics().density,14));
        button.animate().cancel();
        button.animate().scaleX(focused?1.045f:1f).scaleY(focused?1.045f:1f)
            .translationZ(focused?dp(8):0).setDuration(focused?170:130).start();
    }
    private void guideOptions() {
        new AlertDialog.Builder(this).setTitle("Guide TV · XMLTV")
            .setItems(new String[]{"XML TV Fr · source externe à confirmer", "Importer un autre guide autorisé (HTTPS)", "Aperçu de démonstration", "Masquer la démonstration", "Crédits des logos"},(d,w)->{
                if(w==0||w==1)configureGuide(w==0);
                else if(w==4)logoCredits();
                else {demoGuide=w==2; guide=null; refreshLogos();if(player==null)preview(focusedIndex);}
            }).setNegativeButton("Retour",null).show();
    }
    private void configureGuide(boolean suggested) {
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),0);
        EditText url=new EditText(this);url.setSingleLine(true);url.setHint("https://…/guide.xml.gz");
        if(suggested)url.setText("https://xmltvfr.fr/xmltv/xmltv_tnt.xml.gz");
        CheckBox allow=new CheckBox(this);
        allow.setText("Je suis autorisé à utiliser ce guide et ses images (logos, programmes).");
        form.addView(url);form.addView(allow);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Source du guide").setView(form)
            .setPositiveButton("Importer",null).setNegativeButton("Annuler",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String source=url.getText().toString().trim();
            if(!allow.isChecked()||!Source.https(source)){url.setError("HTTPS et autorisation requis");return;}
            d.dismiss();status.setText("Chargement du guide…");
            network.execute(()->{
                try {
                    ProgrammeGuide result=ProgrammeGuide.fetch(source);
                    runOnUiThread(()->{
                        if(isDestroyed())return;
                        guide=result;demoGuide=false;refreshLogos();if(player==null)preview(focusedIndex);
                    });
                }catch(Exception e){runOnUiThread(()->{if(!isDestroyed())status.setText("Guide inaccessible ou invalide");});}
            });
        }));
        d.show();
    }
    private void showArtwork(String url) {
        if(java.util.Objects.equals(currentArtwork,url))return;
        currentArtwork=url; artworkImage.setImageResource(R.drawable.evening_alps);
        if(url!=null)fetchImage(url,b->{
            if(java.util.Objects.equals(currentArtwork,url)){
                artworkImage.setImageBitmap(b);
                artworkImage.setAlpha(.4f);artworkImage.animate().alpha(1f).setDuration(220).start();
            }
        });
    }
    private void loadLogoCatalog() {
        try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(
                    getAssets().open("logo_catalog.tsv"),java.nio.charset.StandardCharsets.UTF_8))){
            String line;while((line=reader.readLine())!=null){
                String[] parts=line.split("\t",-1);
                if(parts.length==6&&Source.https(parts[2]))logoCatalog.put(Integer.parseInt(parts[0]),parts);
            }
        }catch(Exception ignored){}
    }
    private void logoCredits() {
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        java.util.ArrayList<String> links=new java.util.ArrayList<>();
        for(int i=0;i<catalog.size();i++){
            String[] entry=logoCatalog.get(i);
            if(entry==null)continue;
            labels.add(entry[1]+" — "+entry[4]+" · "+entry[3]);
            links.add(entry[5]);
        }
        new AlertDialog.Builder(this).setTitle("Logos · Wikimedia Commons")
            .setItems(labels.toArray(new String[0]),(d,w)->openUri(links.get(w)))
            .setNegativeButton("Retour",null).show();
    }
    private void refreshLogos() {
        for(int i=0;i<channelButtons.size();i++){
            final int index=i;
            Button tile=channelButtons.get(i);
            String[] source=logoCatalog.get(i);
            String url=guide==null?null:guide.logo(catalog.get(i).name());
            if(url==null&&source!=null)url=source[2];
            tile.setCompoundDrawables(null,null,null,null);
            tile.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
            tile.setTextSize(17);
            tile.setTag(url);
            if(url==null)continue;
            final String selected=url;
            final boolean bundled=source!=null&&source[2].equals(selected);
            if(bundled&&offlineLogos.containsKey(index)){
                displayLogo(tile,offlineLogos.get(index));
                continue;
            }
            if(bundled){
                network.execute(()->{
                    Bitmap bitmap=null;
                    try(java.io.InputStream in=getAssets().open("logos/"+index+".img")){
                        bitmap=BitmapFactory.decodeStream(in);
                    }catch(Exception ignored){}
                    final Bitmap local=bitmap;
                    runOnUiThread(()->{
                        if(isDestroyed()||!java.util.Objects.equals(tile.getTag(),selected))return;
                        if(local!=null){offlineLogos.put(index,local);displayLogo(tile,local);}
                        else fetchImage(selected,loaded->{if(java.util.Objects.equals(tile.getTag(),selected))displayLogo(tile,loaded);});
                    });
                });
            } else fetchImage(selected,loaded->{
                if(java.util.Objects.equals(tile.getTag(),selected))displayLogo(tile,loaded);
            });
        }
    }
    private void displayLogo(Button tile,Bitmap bitmap){
        LogoPlate logo=new LogoPlate(bitmap,dp(100),dp(40));
        tile.setGravity(Gravity.CENTER);
        tile.setTextSize(13);
        tile.setCompoundDrawables(null,logo,null,null);
        tile.setCompoundDrawablePadding(dp(2));
    }
    private void fetchImage(String url,java.util.function.Consumer<Bitmap> display) {
        Bitmap cached=images.get(url);if(cached!=null){display.accept(cached);return;}
        if(!Source.https(url))return;
        network.execute(()->{
            java.net.HttpURLConnection conn=null;
            try {
                conn=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();
                conn.setConnectTimeout(5000);conn.setReadTimeout(7000);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent","AntenneTV-POC/0.5 (https://github.com/formationrossignol/smarttv)");
                if(conn.getResponseCode()!=200)return;
                byte[] bytes;
                try(java.io.InputStream in=conn.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
                    byte[] buf=new byte[8192];int n,total=0;
                    while((n=in.read(buf))!=-1){total+=n;if(total>4*1024*1024)return;out.write(buf,0,n);}bytes=out.toByteArray();
                }
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
                if(opts.outWidth<=0||opts.outHeight<=0||opts.outWidth>16000||opts.outHeight>16000)return;
                opts.inJustDecodeBounds=false;opts.inSampleSize=Math.max(1,(int)Math.ceil(Math.max(opts.outWidth,opts.outHeight)/1280.0));
                Bitmap img=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
                if(img!=null){images.put(url,img);runOnUiThread(()->{if(!isDestroyed())display.accept(img);});}
            }catch(Exception ignored){}finally{if(conn!=null)conn.disconnect();}
        });
    }
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(uiRegular);
        t.setIncludeFontPadding(true);
        return t;
    }
    private GradientDrawable shape(int color, boolean focused, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(focused ? 2 : 1), focused ? GOLD : LINE);
        return d;
    }
    private void setViewingFocus(boolean playback) {
        if(watchButton==null||directTab==null||channelButtons.isEmpty()||fullscreen==null)return;
        int target=playback?fullscreen.getId():watchButton.getId();
        directTab.setNextFocusDownId(target);guideTab.setNextFocusDownId(target);sourceSettings.setNextFocusDownId(target);
        for(Button tile:channelButtons)tile.setNextFocusUpId(target);
        if(playback){fullscreen.setNextFocusUpId(directTab.getId());fullscreen.setNextFocusDownId(channelButtons.get(focusedIndex).getId());}
    }
    private void settingsMenu() {
        new AlertDialog.Builder(this).setTitle("Réglages")
            .setItems(new String[]{"Sources de "+catalog.get(focusedIndex).name(),"Configurer le guide TV",
                    labOpen?"Masquer le laboratoire":"Laboratoire de lecture","Crédits des logos"},(d,w)->{
                if(w==0)showProviderOptions(focusedIndex);
                else if(w==1)guideOptions();
                else if(w==2)toggleLab();
                else logoCredits();
            }).setNegativeButton("Retour",null).show();
    }
    private void showGuideOverview() {
        java.util.ArrayList<String> entries=new java.util.ArrayList<>();
        long now=System.currentTimeMillis();
        for(ChannelCatalog.Channel c:catalog){
            ProgrammeGuide.Programme p=guide==null?null:guide.current(c.name(),now);
            String line=c.name()+" — ";
            if(p!=null)line+=clock(p.start)+" · "+p.title;
            else line+="Programme non renseigné";
            entries.add(line);
        }
        new AlertDialog.Builder(this).setTitle("Guide TV · En cours")
            .setItems(entries.toArray(new String[0]),(d,w)->channelButtons.get(w).requestFocus())
            .setNeutralButton("Configurer",(d,w)->guideOptions()).setNegativeButton("Retour",null).show();
    }
    private Button navButton(String label, boolean active, Runnable action) {
        Button b=new Button(this);
        b.setId(View.generateViewId());b.setAllCaps(false);b.setText(label);
        b.setTextSize(13);b.setTypeface(uiBold);b.setGravity(Gravity.CENTER);b.setPadding(dp(12),0,dp(12),0);
        b.setStateListAnimator(null);b.setElevation(0);
        b.setOnClickListener(v->action.run());
        b.setOnFocusChangeListener((v,f)->styleNav(b,label,active,f));
        styleNav(b,label,active,false);
        return b;
    }
    private void styleNav(Button b,String label,boolean active,boolean focused) {
        GradientDrawable g=new GradientDrawable();
        g.setCornerRadius(dp(20));
        g.setColor(focused?0xffe6ebf4:active?0xff303a4b:Color.TRANSPARENT);
        if(focused)g.setStroke(dp(2),accent(focusedIndex));
        int ink=focused?0xff10151e:active?INK:MUTED;
        b.setBackground(g);b.setTextColor(ink);
        b.setCompoundDrawables(new UiIcon(label,ink,dp(15)),null,null,null);
        b.setCompoundDrawablePadding(dp(6));
        b.animate().scaleX(focused?1.025f:1f).scaleY(focused?1.025f:1f).setDuration(150).start();
    }
    private void styleWatch(boolean focused) {
        if(watchButton==null)return;
        GradientDrawable g=new GradientDrawable();
        g.setColor(focused?accent(focusedIndex):0xffedf1f8);
        g.setCornerRadius(dp(19));
        if(focused)g.setStroke(dp(2),0xfff9fbff);
        watchButton.setBackground(g);
        watchButton.setTextColor(0xff101722);
        watchButton.setCompoundDrawables(new UiIcon("Regarder",0xff101722,dp(16)),null,null,null);
        watchButton.setCompoundDrawablePadding(dp(7));
        watchButton.animate().scaleX(focused?1.045f:1f).scaleY(focused?1.045f:1f).setDuration(170).start();
    }
    private Button actionButton(String label, Runnable action) {
        Button b = new Button(this);
        b.setId(View.generateViewId());
        b.setAllCaps(false);
        b.setText(label);
        b.setTextSize(13);
        b.setTypeface(uiBold);
        b.setTextColor(INK);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), 0, dp(8), 0);
        applyFocus(b, RAIL, action);
        b.setCompoundDrawables(new UiIcon(label,INK,dp(17)),null,null,null);
        b.setCompoundDrawablePadding(dp(6));
        return b;
    }
    private Button channelButton(String number, String name, int color, Runnable action) {
        Button b = new Button(this);
        b.setId(View.generateViewId());
        b.setAllCaps(false);
        b.setText(name);
        b.setContentDescription("Chaîne " + number + " " + name);
        b.setTextSize(17);
        b.setSingleLine(false);
        b.setMaxLines(2);
        b.setTypeface(uiBold);
        b.setTextColor(INK);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(dp(10), 0, dp(10), 0);
        applyFocus(b, PANEL, action);
        return b;
    }
    private void applyFocus(Button b, int base, Runnable action) {
        b.setBackground(new SoftSurface(base,0xff5d92ff,false,getResources().getDisplayMetrics().density,11));
        b.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        b.setElevation(dp(3));
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> action.run());
        b.setOnFocusChangeListener((v, focused) -> updateFocus(b, base, focused));
    }
    private GradientDrawable glass(boolean focused, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                focused ? new int[]{Color.argb(235,68,61,49), Color.argb(220,31,29,25)}
                        : new int[]{Color.argb(210,44,47,51), Color.argb(220,20,22,25)});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(focused ? 2 : 1), focused ? GOLD : Color.argb(95,164,169,174));
        return d;
    }
    private void updateFocus(Button b, int base, boolean focused) {
        b.setBackground(new SoftSurface(base,0xff5d92ff,focused,getResources().getDisplayMetrics().density,11));
        b.animate().cancel();
        b.animate().scaleX(focused ? 1.045f : 1f).scaleY(focused ? 1.045f : 1f)
                .translationZ(focused ? dp(8) : 0)
                .setInterpolator(new DecelerateInterpolator(1.7f))
                .setDuration(focused ? 170 : 130).start();
    }
    private void toggleLab() {
        labOpen = !labOpen;
        labPanel.animate().cancel();
        if (labOpen) {
            mode.setVisibility(View.VISIBLE);
            labPanel.setAlpha(0f);
            labPanel.setTranslationY(dp(8));
            labPanel.setVisibility(View.VISIBLE);
            labPanel.animate().alpha(1f).translationY(0).setDuration(200).start();
        } else {
            mode.setVisibility(View.GONE);
            labPanel.animate().alpha(0f).translationY(dp(8)).setDuration(150)
                    .withEndAction(() -> { if (!labOpen) labPanel.setVisibility(View.GONE); }).start();
        }
    }
    private void toggleFullscreen() {
        if (!full && player == null) return;
        full = !full;
        header.setVisibility(full ? View.GONE : View.VISIBLE);
        lower.setVisibility(full ? View.GONE : View.VISIBLE);
        stageNormal.topMargin = full ? 0 : dp(8);
        stage.setLayoutParams(stageNormal);
        LinearLayout root = (LinearLayout) stage.getParent();
        root.setPadding(full ? 0 : dp(36), full ? 0 : dp(12), full ? 0 : dp(36), full ? 0 : dp(14));
        if (full) {
            stage.setFocusableInTouchMode(true);
            stage.requestFocus();
        } else {
            stage.setFocusable(false);
            fullscreen.requestFocus();
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (full && event.getAction() == KeyEvent.ACTION_DOWN
                && (event.getKeyCode() == KeyEvent.KEYCODE_BACK || event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER)) {
            toggleFullscreen();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
    private void showIdle() {
        playerView.setVisibility(View.INVISIBLE);
        guidePanel.animate().cancel();
        guidePanel.setAlpha(1f);
        guidePanel.setVisibility(View.VISIBLE);
        idleArt.animate().cancel();
        idleArt.setAlpha(1f);
        idleArt.setVisibility(View.VISIBLE);
    }
    private void selectChannel(int i) {
        focusedIndex = i;
        Source src = channels[i];
        if (src.playable()) { play(src); return; }
        stopPlayback();
        showIdle();
        fullscreen.setEnabled(false);
        fullscreen.setVisibility(View.GONE);
        preview(i);
        metrics.setText("Première image —   |   Interruptions —   |   Résolution —");
        ChannelCatalog.Channel c = catalog.get(i);
        if (!launchPackage(c.appPackage())) showProviderOptions(i);
    }
    private boolean launchPackage(String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        try {
            Intent intent = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            if (intent == null) return false;
            startActivity(intent);
            return true;
        } catch (android.content.ActivityNotFoundException | SecurityException ex) { return false; }
    }
    private boolean openUri(String uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
            return true;
        } catch (android.content.ActivityNotFoundException | SecurityException ex) { return false; }
    }
    private void showProviderOptions(int i) {
        ChannelCatalog.Channel c = catalog.get(i);
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        java.util.ArrayList<Runnable> actions = new java.util.ArrayList<>();
        if (!c.appPackage().isEmpty()) {
            labels.add("Ouvrir " + c.service());
            actions.add(() -> {
                if (!launchPackage(c.appPackage())) status.setText("Application non installée ou incompatible.");
            });
        }
        labels.add("Site officiel — " + c.service());
        actions.add(() -> {
            if (!openUri(c.website())) status.setText("Site inaccessible : installez un service compatible.");
        });
        if (!c.appPackage().isEmpty()) {
            labels.add("Voir " + c.service() + " sur Google Play");
            actions.add(() -> {
                if (!openUri("market://details?id=" + c.appPackage())) status.setText("Google Play indisponible.");
            });
        }
        if (c.molotovBasic()) {
            labels.add("Molotov — offre de base");
            actions.add(() -> {
                if (!launchPackage("tv.molotov.app") && !openUri("market://details?id=tv.molotov.app"))
                    status.setText("Appli Molotov non disponible.");
            });
        }
        labels.add("Configurer un flux autorisé");
        actions.add(() -> configure(i));
        new AlertDialog.Builder(this).setTitle(c.name())
            .setItems(labels.toArray(new String[0]), (d,w) -> actions.get(w).run())
            .setNegativeButton("Retour", null).show();
    }
    private void configure(int i) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText manifest = new EditText(this);
        manifest.setSingleLine(true); manifest.setHint("Manifeste HTTPS HLS ou DASH");
        EditText license = new EditText(this);
        license.setSingleLine(true); license.setHint("Licence Widevine HTTPS (facultative)");
        CheckBox confirm = new CheckBox(this);
        confirm.setText("Le fournisseur autorise cette source dans un lecteur tiers.");
        form.addView(manifest); form.addView(license); form.addView(confirm);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Source autorisée • " + channels[i].label())
            .setView(form).setPositiveButton("Tester", null).setNegativeButton("Annuler", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Source source = new Source(channels[i].label(), manifest.getText().toString().trim(),
                    license.getText().toString().trim(), confirm.isChecked());
            if (!source.playable()) {
                status.setText("Source refusée : HTTPS et autorisation confirmée requis.");
                manifest.setError("Source HTTPS et confirmation requises");
                return;
            }
            channels[i] = source;
            dialog.dismiss();
            play(source);
        }));
        dialog.show();
    }
    private void play(Source s) {
        if (!s.playable()) return;
        showArtwork(null);
        stopPlayback();
        started = SystemClock.elapsedRealtime();
        interruptions = 0;
        rendered = false;
        firstFrameMs = -1;
        title.setText(s.label());
        caption.setVisibility(View.VISIBLE);
        heroChannel.setVisibility(View.GONE);
        caption.setText(s.label().startsWith("Démo") ? "Échantillon public de démonstration • Pas une chaîne TNT" : "Source renseignée localement • Autorisation déclarée par l'utilisateur");
        placeholder.setText("Connexion au flux…");
        guideProgress.setVisibility(View.GONE);
        guideDetails.setVisibility(View.GONE);
        showIdle();
        playerView.setVisibility(View.VISIBLE);
        fullscreen.setEnabled(true);
        fullscreen.setVisibility(View.VISIBLE);
        boolean watchFocused=watchButton.hasFocus();
        watchButton.setVisibility(View.GONE);
        setViewingFocus(true);
        if(watchFocused)fullscreen.requestFocus();
        status.setText("Initialisation de la lecture…");
        metrics.setText("Première image —   |   Interruptions 0   |   Résolution —");
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        final ExoPlayer active = player;
        active.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (player != active) return;
                if (state == Player.STATE_BUFFERING) {
                    if (rendered) {
                        interruptions++;
                        refreshMetrics(-1, active.getVideoSize());
                    }
                    status.setText("Mise en mémoire tampon…");
                } else if (state == Player.STATE_READY) {
                    status.setText("Lecture prête");
                } else if (state == Player.STATE_ENDED) {
                    status.setText("Fin du flux");
                }
            }
            @Override public void onRenderedFirstFrame() {
                if (player != active || rendered) return;
                rendered = true;
                long ms = SystemClock.elapsedRealtime() - started;
                guidePanel.animate().alpha(0f).setDuration(210).withEndAction(() -> {
                    if (player == active) guidePanel.setVisibility(View.GONE);
                }).start();
                idleArt.animate().alpha(0f).setDuration(220).withEndAction(() -> {
                    if (player == active) idleArt.setVisibility(View.GONE);
                }).start();
                status.setText("Image reçue • " + ms + " ms");
                refreshMetrics(ms, active.getVideoSize());
            }
            @Override public void onVideoSizeChanged(VideoSize size) {
                if (player == active && rendered) refreshMetrics(-1, size);
            }
            @Override public void onPlayerError(PlaybackException error) {
                if (player != active) return;
                showIdle();
                placeholder.setText("Lecture indisponible");
                status.setText("Échec • " + error.getErrorCodeName());
            }
        });
        MediaItem.Builder item = new MediaItem.Builder().setUri(s.manifest());
        String path = Uri.parse(s.manifest()).getPath();
        if (path != null && path.endsWith(".mpd")) item.setMimeType(MimeTypes.APPLICATION_MPD);
        if (path != null && path.endsWith(".m3u8")) item.setMimeType(MimeTypes.APPLICATION_M3U8);
        if (s.license() != null && !s.license().trim().isEmpty()) {
            item.setDrmConfiguration(new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                    .setLicenseUri(s.license()).build());
        }
        active.setMediaItem(item.build());
        active.prepare();
        active.play();
    }
    private long firstFrameMs = -1;
    private void refreshMetrics(long ms, VideoSize size) {
        if (ms >= 0) firstFrameMs = ms;
        metrics.setText("Première image " + firstFrameMs + " ms   |   Interruptions " + interruptions
            + "   |   " + size.width + " × " + size.height);
    }
    private void stopPlayback() {
        if (guidePanel != null) guidePanel.animate().cancel();
        if (idleArt != null) idleArt.animate().cancel();
        if (playerView != null) playerView.setVisibility(View.INVISIBLE);
        if (player != null) {
            ExoPlayer old = player;
            player = null;
            playerView.setPlayer(null);
            old.release();
        }
    }
    @Override protected void onStart() { super.onStart(); tickHandler.removeCallbacks(guideTick); tickHandler.postDelayed(guideTick,30000); }
    @Override protected void onStop() {
        tickHandler.removeCallbacks(guideTick);
        if (full) toggleFullscreen();
        stopPlayback();
        if (placeholder != null) {
            showIdle();
            fullscreen.setEnabled(false);
            fullscreen.setVisibility(View.GONE);
            preview(focusedIndex);
        }
        super.onStop();
    }
    @Override protected void onDestroy() { tickHandler.removeCallbacks(guideTick); network.shutdownNow(); stopPlayback(); super.onDestroy(); }
}
