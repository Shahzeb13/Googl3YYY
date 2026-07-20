package com.searchengine;

import java.util.*;

public class Frontier {
    private final Queue<String> queue = new LinkedList<>();
    private final Set<String> visited = new HashSet<>();

    public void enqueue(String url) {
        if (url == null) return;
        if (visited.contains(url) || queue.contains(url)) {
            System.out.println("Already Visited or Already Waiting in Queue");
            return;
        }
        queue.add(url);
        System.out.println("Url Pushed To Queue: " + url);
    }

    public String dequeue() {
        System.out.println("Removing url from the queue ( Means we will visit this current url)");
        return queue.poll();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public boolean hasVisited(String url) {
        return visited.contains(url);
    }

    public void addToVisited(String url) {
        visited.add(url);
        System.out.println("Url Added to visited");
    }
}
