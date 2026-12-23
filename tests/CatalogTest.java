package fr.antenne.poc;
import java.util.HashSet;
public final class CatalogTest {
    public static void main(String[] args) {
        if (ChannelCatalog.ALL.size() != 27) throw new AssertionError("Expected 25 national + 2 bonus");
        HashSet<String> names = new HashSet<>();
        for (int i = 0; i < ChannelCatalog.ALL.size(); i++) {
            ChannelCatalog.Channel c = ChannelCatalog.ALL.get(i);
            if (i < 25 && c.number() != i+1) throw new AssertionError("Invalid numbering");
            if (i >= 25 && c.number() != 0) throw new AssertionError("Bonus is not TNT");
            if (!Source.https(c.website()) || !names.add(c.name())) throw new AssertionError("Bad channel");
            if (c.number() == 1 || c.number() == 6) {
                if (c.molotovBasic()) throw new AssertionError("TF1 / M6 are not in Basic");
            }
        }
        if (!"TF1+".equals(ChannelCatalog.ALL.get(0).service()) ||
            !"M6+".equals(ChannelCatalog.ALL.get(5).service())) throw new AssertionError("Invalid services");
        System.out.println("27 catalog entries validated (25 national and 2 bonus)");
    }
}
