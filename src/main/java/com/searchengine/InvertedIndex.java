package com.searchengine;

import java.util.*;
import java.util.stream.*;

public class InvertedIndex {
    private final Trie trie = new Trie();
    private final Map<Integer, CrawledPage> documents = new LinkedHashMap<>();
    private final Map<Integer, Integer> docWordCounts = new HashMap<>();
    private int nextDocId = 0;
    private boolean built = false;

    public void build(List<CrawledPage> docs) {
        for (CrawledPage doc : docs) {
            int docId = nextDocId++;
            documents.put(docId, doc);

            String text = (doc.getTitle() + " " + doc.getTitle() + " " + doc.getDescription() + " " + doc.getContent()).toLowerCase();
            Map<String, Integer> termFreqs = Tokenizer.getTermFrequencies(text);

            int totalWords = termFreqs.values().stream().mapToInt(Integer::intValue).sum();
            docWordCounts.put(docId, totalWords);

            for (Map.Entry<String, Integer> entry : termFreqs.entrySet()) {
                trie.insert(entry.getKey(), docId, entry.getValue());
            }
        }
        built = true;
        System.out.println("Index built: " + documents.size() + " docs, " + trie.size() + " unique terms");
    }

    public SearchResult search(String query, int topK) {
        if (!built || query == null || query.trim().isEmpty()) {
            return new SearchResult(Collections.emptyList(), 0, 0);
        }

        long start = System.nanoTime();
        List<String> queryTerms = Tokenizer.tokenize(query);
        if (queryTerms.isEmpty()) {
            return new SearchResult(Collections.emptyList(), 0, 0);
        }

        Set<Integer> candidateDocs = getCandidateDocs(queryTerms);
        int totalDocs = documents.size();
        MinHeap<MinHeap.ScoredDocument> heap = new MinHeap<>(topK);

        for (int docId : candidateDocs) {
            double score = 0;
            for (String term : queryTerms) {
                int tf = trie.getTermFrequency(term, docId);
                if (tf == 0) continue;
                int totalWords = docWordCounts.getOrDefault(docId, 1);
                double tfValue = (double) tf / totalWords;
                int df = trie.getDocumentFrequency(term);
                double idf = Math.log((double) totalDocs / (1 + df));
                score += tfValue * idf;
            }
            if (score > 0) {
                CrawledPage doc = documents.get(docId);
                String snippet = doc.getDescription();
                if (snippet == null || snippet.isEmpty()) {
                    snippet = doc.getContent();
                    snippet = snippet.length() > 200 ? snippet.substring(0, 200) + "..." : snippet;
                }
                heap.offer(new MinHeap.ScoredDocument(docId, score, doc.getTitle(), doc.getCurrentUrl(), snippet));
            }
        }

        long elapsed = System.nanoTime();
        double searchTimeMs = (elapsed - start) / 1_000_000.0;

        List<MinHeap.ScoredDocument> topResults = heap.getTopK();
        return new SearchResult(topResults, topResults.size(), searchTimeMs);
    }

    private Set<Integer> getCandidateDocs(List<String> queryTerms) {
        List<Set<Integer>> docSets = new ArrayList<>();
        for (String term : queryTerms) {
            List<Integer> postings = trie.getPostings(term);
            if (!postings.isEmpty()) {
                docSets.add(new LinkedHashSet<>(postings));
            }
        }
        if (docSets.isEmpty()) return Collections.emptySet();
        if (docSets.size() == 1) return docSets.get(0);

        Set<Integer> intersection = new LinkedHashSet<>(docSets.get(0));
        for (int i = 1; i < docSets.size(); i++) {
            intersection.retainAll(docSets.get(i));
        }
        return intersection;
    }

    public List<String> getSuggestions(String prefix) {
        return trie.getSuggestions(prefix.toLowerCase());
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("pagesCrawled", documents.size());
        stats.put("termsIndexed", trie.size());
        double avgWords = docWordCounts.values().stream().mapToInt(Integer::intValue).average().orElse(0);
        stats.put("avgWordsPerDoc", (int) avgWords);
        stats.put("avgSearchTime", 0);
        return stats;
    }

    public int getDocumentCount() { return documents.size(); }

    public static class SearchResult {
        public final List<MinHeap.ScoredDocument> results;
        public final int total;
        public final double searchTimeMs;

        public SearchResult(List<MinHeap.ScoredDocument> results, int total, double searchTimeMs) {
            this.results = results;
            this.total = total;
            this.searchTimeMs = searchTimeMs;
        }
    }

    private static InvertedIndex instance;
    public static synchronized InvertedIndex getInstance() {
        if (instance == null) instance = new InvertedIndex();
        return instance;
    }
}
