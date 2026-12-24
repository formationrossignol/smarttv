package fr.antenne.poc;

import java.util.List;
import java.util.Arrays;
import java.util.Collections;

/** Official viewing destinations, not native media URLs. National TNT numbering follows Arcom. */
public final class ChannelCatalog {
    public static final class Channel {
        private final int number;
        private final String name, service, appPackage, website;
        private final boolean molotovBasic;
        Channel(int number, String name, String service, String appPackage, String website, boolean molotovBasic) {
            this.number = number; this.name = name; this.service = service;
            this.appPackage = appPackage; this.website = website; this.molotovBasic = molotovBasic;
        }
        public int number() { return number; }
        public String name() { return name; }
        public String service() { return service; }
        public String appPackage() { return appPackage; }
        public String website() { return website; }
        public boolean molotovBasic() { return molotovBasic; }
        public String displayNumber() { return number > 0 ? (number < 10 ? "0" : "") + number : "WEB"; }
    }
    private static Channel tf1(int number, String name) {
        String slug = number == 20 ? "tf1-series-films" : name.toLowerCase(java.util.Locale.ROOT);
        return new Channel(number, name, "TF1+", "fr.tf1.mytf1", "https://www.tf1.fr/" + slug + "/direct", false);
    }
    private static Channel m6(int number, String name) {
        return new Channel(number, name, "M6+", "fr.m6.m6replay", "https://www.m6.fr/" + name.toLowerCase(java.util.Locale.ROOT) + "/direct", false);
    }
    private static Channel france(int number, String name, boolean molotovBasic) {
        return new Channel(number, name, "france.tv", "fr.francetv.pluzz", "https://www.france.tv/", molotovBasic);
    }
    private static Channel rmc(int number, String name) {
        String url = number == 13 ? "https://www.rmcbfmplay.com/direct-tv/bfm-tv" : number == 24 ? "https://www.rmcbfmplay.com/direct-tv/rmc-decouverte" : "https://www.rmcbfmplay.com/";
        return new Channel(number, name, "RMC+", "com.nextinteractive.rmcbfmplay.tv", url, true);
    }
    private static Channel canal(int number, String name) {
        return new Channel(number, name, "CANAL+", "com.canal.android.canal", "https://www.canalplus.com/", true);
    }
    public static final List<Channel> ALL = Collections.unmodifiableList(Arrays.asList(
            tf1(1, "TF1"),
            france(2, "France 2", true),
            france(3, "France 3", true),
            france(4, "France 4", true),
            france(5, "France 5", true),
            m6(6, "M6"),
            new Channel(7, "ARTE", "ARTE", "tv.arte.plus7", "https://www.arte.tv/fr/direct/", true),
            new Channel(8, "LCP / Public Sénat", "TF1+", "fr.tf1.mytf1", "https://www.tf1.fr/lcp-public-senat/direct", false),
            m6(9, "W9"),
            tf1(10, "TMC"),
            tf1(11, "TFX"),
            m6(12, "Gulli"),
            rmc(13, "BFMTV"),
            canal(14, "CNEWS"),
            tf1(15, "LCI"),
            france(16, "Franceinfo", true),
            canal(17, "CSTAR"),
            new Channel(18, "T18", "T18", "", "https://t18.fr/direct", true),
            new Channel(19, "NOVO19", "TF1+", "fr.tf1.mytf1", "https://www.tf1.fr/novo19/direct", true),
            tf1(20, "TF1 Séries Films"),
            new Channel(21, "L’Équipe", "TF1+", "fr.tf1.mytf1", "https://www.tf1.fr/l-equipe/direct", true),
            m6(22, "6ter"),
            rmc(23, "RMC Story"),
            rmc(24, "RMC Découverte"),
            rmc(25, "RMC Life"),
            new Channel(0, "France 24", "France 24", "com.france24.androidapp.gtv", "https://www.france24.com/fr/", true),
            new Channel(0, "TV5 Monde", "TV5MONDE", "fr.tv5monde.androidtv", "https://europe.tv5monde.com/fr/direct", false)
    ));
    private ChannelCatalog() {}
}
