package fr.antenne.poc;
public class SourceTest {
    private static int n;
    private static void check(boolean value) {
        n++;
        if (!value) throw new AssertionError("case " + n);
    }
    public static void main(String[] args) {
        check(!new Source("TF1", null, null, false).playable());
        check(!new Source("M6", null, null, false).playable());
        check(!new Source("Demo", "https://example.test/x.mpd", null, false).playable());
        check(new Source("Demo", "https://example.test/x.mpd", null, true).playable());
        check(new Source("Demo", "https://example.test/x.mpd", "https://license.example.test/api", true).playable());
        check(!new Source("Demo", "http://example.test/x.mpd", null, true).playable());
        check(!new Source("Demo", "https://example.test/x.mpd", "http://example.test/lic", true).playable());
        check(!new Source("Demo", "file:///test.mp4", null, true).playable());
        check(!new Source("Demo", "https://x:y@example.test/video", null, true).playable());
        check(!new Source("Demo", "https://example.test/video#token", null, true).playable());
        check(!new Source("Demo", "https://", null, true).playable());
        System.out.println(n + " source checks passed");
    }
}
