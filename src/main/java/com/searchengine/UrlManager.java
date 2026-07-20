package com.searchengine;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;

public class UrlManager {

    private static final String[] BLOCKED_PREFIXES = { "mailto:", "tel:", "/admin", "/_next", "/favicon" };
    private static final String[] BLOCKED_EXTENSIONS = { ".png", ".jpg", ".jpeg", ".svg", ".webp", ".css", ".js", ".pdf" };

    public static List<String> filterPipeline(List<String> links) {
        List<String> cleaned = new ArrayList<>();
        for (String link : links) {
            int idx = link.indexOf('#');
            String clean = idx >= 0 ? link.substring(0, idx) : link;
            if (clean.isEmpty() || clean.equals("/")) continue;
            boolean blockedExt = false;
            for (String ext : BLOCKED_EXTENSIONS) {
                if (clean.endsWith(ext)) { blockedExt = true; break; }
            }
            if (blockedExt) continue;
            boolean blockedPref = false;
            for (String pref : BLOCKED_PREFIXES) {
                if (clean.startsWith(pref)) { blockedPref = true; break; }
            }
            if (blockedPref) continue;
            cleaned.add(clean);
        }
        return cleaned;
    }

    public static List<String> getUniqueUrls(List<String> filteredLinks) {
        return new ArrayList<>(new LinkedHashSet<>(filteredLinks));
    }

    public static List<String> convertIntoAbsoluteUrls(List<String> uniqueLinks, String baseUrl) {
        List<String> absolute = new ArrayList<>();
        URI base = URI.create(baseUrl);
        for (String link : uniqueLinks) {
            try {
                absolute.add(base.resolve(link).toString());
            } catch (IllegalArgumentException e) {
                // skip invalid
            }
        }
        return absolute;
    }

    public static boolean isValidArticleUrl(String url, String seedDomain) {
        try {
            URI parsed = new URI(url);
            String host = parsed.getHost();
            String path = parsed.getPath();
            if (host == null || !host.equals(seedDomain)) return false;
            if (path == null || !path.startsWith("/wiki/")) return false;
            if (parsed.getQuery() != null && !parsed.getQuery().isEmpty()) return false;
            String pageTitle = path.substring("/wiki/".length());
            if (pageTitle.contains(":")) return false;
            return true;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
