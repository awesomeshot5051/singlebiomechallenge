package com.awesomeshot5051.singlebiome.Utilities.preset;

import java.io.*;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.*;

/**
 * A preset as one line of text that can be pasted into chat or a message: {@code SBC1-} followed by the preset's JSON,
 * compressed with gzip and written as URL-safe base64. A typical preset is a few hundred characters.
 */
public final class ExportCode {

    public static final String PREFIX = "SBC1-";

    private ExportCode() {
    }

    public static String encode(ChallengePreset preset) {
        byte[] json = preset.toJson().toString().getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            gzip.write(json);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
    }

    /** The preset from a code. Spaces and line breaks (from pasting) are ignored. Throws IllegalArgumentException if it is not a valid code. */
    public static ChallengePreset decode(String code) {
        String cleaned = code == null ? "" : code.replaceAll("\\s+", "");
        if (!cleaned.startsWith(PREFIX)) throw new IllegalArgumentException("That is not an export code (it should start with " + PREFIX + ")");
        try {
            byte[] compressed = Base64.getUrlDecoder().decode(cleaned.substring(PREFIX.length()));
            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
                // A preset is tiny; refuse anything that unpacks to something huge.
                byte[] json = gzip.readNBytes(1_000_000);
                return ChallengePreset.fromJson(new String(json, StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("That export code is damaged or incomplete", e);
        }
    }
}
