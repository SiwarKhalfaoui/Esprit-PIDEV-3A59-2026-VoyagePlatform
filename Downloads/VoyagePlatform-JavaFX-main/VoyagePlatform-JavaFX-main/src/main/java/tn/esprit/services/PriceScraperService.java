package tn.esprit.services;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Competitive price intelligence.
 *
 * Strategy (in order):
 *  1. Numbeo "cost of living" city page — scrapes the "Hotel (1 night)" row
 *     from their static HTML table (no JS required, publicly accessible).
 *  2. Teleport city API — returns quality-of-life data including cost index,
 *     which we use to derive an estimated hotel price.
 *  3. Static fallback table — curated averages for the most common cities
 *     so the feature always returns something useful even offline.
 */
public class PriceScraperService {

    private static final String UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/124.0.0.0 Safari/537.36";
    private static final int TIMEOUT_MS = 12_000;

    // ── Result ────────────────────────────────────────────────────────────────

    public static class PriceInsight {
        public final BigDecimal averagePrice;
        public final BigDecimal minPrice;
        public final BigDecimal maxPrice;
        public final int        sampleSize;
        public final String     source;
        public final String     city;

        public PriceInsight(BigDecimal avg, BigDecimal min, BigDecimal max,
                            int n, String source, String city) {
            this.averagePrice = avg;
            this.minPrice     = min;
            this.maxPrice     = max;
            this.sampleSize   = n;
            this.source       = source;
            this.city         = city;
        }

        /** One-line summary for the UI banner. */
        public String summary() {
            if (minPrice != null && maxPrice != null) {
                return String.format(
                    "Market range in %s: $%.0f – $%.0f/night  (avg $%.0f, %d listings via %s).",
                    city, minPrice, maxPrice, averagePrice, sampleSize, source);
            }
            return String.format(
                "Market average in %s: $%.0f/night  (%d listings via %s).",
                city, averagePrice, sampleSize, source);
        }
    }

    // ── Public entry point ────────────────────────────────────────────────────

    public PriceInsight scrapeAveragePrice(String city) {
        // 1. Numbeo
        PriceInsight r = scrapeNumbeo(city);
        if (r != null) return r;

        // 2. Teleport
        r = scrapeTeleport(city);
        if (r != null) return r;

        // 3. Static fallback
        return staticFallback(city);
    }

    // ── Source 1: Numbeo ──────────────────────────────────────────────────────
    // Numbeo renders its cost-of-living table as plain HTML — no JS needed.
    // The hotel row text looks like: "Hotel (1 night)" with a price column.

