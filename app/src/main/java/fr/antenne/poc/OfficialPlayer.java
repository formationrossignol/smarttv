package fr.antenne.poc;

import java.net.URI;
import java.net.HttpURLConnection;
import java.util.HashSet;
import java.util.Set;

/** Resolve only public HTTP redirects published by the broadcaster. No page scraping or media downloads. */
public final class OfficialPlayer {
    private OfficialPlayer() {}
    public static final String CHANNEL = "https://www.youtube.com/channel/UCCCPCZNChQdGa9EkATeye4g/live";
    public static final String BROADCASTER_LINK = "https://f24.my/YTliveFR";
    // Reported unavailable by a real-device/emulator test on 2026-12-24.
    private static final String UNAVAILABLE = "l8PMl7tUDIE";

    public static boolean available(String name){return "France 24".equals(name);}
    public static String embedUrl(String video){
        if(!validId(video))throw new IllegalArgumentException("Invalid video ID");
        return "https://www.youtube.com/embed/"+video;
    }
    private static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9_-]{11}")&&!UNAVAILABLE.equals(id);}
    private static boolean youtube(URI u){
        String host=u.getHost();
        return "www.youtube.com".equals(host)||"youtube.com".equals(host)||"m.youtube.com".equals(host);
    }
    private static boolean safe(URI uri){
        return Source.https(uri.toString())&&(uri.getPort()==-1||uri.getPort()==443);
    }

    /** Parse a standard public video destination; never use arbitrary query parameters as URLs. */
    static String videoId(URI uri){
        if(!safe(uri))return null;
        String id=null;
        if("youtu.be".equals(uri.getHost())&&uri.getPath()!=null&&uri.getPath().matches("/[A-Za-z0-9_-]{11}")){
            id=uri.getPath().substring(1);
        }else if(youtube(uri)&&"/watch".equals(uri.getPath())&&uri.getRawQuery()!=null){
            for(String part:uri.getRawQuery().split("&")){
                if(part.startsWith("v=")){
                    if(id!=null)return null;
                    id=part.substring(2);
                }
            }
        }
        return validId(id)?id:null;
    }

    private static boolean resolverPage(URI u){
        if(!safe(u))return false;
        if("f24.my".equals(u.getHost()))return "/YTliveFR".equals(u.getPath())&&u.getRawQuery()==null;
        if(!youtube(u))return false;
        String p=u.getPath();
        return "/channel/UCCCPCZNChQdGa9EkATeye4g/live".equals(p)
            ||"/@FRANCE24/live".equalsIgnoreCase(p);
    }

    interface Redirect { String location(URI from) throws Exception; }
    // A redirect sequence is bounded and restricted to the known channel and broadcaster URL.
    static String resolve(URI start,Redirect redirects) throws Exception{
        Set<URI> seen=new HashSet<>();
        URI current=start;
        for(int hops=0;hops<5;hops++){
            if(!resolverPage(current)||!seen.add(current))return null;
            String location=redirects.location(current);
            if(location==null)return null;
            URI target=current.resolve(location);
            String video=videoId(target);
            if(video!=null)return video;
            current=target;
        }
        return null;
    }

    private static String redirect(URI from) throws Exception{
        HttpURLConnection c=(HttpURLConnection)from.toURL().openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(4000);c.setReadTimeout(4000);
        // No reading response bodies, no media retrieval, no cookies or credentials.
        c.setRequestMethod("GET");
        try {
            int code=c.getResponseCode();
            if(code==301||code==302||code==303||code==307||code==308)return c.getHeaderField("Location");
            return null;
        }finally{c.disconnect();}
    }
    public static String resolveLive(){
        // If the channel page does not redirect to a video, do not parse its HTML.
        for(String url:new String[]{CHANNEL,BROADCASTER_LINK}){
            try{
                String id=resolve(URI.create(url),OfficialPlayer::redirect);
                if(id!=null)return id;
            }catch(Exception ignored){}
        }
        return null;
    }
}
