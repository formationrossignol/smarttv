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

@androidx.media3.common.util.UnstableApi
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
    private final boolean[] failedNative=new boolean[catalog.size()];
    private final boolean[] installedProvider=new boolean[catalog.size()];
    private static final int IMPORT_PLAYLIST=410;
    private int playingIndex=-1;
    private ExoPlayer player;
    private PlayerView playerView;
    private TextView title, status, metrics, placeholder, caption, mode, heroChannel;
    private Typeface uiRegular, uiBold, brandBold, editorialBold;
    private static final int BRAND_GOLD=0xffdfbe82;
    private View idleArt, header, lower, labPanel, guidePanel, playbackMetadata;
    private ImageView artworkImage, artworkBack;
    private FrameLayout photoLayer;
    private View horizontalScrim, verticalScrim, ambientGlow;
    private TextView clockView, nextView, previewLabel, playbackLabel, playbackDetail, heroSynopsis;
    private String heroIdentity;
    private boolean cinematicMotion;
    private Button favorite, favoritesTab, pauseControl, exitControl;
    private LinearLayout playerControls;
    private final java.util.Set<String> favorites=new java.util.HashSet<>();
    private boolean favoritesOnly, previewEnabled, foreground;
    private ExoPlayer previewPlayer;
    private Runnable pendingPreview, previewTimeout, pendingPrefetch;
    private final java.util.Map<String,java.util.List<java.util.function.Consumer<Bitmap>>> imageRequests=new java.util.HashMap<>();
    private final Runnable hideControls=()->hidePlaybackControls();
    private TextView guideDetails;
    private ProgressBar guideProgress;
    private ProgrammeGuide guide;
    private long guideUpdatedAt;
    private int guideGeneration;
    private boolean guideLoading;
    private static final long GUIDE_REFRESH_MS=3*60*60*1000L;
    private final java.util.Map<Integer,String[]> logoCatalog = new java.util.HashMap<>();
    private final java.util.Map<Integer,Bitmap> offlineLogos = new java.util.HashMap<>();
    private boolean demoGuide = false;
    private String currentArtwork;
    private final java.util.concurrent.ExecutorService network = java.util.concurrent.Executors.newFixedThreadPool(3);
    private final android.os.Handler tickHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final android.util.LruCache<String, Bitmap> images = new android.util.LruCache<String, Bitmap>(12*1024*1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };
    private final Runnable guideTick = new Runnable() {
        @Override public void run() {
            if (clockView!=null) clockView.setText(clock(System.currentTimeMillis()));
            if (player == null && !isDestroyed()) preview(focusedIndex);
            if(foreground)refreshSavedGuide();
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
        favorites.addAll(getPreferences(MODE_PRIVATE).getStringSet("favorites",java.util.Collections.emptySet()));
        previewEnabled=getPreferences(MODE_PRIVATE).getBoolean("videoPreview",false);
        cinematicMotion=getPreferences(MODE_PRIVATE).getBoolean("cinematicMotion",true);
        String last=getPreferences(MODE_PRIVATE).getString("lastChannel","");
        for(int i=0;i<catalog.size();i++)if(catalog.get(i).name().equals(last)){focusedIndex=i;break;}
        FrameLayout screen=new FrameLayout(this);
        screen.setBackgroundColor(BACK);
        FrameLayout artwork=new FrameLayout(this);
        idleArt=artwork;
        photoLayer=new FrameLayout(this);
        artworkImage=newArtworkView();
        artworkBack=newArtworkView();
        artworkImage.setImageResource(R.drawable.evening_alps);
        photoLayer.addView(artworkBack,new FrameLayout.LayoutParams(-1,-1));
        photoLayer.addView(artworkImage,new FrameLayout.LayoutParams(-1,-1));
        artwork.addView(photoLayer,new FrameLayout.LayoutParams(-1,-1));
        horizontalScrim=new View(this);
        verticalScrim=new View(this);
        artwork.addView(horizontalScrim,new FrameLayout.LayoutParams(-1,-1));
        artwork.addView(verticalScrim,new FrameLayout.LayoutParams(-1,-1));
        ambientGlow=new View(this);
        artwork.addView(ambientGlow,new FrameLayout.LayoutParams(-1,-1));
        updateAmbience(0xff5d92ff,.4f);
        screen.addView(artwork,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.TRANSPARENT);
        root.setPadding(dp(36), dp(12), dp(36), dp(14));
        screen.addView(root,new FrameLayout.LayoutParams(-1,-1));
        setContentView(screen);
        for(int i=0;i<catalog.size();i++){
            String key="source."+catalog.get(i).name();
            android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
            channels[i]=new Source(catalog.get(i).name(),prefs.getString(key+".manifest",null),prefs.getString(key+".license",null),prefs.getBoolean(key+".authorized",false));
        }
        refreshProviders();

        LinearLayout top = new LinearLayout(this);
        header = top;
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView wordmark=text("Antenne.tv",30,INK);
        android.text.SpannableString brand=new android.text.SpannableString("Antenne.tv");
        brand.setSpan(new android.text.style.ForegroundColorSpan(BRAND_GOLD),7,10,0);
        wordmark.setText(brand);
        wordmark.setTypeface(brandBold);
        wordmark.setLetterSpacing(-0.055f);
        top.addView(wordmark,new LinearLayout.LayoutParams(0,-2,1));
        mode = text("LABORATOIRE", 11, accent(0));
        mode.setLetterSpacing(.10f);
        mode.setPadding(0,0,dp(16),0);
        mode.setVisibility(View.GONE);
        top.addView(mode);
        clockView=text(clock(System.currentTimeMillis()),12,0xffd0d5df);
        clockView.setTypeface(uiRegular);
        clockView.setPadding(dp(20),0,dp(8),0);
        LinearLayout navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(0,0,0,0);
        directTab = navButton("Direct", true, () -> setFavoritesOnly(false));
        favoritesTab=navButton("Favoris",false,()->setFavoritesOnly(true));
        guideTab = navButton("Guide TV", false, this::showGuideOverview);
        navigation.addView(directTab,new LinearLayout.LayoutParams(dp(82),dp(40)));
        navigation.addView(favoritesTab,new LinearLayout.LayoutParams(dp(90),dp(40)));
        navigation.addView(guideTab,new LinearLayout.LayoutParams(dp(94),dp(40)));
        top.addView(navigation,new LinearLayout.LayoutParams(-2,-2));
        top.addView(clockView);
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
        LinearLayout.LayoutParams settingsParams=new LinearLayout.LayoutParams(dp(42),dp(42));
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
        previewLabel=text("APERÇU SANS SON",10,INK);
        previewLabel.setTypeface(uiBold);
        previewLabel.setGravity(Gravity.CENTER);
        previewLabel.setPadding(dp(10),dp(5),dp(10),dp(5));
        previewLabel.setBackground(glass(false,10));
        previewLabel.setVisibility(View.GONE);
        FrameLayout.LayoutParams previewLabelParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        previewLabelParams.setMargins(0,dp(12),dp(12),0);
        stage.addView(previewLabel,previewLabelParams);

        LinearLayout info = new LinearLayout(this);
        guidePanel = info;
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(0,dp(6),dp(8),dp(6));
        info.setBackgroundColor(Color.TRANSPARENT);
        info.setElevation(0);
        heroChannel=text("TF1",13,BRAND_GOLD);
        heroChannel.setTypeface(uiBold);
        heroChannel.setLetterSpacing(.08f);
        info.addView(heroChannel);
        placeholder = text("TF1", 44, INK);
        placeholder.setTypeface(editorialBold);
        placeholder.setMaxLines(2);
        placeholder.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(placeholder);
        guideDetails = text("", 13, 0xffc7d0dc);
        guideDetails.setMaxLines(1);
        guideDetails.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(guideDetails);
        heroSynopsis=text("",14,0xffd0d5df);
        heroSynopsis.setMaxLines(2);
        heroSynopsis.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heroSynopsis.setPadding(0,dp(5),0,0);
        heroSynopsis.setVisibility(View.GONE);
        info.addView(heroSynopsis);
        guideProgress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        guideProgress.setMax(100);
        guideProgress.setProgressBackgroundTintList(ColorStateList.valueOf(0x5593a0b0));
        LinearLayout.LayoutParams pg = new LinearLayout.LayoutParams(dp(300), dp(4));
        pg.topMargin=dp(10);
        info.addView(guideProgress,pg);
        nextView=text("",12,0xffc7cbd3);
        nextView.setMaxLines(1);
        nextView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nextView.setPadding(0,dp(7),0,0);
        nextView.setVisibility(View.GONE);
        info.addView(nextView);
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
        LinearLayout heroActions=new LinearLayout(this);
        heroActions.setGravity(Gravity.CENTER_VERTICAL);
        heroActions.addView(watchButton,new LinearLayout.LayoutParams(-2,dp(40)));
        favorite=navButton("Favori",false,this::toggleFavorite);
        favorite.setText("");
        favorite.setPadding(0,0,0,0);
        favorite.setOnFocusChangeListener((v,f)->styleFavorite());
        LinearLayout.LayoutParams starParams=new LinearLayout.LayoutParams(dp(42),dp(40));
        starParams.leftMargin=dp(10);
        heroActions.addView(favorite,starParams);
        LinearLayout.LayoutParams actionParams=new LinearLayout.LayoutParams(-2,-2);
        actionParams.topMargin=dp(11);
        info.addView(heroActions,actionParams);
        styleWatch(false);
        FrameLayout.LayoutParams glassParams = new FrameLayout.LayoutParams(Math.min(dp(510),(int)(getResources().getDisplayMetrics().widthPixels*.56f)), -2, Gravity.BOTTOM | Gravity.START);
        glassParams.setMargins(dp(2),dp(8),dp(16),dp(14));
        stage.addView(info, glassParams);
        buildPlaybackControls();

        LinearLayout bottom = new LinearLayout(this);
        lower = bottom;
        bottom.setOrientation(LinearLayout.VERTICAL);
        root.addView(bottom, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout metadata = new LinearLayout(this);
        playbackMetadata=metadata;
        metadata.setVisibility(View.GONE);
        metadata.setGravity(Gravity.CENTER_VERTICAL);
        metadata.setPadding(0,dp(6),0,dp(5));
        LinearLayout now = new LinearLayout(this);
        now.setOrientation(LinearLayout.VERTICAL);
        title = text("", 20, INK);
        title.setTypeface(uiBold);
        caption = text("", 12, MUTED);
        now.addView(title);
        now.addView(caption);
        metadata.addView(now, new LinearLayout.LayoutParams(0, -2, 1));
        status = text("", 13, GOLD);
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
            tile.setOnLongClickListener(v -> { toggleFavorite(); return true; });
            tile.setOnFocusChangeListener((v, focused) -> {
                updateChannelFocus(tile, index, focused);
                if (focused) {
                    int previous=focusedIndex;
                    focusedIndex = index;
                    if(previous!=index)updateChannelFocus(channelButtons.get(previous),previous,false);
                    updateChannelFocus(tile,index,true);
                    int left=tile.getLeft()-dp(8), right=tile.getRight()+dp(8);
                    int viewport=channelScroll.getWidth(), scroll=channelScroll.getScrollX();
                    if(viewport>0&&left<scroll)channelScroll.smoothScrollTo(Math.max(0,left),0);
                    else if(viewport>0&&right>scroll+viewport)channelScroll.smoothScrollTo(right-viewport,0);
                    if (player == null) {
                        preview(index); schedulePreview(index); schedulePrefetch(index);
                    }
                } else {
                    stopPreview();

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
        directTab.setNextFocusRightId(favoritesTab.getId());
        favoritesTab.setNextFocusLeftId(directTab.getId());
        favoritesTab.setNextFocusRightId(guideTab.getId());
        guideTab.setNextFocusLeftId(favoritesTab.getId());
        guideTab.setNextFocusRightId(sourceSettings.getId());
        sourceSettings.setNextFocusLeftId(guideTab.getId());
        directTab.setNextFocusDownId(watchButton.getId());
        favoritesTab.setNextFocusDownId(watchButton.getId());
        guideTab.setNextFocusDownId(watchButton.getId());
        sourceSettings.setNextFocusDownId(watchButton.getId());
        watchButton.setNextFocusUpId(directTab.getId());
        watchButton.setNextFocusRightId(favorite.getId());
        favorite.setNextFocusLeftId(watchButton.getId());
        favorite.setNextFocusUpId(favoritesTab.getId());
        watchButton.setNextFocusDownId(channelButtons.get(0).getId());
        loadLogoCatalog();
        refreshLogos();
        preview(focusedIndex);
        channelButtons.get(focusedIndex).requestFocus();
        if(state==null&&cinematicMotion)showSplash(screen);
    }
    private void preview(int index) {
        ChannelCatalog.Channel c = catalog.get(index);
        int color=accent(index);
        mode.setTextColor(color);
        watchButton.setVisibility(View.VISIBLE);
        watchButton.setEnabled(true);
        SourceRouter.Route route=route(index);
        watchButton.setText(route==SourceRouter.Route.NATIVE||route==SourceRouter.Route.EMBEDDED?"Regarder":route==SourceRouter.Route.OFFICIAL_APP?"Ouvrir "+c.service():"Voir les sources");
        watchButton.setNextFocusDownId(channelButtons.get(index).getId());
        setViewingFocus(false);
        styleWatch(watchButton.hasFocus());
        heroChannel.setVisibility(View.VISIBLE);
        heroChannel.setText(c.name()+"  ·  "+(route==SourceRouter.Route.NATIVE?"Flux configuré":route==SourceRouter.Route.RETRY?"Flux à vérifier":route==SourceRouter.Route.EMBEDDED?"Lecteur YouTube · expérimental":route==SourceRouter.Route.OFFICIAL_APP?c.service()+" installé":c.appPackage().isEmpty()?"Service web":c.service()+" non installé"));
        heroChannel.setTextColor(BRAND_GOLD);
        favorite.setVisibility(View.VISIBLE);
        favorite.setNextFocusDownId(channelButtons.get(index).getId());
        styleFavorite();
        playbackMetadata.setVisibility(View.GONE);
        guidePanel.setBackgroundColor(Color.TRANSPARENT);
        guideProgress.setProgressTintList(ColorStateList.valueOf(color));
        long now=System.currentTimeMillis();
        ProgrammeGuide.Programme p=guide!=null?guide.current(c.name(),now):null;
        ProgrammeGuide.Programme next=guide!=null?guide.next(c.name(),now):null;
        nextView.setVisibility(View.GONE);
        heroSynopsis.setVisibility(View.GONE);
        guideDetails.setVisibility(View.VISIBLE);
        String identity=c.name()+"|"+(p!=null?p.start+"|"+p.title:demoGuide?"demo":"empty");
        boolean changed=!identity.equals(heroIdentity);
        heroIdentity=identity;
        guideProgress.setVisibility(p!=null||demoGuide?View.VISIBLE:View.GONE);
        if(p!=null){
            placeholder.setText(p.title);
            String timing=clock(p.start)+" – "+clock(p.end);
            guideDetails.setText(timing+(p.category==null?"":"  ·  "+p.category)+"  ·  Image illustrative");
            if(p.description!=null&&!p.description.isEmpty()){
                heroSynopsis.setText(p.description);heroSynopsis.setVisibility(View.VISIBLE);
            }
            if(next!=null){nextView.setText("Ensuite  "+clock(next.start)+"  ·  "+next.title);nextView.setVisibility(View.VISIBLE);}
            guideProgress.setProgress(p.progress(now),true);
            showArtwork(p.image,Ambience.classify(p.category,c.name()));
        }else if(demoGuide){
            Ambience.Category demo=demoCategory(c);
            placeholder.setText(demoTitle(c));
            guideDetails.setText("DÉMONSTRATION · Programme fictif · 42 %");
            guideProgress.setProgress(42,true);
            nextView.setText("Ensuite  ·  Programme fictif");
            nextView.setVisibility(View.VISIBLE);
            showArtwork(null,demo);
        }else{
            placeholder.setText(c.name());
            guideDetails.setText("Programme indisponible · Visuel d’ambiance");
            showArtwork(null,Ambience.classify(null,c.name()));
        }
        if(changed){
            for(View v:new View[]{heroChannel,placeholder,guideDetails,heroSynopsis}){
                v.animate().cancel();v.setAlpha(cinematicMotion?.72f:1f);v.setTranslationY(cinematicMotion?dp(4):0);
                v.animate().alpha(1f).translationY(0).setDuration(motion(220)).start();
            }
        }
    }
    private String clock(long millis) {
        return java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.of("Europe/Paris"))
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }
    private void updateChannelFocus(Button button,int index,boolean focused) {
        button.setBackground(new OpticalSurface(getResources().getDisplayMetrics().density,index==focusedIndex,focused,true,accent(index)));
        button.setElevation(0);
        button.setTextColor(focused||index==focusedIndex?INK:0xffcbd1d9);
        button.animate().cancel();
        button.animate().scaleX(focused?1.06f:1f).scaleY(focused?1.06f:1f)
            .translationY(focused?-dp(2):0).setInterpolator(new DecelerateInterpolator(1.7f))
            .setDuration(motion(focused?180:140)).start();
    }
    private void guideOptions() {
        new AlertDialog.Builder(this).setTitle("Guide TV · XMLTV")
            .setItems(new String[]{"Actualiser le guide enregistré", "XML TV Fr · source externe à confirmer", "Importer un autre guide autorisé (HTTPS)", "Aperçu de démonstration", "Retirer le guide et son autorisation", "Crédits des logos"},(d,w)->{
                if(w==0){
                    String saved=getPreferences(MODE_PRIVATE).getString("guideSource","");
                    if(Source.https(saved))loadGuide(saved,false);else configureGuide(true);
                }else if(w==1||w==2)configureGuide(w==1);
                else if(w==5)logoCredits();
                else {
                    ++guideGeneration;guideLoading=false;guideUpdatedAt=0;guide=null;demoGuide=w==3;
                    getPreferences(MODE_PRIVATE).edit().remove("guideSource").apply();
                    refreshLogos();if(player==null)preview(focusedIndex);
                }
            }).setNegativeButton("Retour",null).show();
    }
    private void configureGuide(boolean suggested) {
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),0);
        EditText url=new EditText(this);url.setSingleLine(true);url.setHint("https://…/guide.xml.gz");
        if(suggested)url.setText("https://xmltvfr.fr/xmltv/xmltv_tnt.xml.gz");
        else url.setText(getPreferences(MODE_PRIVATE).getString("guideSource",""));
        CheckBox allow=new CheckBox(this);
        allow.setText("Je suis autorisé à utiliser ce guide et ses images, y compris pour ses actualisations automatiques.");
        form.addView(url);form.addView(allow);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Source du guide").setView(form)
            .setPositiveButton("Importer",null).setNegativeButton("Annuler",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String source=url.getText().toString().trim();
            if(!allow.isChecked()||!Source.https(source)){url.setError("HTTPS et autorisation requis");return;}
            d.dismiss();loadGuide(source,true);
        }));
        d.show();
    }
    private void loadGuide(String source,boolean remember){
        if(!Source.https(source)||network.isShutdown())return;
        int generation=++guideGeneration;guideLoading=true;
        if(remember)reportStatus("Chargement du guide…");
        network.execute(()->{
            try{
                ProgrammeGuide result=ProgrammeGuide.fetch(source);
                runOnUiThread(()->{
                    if(isDestroyed()||generation!=guideGeneration)return;
                    guideLoading=false;guideUpdatedAt=SystemClock.elapsedRealtime();
                    if(remember)getPreferences(MODE_PRIVATE).edit().putString("guideSource",source).apply();
                    guide=result;demoGuide=false;refreshLogos();if(player==null)preview(focusedIndex);
                });
            }catch(Exception e){runOnUiThread(()->{
                if(isDestroyed()||generation!=guideGeneration)return;
                guideLoading=false;guideUpdatedAt=SystemClock.elapsedRealtime();
                if(foreground)reportStatus("Guide inaccessible · dernière grille conservée");
            });}
        });
    }
    private void refreshSavedGuide(){
        if(guideLoading||demoGuide)return;
        String saved=getPreferences(MODE_PRIVATE).getString("guideSource","");
        if(Source.https(saved)&&(guideUpdatedAt==0||SystemClock.elapsedRealtime()-guideUpdatedAt>=GUIDE_REFRESH_MS))
            loadGuide(saved,false);
    }
    private ImageView newArtworkView(){
        ImageView view=new ImageView(this);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }
    private int artworkResource(Ambience.Category category){
        switch(category){
            case CINEMA:return R.drawable.ambience_cinema;
            case SPORT:return R.drawable.ambience_sport;
            case NEWS:return R.drawable.ambience_news;
            case ENTERTAINMENT:return R.drawable.ambience_entertainment;
            default:return R.drawable.evening_alps;
        }
    }
    private void showArtwork(String url,Ambience.Category category){
        String key=category.name()+"|"+(url==null?"":url);
        if(java.util.Objects.equals(currentArtwork,key))return;
        currentArtwork=key;
        Bitmap cached=url==null?null:images.get(url);
        if(cached!=null){crossfadeArtwork(cached,0);return;}
        crossfadeArtwork(null,artworkResource(category));
        if(url!=null)fetchImage(url,b->{
            if(java.util.Objects.equals(currentArtwork,key)&&!isDestroyed())crossfadeArtwork(b,0);
        });
    }
    private void crossfadeArtwork(Bitmap bitmap,int resource){
        artworkImage.animate().cancel();artworkBack.animate().cancel();
        artworkImage.setAlpha(1f);
        ImageView entering=artworkBack, leaving=artworkImage;
        if(bitmap!=null)entering.setImageBitmap(bitmap);else entering.setImageResource(resource);
        entering.setScaleX(1f);entering.setScaleY(1f);entering.setAlpha(0f);entering.bringToFront();
        artworkImage=entering;artworkBack=leaving;
        entering.animate().alpha(1f).setDuration(motion(420)).withEndAction(()->{
            if(artworkImage!=entering)return;
            leaving.setImageDrawable(null);
            if(cinematicMotion&&foreground&&player==null)entering.animate().scaleX(1.035f).scaleY(1.035f).setDuration(10000).start();
        }).start();
        Bitmap sample=bitmap;
        if(sample==null&&entering.getDrawable() instanceof BitmapDrawable)sample=((BitmapDrawable)entering.getDrawable()).getBitmap();
        if(sample!=null){
            long r=0,g=0,b=0;int n=0;
            for(int y=1;y<6;y++)for(int x=1;x<6;x++){
                int px=sample.getPixel(Math.min(sample.getWidth()-1,x*sample.getWidth()/6),Math.min(sample.getHeight()-1,y*sample.getHeight()/6));
                r+=Color.red(px);g+=Color.green(px);b+=Color.blue(px);n++;
            }
            int tint=Color.rgb((int)(r/n),(int)(g/n),(int)(b/n));
            float brightness=(.2126f*Color.red(tint)+.7152f*Color.green(tint)+.0722f*Color.blue(tint))/255f;
            updateAmbience(tint,brightness);
        }
    }
    private void updateAmbience(int tint,float brightness){
        int left=brightness>.55f?0xf0090c11:0xe6090c11;
        horizontalScrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{left,0x3e090c11,0x03090c11}));
        verticalScrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x9c090c11,0x04090c11,brightness>.55f?0xd8090c11:0xb9090c11,0xff090c11}));
        ambientGlow.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0x14000000|(tint&0x00ffffff),0x00000000,0x16000000|(tint&0x00ffffff)}));
    }
    private void schedulePrefetch(int index){
        if(pendingPrefetch!=null)tickHandler.removeCallbacks(pendingPrefetch);
        pendingPrefetch=()->{
            if(!foreground||guide==null||player!=null)return;
            for(int adjacent:new int[]{index-1,index+1})if(adjacent>=0&&adjacent<catalog.size()){
                ProgrammeGuide.Programme p=guide.current(catalog.get(adjacent).name(),System.currentTimeMillis());
                if(p!=null&&p.image!=null)fetchImage(p.image,b->{});
            }
        };
        tickHandler.postDelayed(pendingPrefetch,600);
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
            tile.setGravity(Gravity.CENTER);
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
        LogoPlate logo=new LogoPlate(bitmap,dp(110),dp(45));
        tile.setGravity(Gravity.CENTER);
        tile.setTextSize(12);
        tile.setTypeface(uiRegular);
        tile.setCompoundDrawables(null,logo,null,null);
        tile.setCompoundDrawablePadding(dp(5));
    }
    private void fetchImage(String url,java.util.function.Consumer<Bitmap> display) {
        Bitmap cached=images.get(url);if(cached!=null){display.accept(cached);return;}
        if(!Source.https(url)||network.isShutdown())return;
        if(imageRequests.containsKey(url)){imageRequests.get(url).add(display);return;}
        java.util.ArrayList<java.util.function.Consumer<Bitmap>> consumers=new java.util.ArrayList<>();
        consumers.add(display);imageRequests.put(url,consumers);
        network.execute(()->{
            java.net.HttpURLConnection conn=null;
            try {
                conn=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();
                conn.setConnectTimeout(5000);conn.setReadTimeout(7000);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent","AntenneTV-POC/0.9 (https://github.com/formationrossignol/smarttv)");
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
                if(img!=null){images.put(url,img);runOnUiThread(()->{
                    java.util.List<java.util.function.Consumer<Bitmap>> callbacks=imageRequests.remove(url);
                    if(!isDestroyed()&&callbacks!=null)for(java.util.function.Consumer<Bitmap> callback:callbacks)callback.accept(img);
                });}
            }catch(Exception ignored){}finally{if(conn!=null)conn.disconnect();runOnUiThread(()->imageRequests.remove(url));}
        });
    }
    private long motion(long duration){return cinematicMotion?duration:0;}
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
        directTab.setNextFocusDownId(target);favoritesTab.setNextFocusDownId(target);guideTab.setNextFocusDownId(target);sourceSettings.setNextFocusDownId(target);
        for(Button tile:channelButtons)tile.setNextFocusUpId(target);
        if(playback){fullscreen.setNextFocusUpId(directTab.getId());fullscreen.setNextFocusDownId(channelButtons.get(focusedIndex).getId());}
    }
    private LinearLayout newSheet(android.app.Dialog dialog,boolean compact) {
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        FrameLayout host=new FrameLayout(this);
        host.setBackgroundColor(0x9a080a0e);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(30),dp(18),dp(30),dp(16));
        GradientDrawable surface=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xf41c2028,0xf40c1016});
        surface.setCornerRadius(dp(16));surface.setStroke(dp(1),0x38d6dbe4);
        panel.setBackground(surface);
        int width=compact?Math.min(dp(680),getResources().getDisplayMetrics().widthPixels-dp(64)):-1;
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(width,-1,Gravity.CENTER);
        params.setMargins(dp(22),dp(20),dp(22),dp(20));
        host.addView(panel,params);dialog.setContentView(host);
        return panel;
    }
    private void showSheet(android.app.Dialog dialog,LinearLayout content,View initial){
        dialog.show();
        android.view.Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            window.setLayout(-1,-1);
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        content.setAlpha(0f);content.setTranslationY(dp(8));
        content.animate().alpha(1f).translationY(0).setDuration(motion(250)).start();
        if(initial!=null)initial.requestFocus();
    }
    private LinearLayout sheetHeader(LinearLayout panel,String heading,String subtitle){
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout name=new LinearLayout(this);name.setOrientation(LinearLayout.VERTICAL);
        TextView title=text(heading,30,INK);title.setTypeface(editorialBold);
        name.addView(title);
        if(subtitle!=null&&!subtitle.isEmpty())name.addView(text(subtitle,12,0xffbbc3ce));
        bar.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        panel.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        return bar;
    }
    private LinearLayout sheetList(LinearLayout panel){
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0,dp(8),0,dp(4));scroll.addView(list,new android.widget.ScrollView.LayoutParams(-1,-2));
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return list;
    }
    private void rowFocus(LinearLayout row,boolean focused){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            focused?new int[]{0x653c3731,0x2321252c}:new int[]{0x09525967,0x010b0d13});
        d.setCornerRadius(dp(7));
        if(focused)d.setStroke(dp(1),BRAND_GOLD);
        row.setBackground(d);
    }
    private void connectRows(java.util.ArrayList<View> rows,View up){
        for(int i=0;i<rows.size();i++){
            View row=rows.get(i);
            row.setNextFocusUpId(i==0?up.getId():rows.get(i-1).getId());
            row.setNextFocusDownId(i+1<rows.size()?rows.get(i+1).getId():row.getId());
        }
        if(!rows.isEmpty())up.setNextFocusDownId(rows.get(0).getId());
    }
    private void settingsMenu() {
        stopPreview();
        android.app.Dialog dialog=new android.app.Dialog(this);
        LinearLayout panel=newSheet(dialog,true);
        LinearLayout bar=sheetHeader(panel,"Réglages","");
        Button back=navButton("Retour",false,dialog::dismiss);bar.addView(back,new LinearLayout.LayoutParams(dp(100),dp(42)));
        LinearLayout list=sheetList(panel);
        String[] names={"Sources","Importer une liste M3U","État des sources","Guide TV","Transitions cinématographiques","Aperçus vidéo","Diagnostic vidéo","Laboratoire","Crédits des logos"};
        String[] info={catalog.get(focusedIndex).name()+" · Service officiel ou flux autorisé",
            "Importer plusieurs flux HTTPS autorisés",
            "Lecture intégrée, services officiels et disponibilité locale",
            guide==null?"Importer une grille XMLTV autorisée":"Grille XMLTV chargée",
            "Fond animé et mouvements de navigation",
            "Aperçu muet des sources natives autorisées",
            "Mire silencieuse · HLS et DASH local / HTTPS",
            "Tests de lecture et mesures techniques",
            "Attributions Wikimedia Commons"};
        String[] values={"","","","",cinematicMotion?"Activées":"Réduites",previewEnabled?"Activés":"Désactivés","",labOpen?"Ouvert":"Fermé",""};
        String[] icons={"Sources","Sources","Direct","Guide TV","Motion","Regarder","Laboratoire","Laboratoire","Info"};
        java.util.ArrayList<View> rows=new java.util.ArrayList<>();
        for(int i=0;i<names.length;i++){
            int action=i;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(16),dp(6),dp(16),dp(6));
            row.setId(View.generateViewId());row.setFocusable(true);row.setClickable(true);
            row.setContentDescription(names[i]+" · "+info[i]+" "+values[i]);
            rowFocus(row,false);row.setOnFocusChangeListener((v,f)->rowFocus(row,f));
            ImageView icon=new ImageView(this);icon.setImageDrawable(new UiIcon(icons[i],BRAND_GOLD,dp(20)));icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            row.addView(icon,new LinearLayout.LayoutParams(dp(32),dp(32)));
            LinearLayout label=new LinearLayout(this);label.setOrientation(LinearLayout.VERTICAL);
            TextView name=text(names[i],17,INK);name.setTypeface(uiBold);
            label.addView(name);label.addView(text(info[i],12,0xffb5beca));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(12);row.addView(label,lp);
            TextView value=text(values[i].isEmpty()?"›":values[i],13,BRAND_GOLD);row.addView(value);
            row.setOnClickListener(v->{
                dialog.dismiss();
                if(action==0)showProviderOptions(focusedIndex);
                else if(action==1)importPlaylistOptions();
                else if(action==2)showSourceStatus();
                else if(action==3)guideOptions();
                else if(action==4){cinematicMotion=!cinematicMotion;getPreferences(MODE_PRIVATE).edit().putBoolean("cinematicMotion",cinematicMotion).apply();
                    if(!cinematicMotion){artworkImage.animate().cancel();artworkImage.setAlpha(1f);artworkImage.setScaleX(1f);artworkImage.setScaleY(1f);artworkBack.animate().cancel();artworkBack.setImageDrawable(null);}
                    settingsMenu();}
                else if(action==5){previewEnabled=!previewEnabled;getPreferences(MODE_PRIVATE).edit().putBoolean("videoPreview",previewEnabled).apply();if(!previewEnabled)stopPreview();settingsMenu();}
                else if(action==6)startActivity(new Intent(this,DiagnosticActivity.class));
                else if(action==7)toggleLab();
                else logoCredits();
            });
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(61));params.topMargin=dp(3);list.addView(row,params);rows.add(row);
        }
        connectRows(rows,back);showSheet(dialog,panel,rows.get(0));
    }
    private void showGuideOverview() {
        stopPreview();
        android.app.Dialog dialog=new android.app.Dialog(this);
        LinearLayout panel=newSheet(dialog,false);
        String subtitle=guide!=null?"Horaires en France · "+clock(System.currentTimeMillis()):demoGuide?"Démonstration · Programmes fictifs":"Aucune grille importée";
        LinearLayout bar=sheetHeader(panel,"Guide TV",subtitle);
        Button configure=navButton("Configurer",false,()->{dialog.dismiss();guideOptions();});
        Button back=navButton("Retour",false,dialog::dismiss);
        bar.addView(configure,new LinearLayout.LayoutParams(dp(126),dp(42)));
        bar.addView(back,new LinearLayout.LayoutParams(dp(100),dp(42)));
        configure.setNextFocusRightId(back.getId());back.setNextFocusLeftId(configure.getId());
        LinearLayout columns=new LinearLayout(this);columns.setPadding(dp(16),dp(12),dp(16),0);
        for(String label:new String[]{"Chaîne","En cours","Ensuite"}){
            TextView heading=text(label,12,BRAND_GOLD);heading.setTypeface(uiBold);
            columns.addView(heading,new LinearLayout.LayoutParams(0,-2,label.equals("Chaîne")?1.05f:1.7f));
        }
        panel.addView(columns);
        LinearLayout list=sheetList(panel);
        java.util.ArrayList<View> rows=new java.util.ArrayList<>();
        final long now=System.currentTimeMillis();
        for(int i=0;i<catalog.size();i++){
            final int index=i;
            ChannelCatalog.Channel channel=catalog.get(i);
            ProgrammeGuide.Programme p=guide==null?null:guide.current(channel.name(),now);
            ProgrammeGuide.Programme next=guide==null?null:guide.next(channel.name(),now);
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(16),dp(4),dp(16),dp(4));
            row.setId(View.generateViewId());row.setClickable(true);row.setFocusable(true);
            rowFocus(row,false);row.setOnFocusChangeListener((v,f)->rowFocus(row,f));
            LinearLayout station=new LinearLayout(this);station.setGravity(Gravity.CENTER_VERTICAL);
            Bitmap logo=offlineLogos.get(i);
            Object logoUrl=channelButtons.get(i).getTag();
            if(logoUrl instanceof String){Bitmap remote=images.get((String)logoUrl);if(remote!=null)logo=remote;}
            if(logo!=null){
                ImageView view=new ImageView(this);view.setImageDrawable(new LogoPlate(logo,dp(46),dp(27)));view.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                station.addView(view,new LinearLayout.LayoutParams(dp(50),dp(32)));
            }else station.addView(new View(this),new LinearLayout.LayoutParams(dp(50),dp(32)));
            TextView channelName=text(channel.name(),14,INK);channelName.setTypeface(uiBold);channelName.setMaxLines(2);
            station.addView(channelName,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(station,new LinearLayout.LayoutParams(0,-2,1.05f));
            LinearLayout current=new LinearLayout(this);current.setOrientation(LinearLayout.VERTICAL);current.setPadding(dp(10),0,dp(8),0);
            String currentTitle=p!=null?p.title:demoGuide?demoTitle(channel):"Programme non renseigné";
            TextView programme=text(currentTitle,14,INK);programme.setSingleLine(true);programme.setEllipsize(android.text.TextUtils.TruncateAt.END);current.addView(programme);
            TextView time=text(p!=null?clock(p.start)+" – "+clock(p.end):demoGuide?"Fictif · 42 %":"",11,0xffaeb7c3);current.addView(time);
            if(p!=null||demoGuide){
                ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgress(p!=null?p.progress(now):42);
                progress.setProgressTintList(ColorStateList.valueOf(accent(i)));progress.setProgressBackgroundTintList(ColorStateList.valueOf(0x336d7989));
                current.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
            }
            row.addView(current,new LinearLayout.LayoutParams(0,-2,1.7f));
            LinearLayout upcoming=new LinearLayout(this);upcoming.setOrientation(LinearLayout.VERTICAL);upcoming.setPadding(dp(12),0,0,0);
            TextView future=text(next!=null?next.title:demoGuide?"Programme fictif":"—",14,0xffc7ced8);future.setMaxLines(1);future.setEllipsize(android.text.TextUtils.TruncateAt.END);upcoming.addView(future);
            if(next!=null)upcoming.addView(text(clock(next.start),11,0xffaeb7c3));
            row.addView(upcoming,new LinearLayout.LayoutParams(0,-2,1.7f));
            row.setContentDescription(channel.name()+". "+currentTitle+". "+(next!=null?"Ensuite "+next.title:""));
            row.setOnClickListener(v->{dialog.dismiss();if(favoritesOnly)setFavoritesOnly(false);channelButtons.get(index).requestFocus();});
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,dp(65));size.topMargin=dp(3);list.addView(row,size);rows.add(row);
        }
        connectRows(rows,configure);back.setNextFocusDownId(rows.get(0).getId());
        showSheet(dialog,panel,rows.get(focusedIndex));
    }
    private Ambience.Category demoCategory(ChannelCatalog.Channel channel){
        switch(channel.name()){
            case "TF1":case "TMC":return Ambience.Category.CINEMA;
            case "M6":case "France 4":return Ambience.Category.ENTERTAINMENT;
            case "France 2":return Ambience.Category.NEWS;
            default:return Ambience.classify(null,channel.name());
        }
    }
    private String demoTitle(ChannelCatalog.Channel channel){
        switch(demoCategory(channel)){
            case CINEMA:return "Les lumières de la ville";
            case SPORT:return "Au cœur du stade";
            case NEWS:return "Le monde en images";
            case ENTERTAINMENT:return "Scène ouverte";
            default:return "Horizons alpins";
        }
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
        boolean topNav=label.equals("Direct")||label.equals("Favoris")||label.equals("Guide TV");
        if(label.equals("Direct"))active=!favoritesOnly;
        else if(label.equals("Favoris"))active=favoritesOnly;
        b.setBackground(new OpticalSurface(getResources().getDisplayMetrics().density,active,focused,false));
        int ink=focused||active?INK:0xffc1c7d0;
        b.setTextColor(ink);
        b.setTypeface(focused||active?uiBold:uiRegular);
        b.setCompoundDrawables(topNav?null:new UiIcon(label,ink,dp(15)),null,null,null);
        b.setCompoundDrawablePadding(dp(6));
        b.animate().scaleX(focused?1.035f:1f).scaleY(focused?1.035f:1f).setDuration(motion(150)).start();
    }
    private void styleWatch(boolean focused) {
        if(watchButton==null)return;
        GradientDrawable g=new GradientDrawable();
        g.setColors(focused?new int[]{0xfff1d7a4,0xffd0ab71}:new int[]{0xfffaf7ef,0xffe6e1d8});
        g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        g.setCornerRadius(dp(9));
        if(focused)g.setStroke(dp(2),0xfff9fbff);
        watchButton.setBackground(g);
        watchButton.setTextColor(0xff101722);
        watchButton.setCompoundDrawables(new UiIcon("Regarder",0xff101722,dp(16)),null,null,null);
        watchButton.setCompoundDrawablePadding(dp(7));
        watchButton.animate().scaleX(focused?1.045f:1f).scaleY(focused?1.045f:1f).setDuration(motion(170)).start();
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
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setMinWidth(0);b.setMinimumWidth(0);
        b.setMinHeight(0);b.setMinimumHeight(0);
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setOnClickListener(v -> action.run());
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
    private void styleFavorite(){
        if(favorite==null)return;
        boolean marked=favorites.contains(catalog.get(focusedIndex).name());
        boolean focused=favorite.hasFocus();
        GradientDrawable d=new GradientDrawable();d.setCornerRadius(dp(9));d.setColor(focused?BRAND_GOLD:0x282f3741);
        d.setStroke(dp(1),marked||focused?BRAND_GOLD:0x33dfe5ee);
        favorite.setBackground(d);
        favorite.setText("");
        favorite.setCompoundDrawables(null,null,null,null);
        favorite.setForeground(new UiIcon(marked?"Favori plein":"Favori",focused?0xff111722:marked?BRAND_GOLD:INK,dp(19)));
        favorite.setForegroundGravity(Gravity.CENTER);
        favorite.setContentDescription(marked?"Retirer des favoris":"Ajouter aux favoris");
    }
    private void toggleFavorite(){
        String name=catalog.get(focusedIndex).name();
        if(!favorites.add(name))favorites.remove(name);
        getPreferences(MODE_PRIVATE).edit().putStringSet("favorites",new java.util.HashSet<>(favorites)).apply();
        styleFavorite();
        if(favoritesOnly)setFavoritesOnly(!favorites.isEmpty());
    }
    private void setFavoritesOnly(boolean only){
        if(only&&favorites.isEmpty()){
            new AlertDialog.Builder(this).setTitle("Favoris").setMessage("Sélectionnez une chaîne puis l’étoile pour l’ajouter à vos favoris.").setPositiveButton("OK",null).show();return;
        }
        stopPreview();favoritesOnly=only;
        int previous=-1,first=-1;
        for(int i=0;i<channelButtons.size();i++){
            Button tile=channelButtons.get(i);
            boolean visible=!only||favorites.contains(catalog.get(i).name());
            tile.setVisibility(visible?View.VISIBLE:View.GONE);
            if(!visible)continue;
            if(first<0)first=i;
            tile.setNextFocusLeftId(previous>=0?channelButtons.get(previous).getId():tile.getId());
            tile.setNextFocusRightId(tile.getId());
            if(previous>=0)channelButtons.get(previous).setNextFocusRightId(tile.getId());
            previous=i;
        }
        if(first<0)return;
        if(channelButtons.get(focusedIndex).getVisibility()!=View.VISIBLE)focusedIndex=first;
        for(int i=0;i<channelButtons.size();i++)updateChannelFocus(channelButtons.get(i),i,channelButtons.get(i).hasFocus());
        styleNav(directTab,"Direct",!only,directTab.hasFocus());styleNav(favoritesTab,"Favoris",only,favoritesTab.hasFocus());
        if(player==null)preview(focusedIndex);
        channelButtons.get(focusedIndex).requestFocus();
    }
    private void showSplash(FrameLayout screen){
        FrameLayout overlay=new FrameLayout(this);overlay.setBackgroundColor(0xff090c11);
        overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        TextView logo=text("Antenne.tv",45,INK);logo.setTypeface(brandBold);logo.setLetterSpacing(-.05f);
        android.text.SpannableString span=new android.text.SpannableString("Antenne.tv");
        span.setSpan(new android.text.style.ForegroundColorSpan(BRAND_GOLD),7,10,0);logo.setText(span);
        overlay.addView(logo,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));screen.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        logo.setAlpha(0);logo.setScaleX(.96f);logo.setScaleY(.96f);
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(motion(360)).start();
        overlay.postDelayed(()->overlay.animate().alpha(0f).setDuration(260).withEndAction(()->{screen.removeView(overlay);}).start(),550);
    }
    private void schedulePreview(int index){
        stopPreview();
        if(!previewEnabled||!foreground||player!=null||!channels[index].playable()||failedNative[index])return;
        pendingPreview=()->{
            if(!foreground||!hasWindowFocus()||player!=null||!channelButtons.get(index).hasFocus())return;
            startMutedPreview(channels[index]);
        };
        tickHandler.postDelayed(pendingPreview,2200);
    }
    private void startMutedPreview(Source source){
        if(!source.playable()||player!=null)return;
        int width=Math.min((int)(stage.getWidth()*.44f),stage.getHeight()*16/9);
        if(width<dp(120))return;
        playerView.setLayoutParams(new FrameLayout.LayoutParams(width,width*9/16,Gravity.RIGHT|Gravity.CENTER_VERTICAL));
        playerView.setVisibility(View.VISIBLE);
        ExoPlayer active=new ExoPlayer.Builder(this).build();previewPlayer=active;
        active.setVolume(0f);
        // Cap preview bandwidth and disable audio tracks completely; full playback has its own player.
        active.setTrackSelectionParameters(active.getTrackSelectionParameters().buildUpon().setMaxVideoSize(640,360).setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,true).build());
        playerView.setPlayer(active);
        active.addListener(new Player.Listener(){
            @Override public void onRenderedFirstFrame(){if(previewPlayer==active)previewLabel.setVisibility(View.VISIBLE);}
            @Override public void onPlayerError(PlaybackException error){if(previewPlayer==active)stopPreview();}
            @Override public void onPlaybackStateChanged(int state){if(previewPlayer==active&&state==Player.STATE_ENDED)stopPreview();}
        });
        active.setMediaItem(mediaItem(source));active.prepare();active.play();
        previewTimeout=()->{if(previewPlayer==active)stopPreview();};
        tickHandler.postDelayed(previewTimeout,15000);
    }
    private void stopPreview(){
        if(pendingPreview!=null)tickHandler.removeCallbacks(pendingPreview);
        if(previewTimeout!=null)tickHandler.removeCallbacks(previewTimeout);
        pendingPreview=null;previewTimeout=null;
        if(previewPlayer!=null){
            ExoPlayer old=previewPlayer;previewPlayer=null;
            playerView.setPlayer(null);old.release();
            playerView.setVisibility(View.INVISIBLE);
            playerView.setLayoutParams(new FrameLayout.LayoutParams(-1,-1));
        }
        if(previewLabel!=null)previewLabel.setVisibility(View.GONE);
    }
    private void buildPlaybackControls(){
        playerControls=new LinearLayout(this);playerControls.setGravity(Gravity.CENTER_VERTICAL);playerControls.setPadding(dp(38),dp(20),dp(38),dp(22));
        playerControls.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00090c11,0xd8090c11,0xf0090c11}));
        LinearLayout playerInfo=new LinearLayout(this);playerInfo.setOrientation(LinearLayout.VERTICAL);
        playbackLabel=text("",26,INK);playbackLabel.setTypeface(editorialBold);playbackLabel.setMaxLines(1);playbackLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        playbackDetail=text("",12,0xffd3c09d);playerInfo.addView(playbackLabel);playerInfo.addView(playbackDetail);
        playerControls.addView(playerInfo,new LinearLayout.LayoutParams(0,-2,1));
        pauseControl=navButton("Pause",false,()->{
            if(player!=null){if(player.getPlayWhenReady())player.pause();else player.play();refreshPlaybackControls();resetControlTimeout();}
        });
        exitControl=navButton("Retour",false,this::toggleFullscreen);
        playerControls.addView(pauseControl,new LinearLayout.LayoutParams(dp(122),dp(42)));
        playerControls.addView(exitControl,new LinearLayout.LayoutParams(dp(112),dp(42)));
        pauseControl.setOnFocusChangeListener((v,f)->refreshPlaybackControls());
        pauseControl.setNextFocusRightId(exitControl.getId());exitControl.setNextFocusLeftId(pauseControl.getId());
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        stage.addView(playerControls,params);playerControls.setVisibility(View.GONE);
    }
    private void refreshPlaybackControls(){
        if(player==null)return;
        String label=player.getPlayWhenReady()?"Pause":"Lecture";
        pauseControl.setText(label);
        VideoSize size=player.getVideoSize();
        playbackDetail.setText((player.isCurrentMediaItemLive()?"En direct":"Lecture intégrée")+
            (size.height>0?"  ·  "+size.height+"p":""));
        styleNav(pauseControl,label,false,pauseControl.hasFocus());
    }
    private void showPlaybackControls(){
        if(!full||player==null)return;
        playbackLabel.setText(title.getText());
        refreshPlaybackControls();playerControls.setVisibility(View.VISIBLE);playerControls.setAlpha(0f);
        playerControls.animate().alpha(1f).setDuration(motion(180)).start();pauseControl.requestFocus();resetControlTimeout();
    }
    private void resetControlTimeout(){tickHandler.removeCallbacks(hideControls);tickHandler.postDelayed(hideControls,4000);}
    private void hidePlaybackControls(){
        tickHandler.removeCallbacks(hideControls);
        if(playerControls==null)return;
        playerControls.animate().cancel();playerControls.setVisibility(View.GONE);
        if(full)stage.requestFocus();
    }
    private void toggleLab() {
        labOpen = !labOpen;
        labPanel.animate().cancel();
        if (labOpen) {
            mode.setVisibility(View.VISIBLE);
            labPanel.setAlpha(0f);
            labPanel.setTranslationY(dp(8));
            labPanel.setVisibility(View.VISIBLE);
            labPanel.animate().alpha(1f).translationY(0).setDuration(motion(200)).start();
        } else {
            mode.setVisibility(View.GONE);
            labPanel.animate().alpha(0f).translationY(dp(8)).setDuration(motion(150))
                    .withEndAction(() -> { if (!labOpen) labPanel.setVisibility(View.GONE); }).start();
        }
    }
    private void toggleFullscreen() {
        if (!full && player == null) return;
        full = !full;
        if(!full)hidePlaybackControls();
        header.setVisibility(full ? View.GONE : View.VISIBLE);
        lower.setVisibility(full ? View.GONE : View.VISIBLE);
        stageNormal.topMargin = full ? 0 : dp(8);
        stage.setLayoutParams(stageNormal);
        LinearLayout root = (LinearLayout) stage.getParent();
        root.setPadding(full ? 0 : dp(36), full ? 0 : dp(12), full ? 0 : dp(36), full ? 0 : dp(14));
        if (full) {
            stage.setFocusableInTouchMode(true);
            stage.requestFocus();
            showPlaybackControls();
        } else {
            stage.setFocusable(false);
            setViewingFocus(true);
            fullscreen.requestFocus();
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if(!full&&player!=null&&event.getAction()==KeyEvent.ACTION_DOWN&&event.getKeyCode()==KeyEvent.KEYCODE_BACK){
            stopPlayback();showIdle();fullscreen.setEnabled(false);fullscreen.setVisibility(View.GONE);
            if(favoritesOnly&&!favorites.contains(catalog.get(focusedIndex).name()))setFavoritesOnly(false);
            preview(focusedIndex);channelButtons.get(focusedIndex).requestFocus();return true;
        }
        if(full&&event.getAction()==KeyEvent.ACTION_DOWN){
            int key=event.getKeyCode();
            if(playingIndex>=0&&(key==KeyEvent.KEYCODE_CHANNEL_UP||key==KeyEvent.KEYCODE_CHANNEL_DOWN||
                (playerControls.getVisibility()!=View.VISIBLE&&(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN)))){
                if(event.getRepeatCount()==0)zap(key==KeyEvent.KEYCODE_CHANNEL_UP||key==KeyEvent.KEYCODE_DPAD_UP?1:-1);
                return true;
            }
            if(key==KeyEvent.KEYCODE_BACK){toggleFullscreen();return true;}
            if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){
                if(playerControls.getVisibility()!=View.VISIBLE){showPlaybackControls();return true;}
                resetControlTimeout();
            }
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
        stopPreview();
        focusedIndex = i;
        getPreferences(MODE_PRIVATE).edit().putString("lastChannel",catalog.get(i).name()).apply();
        if (route(i)==SourceRouter.Route.NATIVE) { playChannel(i); return; }
        stopPlayback();
        showIdle();
        fullscreen.setEnabled(false);
        fullscreen.setVisibility(View.GONE);
        preview(i);
        metrics.setText("Première image —   |   Interruptions —   |   Résolution —");
        ChannelCatalog.Channel c = catalog.get(i);
        if(route(i)==SourceRouter.Route.EMBEDDED){openEmbedded(i);return;}
        if (route(i)!=SourceRouter.Route.OFFICIAL_APP || !launchOfficial(c)) showProviderOptions(i);
    }
    private void reportStatus(String message){
        if(!full&&playbackMetadata.getVisibility()==View.VISIBLE)status.setText(message);
        else android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT).show();
    }
    private boolean isProviderInstalled(String pkg){
        if(pkg==null||pkg.isEmpty())return false;
        try{return getPackageManager().getLeanbackLaunchIntentForPackage(pkg)!=null;}
        catch(SecurityException ex){return false;}
    }
    private void refreshProviders(){
        java.util.Map<String,Boolean> installed=new java.util.HashMap<>();
        for(int i=0;i<catalog.size();i++){
            String pkg=catalog.get(i).appPackage();
            if(!installed.containsKey(pkg))installed.put(pkg,isProviderInstalled(pkg));
            installedProvider[i]=installed.get(pkg);
        }
    }
    private SourceRouter.Route route(int i){return SourceRouter.choose(channels[i].playable(),failedNative[i],installedProvider[i],OfficialPlayer.available(catalog.get(i).name()));}
    private void openStore(String pkg){
        if(!openUri("market://details?id="+pkg)&&!openUri("https://play.google.com/store/apps/details?id="+pkg))
            reportStatus("Google Play inaccessible sur cet appareil.");
    }
    private void openEmbedded(int i){
        if(!OfficialPlayer.available(catalog.get(i).name()))return;
        startActivity(new Intent(this,EmbeddedPlayerActivity.class));
    }
    private boolean launchOfficial(ChannelCatalog.Channel c){
        // Public HTTPS destination: only hand off to the publisher's installed package.
        // If it does not advertise an intent for the link, open its normal TV entry point.
        if(!c.appPackage().isEmpty()){
            try{
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(c.website())).setPackage(c.appPackage()));
                return true;
            }catch(android.content.ActivityNotFoundException|SecurityException ignored){}
        }
        return launchPackage(c.appPackage());
    }
    private void showSourceStatus(){
        refreshProviders();
        String[] rows=new String[catalog.size()];
        for(int i=0;i<rows.length;i++){
            ChannelCatalog.Channel c=catalog.get(i);
            String state=channels[i].playable()?(failedNative[i]?"Flux natif en échec":"Flux natif configuré"):
                OfficialPlayer.available(c.name())?"Lecteur intégré à tester":
                installedProvider[i]?"Application installée":"Service externe à installer / ouvrir";
            rows[i]=c.name()+" · "+state;
        }
        new AlertDialog.Builder(this).setTitle("Sources · Sans abonnement opérateur")
            .setItems(rows,(d,i)->showProviderOptions(i))
            .setNegativeButton("Retour",null).show();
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
        refreshProviders();
        if(channels[i].playable()){
            labels.add(failedNative[i]?"Réessayer le flux configuré":"Regarder dans Antenne.tv");
            actions.add(()->playChannel(i));
        }
        if(OfficialPlayer.available(c.name())){
            labels.add("Lecteur officiel YouTube (à tester)");actions.add(()->openEmbedded(i));
            labels.add("Direct YouTube · application externe");
            actions.add(()->{if(!openUri(OfficialPlayer.CHANNEL))reportStatus("YouTube ou un navigateur compatible est requis.");});
        }
        if (installedProvider[i]) {
            labels.add("Ouvrir " + c.service());
            actions.add(() -> {
                if (!launchOfficial(c)) reportStatus("Application non installée ou incompatible.");
            });
        }
        labels.add("Site officiel — " + c.service());
        actions.add(() -> {
            if (!openUri(c.website())) reportStatus("Site inaccessible : installez un service compatible.");
        });
        if (!c.appPackage().isEmpty()&&!installedProvider[i]) {
            labels.add("Installer " + c.service() + " (Google Play)");
            actions.add(() -> openStore(c.appPackage()));
        }
        labels.add("Configurer un flux autorisé");
        actions.add(() -> configure(i));
        android.app.Dialog dialog=new android.app.Dialog(this);
        LinearLayout panel=newSheet(dialog,true);
        FrameLayout.LayoutParams panelSize=(FrameLayout.LayoutParams)panel.getLayoutParams();
        panelSize.height=Math.min(dp(112+68*labels.size()),getResources().getDisplayMetrics().heightPixels-dp(40));panel.setLayoutParams(panelSize);
        LinearLayout bar=sheetHeader(panel,c.name(),"Choisir un service de diffusion");
        Button back=navButton("Retour",false,dialog::dismiss);bar.addView(back,new LinearLayout.LayoutParams(dp(100),dp(42)));
        LinearLayout list=sheetList(panel);
        java.util.ArrayList<View> rows=new java.util.ArrayList<>();
        for(int j=0;j<labels.size();j++){
            final int choice=j;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16),dp(8),dp(16),dp(8));row.setId(View.generateViewId());row.setFocusable(true);row.setClickable(true);
            rowFocus(row,false);row.setOnFocusChangeListener((v,f)->rowFocus(row,f));
            ImageView icon=new ImageView(this);icon.setImageDrawable(new UiIcon(j==labels.size()-1?"Sources":labels.get(j).startsWith("Site")?"Web":labels.get(j).startsWith("Installer")?"Store":"Regarder",BRAND_GOLD,dp(22)));icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            row.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
            TextView label=text(labels.get(j),17,INK);label.setTypeface(uiBold);label.setPadding(dp(12),0,dp(8),0);
            row.addView(label,new LinearLayout.LayoutParams(0,-2,1));row.addView(text("›",20,BRAND_GOLD));
            row.setContentDescription(labels.get(j));row.setOnClickListener(v->{dialog.dismiss();actions.get(choice).run();});
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,dp(64));size.topMargin=dp(4);list.addView(row,size);rows.add(row);
        }
        connectRows(rows,back);showSheet(dialog,panel,rows.get(0));
    }
    private void configure(int i) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText manifest = new EditText(this);
        manifest.setSingleLine(true); manifest.setHint("Manifeste HTTPS HLS ou DASH");
        if(channels[i].playable())manifest.setText(channels[i].manifest());
        EditText license = new EditText(this);
        license.setSingleLine(true); license.setHint("Licence Widevine HTTPS (facultative)");
        if(channels[i].playable()&&channels[i].license()!=null)license.setText(channels[i].license());
        CheckBox confirm = new CheckBox(this);
        confirm.setText("Le fournisseur autorise cette source dans un lecteur tiers.");
        TextView privacy=text("Stockage local sur cet appareil. Ne saisissez pas vos identifiants de plateforme.",12,MUTED);
        form.addView(privacy);
        form.addView(manifest); form.addView(license); form.addView(confirm);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("Source autorisée • "+channels[i].label())
            .setView(form).setPositiveButton("Enregistrer et tester",null).setNegativeButton("Annuler",null);
        if(channels[i].playable())builder.setNeutralButton("Retirer",(d,w)->{
            saveSource(i,new Source(catalog.get(i).name(),null,null,false));if(player==null)preview(focusedIndex);
        });
        AlertDialog dialog=builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Source source = new Source(channels[i].label(), manifest.getText().toString().trim(),
                    license.getText().toString().trim(), confirm.isChecked());
            if (!source.playable()) {
                reportStatus("Source refusée : HTTPS et autorisation confirmée requis.");
                manifest.setError("Source HTTPS et confirmation requises");
                return;
            }
            saveSource(i,source);
            dialog.dismiss();
            playChannel(i);
        }));
        dialog.show();
    }
    private void saveSource(int i,Source source){
        channels[i]=source;failedNative[i]=false;
        String key="source."+catalog.get(i).name();
        android.content.SharedPreferences.Editor e=getPreferences(MODE_PRIVATE).edit();
        if(source.playable())e.putString(key+".manifest",source.manifest()).putString(key+".license",source.license()).putBoolean(key+".authorized",true);
        else e.remove(key+".manifest").remove(key+".license").remove(key+".authorized");
        e.apply();
    }
    private void importPlaylistOptions(){
        new AlertDialog.Builder(this).setTitle("Importer une liste M3U autorisée")
            .setItems(new String[]{"Choisir un fichier M3U","Coller le texte M3U"},(d,w)->{
                if(w==1){playlistDialog("");return;}
                try{
                    Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    picker.addCategory(Intent.CATEGORY_OPENABLE);picker.setType("*/*");
                    startActivityForResult(picker,IMPORT_PLAYLIST);
                }catch(android.content.ActivityNotFoundException ex){playlistDialog("");}
            }).setNegativeButton("Retour",null).show();
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=IMPORT_PLAYLIST||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        network.execute(()->{
            try(java.io.InputStream in=getContentResolver().openInputStream(uri);
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
                if(in==null)throw new java.io.IOException();
                byte[] buf=new byte[4096];int n;
                while((n=in.read(buf))!=-1){if(out.size()+n>SourcePlaylist.MAX_CHARS)throw new java.io.IOException();out.write(buf,0,n);}
                String body=out.toString("UTF-8");
                runOnUiThread(()->{if(!isDestroyed())playlistDialog(body);});
            }catch(Exception ex){runOnUiThread(()->{if(!isDestroyed())reportStatus("Fichier illisible ou trop volumineux");});}
        });
    }
    private void playlistDialog(String initial){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(18),0,dp(18),0);
        EditText input=new EditText(this);input.setHint("#EXTM3U");input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(3);input.setMaxLines(5);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(SourcePlaylist.MAX_CHARS)});input.setText(initial);
        CheckBox consent=new CheckBox(this);consent.setText("J’ai l’autorisation du fournisseur pour lire ces flux dans un lecteur tiers.");
        form.addView(input);form.addView(consent);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Liste M3U · HLS / DASH HTTPS").setView(form)
            .setPositiveButton("Vérifier",null).setNegativeButton("Annuler",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{
                java.util.Map<Integer,Source> sources=SourcePlaylist.parse(input.getText().toString(),consent.isChecked());
                if(sources.isEmpty()){input.setError("Aucune chaîne reconnue avec un manifeste HTTPS compatible");return;}
                StringBuilder names=new StringBuilder();int replace=0;
                for(int i:sources.keySet()){
                    if(channels[i].playable())replace++;
                    if(names.length()>0)names.append(", ");names.append(catalog.get(i).name());
                }
                dialog.dismiss();
                new AlertDialog.Builder(this).setTitle(sources.size()+" chaîne(s) reconnue(s)")
                    .setMessage(names+"\n\nSources remplacées : "+replace+". La lecture reste à tester.")
                    .setPositiveButton("Importer",(confirm,w)->{
                        for(java.util.Map.Entry<Integer,Source> entry:sources.entrySet())saveSource(entry.getKey(),entry.getValue());
                        if(player==null)preview(focusedIndex);reportStatus("Sources importées");
                    }).setNegativeButton("Annuler",null).show();
            }catch(IllegalArgumentException ex){input.setError(ex.getMessage());}
        }));
        dialog.show();
    }
    private void playChannel(int index){
        if(!channels[index].playable())return;
        int previous=focusedIndex;focusedIndex=index;
        if(previous!=index)updateChannelFocus(channelButtons.get(previous),previous,false);
        updateChannelFocus(channelButtons.get(index),index,channelButtons.get(index).hasFocus());
        getPreferences(MODE_PRIVATE).edit().putString("lastChannel",catalog.get(index).name()).apply();
        failedNative[index]=false;
        play(channels[index]);playingIndex=index;
        if(!full)toggleFullscreen();else showPlaybackControls();
    }
    private void zap(int direction){
        int next=SourceRouter.nextNative(channels,playingIndex,direction,failedNative);
        if(next>=0)playChannel(next);else reportStatus("Aucune autre source intégrée configurée");
    }
    private void play(Source s) {
        if (!s.playable()) return;
        stopPreview();
        stopPlayback();
        showArtwork(null,Ambience.Category.DOCUMENTARY);
        started = SystemClock.elapsedRealtime();
        interruptions = 0;
        rendered = false;
        firstFrameMs = -1;
        playbackMetadata.setVisibility(View.VISIBLE);
        status.setTextColor(0xffbac7d7);
        title.setText(s.label());
        caption.setVisibility(View.VISIBLE);
        heroChannel.setVisibility(View.GONE);
        caption.setText(s.label().startsWith("Démo") ? "Échantillon public de démonstration • Pas une chaîne TNT" : "Source renseignée localement • Autorisation déclarée par l'utilisateur");
        placeholder.setText("Connexion au flux…");
        guideProgress.setVisibility(View.GONE);
        guideDetails.setVisibility(View.GONE);
        heroSynopsis.setVisibility(View.GONE);
        nextView.setVisibility(View.GONE);
        favorite.setVisibility(View.GONE);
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
                int failed=playingIndex;
                if(failed>=0){
                    failedNative[failed]=true;
                    if(full)toggleFullscreen();
                    stopPlayback();showIdle();fullscreen.setEnabled(false);fullscreen.setVisibility(View.GONE);
                    if(favoritesOnly&&!favorites.contains(catalog.get(failed).name()))setFavoritesOnly(false);
                    preview(failed);channelButtons.get(failed).requestFocus();
                    showProviderOptions(failed);
                    reportStatus("Lecture impossible · "+error.getErrorCodeName());
                }else{
                    showIdle();placeholder.setText("Lecture indisponible");status.setText("Échec · "+error.getErrorCodeName());
                }
            }
        });
        active.setMediaItem(mediaItem(s));
        active.prepare();
        active.play();
    }
    private MediaItem mediaItem(Source s){
        MediaItem.Builder item = new MediaItem.Builder().setUri(s.manifest());
        String path = Uri.parse(s.manifest()).getPath();
        if(path!=null)path=path.toLowerCase(java.util.Locale.ROOT);
        if (path != null && path.endsWith(".mpd")) item.setMimeType(MimeTypes.APPLICATION_MPD);
        if (path != null && path.endsWith(".m3u8")) item.setMimeType(MimeTypes.APPLICATION_M3U8);
        if (s.license() != null && !s.license().trim().isEmpty()) {
            item.setDrmConfiguration(new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                    .setLicenseUri(s.license()).build());
        }
        return item.build();
    }
    private long firstFrameMs = -1;
    private void refreshMetrics(long ms, VideoSize size) {
        if (ms >= 0) firstFrameMs = ms;
        metrics.setText("Première image " + firstFrameMs + " ms   |   Interruptions " + interruptions
            + "   |   " + size.width + " × " + size.height);
    }
    private void stopPlayback() {
        playingIndex=-1;
        if (guidePanel != null) guidePanel.animate().cancel();
        if (idleArt != null) idleArt.animate().cancel();
        if (artworkImage != null) artworkImage.animate().cancel();
        if (playerView != null) playerView.setVisibility(View.INVISIBLE);
        if (player != null) {
            ExoPlayer old = player;
            player = null;
            playerView.setPlayer(null);
            old.release();
        }
    }
    @Override protected void onStart() {
        super.onStart(); foreground=true;
        refreshProviders();
        tickHandler.removeCallbacks(guideTick);tickHandler.post(guideTick);
        if(!channelButtons.isEmpty()&&channelButtons.get(focusedIndex).hasFocus())schedulePreview(focusedIndex);
    }
    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(!hasFocus)stopPreview();
        else if(foreground&&!channelButtons.isEmpty()&&channelButtons.get(focusedIndex).hasFocus())schedulePreview(focusedIndex);
    }
    @Override protected void onStop() {
        foreground=false;
        tickHandler.removeCallbacks(guideTick);
        if(pendingPrefetch!=null)tickHandler.removeCallbacks(pendingPrefetch);
        if(artworkImage!=null){artworkImage.animate().cancel();artworkImage.setAlpha(1f);}
        if(artworkBack!=null){artworkBack.animate().cancel();artworkBack.setImageDrawable(null);}
        stopPreview();hidePlaybackControls();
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
    @Override protected void onDestroy() { tickHandler.removeCallbacksAndMessages(null); network.shutdownNow(); stopPreview(); stopPlayback(); super.onDestroy(); }
}
