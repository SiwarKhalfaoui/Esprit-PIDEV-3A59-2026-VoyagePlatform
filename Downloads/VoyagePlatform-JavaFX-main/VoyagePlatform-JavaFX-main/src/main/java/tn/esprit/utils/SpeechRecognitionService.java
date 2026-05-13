package tn.esprit.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class SpeechRecognitionService {

    private SpeechRecognitionService() {
    }

    public static String recognize() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win")) {
            return "";
        }
        return recognizeWindows();
    }

    private static String recognizeWindows() {
        String script = "Add-Type -AssemblyName System.Speech; " +
                "$recognizer = New-Object System.Speech.Recognition.SpeechRecognitionEngine; " +
                "$recognizer.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar)); " +
                "$recognizer.SetInputToDefaultAudioDevice(); " +
                "$result = $recognizer.Recognize([TimeSpan]::FromSeconds(10)); " +
                "if ($result -ne $null) { $result.Text }";
        ProcessBuilder builder = new ProcessBuilder("powershell", "-NoProfile", "-Command", script);
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                StringBuilder output = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.isBlank()) {
                        if (output.length() > 0) {
                            output.append(" ");
                        }
                        output.append(line.trim());
                    }
                }
                process.waitFor(20, TimeUnit.SECONDS);
                return output.toString().trim();
            }
        } catch (IOException | InterruptedException e) {
            return "";
        }
    }
}
