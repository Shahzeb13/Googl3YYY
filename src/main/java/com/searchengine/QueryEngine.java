package com.searchengine;

import java.util.*;

public class QueryEngine {
    private static QueryEngine instance;
    private InvertedIndex index;

    private QueryEngine() {
        this.index = InvertedIndex.getInstance();
    }

    public static synchronized QueryEngine getInstance() {
        if (instance == null) instance = new QueryEngine();
        return instance;
    }

    public void setIndex(InvertedIndex index) {
        this.index = index;
    }

    public Map<String, Object> search(String query, int page, int limit) {
        long start = System.nanoTime();

        InvertedIndex.SearchResult result = index.search(query, limit);
        List<MinHeap.ScoredDocument> docs = result.results;

        int total = result.total;
        int offset = (page - 1) * limit;
        int end = Math.min(offset + limit, docs.size());

        List<Map<String, Object>> formatted = new ArrayList<>();
        for (int i = offset; i < end; i++) {
            MinHeap.ScoredDocument doc = docs.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("url", doc.url);
            item.put("title", doc.title);
            item.put("snippet", doc.snippet);
            item.put("score", Math.round(doc.score * 10000.0) / 10000.0);
            formatted.add(item);
        }

        long elapsed = System.nanoTime();
        double searchTimeMs = (elapsed - start) / 1_000_000.0;

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("results", formatted);
        response.put("total", total);
        response.put("searchTime", Math.round(searchTimeMs * 1000.0) / 1000.0);
        response.put("query", query);
        return response;
    }

    public List<String> suggest(String prefix) {
        return index.getSuggestions(prefix);
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = index.getStats();
        stats.put("avgSearchTime", 0);
        return stats;
    }

    public void buildIndex(List<CrawledPage> docs) {
        index.build(docs);
    }
}
