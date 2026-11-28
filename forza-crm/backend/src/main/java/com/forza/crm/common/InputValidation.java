package com.forza.crm.common;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

public final class InputValidation {
    private static final Pattern KEYBOARD_MASH = Pattern.compile(
        "(asdf|sdfg|dfgh|fghj|ghjk|hjkl|qwer|wert|erty|rtyu|tyui|yuio|uiop|zxcv|xcvb|cvbn|vbnm|jklm|mnbv|lkjh|poiu|rewq)",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern REPEATED_CHAR = Pattern.compile("(.)\\1{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONSECUTIVE_CONSONANTS = Pattern.compile("[bcdfghjklmnpqrstvwxz]{6,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAS_VOWEL = Pattern.compile("[aeiouy]", Pattern.CASE_INSENSITIVE);
    private static final Pattern PERSON_NAME_CHARS = Pattern.compile("^[A-Za-z][A-Za-z\\s'.-]*$");
    private static final Pattern COMPANY_NAME_CHARS = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9\\s&.,'()/+-]*$");
    private static final Pattern PHONE_CHARS = Pattern.compile("^[+\\d][\\d\\s()-]{5,24}$");
    private static final Pattern HOSTNAME_PATTERN = Pattern.compile("^[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}$", Pattern.CASE_INSENSITIVE);

    private InputValidation() {}

    public static boolean hasIllogicalPattern(String value) {
        if (value == null) return true;
        String compact = value.replaceAll("\\s+", "");
        if (compact.isEmpty()) return true;
        return KEYBOARD_MASH.matcher(compact).find() || REPEATED_CHAR.matcher(compact).find();
    }

    public static boolean isValidPersonName(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) return false;
        if (!PERSON_NAME_CHARS.matcher(trimmed).matches()) return false;
        String letters = trimmed.replaceAll("[^A-Za-z]", "");
        if (letters.length() < 2 || hasIllogicalPattern(trimmed)) return false;

        for (String word : trimmed.split("\\s+")) {
            String clean = word.replaceAll("[^A-Za-z]", "");
            if (clean.length() >= 3 && !clean.equals(clean.toUpperCase(Locale.ROOT)) && !HAS_VOWEL.matcher(clean).find()) {
                return false;
            }
            if (CONSECUTIVE_CONSONANTS.matcher(clean).find()) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidCompanyName(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.length() < 2 || trimmed.length() > 160) return false;
        if (!COMPANY_NAME_CHARS.matcher(trimmed).matches()) return false;
        String letters = trimmed.replaceAll("[^A-Za-z]", "");
        if (letters.length() < 2 || hasIllogicalPattern(trimmed)) return false;

        String[] tokens = trimmed.split("\\s+");
        int shortLowerTokens = 0;

        for (String token : tokens) {
            String clean = token.replaceAll("^[^A-Za-z0-9]+|[^A-Za-z0-9]+$", "");
            if (clean.isEmpty()) continue;

            if (clean.matches("^[A-Za-z]+$")) {
                boolean isAcronym = clean.equals(clean.toUpperCase(Locale.ROOT)) && clean.length() <= 6;
                if (clean.length() >= 3 && !isAcronym && !HAS_VOWEL.matcher(clean).find()) {
                    return false;
                }
                if (CONSECUTIVE_CONSONANTS.matcher(clean).find()) {
                    return false;
                }
                if (clean.length() <= 2 && clean.equals(clean.toLowerCase(Locale.ROOT))) {
                    shortLowerTokens++;
                }
            }
        }

        return !(tokens.length >= 3 && shortLowerTokens >= 2);
    }

    public static boolean isValidPhone(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.isEmpty() || !PHONE_CHARS.matcher(trimmed).matches()) return false;
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.length() < 7 || digits.length() > 15) return false;
        if (digits.matches("^(\\d)\\1+$")) return false;
        return !"0123456789012345".contains(digits) && !"9876543210987654".contains(digits);
    }

    public static boolean isValidWebsite(String value) {
        if (value == null) return false;
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.matches(".*\\s+.*")) return false;
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return false;
            }
            String host = uri.getHost();
            return host != null && HOSTNAME_PATTERN.matcher(host).matches();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public static boolean isValidOptionalText(String value) {
        if (value == null || value.trim().isEmpty()) return true;
        String trimmed = value.trim();
        if (trimmed.length() < 2) return false;
        String letters = trimmed.replaceAll("[^A-Za-z]", "");
        return letters.length() >= 2 && !hasIllogicalPattern(trimmed);
    }
}
