package fr.antenne.poc;

/** Configuration state is not a guarantee of actual playback or subscription rights. */
public final class SourceRouter {
    public enum Route { NATIVE, RETRY, EMBEDDED, OFFICIAL_APP, OPTIONS }
    private SourceRouter(){}
    public static Route choose(boolean configured,boolean failed,boolean officialApp){
        return choose(configured,failed,officialApp,false);
    }
    public static Route choose(boolean configured,boolean failed,boolean officialApp,boolean embedded){
        if(configured)return failed?Route.RETRY:Route.NATIVE;
        if(embedded)return Route.EMBEDDED;
        return officialApp?Route.OFFICIAL_APP:Route.OPTIONS;
    }
    public static int nextNative(Source[] sources,int current,int direction,boolean[] failed){
        if(current<0||current>=sources.length||direction==0)return -1;
        for(int offset=1;offset<sources.length;offset++){
            int i=Math.floorMod(current+(direction>0?offset:-offset),sources.length);
            if(sources[i]!=null&&sources[i].playable()&&!failed[i])return i;
        }
        return -1;
    }
}
