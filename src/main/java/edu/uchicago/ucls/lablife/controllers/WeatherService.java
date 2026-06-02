package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;

/**
 * Fetches current conditions for Hyde Park (41.7943 N, -87.5907 W) from
 * Open-Meteo — no API key required.  Results are cached for 30 minutes so the
 * dashboard can call fetch() on every load without hammering the network.
 */
public final class WeatherService {

    public record WeatherData(
        double tempF,
        String condition,
        String icon,
        int    windMph,
        int    humidity,
        boolean isDay
    ) {
        public String feelsLikeLabel() {
            if (tempF >= 90)  return "Very hot";
            if (tempF >= 75)  return "Warm";
            if (tempF >= 60)  return "Comfortable";
            if (tempF >= 45)  return "Cool";
            if (tempF >= 32)  return "Cold";
            return "Very cold";
        }
    }

    private static final String API_URL =
        "https://api.open-meteo.com/v1/forecast"
        + "?latitude=41.7943&longitude=-87.5907"
        + "&current=temperature_2m,weathercode,windspeed_10m,relative_humidity_2m,is_day"
        + "&temperature_unit=fahrenheit&windspeed_unit=mph"
        + "&timezone=America%2FChicago";

    private static final long TTL_MS = 30 * 60 * 1000L;

    private static WeatherData cached    = null;
    private static long        cacheTime = 0;

    private WeatherService() {}

    public static WeatherData fetch() throws Exception {
        long now = Instant.now().toEpochMilli();
        if (cached != null && now - cacheTime < TTL_MS) return cached;

        HttpURLConnection conn = (HttpURLConnection) new URL(API_URL).openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setRequestProperty("User-Agent", "LabLife/1.0");

        try (InputStreamReader reader = new InputStreamReader(conn.getInputStream())) {
            JsonObject root    = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject cur     = root.getAsJsonObject("current");

            double  temp     = cur.get("temperature_2m").getAsDouble();
            int     code     = cur.get("weathercode").getAsInt();
            int     wind     = (int) Math.round(cur.get("windspeed_10m").getAsDouble());
            int     humidity = cur.get("relative_humidity_2m").getAsInt();
            boolean isDay    = cur.get("is_day").getAsInt() == 1;

            cached    = new WeatherData(temp, conditionFor(code), iconFor(code, isDay), wind, humidity, isDay);
            cacheTime = now;
            return cached;
        } finally {
            conn.disconnect();
        }
    }

    private static String conditionFor(int c) {
        if (c == 0)                return "Clear sky";
        if (c == 1)                return "Mostly clear";
        if (c == 2)                return "Partly cloudy";
        if (c == 3)                return "Overcast";
        if (c == 45 || c == 48)   return "Foggy";
        if (c >= 51 && c <= 55)   return "Drizzle";
        if (c >= 56 && c <= 57)   return "Freezing drizzle";
        if (c >= 61 && c <= 65)   return "Rain";
        if (c >= 66 && c <= 67)   return "Freezing rain";
        if (c >= 71 && c <= 77)   return "Snow";
        if (c >= 80 && c <= 82)   return "Rain showers";
        if (c >= 85 && c <= 86)   return "Snow showers";
        if (c == 95)               return "Thunderstorm";
        if (c >= 96 && c <= 99)   return "Thunderstorm w/ hail";
        return "Unknown";
    }

    private static String iconFor(int c, boolean day) {
        if (c == 0)                return day ? "☀" : "🌙";
        if (c == 1)                return day ? "🌤" : "🌤";
        if (c == 2)                return "⛅";
        if (c == 3)                return "☁";
        if (c == 45 || c == 48)   return "🌫";
        if (c >= 51 && c <= 57)   return "🌦";
        if (c >= 61 && c <= 67)   return "🌧";
        if (c >= 71 && c <= 77)   return "❄";
        if (c >= 80 && c <= 82)   return "🌧";
        if (c >= 85 && c <= 86)   return "🌨";
        if (c == 95)               return "⛈";
        if (c >= 96)               return "⛈";
        return "🌡";
    }
}
