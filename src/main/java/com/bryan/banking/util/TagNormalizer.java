package com.bryan.banking.util;

import java.util.ArrayList;
import java.util.List;

/** Puts note tags into one consistent format: lowercase words joined by hyphens. */
public final class TagNormalizer {

    private TagNormalizer() {
    }

    public static List<String> normalize(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            throw new IllegalArgumentException("A note needs at least one tag");
        }
        List<String> result = new ArrayList<>();
        for (String raw : rawTags) {
            if (raw == null || raw.isBlank()) {
                throw new IllegalArgumentException("Tags cannot be blank");
            }
            String tag = raw.trim().toLowerCase().replaceAll("\\s+", "-");
            if (!result.contains(tag)) {
                result.add(tag);
            }
        }
        return result;
    }
}