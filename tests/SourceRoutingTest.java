package fr.antenne.poc;
import java.util.Map;
public final class SourceRoutingTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args) throws Exception{
        String list="#EXTM3U\n#EXTINF:-1,TF1\nhttps://example.test/a.m3u8\n"
            +"#EXTINF:-1 tvg-name=\"News, France\",France 2\nhttps://example.test/b.MPD?x=1\n"
            +"#EXTINF:-1,M6\nhttp://example.test/not-https.m3u8\n"
            +"#EXTINF:-1,ARTE\nhttps://example.test/a.m3u8\n#EXTINF:-1,ARTE\nhttps://example.test/b.m3u8\n"
            +"#EXTINF:-1,Unknown\nhttps://example.test/c.m3u8\n#EXTINF:-1,France 3\nhttps://example.test/site\n";
        Map<Integer,Source> sources=SourcePlaylist.parse(list,true);
        check(sources.size()==2&&sources.get(0).playable()&&sources.get(1).playable());
        check(!sources.containsKey(5)&&!sources.containsKey(6));
        for(String invalid:new String[]{"#EXTM3U\n#EXT-X-VERSION:3\n","#EXTM3U\n#KODIPROP:inputstream.adaptive.license_key=example\n","bad"}){
            try{SourcePlaylist.parse(invalid,true);throw new AssertionError("Rejected input expected");}catch(IllegalArgumentException expected){}
        }
        try{SourcePlaylist.parse(list,false);throw new AssertionError("Consent required");}catch(IllegalArgumentException expected){}
        check(SourceRouter.choose(true,false,true)==SourceRouter.Route.NATIVE);
        check(SourceRouter.choose(true,true,true)==SourceRouter.Route.RETRY);
        check(SourceRouter.choose(false,false,true)==SourceRouter.Route.OFFICIAL_APP);
        check(SourceRouter.choose(false,false,false)==SourceRouter.Route.OPTIONS);
        check(SourceRouter.choose(false,false,true,true)==SourceRouter.Route.OFFICIAL_APP);
        check(SourceRouter.choose(false,false,false,true)==SourceRouter.Route.EMBEDDED);
        check(SourceRouter.choose(true,false,true,true)==SourceRouter.Route.NATIVE);
        check(SourceRouter.choose(true,true,true,true)==SourceRouter.Route.RETRY);
        check(OfficialPlayer.available("France 24")&&!OfficialPlayer.available("TF1")&&!OfficialPlayer.available("M6"));
        String testId="Abcdef12345"; // synthetic identifier; no network request
        java.net.URI channel=java.net.URI.create(OfficialPlayer.CHANNEL);
        check(OfficialPlayer.embedUrl(testId).equals("https://www.youtube.com/embed/"+testId));
        check(testId.equals(OfficialPlayer.resolve(channel,u->"/watch?v="+testId)));
        check(testId.equals(OfficialPlayer.resolve(channel,u->"https://youtu.be/"+testId)));
        check(OfficialPlayer.resolve(channel,u->"/watch?v=l8PMl7tUDIE")==null);
        check(OfficialPlayer.resolve(channel,u->"https://evil.example/watch?v="+testId)==null);
        check(OfficialPlayer.resolve(channel,u->"http://www.youtube.com/watch?v="+testId)==null);
        check(OfficialPlayer.resolve(channel,u->"/watch?v="+testId+"&v="+testId)==null);
        check(OfficialPlayer.resolve(channel,u->OfficialPlayer.CHANNEL)==null);
        check(OfficialPlayer.resolve(channel,u->null)==null);
        Source[] all={sources.get(0),sources.get(1),new Source("France 3",null,null,false)};
        check(SourceRouter.nextNative(all,0,1,new boolean[3])==1);
        check(SourceRouter.nextNative(all,0,-1,new boolean[3])==1);
        check(SourceRouter.nextNative(all,1,1,new boolean[3])==0);
        check(SourceRouter.nextNative(all,0,1,new boolean[]{false,true,false})==-1);
        check(SourceRouter.nextNative(all,-1,1,new boolean[3])==-1);
        System.out.println("Authorized playlist parsing, authorization, ambiguity, routes and native zapping passed");
    }
}
