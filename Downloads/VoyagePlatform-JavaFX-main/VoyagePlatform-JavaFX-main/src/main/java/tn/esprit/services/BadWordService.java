package tn.esprit.services;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class BadWordService {

    private static final String API_URL = "https://www.purgomalum.com/service/json?text=";

    /**
     * Checks if the given text contains profanity using PurgoMalum API.
     * @param text The text to check.
     * @return true if profanity is detected, false otherwise.
     */
    public boolean containsProfanity(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        return checkWithContainsEndpoint(text);
    }

    private boolean checkWithContainsEndpoint(String text) {
        try {
            String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);
            URL url = new URL("https://www.purgomalum.com/service/containsprofanity?text=" + encodedText);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String inputLine = in.readLine();
                in.close();
                return "true".equalsIgnoreCase(inputLine);
            }
        } catch (Exception e) {
            System.err.println("[DEBUG_LOG] Error checking profanity (contains endpoint): " + e.getMessage());
        }
        return false;
    }
}
