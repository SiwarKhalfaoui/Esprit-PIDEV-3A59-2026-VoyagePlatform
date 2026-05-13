package tn.esprit.utils;

import java.io.IOException;
import java.util.Locale;

public final class SpeechService {

    private SpeechService() {
    }

    public static synchronized void speak(String text) {
        if (text == null || text.isBlank()) {
            return;
        }

        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            speakWindows(text);
        } else {
            // Unsupported on this platform; fallback could be added later.
        }
    }

    private static void speakWindows(String text) {
        String safeText = text.replace("'", "''").replace("\r", " ").replace("\n", " ");
        String command = "Add-Type -AssemblyName System.Speech; " +
                "(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak('" + safeText + "')";
        try {
            new ProcessBuilder("powershell", "-NoProfile", "-Command", command)
                    .inheritIO()
                    .start();
        } catch (IOException e) {
            System.err.println("Failed to start speech synthesis: " + e.getMessage());
        }
    }
}
