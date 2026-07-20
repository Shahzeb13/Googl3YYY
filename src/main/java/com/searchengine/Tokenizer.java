package com.searchengine;

import java.util.*;

public class Tokenizer {
    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
        "a", "an", "the", "and", "or", "but", "in", "on", "at", "to", "for",
        "of", "by", "with", "from", "as", "is", "was", "are", "were", "be",
        "been", "being", "have", "has", "had", "do", "does", "did", "will",
        "would", "could", "should", "may", "might", "shall", "can", "need",
        "it", "its", "this", "that", "these", "those", "i", "me", "my", "we",
        "our", "you", "your", "he", "him", "his", "she", "her", "they", "them",
        "their", "what", "which", "who", "whom", "why", "how", "when", "where",
        "not", "no", "nor", "so", "if", "than", "too", "very", "just", "about",
        "up", "out", "off", "over", "after", "before", "between", "under",
        "again", "further", "once", "here", "there", "all", "each", "every",
        "both", "few", "more", "most", "other", "some", "such", "only", "own",
        "same", "into", "onto", "upon", "also", "because", "while", "since",
        "until", "during", "through", "among", "across", "around", "behind",
        "above", "below", "down", "near", "along", "against", "without",
        "within", "according", "due", "except", "including", "like", "per"
    ));

    public static List<String> tokenize(String text) {
        if (text == null || text.isEmpty()) return Collections.emptyList();
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").trim();
        String[] tokens = cleaned.split("\\s+");
        List<String> result = new ArrayList<>();
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            if (STOP_WORDS.contains(token)) continue;
            String stemmed = stem(token);
            if (stemmed.length() >= 2) result.add(stemmed);
        }
        return result;
    }

    public static Map<String, Integer> getTermFrequencies(String text) {
        Map<String, Integer> frequencies = new HashMap<>();
        for (String term : tokenize(text)) {
            frequencies.merge(term, 1, Integer::sum);
        }
        return frequencies;
    }

    private static String stem(String word) {
        if (word.length() < 3) return word;
        String stem = word;
        if (stem.endsWith("sses") || stem.endsWith("ies")) {
            stem = stem.substring(0, stem.length() - 2);
        } else if (stem.endsWith("ss")) {
            // keep
        } else if (stem.endsWith("s") && !stem.endsWith("us")) {
            stem = stem.substring(0, stem.length() - 1);
        }
        if (stem.endsWith("eed")) {
            stem = stem.substring(0, stem.length() - 1);
        } else if ((stem.endsWith("ed") || stem.endsWith("ing")) && stem.length() > 4) {
            stem = stem.endsWith("ed") ? stem.substring(0, stem.length() - 2) : stem.substring(0, stem.length() - 3);
            if (stem.endsWith("at") || stem.endsWith("bl") || stem.endsWith("iz")) {
                stem = stem + "e";
            } else {
                char last = stem.charAt(stem.length() - 1);
                if (stem.length() > 2 && last == stem.charAt(stem.length() - 2) && !isVowel(last)) {
                    stem = stem.substring(0, stem.length() - 1);
                }
            }
        }
        if (stem.endsWith("y") && stem.length() > 2 && !isVowel(stem.charAt(stem.length() - 2))) {
            stem = stem.substring(0, stem.length() - 1) + "i";
        }
        if (stem.endsWith("ization") || stem.endsWith("isation")) {
            stem = stem.substring(0, stem.length() - 5) + "ize";
        } else if (stem.endsWith("ationally")) {
            stem = stem.substring(0, stem.length() - 5) + "ate";
        } else if (stem.endsWith("fulness")) {
            stem = stem.substring(0, stem.length() - 4);
        } else if (stem.endsWith("ousness")) {
            stem = stem.substring(0, stem.length() - 4);
        } else if (stem.endsWith("iveness")) {
            stem = stem.substring(0, stem.length() - 4);
        } else if (stem.endsWith("ational") || stem.endsWith("isation")) {
            stem = stem.substring(0, stem.length() - 5) + "ate";
        } else if (stem.endsWith("tional")) {
            stem = stem.substring(0, stem.length() - 2);
        } else if (stem.endsWith("izer") || stem.endsWith("iser")) {
            stem = stem.substring(0, stem.length() - 3) + "ize";
        } else if (stem.endsWith("ative")) {
            stem = stem.substring(0, stem.length() - 5);
        } else if (stem.endsWith("ment")) {
            stem = stem.substring(0, stem.length() - 4);
        } else if (stem.endsWith("ness")) {
            stem = stem.substring(0, stem.length() - 4);
        } else if (stem.endsWith("able") || stem.endsWith("ible")) {
            stem = stem.substring(0, stem.length() - 4);
        } else if (stem.endsWith("al") && stem.length() > 4) {
            stem = stem.substring(0, stem.length() - 2);
        } else if (stem.endsWith("er") || stem.endsWith("or")) {
            stem = stem.substring(0, stem.length() - 2);
        } else if (stem.endsWith("est") || stem.endsWith("ist")) {
            stem = stem.substring(0, stem.length() - 3);
        }
        return stem;
    }

    private static boolean isVowel(char c) {
        return "aeiou".indexOf(c) >= 0;
    }
}
