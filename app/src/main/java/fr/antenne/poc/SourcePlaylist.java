package fr.antenne.poc;

import java.net.URI;
import java.util.*;

/** Imports user-authorized, plain HTTPS HLS/DASH channel lists, not stream extraction. */
public final class SourcePlaylist {
    public static final int MAX_CHARS=262144;
    private SourcePlaylist(){}
    public static Map<Integer,Source> parse(String text,boolean authorized){
        if(!authorized)throw new IllegalArgumentException("Confirmation de l’autorisation requise");
        if(text==null||text.length()>MAX_CHARS)throw new IllegalArgumentException("Liste trop volumineuse");
        if(text.startsWith("\uFEFF"))text=text.substring(1);
        String[] lines=text.split("\\r?\\n");
        if(lines.length==0||!lines[0].trim().startsWith("#EXTM3U"))throw new IllegalArgumentException("Une liste M3U étendue est requise");
        Map<Integer,Source> results=new LinkedHashMap<>();
        Set<Integer> ambiguous=new HashSet<>();
        String name=null;
        for(int i=1;i<lines.length;i++){
            String line=lines[i].trim();
            if(line.isEmpty())continue;
            if(line.startsWith("#EXT-X-")||line.startsWith("#EXTVLCOPT")||line.startsWith("#KODIPROP"))
                throw new IllegalArgumentException("Liste de chaînes simple requise, sans options de lecteur ou clés");
            if(line.startsWith("#EXTINF:")){
                boolean quoted=false;int comma=-1;
                for(int p=8;p<line.length();p++){
                    char c=line.charAt(p);
                    if(c=='"')quoted=!quoted;
                    if(c==','&&!quoted){comma=p;break;}
                }
                name=comma>=0?line.substring(comma+1).trim():null;
            }else if(!line.startsWith("#")){
                if(name!=null&&isManifest(line)){
                    for(int j=0;j<ChannelCatalog.ALL.size();j++){
                        String label=ChannelCatalog.ALL.get(j).name();
                        if(!ProgrammeGuide.normalized(name).equals(ProgrammeGuide.normalized(label)))continue;
                        if(ambiguous.contains(j))break;
                        Source previous=results.get(j);
                        if(previous!=null&&!previous.manifest().equals(line)){
                            results.remove(j);ambiguous.add(j);
                        }else results.put(j,new Source(label,line,null,true));
                        break;
                    }
                }
                name=null;
            }
        }
        return Collections.unmodifiableMap(results);
    }
    private static boolean isManifest(String s){
        if(!Source.https(s))return false;
        String p=URI.create(s).getPath();
        if(p==null)return false;
        p=p.toLowerCase(Locale.ROOT);
        return p.endsWith(".m3u8")||p.endsWith(".mpd");
    }
}
