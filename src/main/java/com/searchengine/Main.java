package com.searchengine;

import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("G00gl3yyy Search Engine");
            System.out.println("Usage:");
            System.out.println("  Main crawl        - Crawl Wikipedia + Reddit (5 threads) and save to Indexerdocs.json");
            System.out.println("  Main index        - Build in-memory index from Indexerdocs.json");
            System.out.println("  Main server       - Start search API server");
            System.out.println("  Main all          - Crawl then start server");
            return;
        }

        switch (args[0]) {
            case "crawl":
                new Crawler().crawl();
                System.out.println("Done. Run 'Main index' to build search index, then 'Main server' to serve.");
                break;

            case "server":
                System.out.println("Loading index from Indexerdocs.json...");
                List<CrawledPage> existing = DatabaseManager.getInstance().loadDocuments();
                if (!existing.isEmpty()) {
                    InvertedIndex.getInstance().build(existing);
                    System.out.println("Server ready: " + existing.size() + " documents indexed.");
                } else {
                    System.out.println("No data found. Run 'Main crawl' first.");
                    return;
                }
                App.start(3000);
                break;

            case "index":
                System.out.println("Building index from database...");
                DatabaseManager db = DatabaseManager.getInstance();
                List<CrawledPage> docs = db.loadDocuments();
                if (docs.isEmpty()) {
                    System.out.println("No documents found in Indexerdocs.json. Run 'crawl' first.");
                } else {
                    Map<String, Integer> domainCount = new LinkedHashMap<>();
                    int emptyContent = 0;
                    for (CrawledPage d : docs) {
                        String domain = d.getCurrentUrl().contains("//") ? d.getCurrentUrl().split("/")[2] : "unknown";
                        domainCount.merge(domain, 1, Integer::sum);
                        if (d.getContent() == null || d.getContent().trim().isEmpty()) emptyContent++;
                    }
                    System.out.println("Total docs: " + docs.size());
                    domainCount.forEach((dom, cnt) -> System.out.println("  " + dom + ": " + cnt));
                    if (emptyContent > 0) System.out.println("WARNING: " + emptyContent + " docs have empty content!");
                    InvertedIndex.getInstance().build(docs);
                    System.out.println("Indexed " + docs.size() + " documents.");
                }
                break;

            case "all":
                DatabaseManager dm = DatabaseManager.getInstance();
                List<CrawledPage> fromJson = dm.loadDocuments();
                if (fromJson.isEmpty()) {
                    new Crawler().crawl();
                } else {
                    System.out.println("Found " + fromJson.size() + " docs in Indexerdocs.json, skipping crawl.");
                    InvertedIndex.getInstance().build(fromJson);
                }
                System.out.println("Starting server on port 3000...");
                App.start(3000);
                break;

            default:
                System.out.println("Unknown command: " + args[0]);
        }
    }

}
