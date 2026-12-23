package fr.antenne.poc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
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
    private TextView title, status, metrics, placeholder, caption, mode;
    private View idleArt, header, lower, labPanel;
    private FrameLayout stage;
    private LinearLayout.LayoutParams stageNormal;
    private Button labToggle, fullscreen, sourceSettings;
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
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACK);
        root.setPadding(dp(36), dp(12), dp(36), dp(14));
        setContentView(root);
        for (int i=0; i<catalog.size(); i++) channels[i] = new Source(catalog.get(i).name(), null, null, false);

        LinearLayout top = new LinearLayout(this);
        header = top;
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView wordmark = text("antenne.", 34, INK);
        wordmark.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        wordmark.setLetterSpacing(-0.035f);
        top.addView(wordmark, new LinearLayout.LayoutParams(0, -2, 1));
        mode = text("DIRECT", 12, GOLD);
        mode.setLetterSpacing(.17f);
        mode.setPadding(dp(14), 0, dp(18), 0);
        top.addView(mode);
        sourceSettings = actionButton("Sources", () -> showProviderOptions(focusedIndex));
        LinearLayout.LayoutParams sourceParams = new LinearLayout.LayoutParams(dp(105), dp(40));
        sourceParams.rightMargin = dp(10);
        top.addView(sourceSettings, sourceParams);
        labToggle = actionButton("Laboratoire", this::toggleLab);
        top.addView(labToggle, new LinearLayout.LayoutParams(dp(145), dp(42)));
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(58)));

        stage = new FrameLayout(this);
        stage.setBackground(shape(Color.BLACK, false, 12));
        stage.setClipToOutline(true);
        stage.setClipChildren(true);
        stage.setClipToPadding(true);
        stageNormal = new LinearLayout.LayoutParams(-1, 0, 1);
        stageNormal.topMargin = dp(8);
        root.addView(stage, stageNormal);
        playerView = new PlayerView(this);
        playerView.setUseController(false);
        playerView.setFocusable(false);
        stage.addView(playerView, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout artwork = new FrameLayout(this);
        idleArt = artwork;
        ImageView background = new ImageView(this);
        background.setImageResource(R.drawable.evening_alps);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        background.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        artwork.addView(background, new FrameLayout.LayoutParams(-1, -1));
        View scrim = new View(this);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.argb(184,9,10,12), Color.argb(22,9,10,12), Color.argb(4,9,10,12)}));
        artwork.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        stage.addView(artwork, new FrameLayout.LayoutParams(-1, -1));

        placeholder = text("TF1", 25, INK);
        placeholder.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        placeholder.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        placeholder.setPadding(dp(20), dp(13), dp(20), dp(13));
        placeholder.setBackground(glass(false, 12));
        placeholder.setElevation(dp(8));
        FrameLayout.LayoutParams glassParams = new FrameLayout.LayoutParams(dp(310), -2, Gravity.BOTTOM | Gravity.START);
        glassParams.setMargins(dp(22), dp(16), dp(22), dp(20));
        stage.addView(placeholder, glassParams);

        LinearLayout bottom = new LinearLayout(this);
        lower = bottom;
        bottom.setOrientation(LinearLayout.VERTICAL);
        root.addView(bottom, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout metadata = new LinearLayout(this);
        metadata.setGravity(Gravity.CENTER_VERTICAL);
        metadata.setPadding(0, dp(11), 0, dp(11));
        LinearLayout now = new LinearLayout(this);
        now.setOrientation(LinearLayout.VERTICAL);
        title = text("Chaînes nationales", 22, INK);
        title.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        caption = text("25 chaînes de la TNT · 2 chaînes bonus", 12, MUTED);
        now.addView(title);
        now.addView(caption);
        metadata.addView(now, new LinearLayout.LayoutParams(0, -2, 1));
        status = text("Applications officielles", 13, GOLD);
        status.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        status.setMaxWidth(dp(230));
        metadata.addView(status);
        fullscreen = actionButton("Plein écran", this::toggleFullscreen);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(132), dp(42));
        fp.leftMargin = dp(14);
        metadata.addView(fullscreen, fp);
        fullscreen.setEnabled(false);
        bottom.addView(metadata, new LinearLayout.LayoutParams(-1, -2));

        View rule = new View(this);
        rule.setBackgroundColor(LINE);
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
            Button tile = channelButton(entry.displayNumber(), entry.name(), () -> selectChannel(index));
            tile.setOnLongClickListener(v -> { configure(index); return true; });
            tile.setOnFocusChangeListener((v, focused) -> {
                updateFocus(tile, PANEL, focused);
                if (focused) {
                    focusedIndex = index;
                    channelScroll.smoothScrollTo(Math.max(0, tile.getLeft() - dp(22)), 0);
                    if (player == null) preview(index);
                }
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(158), dp(68));
            cp.rightMargin = dp(12);
            rail.addView(tile, cp);
            channelButtons.add(tile);
        }
        channelScroll.addView(rail);
        bottom.addView(channelScroll, new LinearLayout.LayoutParams(-1, dp(91)));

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
            tile.setNextFocusUpId(sourceSettings.getId());
        }
        sourceSettings.setNextFocusDownId(channelButtons.get(0).getId());
        labToggle.setNextFocusDownId(channelButtons.get(0).getId());
        preview(0);
        channelButtons.get(0).requestFocus();
    }
    private void preview(int index) {
        ChannelCatalog.Channel c = catalog.get(index);
        title.setText(c.name());
        caption.setText(channels[index].playable() ? "Source native renseignée" : "Via " + c.service() + " · Sélection de la chaîne dans le service");
        status.setText(channels[index].playable() ? "Lecteur intégré" : "Service officiel");
        String label = c.name() + "\nAperçu d’ambiance · pas le direct";
        android.text.SpannableString styled = new android.text.SpannableString(label);
        int start = c.name().length() + 1;
        styled.setSpan(new android.text.style.RelativeSizeSpan(.52f), start, label.length(), 0);
        styled.setSpan(new android.text.style.ForegroundColorSpan(MUTED), start, label.length(), 0);
        styled.setSpan(new android.text.style.TypefaceSpan("sans-serif"), start, label.length(), 0);
        placeholder.setText(styled);
    }
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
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
    private Button actionButton(String label, Runnable action) {
        Button b = new Button(this);
        b.setId(View.generateViewId());
        b.setAllCaps(false);
        b.setText(label);
        b.setTextSize(13);
        b.setTextColor(INK);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), 0, dp(8), 0);
        applyFocus(b, RAIL, action);
        return b;
    }
    private Button channelButton(String number, String name, Runnable action) {
        Button b = new Button(this);
        b.setId(View.generateViewId());
        b.setAllCaps(false);
        android.text.SpannableString label = new android.text.SpannableString(number + "    " + name);
        label.setSpan(new android.text.style.ForegroundColorSpan(GOLD), 0, number.length(), 0);
        label.setSpan(new android.text.style.RelativeSizeSpan(.65f), 0, number.length(), 0);
        b.setText(label);
        b.setContentDescription("Chaîne " + number + " " + name);
        b.setTextSize(17);
        b.setSingleLine(false);
        b.setMaxLines(2);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(INK);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(dp(18), 0, dp(15), 0);
        applyFocus(b, PANEL, action);
        return b;
    }
    private void applyFocus(Button b, int base, Runnable action) {
        b.setBackground(glass(false, 10));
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
        b.setBackground(glass(focused, 10));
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
            mode.setText("LABORATOIRE");
            labPanel.setAlpha(0f);
            labPanel.setTranslationY(dp(8));
            labPanel.setVisibility(View.VISIBLE);
            labPanel.animate().alpha(1f).translationY(0).setDuration(200).start();
        } else {
            mode.setText("DIRECT");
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
        placeholder.animate().cancel();
        placeholder.setAlpha(1f);
        placeholder.setVisibility(View.VISIBLE);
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
        stopPlayback();
        started = SystemClock.elapsedRealtime();
        interruptions = 0;
        rendered = false;
        firstFrameMs = -1;
        title.setText(s.label());
        caption.setText(s.label().startsWith("Démo") ? "Échantillon public de démonstration • Pas une chaîne TNT" : "Source renseignée localement • Autorisation déclarée par l'utilisateur");
        placeholder.setText("Connexion au flux…");
        showIdle();
        fullscreen.setEnabled(true);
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
                placeholder.animate().alpha(0f).setDuration(210).withEndAction(() -> {
                    if (player == active) placeholder.setVisibility(View.GONE);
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
        if (placeholder != null) placeholder.animate().cancel();
        if (idleArt != null) idleArt.animate().cancel();
        if (player != null) {
            ExoPlayer old = player;
            player = null;
            playerView.setPlayer(null);
            old.release();
        }
    }
    @Override protected void onStop() {
        if (full) toggleFullscreen();
        stopPlayback();
        if (placeholder != null) {
            showIdle();
            fullscreen.setEnabled(false);
            preview(focusedIndex);
        }
        super.onStop();
    }
    @Override protected void onDestroy() { stopPlayback(); super.onDestroy(); }
}
