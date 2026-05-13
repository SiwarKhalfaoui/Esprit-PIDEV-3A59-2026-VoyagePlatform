package tn.esprit.entities;

import java.util.List;

/**
 * Holds current weather + 7-day daily forecast for a destination.
 * Populated by WeatherService using Open-Meteo API.
 */
public class WeatherData {

    // ── Current conditions ─────────────────────────────────────────────────
    private double temperature;      // °C
    private double feelsLike;        // °C (not in Open-Meteo free tier – kept for future)
    private double humidity;         // %
    private double windSpeed;        // km/h
    private int    weatherCode;      // WMO weather code
    private String locationName;

    // ── Daily forecast (up to 7 days) ────────────────────────────────────
    private List<DailyForecast> forecast;

    // ── Inner class for one day ───────────────────────────────────────────
    public static class DailyForecast {
        private String date;     // yyyy-MM-dd
        private double maxTemp;
        private double minTemp;
        private int    weatherCode;

        public DailyForecast(String date, double maxTemp, double minTemp, int weatherCode) {
            this.date        = date;
            this.maxTemp     = maxTemp;
            this.minTemp     = minTemp;
            this.weatherCode = weatherCode;
        }

        public String getDate()      { return date; }
        public double getMaxTemp()   { return maxTemp; }
        public double getMinTemp()   { return minTemp; }
        public int    getWeatherCode() { return weatherCode; }

        /** Returns only the day abbreviation: Mon, Tue, etc. */
        public String getDayLabel() {
            try {
                java.time.LocalDate ld = java.time.LocalDate.parse(date);
                return ld.getDayOfWeek()
                         .getDisplayName(java.time.format.TextStyle.SHORT,
                                         java.util.Locale.ENGLISH);
            } catch (Exception e) {
                return date;
            }
        }
    }

    // ── Getters & setters ─────────────────────────────────────────────────
    public double getTemperature()    { return temperature; }
    public void   setTemperature(double v) { temperature = v; }

    public double getFeelsLike()      { return feelsLike; }
    public void   setFeelsLike(double v)   { feelsLike = v; }

    public double getHumidity()       { return humidity; }
    public void   setHumidity(double v)    { humidity = v; }

    public double getWindSpeed()      { return windSpeed; }
    public void   setWindSpeed(double v)   { windSpeed = v; }

    public int    getWeatherCode()    { return weatherCode; }
    public void   setWeatherCode(int v)    { weatherCode = v; }

    public String getLocationName()   { return locationName; }
    public void   setLocationName(String v){ locationName = v; }

    public List<DailyForecast> getForecast() { return forecast; }
    public void setForecast(List<DailyForecast> v) { forecast = v; }

    // ── Weather emoji/description helpers ────────────────────────────────

    /**
     * Maps a WMO weather code to a descriptive emoji icon.
     * See: https://open-meteo.com/en/docs#weathervariables
     */
    public static String codeToEmoji(int code) {
        if (code == 0)               return "☀️";
        if (code <= 2)               return "🌤️";
        if (code == 3)               return "☁️";
        if (code >= 45 && code <= 48) return "🌫️";
        if (code >= 51 && code <= 57) return "🌦️";
        if (code >= 61 && code <= 67) return "🌧️";
        if (code >= 71 && code <= 77) return "❄️";
        if (code >= 80 && code <= 82) return "🌦️";
        if (code >= 85 && code <= 86) return "🌨️";
        if (code >= 95 && code <= 99) return "⛈️";
        return "🌡️";
    }

    /**
     * Maps a WMO weather code to a short description.
     */
    public static String codeToDescription(int code) {
        if (code == 0)               return "Clear sky";
        if (code == 1)               return "Mainly clear";
        if (code == 2)               return "Partly cloudy";
        if (code == 3)               return "Overcast";
        if (code >= 45 && code <= 48) return "Foggy";
        if (code >= 51 && code <= 55) return "Drizzle";
        if (code >= 56 && code <= 57) return "Freezing drizzle";
        if (code >= 61 && code <= 65) return "Rain";
        if (code >= 66 && code <= 67) return "Freezing rain";
        if (code >= 71 && code <= 75) return "Snowfall";
        if (code == 77)               return "Snow grains";
        if (code >= 80 && code <= 82) return "Rain showers";
        if (code >= 85 && code <= 86) return "Snow showers";
        if (code == 95)               return "Thunderstorm";
        if (code >= 96 && code <= 99) return "Thunderstorm + hail";
        return "Unknown";
    }
}
