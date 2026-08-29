package game.s4mc.service;

import game.s4mc.manager.DataManager;
import game.s4mc.service.model.Rule;
import game.s4mc.service.model.ScanResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VersionChecker {
    private static final Logger LOG = Logger.getLogger(VersionChecker.class.getName());
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36";
    private static final int TIMEOUT_MS = 10_000;
    private static final int RATE_LIMIT_MS = 1500;

    private static final ExecutorService HTTP_POOL = Executors.newFixedThreadPool(3, r -> {
        Thread t = new Thread(r, "s4mc-http");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, Optional<Document>> pageCache = new ConcurrentHashMap<>();

    public static void clearCache() {
        pageCache.clear();
    }

    public static void clearCache(String url) {
        pageCache.remove(url);
    }

    public static CompletableFuture<List<ScanResult>> scanForVersions(String url) {
        return CompletableFuture.supplyAsync(() -> {
            List<ScanResult> results = new ArrayList<>();
            Optional<Document> cached = pageCache.get(url);
            Document document;

            if (cached != null) {
                document = cached.orElse(null);
            } else {
                document = fetchDocument(url);
                pageCache.put(url, Optional.ofNullable(document));
            }

            if (document == null) {
                LOG.warning("Failed to fetch URL for version scan: " + url);
                return results;
            }

            String html = document.html();
            String text = document.text();

            for (Rule rule : DataManager.getInstance().getRulesList()) {
                applyRule(rule, document, html, text)
                        .ifPresent(version -> results.add(
                                new ScanResult(rule.uuid(), rule.service(), rule.name(), version.trim())));
            }
            return results;
        }, HTTP_POOL);
    }

    public static CompletableFuture<String> checkVersion(String url, String ruleUUID) {
        return CompletableFuture.supplyAsync(() -> {
            Rule rule = DataManager.getInstance()
                    .getRulesList()
                    .stream()
                    .filter(r -> r.uuid().equals(ruleUUID))
                    .findFirst()
                    .orElse(null);

            if (rule == null) {
                LOG.warning("Rule not found: " + ruleUUID);
                return null;
            }

            pageCache.remove(url);
            Document document = fetchDocument(url);
            if (document == null) {
                LOG.warning("Failed to fetch URL for version check: " + url);
                return null;
            }

            return applyRule(rule, document, document.html(), document.text())
                    .map(String::trim)
                    .orElse(null);
        }, HTTP_POOL);
    }

    public static boolean versionsMatch(String local, String remote) {
        if (local == null || remote == null) return false;
        String a = normalizeVersion(local);
        String b = normalizeVersion(remote);
        return a.equals(b);
    }

    static String normalizeVersion(String v) {
        if (v == null) return "";
        String s = v.trim().toLowerCase();
        s = s.replaceFirst("^v\\.?", "");
        s = s.replaceAll("[_\\s]+", ".");
        s = s.replaceAll("\\.+$", "");
        return s;
    }

    private static Document fetchDocument(String url) {
        try {
            return Jsoup.connect(url)
                    .userAgent(USER_AGENT)
                    .timeout(TIMEOUT_MS)
                    .followRedirects(true)
                    .get();
        } catch (IOException e) {
            LOG.log(Level.WARNING, "HTTP fetch failed for " + url, e);
            return null;
        }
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
                    if (matcher.find() && matcher.groupCount() >= 1) {
                        return Optional.of(matcher.group(1));
                    }
                }
                case REGEX_TEXT -> {
                    Matcher matcher = Pattern.compile(rule.pattern(), Pattern.CASE_INSENSITIVE).matcher(text);
                    if (matcher.find() && matcher.groupCount() >= 1) {
                        return Optional.of(matcher.group(1));
                    }
                }
            }
        } catch (Exception e) {
            LOG.log(Level.FINE, "Rule '" + rule.name() + "' failed on pattern: " + rule.pattern(), e);
        }
        return Optional.empty();
    }

    public static int getRateLimitMs() {
        return RATE_LIMIT_MS;
    }

    public static void shutdown() {
        HTTP_POOL.shutdownNow();
    }
}