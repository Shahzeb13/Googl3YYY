package com.searchengine;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import java.util.*;

public class Parser {

    public static List<String> extractLinks(String html) {
        if (html == null || html.isEmpty()) {
            System.out.println("HTML cannot be null/undefined");
            return Collections.emptyList();
        }

        Document doc = Jsoup.parse(html);
        List<String> links = new ArrayList<>();

        for (Element a : doc.select("a[href]")) {
            String href = a.attr("href");
            if (!href.isEmpty()) {
                links.add(href);
            }
        }

        return links;
    }

    public static CrawledPage extractContent(String html) {
        Document doc = Jsoup.parse(html);

        doc.select("style, script, nav, footer, header, .sidebar, .ad, .ads, .advertisement").remove();
        doc.select("noscript, iframe, form, .menu, .dropdown, [role=navigation]").remove();

        String title = doc.select("#firstHeading, h1, .post-title, .entry-title, article h1").text().trim();
        if (title.isEmpty()) title = doc.title();

        List<String> paragraphs = new ArrayList<>();
        for (Element p : doc.select("article p, .post-content p, .entry-content p, .mw-parser-output p, #page-content p, main p, .content p, .story-body p, p")) {
            String text = p.text().trim();
            if (text.length() > 50) {
                paragraphs.add(text);
            }
        }

        if (paragraphs.isEmpty()) {
            String body = doc.body().text().trim();
            if (body.length() > 100) {
                paragraphs.add(body.length() > 5000 ? body.substring(0, 5000) : body);
            }
        }

        String description = paragraphs.isEmpty() ? "" : paragraphs.get(0);
        String content = String.join("\n\n", paragraphs);

        CrawledPage page = new CrawledPage();
        page.setTitle(title);
        page.setDescription(description);
        page.setContent(content);
        return page;
    }
}
