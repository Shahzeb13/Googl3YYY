package com.searchengine;

import java.net.URI;
import java.util.*;
import java.util.concurrent.*;

public class Crawler {

    static class CrawlConfig {
        final String name;
        final String seedUrl;
        final String domain;
        final List<String> allowedPrefixes;
        final List<String> rejectPaths;
        final boolean rejectQuery;
        final int minPathDepth;

        CrawlConfig(String name, String seedUrl, String domain, List<String> allowedPrefixes, List<String> rejectPaths, boolean rejectQuery, int minPathDepth) {
            this.name = name;
            this.seedUrl = seedUrl;
            this.domain = domain;
            this.allowedPrefixes = allowedPrefixes;
            this.rejectPaths = rejectPaths;
            this.rejectQuery = rejectQuery;
            this.minPathDepth = minPathDepth;
        }
    }

    private static final List<CrawlConfig> CONFIGS = Arrays.asList(
        new CrawlConfig("wiki",  "https://en.wikipedia.org/",           "en.wikipedia.org",      List.of("/wiki/"),               List.of(":"),  true, 2),
        new CrawlConfig("reddit","https://www.reddit.com/r/all/top/",  "www.reddit.com",        List.of("/r/", "/u/"),            List.of(),     true, 2),
        new CrawlConfig("so",    "https://stackoverflow.com/",         "stackoverflow.com",     List.of("/questions/"),           List.of(),     true, 2),
        new CrawlConfig("mdn",   "https://developer.mozilla.org/",     "developer.mozilla.org", List.of("/en-US/docs/"),           List.of(),     true, 2),
        new CrawlConfig("gh",    "https://github.com/trending",        "github.com",            List.of("/"),                     List.of(),     true, 2)
    );

    private static final int MAX_DOCS_PER_DOMAIN = 200;
    private static final int CRAWL_DELAY_MS = 500;

    private final List<CrawledPage> allDocs = Collections.synchronizedList(new ArrayList<>());

    public void crawl() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!allDocs.isEmpty()) {
                DatabaseManager.getInstance().saveDocuments(new ArrayList<>(allDocs));
                System.out.println("Saved " + allDocs.size() + " docs before exit.");
            }
        }));

        System.out.println("Starting " + CONFIGS.size() + " crawlers:\n");

        ExecutorService pool = Executors.newFixedThreadPool(CONFIGS.size());

        for (CrawlConfig cfg : CONFIGS) {
            pool.submit(() -> crawlDomain(cfg));
        }

        pool.shutdown();
        try {
            pool.awaitTermination(30, TimeUnit.DAYS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("\n=== CRAWL COMPLETE: " + allDocs.size() + " total docs ===");
        DatabaseManager.getInstance().saveDocuments(new ArrayList<>(allDocs));
    }

    private void crawlDomain(CrawlConfig cfg) {
        String threadName = Thread.currentThread().getName();
        Queue<String> frontier = new ConcurrentLinkedQueue<>();
        Set<String> visited = ConcurrentHashMap.newKeySet();

        frontier.add(cfg.seedUrl);
        System.out.println("  [" + cfg.name + "] " + threadName + " started | seed: " + cfg.seedUrl);

        while (!frontier.isEmpty() && allDocs.size() < CONFIGS.size() * MAX_DOCS_PER_DOMAIN) {
            String url = frontier.poll();
            if (url == null) break;
            if (!visited.add(url)) continue;
            if (!url.contains(cfg.domain)) continue;

            String html = Fetcher.fetchPages(url);
            if (html == null) continue;

            List<String> rawLinks = Parser.extractLinks(html);
            List<String> absolute = UrlManager.convertIntoAbsoluteUrls(
                UrlManager.getUniqueUrls(UrlManager.filterPipeline(rawLinks)), url);

            CrawledPage doc = Parser.extractContent(html);
            doc.setUuid(UUID.randomUUID().toString());
            doc.setCurrentUrl(url);
            allDocs.add(doc);

            int added = 0;
            for (String next : absolute) {
                if (isValidForDomain(next, cfg) && !visited.contains(next) && !frontier.contains(next)) {
                    frontier.add(next);
                    added++;
                }
            }

            System.out.println("  [" + cfg.name + "] " + allDocs.size() + "/" + (CONFIGS.size() * MAX_DOCS_PER_DOMAIN) + " +" + added + " queued | queue:" + frontier.size() + " | " + url);

            try { Thread.sleep(CRAWL_DELAY_MS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }

        int domainCount = 0;
        for (CrawledPage d : allDocs) {
            if (d.getCurrentUrl().contains(cfg.domain)) domainCount++;
        }
        System.out.println("  [" + cfg.name + "] done: " + domainCount + " docs crawled");
    }

    private static final Set<String> GH_NON_REPO = new HashSet<>(Arrays.asList(
        "login","settings","notifications","pulls","issues","marketplace","orgs","security",
        "enterprise","pricing","features","customer-stories","newsletter","sponsors","mobile",
        "resources","collections","topics","partners","trending","open-source","about","site",
        "contact","events","nonprofit","readme","team","explore","dashboard","integrations",
        "support","search","account","codespaces","packages","discussions","gist","solutions",
        "insights","community","personal","pull","wiki","projects","actions"
    ));

    private boolean isValidForDomain(String url, CrawlConfig cfg) {
        try {
            URI parsed = new URI(url);
            String host = parsed.getHost();
            String path = parsed.getPath();
            if (host == null || !host.equals(cfg.domain)) return false;
            if (path == null || path.isEmpty()) return false;
            if (cfg.rejectQuery && parsed.getQuery() != null && !parsed.getQuery().isEmpty()) return false;

            int depth = path.replaceAll("^/+", "").split("/").length;
            if (depth < cfg.minPathDepth) return false;

            boolean prefixMatch = false;
            for (String prefix : cfg.allowedPrefixes) {
                if (path.startsWith(prefix)) { prefixMatch = true; break; }
            }
            if (!prefixMatch) return false;

            for (String reject : cfg.rejectPaths) {
                if (path.contains(reject)) return false;
            }

            if ("github.com".equals(cfg.domain)) {
                String[] segments = path.replaceAll("^/+", "").split("/");
                if (GH_NON_REPO.contains(segments[0])) return false;
            }

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public List<CrawledPage> getIndexedDocs() { return new ArrayList<>(allDocs); }
}
