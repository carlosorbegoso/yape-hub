package org.sky.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Extracts payment data from the text of a Yape "payment received" notification,
 * as captured on Android (NotificationListenerService) or iOS (Shortcuts automation).
 */
public final class YapeMessageParser {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final Pattern AMOUNT = Pattern.compile("S/\\.?\\s*(\\d{1,3}(?:,\\d{3})+(?:\\.\\d{1,2})?|\\d+(?:\\.\\d{1,2})?)");
    private static final Pattern SECURITY_CODE = Pattern.compile(
            "c[óo]d(?:igo)?\\.?\\s*de\\s*seguridad\\s*(?:es)?\\s*:?\\s*(\\d{3})", Pattern.CASE_INSENSITIVE);
    private static final Pattern SENDER = Pattern.compile(
            "(?:^|[.!:]\\s+)([\\p{L}][\\p{L}\\p{M}.'*\\- ]*?)\\s+te\\s+(?:envi[óo]|yape[óo])", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_TITLE = Pattern.compile(
            "^\\s*confirmaci[óo]n\\s+de\\s+pago\\s*[.:!-]?\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_BRAND = Pattern.compile("^\\s*(?:¡\\s*)?yape\\s*!?\\s*", Pattern.CASE_INSENSITIVE);

    private YapeMessageParser() {
    }

    public record ParsedPayment(Double amount, String securityCode, String senderName) {
    }

    public static String messageText(String decryptedPayload) {
        try {
            JsonNode node = JSON.readTree(decryptedPayload);
            if (node != null && node.isObject()) {
                String title = text(node, "title");
                String body = Stream.of("fullText", "bigText", "text")
                        .map(field -> text(node, field))
                        .filter(value -> !value.isBlank())
                        .findFirst()
                        .orElse("");
                if (body.isBlank()) {
                    return title;
                }
                return title.isBlank() ? body : body + ". " + title;
            }
        } catch (Exception ignored) {
            // Older clients may send the plain notification text instead of JSON.
        }
        return decryptedPayload;
    }

    public static ParsedPayment parse(String messageText) {
        String normalized = messageText == null ? "" : messageText.replace(' ', ' ').replaceAll("\\s+", " ").trim();
        return new ParsedPayment(
                amount(normalized).orElse(null),
                securityCode(normalized).orElse(null),
                senderName(normalized).orElse(null));
    }

    private static Optional<Double> amount(String text) {
        Matcher matcher = AMOUNT.matcher(text);
        return matcher.find() ? Optional.of(Double.parseDouble(matcher.group(1).replace(",", ""))) : Optional.empty();
    }

    private static Optional<String> securityCode(String text) {
        Matcher matcher = SECURITY_CODE.matcher(text);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }

    private static Optional<String> senderName(String text) {
        Matcher matcher = SENDER.matcher(LEADING_TITLE.matcher(text).replaceFirst(""));
        while (matcher.find()) {
            String name = LEADING_BRAND.matcher(matcher.group(1)).replaceFirst("").trim();
            if (!name.isEmpty()) {
                return Optional.of(name);
            }
        }
        return Optional.empty();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText("").trim();
    }
}
