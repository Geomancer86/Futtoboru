package com.rndmodgames.futtoboru.engine.era;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * ENGREV-10: a data source in words for a screen: "Wikipedia: Penalty kick (association football)" for a link, the
 * text itself when it is not one. Reads only the string, so it names no site or country.
 */
public final class SourceLabel {

    private SourceLabel() {
    }

    /** @return a readable label for {@code source} (a link or a note); "" for null */
    public static String of(String source) {
        if (source == null || source.isBlank()) {
            return "";
        }
        String s = source.trim();
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            return s;
        }
        URI uri;
        try {
            uri = URI.create(s);
        } catch (IllegalArgumentException e) {
            return s;
        }
        if (uri.getHost() == null) {
            return s;
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        String[] labels = host.split("\\.");
        String site = labels.length >= 2 ? labels[labels.length - 2] : host;
        if (labels.length >= 3 && labels[labels.length - 2].length() <= 3) { // co.uk and the like
            site = labels[labels.length - 3];
        }
        site = site.isEmpty() ? host : Character.toUpperCase(site.charAt(0)) + site.substring(1);
        String path = uri.getRawPath() == null ? "" : uri.getRawPath().replaceAll("/+$", "");
        String page = path.isEmpty() ? "" : path.substring(path.lastIndexOf('/') + 1);
        page = URLDecoder.decode(page.replace("+", "%2B"), StandardCharsets.UTF_8).replace('_', ' ')
                .replaceFirst("\\.(html?|md|php|pdf)$", "");
        if (page.isBlank() || page.length() > 70) {
            return site;
        }
        if (!page.contains(" ") && page.contains("-")) {
            page = page.replace('-', ' ');
        }
        return site + ": " + page;
    }
}
