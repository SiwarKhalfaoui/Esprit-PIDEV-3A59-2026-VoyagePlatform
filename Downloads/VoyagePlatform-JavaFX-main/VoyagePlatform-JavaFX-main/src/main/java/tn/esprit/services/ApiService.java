package tn.esprit.services;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * External API integration service.
 * All APIs used are FREE and require NO API KEY.
 * - open.er-api.com: currency conversion (supports TND)
 * - wttr.in: weather by city
 * - REST Countries: country information
 */
public class ApiService {

    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    // ══════════════════════════════════════════════════════════════════
    // 1. CURRENCY CONVERSION — open.er-api.com (supports TND)
    // ══════════════════════════════════════════════════════════════════

    /**
     * Converts an amount in TND to EUR, USD, GBP.
     */
    public static CompletableFuture<Map<String, String>> convertCurrency(double amountTND) {
        String url = "https://open.er-api.com/v6/latest/TND";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .GET()
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    Map<String, String> result = new LinkedHashMap<>();
                    try {
                        if (response.statusCode() != 200) {
                            result.put("error", "API indisponible (code " + response.statusCode() + ")");
                            return result;
                        }
                        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                        JsonObject rates = json.getAsJsonObject("rates");

                        if (rates.has("EUR"))
                            result.put("EUR", String.format("%.2f", rates.get("EUR").getAsDouble() * amountTND));
                        if (rates.has("USD"))
                            result.put("USD", String.format("%.2f", rates.get("USD").getAsDouble() * amountTND));
                        if (rates.has("GBP"))
                            result.put("GBP", String.format("%.2f", rates.get("GBP").getAsDouble() * amountTND));
                    } catch (Exception e) {
                        result.put("error", "Erreur de conversion: " + e.getMessage());
                    }
                    return result;
                })
                .exceptionally(e -> {
                    Map<String, String> error = new LinkedHashMap<>();
                    error.put("error", "Impossible de joindre l'API de conversion.");
                    return error;
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // 2. WEATHER — wttr.in (free, no key, JSON format)
    // ══════════════════════════════════════════════════════════════════

    /**
     * Gets current weather for a city.
     */
    public static CompletableFuture<Map<String, String>> getWeather(String city) {
        String encodedCity = city.replace(" ", "+");
        String url = "https://wttr.in/" + encodedCity + "?format=j1";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "curl/7.68.0")
                .GET()
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    Map<String, String> result = new LinkedHashMap<>();
                    try {
                        if (response.statusCode() != 200) {
                            result.put("error", "Météo indisponible pour cette ville.");
                            return result;
                        }
                        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                        JsonObject current = json.getAsJsonArray("current_condition")
                                .get(0).getAsJsonObject();

                        result.put("temp_C", current.get("temp_C").getAsString() + "°C");
                        result.put("feelsLike", current.get("FeelsLikeC").getAsString() + "°C");
                        result.put("humidity", current.get("humidity").getAsString() + "%");
                        result.put("wind_kph", current.get("windspeedKmph").getAsString() + " km/h");

                        // Try French description first, fallback to English
                        String desc = "—";
                        if (current.has("lang_fr") && current.getAsJsonArray("lang_fr").size() > 0) {
                            desc = current.getAsJsonArray("lang_fr").get(0).getAsJsonObject().get("value").getAsString();
                        } else if (current.has("weatherDesc") && current.getAsJsonArray("weatherDesc").size() > 0) {
                            desc = current.getAsJsonArray("weatherDesc").get(0).getAsJsonObject().get("value").getAsString();
                        }
                        result.put("description", desc);
                    } catch (Exception e) {
                        result.put("error", "Erreur météo: " + e.getMessage());
                    }
                    return result;
                })
                .exceptionally(e -> {
                    Map<String, String> error = new LinkedHashMap<>();
                    error.put("error", "Impossible de joindre l'API météo.");
                    return error;
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // 3. COUNTRY INFO — REST Countries API (free, no key)
    // ══════════════════════════════════════════════════════════════════

    /**
     * Gets country info by capital city name.
     * If the city is not a capital (e.g. Hammamet), it falls back to guessing
     * the country (Tunisia for Tunisian cities) and searching by country name.
     */
    public static CompletableFuture<Map<String, String>> getCountryInfo(String cityName) {
        String encodedCity = cityName.replace(" ", "%20");
        String url = "https://restcountries.com/v3.1/capital/" + encodedCity;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .GET()
                .build();

        CompletableFuture<HttpResponse<String>> futureResponse = client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenCompose(response -> {
                    // If capital search failed (e.g. Hammamet), try fallback
                    if (response.statusCode() != 200) {
                        String fallbackCountry = guessCountryByCity(cityName);
                        if (fallbackCountry != null) {
                            String fallbackUrl = "https://restcountries.com/v3.1/name/" + fallbackCountry.replace(" ", "%20");
                            HttpRequest fallbackReq = HttpRequest.newBuilder()
                                    .uri(URI.create(fallbackUrl))
                                    .timeout(Duration.ofSeconds(8))
                                    .GET()
                                    .build();
                            return client.sendAsync(fallbackReq, HttpResponse.BodyHandlers.ofString());
                        }
                    }
                    CompletableFuture<HttpResponse<String>> success = new CompletableFuture<>();
                    success.complete(response);
                    return success;
                });

        return futureResponse.thenApply(response -> {
                    Map<String, String> result = new LinkedHashMap<>();
                    try {
                        if (response.statusCode() != 200) {
                            result.put("error", "Informations pays indisponibles.");
                            return result;
                        }
                        JsonObject country = JsonParser.parseString(response.body())
                                .getAsJsonArray().get(0).getAsJsonObject();

                        result.put("countryName", safeGet(country, "name", "common"));
                        result.put("capital", safeGet(country, "capital"));
                        result.put("region", safeGet(country, "region"));
                        result.put("subregion", safeGet(country, "subregion"));

                        long pop = country.get("population").getAsLong();
                        result.put("population", String.format("%,d", pop));

                        result.put("flagEmoji", country.getAsJsonObject("flags")
                                .get("png").getAsString());

                        JsonObject langs = country.getAsJsonObject("languages");
                        StringBuilder langStr = new StringBuilder();
                        for (String code : langs.keySet()) {
                            if (!langStr.isEmpty()) langStr.append(", ");
                            langStr.append(langs.get(code).getAsString());
                        }
                        result.put("languages", langStr.toString());
                    } catch (Exception e) {
                        result.put("error", "Erreur pays: " + e.getMessage());
                    }
                    return result;
                })
                .exceptionally(e -> {
                    Map<String, String> error = new LinkedHashMap<>();
                    error.put("error", "Impossible de joindre l'API pays.");
                    return error;
                });
    }

    /** Maps known non-capital cities to their country name for the API fallback */
    private static String guessCountryByCity(String city) {
        if (city == null) return null;
        String c = city.toLowerCase();
        if (c.equals("hammamet") || c.equals("sousse") || c.equals("sfax") ||
                c.equals("monastir") || c.equals("nabeul") || c.equals("bizerte") ||
                c.equals("kairouan") || c.equals("djerba")) {
            return "Tunisia";
        }
        return null;
    }

    // ══════════════════════════════════════════════════════════════════
    // LEGACY WRAPPERS (Used by VoyageController & ChatbotService)
    // ══════════════════════════════════════════════════════════════════

    /**
     * Legacy wrapper for VoyageController & ChatbotService.
     * Returns a simple string like "22°C, Ensoleillé, Humidité: 60%"
     */
    public static String getWeatherForDestination(String destination) {
        try {
            Map<String, String> weather = getWeather(destination).join();
            if (weather.containsKey("error")) return weather.get("error");
            return String.format("%s, %s, Humidité: %s, Vent: %s",
                    weather.getOrDefault("temp_C", "—"),
                    weather.getOrDefault("description", "—"),
                    weather.getOrDefault("humidity", "—"),
                    weather.getOrDefault("wind_kph", "—"));
        } catch (Exception e) {
            return "Erreur de récupération météo.";
        }
    }

    /**
     * Legacy wrapper for VoyageController.
     * Converts TND to a specific currency and returns the double value.
     */
    public static double convertTNDToCurrency(double tndAmount, String targetCurrency) {
        try {
            String currencyCode = targetCurrency.substring(0, 3);
            Map<String, String> rates = convertCurrency(tndAmount).join();
            if (rates.containsKey(currencyCode)) {
                return Double.parseDouble(rates.get(currencyCode));
            }
            return -1;
        } catch (Exception e) {
            return -1;
        }
    }

    // ── Private helpers ───────────────────────────────────────────────

    private static String safeGet(JsonObject obj, String... keys) {
        JsonObject current = obj;
        for (int i = 0; i < keys.length - 1; i++) {
            if (current == null || !current.has(keys[i])) return "—";
            current = current.getAsJsonObject(keys[i]);
        }
        String lastKey = keys[keys.length - 1];
        if (current == null || !current.has(lastKey)) return "—";

        var element = current.get(lastKey);
        if (element.isJsonArray()) {
            return element.getAsJsonArray().get(0).getAsString();
        }
        return element.getAsString();
    }
}