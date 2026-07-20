package com.searchengine;

import java.util.*;

public class MinHeap<T extends Comparable<T>> {
    private final int capacity;
    private final PriorityQueue<T> heap;

    public MinHeap(int capacity) {
        this.capacity = capacity;
        this.heap = new PriorityQueue<>(capacity);
    }

    public void offer(T item) {
        heap.offer(item);
        if (heap.size() > capacity) {
            heap.poll();
        }
    }

    public List<T> getTopK() {
        List<T> result = new ArrayList<>();
        while (!heap.isEmpty()) {
            result.add(heap.poll());
        }
        Collections.reverse(result);
        return result;
    }

    public int size() { return heap.size(); }

    public static class ScoredDocument implements Comparable<ScoredDocument> {
        public final int docId;
        public final double score;
        public final String title;
        public final String url;
        public final String snippet;

        public ScoredDocument(int docId, double score, String title, String url, String snippet) {
            this.docId = docId;
            this.score = score;
            this.title = title;
            this.url = url;
            this.snippet = snippet;
        }

        @Override
        public int compareTo(ScoredDocument o) {
            return Double.compare(this.score, o.score);
        }
    }
}
