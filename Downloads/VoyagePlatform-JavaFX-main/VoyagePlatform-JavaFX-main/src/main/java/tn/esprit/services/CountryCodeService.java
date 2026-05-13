package tn.esprit.services;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class CountryCodeService {

    private static final String API_URL =
            "https://restcountries.com/v3.1/all?fields=name,idd,flag";


    public static ObservableList<String> load() {
        try {
            return loadFromApi();
        } catch (Exception e) {
            System.out.println("⚠ Could not reach REST Countries API, using built-in list. (" + e.getMessage() + ")");
            return builtInList();
        }
    }

    // ── API call ───────────────────────────────────────────────────────────

    private static ObservableList<String> loadFromApi() throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .timeout(Duration.ofSeconds(8))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("API returned HTTP " + response.statusCode());
        }

        return parseResponse(response.body());
    }


    private static ObservableList<String> parseResponse(String json) {
        List<String> entries = new ArrayList<>();

        // Split by each country object (starts with '{')
        String[] objects = json.split("\\},\\{");

        for (String obj : objects) {
            try {
                // flag
                String flag = extractField(obj, "\"flag\":\"", "\"");

                // common name
                String name = extractField(obj, "\"common\":\"", "\"");

                // idd root e.g. "+2"
                String root = extractField(obj, "\"root\":\"", "\"");

                // idd suffixes array e.g. ["16"] — take first
                String suffixSection = extractBetween(obj, "\"suffixes\":[", "]");
                String suffix = "";
                if (suffixSection != null && !suffixSection.trim().isEmpty()) {
                    suffix = suffixSection.replace("\"", "")
                            .split(",")[0].trim();
                }

                if (root == null || root.trim().isEmpty() || name == null || name.trim().isEmpty()) continue;

                String code = root + suffix;
                // Skip entries that don't look like real codes
                if (!code.startsWith("+")) continue;

                String display = (flag != null ? flag + " " : "") + code + "  " + name;
                entries.add(display);

            } catch (Exception ignored) {}
        }

        // Sort alphabetically by country name
        entries.sort(Comparator.naturalOrder());

        // Tunisia first
        entries.removeIf(e -> e.contains("+216") && e.contains("Tunisia"));
        entries.add(0, "🇹🇳 +216  Tunisia");

        return FXCollections.observableArrayList(entries);
    }

    // ── String helpers ─────────────────────────────────────────────────────

    private static String extractField(String text, String startMarker, String endMarker) {
        int start = text.indexOf(startMarker);
        if (start < 0) return null;
        start += startMarker.length();
        int end = text.indexOf(endMarker, start);
        if (end < 0) return null;
        return text.substring(start, end);
    }

    private static String extractBetween(String text, String open, String close) {
        int start = text.indexOf(open);
        if (start < 0) return null;
        start += open.length();
        int end = text.indexOf(close, start);
        if (end < 0) return null;
        return text.substring(start, end);
    }

    // ── Built-in fallback ──────────────────────────────────────────────────

    private static ObservableList<String> builtInList() {
        return FXCollections.observableArrayList(
                "🇹🇳 +216  Tunisia",
                "🇩🇿 +213  Algeria",
                "🇲🇦 +212  Morocco",
                "🇱🇾 +218  Libya",
                "🇪🇬 +20   Egypt",
                "🇫🇷 +33   France",
                "🇩🇪 +49   Germany",
                "🇮🇹 +39   Italy",
                "🇬🇧 +44   United Kingdom",
                "🇺🇸 +1    United States",
                "🇸🇦 +966  Saudi Arabia",
                "🇦🇪 +971  United Arab Emirates",
                "🇹🇷 +90   Turkey",
                "🇯🇴 +962  Jordan",
                "🇱🇧 +961  Lebanon",
                "🇸🇳 +221  Senegal",
                "🇨🇲 +237  Cameroon",
                "🇨🇳 +86   China",
                "🇯🇵 +81   Japan",
                "🇧🇷 +55   Brazil"
        );
    }
}
