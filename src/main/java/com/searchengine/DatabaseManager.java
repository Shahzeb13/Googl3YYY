package com.searchengine;

import java.nio.file.*;
import java.util.*;

public class DatabaseManager {
    private static DatabaseManager instance;
    private static final String FILE_PATH = "Indexerdocs.json";

    private DatabaseManager() {}

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) instance = new DatabaseManager();
        return instance;
    }

    public void saveDocuments(List<CrawledPage> docs) {
        try {
            StringBuilder json = new StringBuilder("[\n");
            for (int i = 0; i < docs.size(); i++) {
                CrawledPage p = docs.get(i);
                json.append("  {\n");
                json.append("    \"uuid\": \"").append(escape(p.getUuid())).append("\",\n");
                json.append("    \"title\": \"").append(escape(p.getTitle())).append("\",\n");
                json.append("    \"description\": \"").append(escape(p.getDescription())).append("\",\n");
                json.append("    \"content\": \"").append(escape(p.getContent())).append("\",\n");
                json.append("    \"currentUrl\": \"").append(escape(p.getCurrentUrl())).append("\"\n");
                json.append("  }");
                if (i < docs.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("]");
            Files.writeString(Paths.get(FILE_PATH), json.toString());
            System.out.println("Saved " + docs.size() + " docs to " + FILE_PATH);
        } catch (Exception e) {
            System.out.println("Failed to save: " + e.getMessage());
        }
    }

    public List<CrawledPage> loadDocuments() {
        List<CrawledPage> docs = new ArrayList<>();
        try {
            String content = Files.readString(Paths.get(FILE_PATH));
            int idx = 0;
            while (true) {
                int open = content.indexOf('{', idx);
                if (open < 0) break;
                int close = content.indexOf('}', open);
                if (close < 0) break;
                String obj = content.substring(open, close + 1);
                idx = close + 1;

                CrawledPage doc = new CrawledPage();
                doc.setUuid(extractJson(obj, "uuid"));
                doc.setTitle(extractJson(obj, "title"));
                doc.setDescription(extractJson(obj, "description"));
                doc.setContent(extractJson(obj, "content"));
                doc.setCurrentUrl(extractJson(obj, "currentUrl"));
                docs.add(doc);
            }
        } catch (Exception e) {
            System.out.println("Failed to load from " + FILE_PATH + ": " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
        }
        return docs;
    }

    private String extractJson(String json, String key) {
        String search = "\"" + key + "\": ";
        int start = json.indexOf(search);
        if (start < 0) return "";
        start = json.indexOf('"', start + search.length());
        if (start < 0) return "";
        start++;
        StringBuilder val = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case 'n': val.append('\n'); break;
                    case 'r': val.append('\r'); break;
                    case 't': val.append('\t'); break;
                    case '"': val.append('"'); break;
                    case '\\': val.append('\\'); break;
                    default: val.append(next);
                }
                i++;
            } else if (c == '"') {
                break;
            } else {
                val.append(c);
            }
        }
        return val.toString();
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }


}
