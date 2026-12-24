package fr.antenne.poc;

/** Only editorially verified official player identifiers, never media manifests. */
public final class OfficialPlayer {
    private OfficialPlayer() {}
    public static final String FRANCE24_VIDEO = "l8PMl7tUDIE";
    public static boolean available(String name){return "France 24".equals(name);}
    public static String embedUrl(){return "https://www.youtube.com/embed/"+FRANCE24_VIDEO;}
    public static String watchUrl(){return "https://www.youtube.com/watch?v="+FRANCE24_VIDEO;}
}
