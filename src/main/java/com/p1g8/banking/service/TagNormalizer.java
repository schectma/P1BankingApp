package com.p1g8.banking.service;

import java.util.ArrayList;
import java.util.List;

//Saves tags in one consistent format, according to US-36
final class TagNormalizer {

    private TagNormalizer() {
    }

    //"  Wire Transfer " -> "wire-transfer"; blank -> null
    static String normalize(String tag) {
        if (tag == null) {
            return null;
        }
        String normalized = tag.trim().toLowerCase()
                .replaceAll("[\s_-]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.isEmpty() ? null : normalized;
    }

    //Normalizes each tag, dropping blanks and duplicates while keeping order
    static List<String> normalizeAll(List<String> tags) {
        List<String> result = new ArrayList<>();
        if (tags == null) {
            return result;
        }
        for (String tag : tags) {
            String normalized = normalize(tag);
            if (normalized != null && !result.contains(normalized)) {
                result.add(normalized);
            }
        }
        return result;
    }
}
