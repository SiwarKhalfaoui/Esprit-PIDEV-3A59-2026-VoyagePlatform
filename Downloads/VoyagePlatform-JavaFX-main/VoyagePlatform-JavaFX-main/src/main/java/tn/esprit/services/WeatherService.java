package tn.esprit.services;

import tn.esprit.entities.WeatherData;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * WeatherService
 * ─────────────
 * Fetches current weather and 7-day forecast for a named destination.
 *
 * Flow:
 *  1. geocode(name, country)  → lat/lon  via Nominatim (OpenStreetMap)
 *  2. fetchWeather(lat, lon)  → WeatherData via Open-Meteo (no API key needed)
 *
 * Both APIs are free and require no registration.
 */
public class WeatherService {

    // ── Nominatim geocoding ────────────────────────────────────────────────
    private static final String NOMINATIM_URL =
            "https://nominatim.openstreetmap.org/search?q=%s&format=json&limit=1";

    // ── Open-Meteo weather ─────────────────────────────────────────────────
    private static final String WEATHER_URL =
            "https://api.open-meteo.com/v1/forecast" +
            "?latitude=%.6f&longitude=%.6f" +
            "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,weather_code" +
            "&timezone=auto&forecast_days=7";

    private final HttpClient http;

    public WeatherService() {
        http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    // ── Public API ─────────────────────────────────────────────────────────

    /**
     * High-level method: geocode the destination name, then fetch weather.
     *
     * @param destinationName  e.g. "Paris"
     * @param country          e.g. "France" (helps Nominatim disambiguate)
     * @return WeatherData or null if geocoding/weather request fails
     */
    public WeatherData getWeatherForDestination(String destinationName, String country) {
        try {
            double[] coords = geocode(destinationName, country);
            if (coords == null) return null;

            WeatherData wd = fetchWeather(coords[0], coords[1]);
            if (wd != null) {
                wd.setLocationName(destinationName);
            }
            return wd;

        } catch (Exception e) {
            System.err.println("⚠️ WeatherService error: " + e.getMessage());
            return null;
        }
    }

    // ── Step 1 – Geocoding ─────────────────────────────────────────────────

    /**
     * Returns [latitude, longitude] for the given place name, or null on failure.
     */
    public double[] geocode(String name, String country) throws IOException, InterruptedException {
        String query = (country != null && !country.isBlank())
                ? name + ", " + country
                : name;

        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String url = String.format(NOMINATIM_URL, encoded);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                // Nominatim requires a valid User-Agent
                .header("User-Agent", "VoyagePlatform-JavaFX/1.0 (contact@voyageplatform.com)")
                .header("Accept-Language", "en")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            System.err.println("Nominatim HTTP " + resp.statusCode());
            return null;
        }

        JSONArray arr = new JSONArray(resp.body());
        if (arr.isEmpty()) {
            System.err.println("Nominatim: no results for '" + query + "'");
            return null;
        }

        JSONObject first = arr.getJSONObject(0);
        double lat = first.getDouble("lat");
        double lon = first.getDouble("lon");
        return new double[]{lat, lon};
    }

    // ── Step 2 – Weather fetch ─────────────────────────────────────────────

    /**
     * Fetches weather from Open-Meteo for the given coordinates.
     */
    public WeatherData fetchWeather(double lat, double lon)
            throws IOException, InterruptedException {

        String url = String.format(
                java.util.Locale.US,   // ensure decimal point, not comma
                WEATHER_URL, lat, lon);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            System.err.println("Open-Meteo HTTP " + resp.statusCode());
            return null;
        }

        return parseWeather(resp.body());
    }

    // ── JSON parsing ───────────────────────────────────────────────────────

    private WeatherData parseWeather(String json) {
        try {
            JSONObject root    = new JSONObject(json);
            JSONObject current = root.getJSONObject("current");

            WeatherData wd = new WeatherData();
            wd.setTemperature(current.optDouble("temperature_2m", 0));
            wd.setHumidity   (current.optDouble("relative_humidity_2m", 0));
            wd.setWindSpeed  (current.optDouble("wind_speed_10m", 0));
            wd.setWeatherCode(current.optInt   ("weather_code", 0));

            // Daily forecast
            JSONObject daily    = root.getJSONObject("daily");
            JSONArray  dates    = daily.getJSONArray("time");
            JSONArray  maxTemps = daily.getJSONArray("temperature_2m_max");
            JSONArray  minTemps = daily.getJSONArray("temperature_2m_min");
            JSONArray  codes    = daily.getJSONArray("weather_code");

            List<WeatherData.DailyForecast> forecast = new ArrayList<>();
            for (int i = 0; i < dates.length(); i++) {
                forecast.add(new WeatherData.DailyForecast(
                        dates.getString(i),
                        maxTemps.optDouble(i, 0),
                        minTemps.optDouble(i, 0),
                        codes.optInt(i, 0)
                ));
            }
            wd.setForecast(forecast);
            return wd;

        } catch (Exception e) {
            System.err.println("⚠️ Failed to parse weather JSON: " + e.getMessage());
            return null;
        }
    }
}
