package tn.esprit.services;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SpellCheckService {

    private static final String API_URL = "https://api.languagetool.org/v2/check";

    /**
     * Corrects the input text by replacing detected errors with the first suggested replacement.
     * @param text The text to correct.
     * @return The corrected text.
     */
    public String autoCorrect(String text) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }

        try {
            String urlParameters = "text=" + URLEncoder.encode(text, StandardCharsets.UTF_8) +
                                   "&language=en-US";
            
            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = urlParameters.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
            }

            return applyCorrections(text, response.toString());

        } catch (Exception e) {
            System.err.println("Error during spell check: " + e.getMessage());
            return text; // Return original text on failure
        }
    }

    /**
     * Parses the JSON response from LanguageTool and applies the first replacement for each match.
     * Uses regex to avoid adding a JSON library dependency if not already present.
     */
    private String applyCorrections(String originalText, String jsonResponse) {
        // We look for "offset":X, "length":Y, and "replacements":[{"value":"Z"}]
        // This is a simplified parser for the LanguageTool JSON structure.
        
        StringBuilder correctedText = new StringBuilder(originalText);
        int offsetAdjustment = 0;

        // Regex to find matches: "message":"...","replacements":[{"value":"..."}],"offset":...,"length":...
        // Note: LanguageTool returns matches in order.
        Pattern pattern = Pattern.compile("\\{\"message\":\".*?\",\"replacements\":\\[\\{\"value\":\"(.*?)\"\\}.*?],\"offset\":(\\d+),\"length\":(\\d+)");
        Matcher matcher = pattern.matcher(jsonResponse);

        while (matcher.find()) {
            String replacement = matcher.group(1);
            int offset = Integer.parseInt(matcher.group(2));
            int length = Integer.parseInt(matcher.group(3));

            int start = offset + offsetAdjustment;
            int end = start + length;

            if (start >= 0 && end <= correctedText.length()) {
                correctedText.replace(start, end, replacement);
                offsetAdjustment += (replacement.length() - length);
            }
        }

        return correctedText.toString();
    }
}
