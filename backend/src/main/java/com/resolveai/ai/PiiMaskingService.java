package com.resolveai.ai;

import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * Reusable PII masking service applied strictly before outbound external AI (e.g., OpenAI) calls.
 * Original ticket/message records must never be overwritten with masked output.
 *
 * <p>Limitation: Regex-based masking covers structured patterns (emails, phone numbers,
 * payment-card-like digit sequences) and does not detect unstructured PII such as
 * personal names or street addresses.
 */
@Service
public class PiiMaskingService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"
    );

    // Match 13-19 digit card-like sequences before phone patterns to avoid partial matches.
    private static final Pattern CARD_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)"
    );

    private static final Pattern INTL_PHONE_PATTERN = Pattern.compile(
            "(?<!\\w)\\+\\d{1,3}(?:[\\s.-]?\\(?\\d{2,5}\\)?){1,4}(?!\\d)"
    );

    private static final Pattern INDIAN_MOBILE_PATTERN = Pattern.compile(
            "(?<!\\d)(?:0[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5}(?!\\d)"
    );

    private static final Pattern SEPARATED_PHONE_PATTERN = Pattern.compile(
            "(?<!\\d)\\(?\\d{3}\\)?[\\s.-]\\d{3}[\\s.-]\\d{4}(?!\\d)"
    );

    public String mask(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String masked = EMAIL_PATTERN.matcher(input).replaceAll("[EMAIL]");
        masked = CARD_PATTERN.matcher(masked).replaceAll("[CARD]");
        masked = INTL_PHONE_PATTERN.matcher(masked).replaceAll("[PHONE]");
        masked = INDIAN_MOBILE_PATTERN.matcher(masked).replaceAll("[PHONE]");
        masked = SEPARATED_PHONE_PATTERN.matcher(masked).replaceAll("[PHONE]");
        return masked;
    }
}
