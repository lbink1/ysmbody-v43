package com.example.ysmbody.logic;

import net.minecraft.util.RandomSource;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class BrainwashSpeechData {
    private static List<String> cachedLines = null;

    private static synchronized void ensureLoaded() {
        if (cachedLines != null) return;
        List<String> list = new ArrayList<>(200);
        try (InputStream is = BrainwashSpeechData.class.getResourceAsStream("/assets/ysmbody/texts/brainwash_lines.txt")) {
            if (is != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String trimmed = line.trim();
                        if (!trimmed.isEmpty()) {
                            list.add(trimmed);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (list.isEmpty()) {
            list.add("放弃思考吧♡");
        }
        cachedLines = list;
    }

    public static String getRandomLine(RandomSource random) {
        ensureLoaded();
        return cachedLines.get(random.nextInt(cachedLines.size()));
    }
}
