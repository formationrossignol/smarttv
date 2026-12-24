package fr.antenne.poc;

import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;

final class MediaItems {
    private MediaItems(){}
    static MediaItem authorized(Source source){
        if(!source.playable())throw new IllegalArgumentException("Source non autorisée");
        MediaItem.Builder item=new MediaItem.Builder().setUri(source.manifest());
        String path=Uri.parse(source.manifest()).getPath();
        if(path!=null){
            path=path.toLowerCase(java.util.Locale.ROOT);
            if(path.endsWith(".mpd"))item.setMimeType(MimeTypes.APPLICATION_MPD);
            if(path.endsWith(".m3u8"))item.setMimeType(MimeTypes.APPLICATION_M3U8);
        }
        if(source.license()!=null&&!source.license().trim().isEmpty()){
            item.setDrmConfiguration(new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                .setLicenseUri(source.license()).build());
        }
        return item.build();
    }
}
