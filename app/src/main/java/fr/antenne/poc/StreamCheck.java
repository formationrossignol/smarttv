package fr.antenne.poc;

/** Pure decision policy; no source URL, no credentials. */
final class StreamCheck {
    static final long OBSERVATION_MS=45000;
    static final long MIN_PLAY_MS=40000;
    static boolean passed(boolean live, long playingMs, int frames, boolean needsDrm,
                          boolean drmKeys, int height, boolean fullHd){
        return live && playingMs>=MIN_PLAY_MS && frames>=300 && height>0
                && (!needsDrm||drmKeys) && (!fullHd||height>=1080);
    }
    private StreamCheck(){}
}
