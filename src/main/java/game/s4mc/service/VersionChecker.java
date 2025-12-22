package game.s4mc.service;

import game.s4mc.manager.DataManager;
import game.s4mc.service.model.Rule;
import game.s4mc.service.model.ScanResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VersionChecker {
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36";

    private static final Map<String, Document> scanForVersionsCache = new HashMap<>();

    public static CompletableFuture<List<ScanResult>> scanForVersions(String url) {
        return CompletableFuture.supplyAsync(() -> {
            List<ScanResult> results = new ArrayList<>();
            try {
                Document document = scanForVersionsCache.computeIfAbsent(
                        url,
                        _ -> {
                            try {
                                return Jsoup.connect(url)
                                        .userAgent(USER_AGENT)
                                        .timeout(5000)
                                        .get();
                            } catch (IOException e) {
                                e.printStackTrace();
                                return null;
                            }
                        }
                );

                String html = document.html();
                String text = document.text();

                DataManager.getInstance().reloadRules();
                for (Rule rule : DataManager.getInstance().getRulesList()) {
                    applyRule(rule, document, html, text).ifPresent(version -> results.add(new ScanResult(rule.uuid(), rule.service(), rule.name(), version.trim())));
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
            return results;
        });
    }

    public static CompletableFuture<String> checkVersion(String url, String ruleUUID) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Rule rule = DataManager.getInstance()
                        .getRulesList()
                        .stream()
                        .filter(r -> r.uuid().equals(ruleUUID))
                        .findFirst()
                        .orElse(null);

                if (rule == null) {
                    return null;
                }

                Document document = Jsoup.connect(url)
                        .userAgent(USER_AGENT)
                        .timeout(5000)
                        .get();

                return applyRule(rule, document, document.html(), document.text())
                        .map(String::trim)
                        .orElse(null);
            } catch (IOException e) {
                return null;
            }
        });
    }

    private static Optional<String> applyRule(Rule rule, Document document, String html, String text) {
        try {
            switch (rule.strategy()) {
                case CSS_TEXT -> {
                    Elements elements = document.select(rule.pattern());
                    if (!elements.isEmpty()) {
                        return Optional.of(elements.first().text());
                    }
                }
                case REGEX_HTML -> {
                    Matcher matcher = Pattern.compile(rule.pattern(), Pattern.CASE_INSENSITIVE).matcher(html);
                    if (matcher.find()) {
                        return Optional.of(matcher.group(1));
                    }
                }
                case REGEX_TEXT -> {
                    Matcher matcher = Pattern.compile(rule.pattern(), Pattern.CASE_INSENSITIVE).matcher(text);
                    if (matcher.find()) {
                        return Optional.of(matcher.group(1));
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }
}