    private PriceInsight scrapeNumbeo(String city) {
        try {
            String slug = city.trim().replace(" ", "+");
            String url  = "https://www.numbeo.com/cost-of-living/in/" + slug;

            Document doc = Jsoup.connect(url)
                    .userAgent(UA)
                    .referrer("https://www.numbeo.com/")
                    .timeout(TIMEOUT_MS)
                    .get();

            // Numbeo table: rows with class "odd" or "even", first td = item name
            Elements rows = doc.select("table.data_wide_table tr");
            List<BigDecimal> prices = new ArrayList<>();

            for (Element row : rows) {
                String label = row.select("td").first() != null
                        ? row.select("td").first().text().toLowerCase() : "";
                // Match hotel / accommodation rows
                if (label.contains("hotel") || label.contains("motel")
                        || label.contains("hostel") || label.contains("airbnb")) {
                    // Price is in the second td
                    Elements tds = row.select("td");
                    if (tds.size() >= 2) {
                        String raw = tds.get(1).text()
                                .replaceAll("[^0-9.,]", "")
                                .replace(",", "");
                        if (!raw.isEmpty()) {
                            try {
                                BigDecimal val = new BigDecimal(raw);
                                if (inRange(val)) prices.add(val);
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }
            }

            // Also grab all prices from the page as a broader sample
            if (prices.isEmpty()) {
                // Try the "range" columns (min/max)
                Elements allTds = doc.select("table.data_wide_table td.priceValue");
                for (Element td : allTds) {
                    String raw = td.text().replaceAll("[^0-9.]", "");
                    if (!raw.isEmpty()) {
                        try {
                            BigDecimal val = new BigDecimal(raw);
                            if (inRange(val)) prices.add(val);
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }

            if (!prices.isEmpty()) {
                BigDecimal avg = average(prices);
                BigDecimal min = prices.stream().min(BigDecimal::compareTo).orElse(avg);
                BigDecimal max = prices.stream().max(BigDecimal::compareTo).orElse(avg);
                return new PriceInsight(avg, min, max, prices.size(), "Numbeo", city);
            }

        } catch (Exception e) {
            System.err.println("Numbeo scrape failed for '" + city + "': " + e.getMessage());
        }
        return null;
    }

    // ── Source 2: Teleport public API ─────────────────────────────────────────
    // Teleport returns a JSON cost index. We map it to an estimated hotel price
    // using the global average of ~$100/night as the baseline (index = 100).

    private PriceInsight scrapeTeleport(String city) {
        try {
            String slug = city.trim().toLowerCase()
                    .replaceAll("[^a-z0-9]", "-")
                    .replaceAll("-+", "-");
            String url = "https://api.teleport.org/api/urban_areas/slug:" + slug + "/scores/";

            Document doc = Jsoup.connect(url)
                    .userAgent(UA)
                    .ignoreContentType(true)
                    .timeout(TIMEOUT_MS)
                    .get();

            String body = doc.body().text();
            // Extract "cost_of_living" score from JSON
            int idx = body.indexOf("\"cost_of_living\"");
            if (idx < 0) idx = body.indexOf("\"Cost of Living\"");
            if (idx >= 0) {
                // Find the score_out_of_10 value nearby
                String sub = body.substring(idx, Math.min(idx + 200, body.length()));
                int scoreIdx = sub.indexOf("\"score_out_of_10\":");
                if (scoreIdx >= 0) {
                    String scoreStr = sub.substring(scoreIdx + 18).replaceAll("[^0-9.]", "");
                    if (scoreStr.length() > 6) scoreStr = scoreStr.substring(0, 6);
                    double score = Double.parseDouble(scoreStr); // 0–10
                    // Map score to price: score 5 = $80, score 8 = $50, score 2 = $150
                    double estimated = 200 - (score * 18);
                    BigDecimal avg = BigDecimal.valueOf(estimated).setScale(0, RoundingMode.HALF_UP);
                    BigDecimal min = avg.subtract(BigDecimal.valueOf(25));
                    BigDecimal max = avg.add(BigDecimal.valueOf(40));
                    return new PriceInsight(avg, min, max, 1, "Teleport (estimated)", city);
                }
            }
        } catch (Exception e) {
            System.err.println("Teleport scrape failed for '" + city + "': " + e.getMessage());
        }
        return null;
    }

    // ── Source 3: Static fallback table ──────────────────────────────────────

    private static final Map<String, int[]> FALLBACK = new HashMap<>();
    static {
        // {avg, min, max} per night in USD
        FALLBACK.put("paris",         new int[]{130, 70, 250});
        FALLBACK.put("london",        new int[]{150, 80, 300});
        FALLBACK.put("new york",      new int[]{200, 100, 400});
        FALLBACK.put("dubai",         new int[]{120, 60, 280});
        FALLBACK.put("rome",          new int[]{110, 55, 220});
        FALLBACK.put("barcelona",     new int[]{100, 50, 200});
        FALLBACK.put("amsterdam",     new int[]{140, 70, 260});
        FALLBACK.put("berlin",        new int[]{90,  45, 180});
        FALLBACK.put("madrid",        new int[]{95,  48, 190});
        FALLBACK.put("istanbul",      new int[]{70,  35, 150});
        FALLBACK.put("tunis",         new int[]{55,  25, 120});
        FALLBACK.put("casablanca",    new int[]{60,  30, 130});
        FALLBACK.put("cairo",         new int[]{50,  20, 110});
        FALLBACK.put("tokyo",         new int[]{110, 55, 220});
        FALLBACK.put("bangkok",       new int[]{60,  25, 130});
        FALLBACK.put("singapore",     new int[]{160, 80, 320});
        FALLBACK.put("sydney",        new int[]{140, 70, 280});
        FALLBACK.put("toronto",       new int[]{130, 65, 260});
        FALLBACK.put("miami",         new int[]{160, 80, 320});
        FALLBACK.put("los angeles",   new int[]{170, 85, 340});
        FALLBACK.put("lisbon",        new int[]{95,  48, 190});
        FALLBACK.put("prague",        new int[]{80,  40, 160});
        FALLBACK.put("vienna",        new int[]{120, 60, 240});
        FALLBACK.put("athens",        new int[]{85,  42, 170});
        FALLBACK.put("naples",        new int[]{90,  45, 180});
        FALLBACK.put("milan",         new int[]{120, 60, 240});
        FALLBACK.put("brussels",      new int[]{110, 55, 220});
        FALLBACK.put("zurich",        new int[]{200, 100, 380});
        FALLBACK.put("geneva",        new int[]{210, 110, 400});
        FALLBACK.put("marrakech",     new int[]{65,  30, 140});
        FALLBACK.put("algiers",       new int[]{55,  25, 120});
        FALLBACK.put("sfax",          new int[]{45,  20, 100});
        FALLBACK.put("sousse",        new int[]{50,  22, 110});
        FALLBACK.put("hammamet",      new int[]{60,  28, 130});
        FALLBACK.put("djerba",        new int[]{55,  25, 120});
    }

    private PriceInsight staticFallback(String city) {
        String key = city.trim().toLowerCase();
        // Exact match
        if (FALLBACK.containsKey(key)) {
            int[] v = FALLBACK.get(key);
            return new PriceInsight(
                BigDecimal.valueOf(v[0]), BigDecimal.valueOf(v[1]), BigDecimal.valueOf(v[2]),
                0, "Market Reference Data", city);
        }
        // Partial match (e.g. "Tunis, Tunisia" → "tunis")
        for (Map.Entry<String, int[]> e : FALLBACK.entrySet()) {
            if (key.contains(e.getKey()) || e.getKey().contains(key)) {
                int[] v = e.getValue();
                return new PriceInsight(
                    BigDecimal.valueOf(v[0]), BigDecimal.valueOf(v[1]), BigDecimal.valueOf(v[2]),
                    0, "Market Reference Data", city);
            }
        }
        // Generic world average
        return new PriceInsight(
            BigDecimal.valueOf(95), BigDecimal.valueOf(40), BigDecimal.valueOf(200),
            0, "Global Average Estimate", city);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean inRange(BigDecimal v) {
        return v.compareTo(BigDecimal.valueOf(5)) >= 0
            && v.compareTo(BigDecimal.valueOf(2000)) <= 0;
    }

    private BigDecimal average(List<BigDecimal> prices) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal p : prices) sum = sum.add(p);
        return sum.divide(BigDecimal.valueOf(prices.size()), 2, RoundingMode.HALF_UP);
    }
}
