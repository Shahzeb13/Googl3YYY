package com.searchengine;

import java.util.*;

public class Trie {
    private final TrieNode root = new TrieNode();
    private int wordCount = 0;

    private static class TrieNode {
        Map<Character, TrieNode> children = new HashMap<>();
        boolean isEndOfWord;
        PostingsList postings = new PostingsList();
        Map<Integer, Integer> termFrequencies = new HashMap<>();
    }

    public void insert(String word, int docId, int frequency) {
        TrieNode current = root;
        for (char c : word.toCharArray()) {
            current = current.children.computeIfAbsent(c, k -> new TrieNode());
        }
        if (!current.isEndOfWord) {
            current.isEndOfWord = true;
            wordCount++;
        }
        current.postings.add(docId);
        current.termFrequencies.merge(docId, frequency, Integer::sum);
    }

    public TrieNode search(String word) {
        TrieNode current = root;
        for (char c : word.toCharArray()) {
            TrieNode node = current.children.get(c);
            if (node == null) return null;
            current = node;
        }
        return current.isEndOfWord ? current : null;
    }

    public List<Integer> getPostings(String word) {
        TrieNode node = search(word);
        return node != null ? node.postings.getList() : Collections.emptyList();
    }

    public int getTermFrequency(String word, int docId) {
        TrieNode node = search(word);
        if (node == null) return 0;
        return node.termFrequencies.getOrDefault(docId, 0);
    }

    public int getDocumentFrequency(String word) {
        TrieNode node = search(word);
        return node != null ? node.postings.size() : 0;
    }

    public List<String> getSuggestions(String prefix) {
        List<String> suggestions = new ArrayList<>();
        TrieNode current = root;
        for (char c : prefix.toCharArray()) {
            TrieNode node = current.children.get(c);
            if (node == null) return suggestions;
            current = node;
        }
        dfs(current, new StringBuilder(prefix), suggestions, 10);
        return suggestions;
    }

    private void dfs(TrieNode node, StringBuilder prefix, List<String> result, int limit) {
        if (result.size() >= limit) return;
        if (node.isEndOfWord) {
            result.add(prefix.toString());
        }
        for (Map.Entry<Character, TrieNode> entry : new TreeMap<>(node.children).entrySet()) {
            prefix.append(entry.getKey());
            dfs(entry.getValue(), prefix, result, limit);
            prefix.deleteCharAt(prefix.length() - 1);
        }
    }

    public int size() { return wordCount; }

    static class PostingsList {
        private final List<Integer> list = new ArrayList<>();
        private boolean sorted = true;

        void add(int docId) {
            if (!list.isEmpty() && docId <= list.get(list.size() - 1)) sorted = false;
            list.add(docId);
        }

        public List<Integer> getList() {
            if (!sorted) {
                Collections.sort(list);
                sorted = true;
            }
            return list;
        }

        int size() { return list.size(); }
    }
}
