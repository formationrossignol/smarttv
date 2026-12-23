package fr.antenne.poc;

import java.net.URI;

/** Media references are configured only after authorization; official webpages are not manifests. */
public final class Source {
    private final String label, manifest, license;
    private final boolean authorized;

    public Source(String label, String manifest, String license, boolean authorized) {
        this.label = label;
        this.manifest = manifest;
        this.license = license;
        this.authorized = authorized;
    }
    public String label() { return label; }
    public String manifest() { return manifest; }
    public String license() { return license; }
    public boolean playable() {
        return authorized && https(manifest) && (license == null || license.trim().isEmpty() || https(license));
    }
    static boolean https(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getUserInfo() == null && uri.getFragment() == null;
        } catch (IllegalArgumentException ex) { return false; }
    }
}
