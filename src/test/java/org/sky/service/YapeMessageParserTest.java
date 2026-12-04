package org.sky.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class YapeMessageParserTest {

    @Test
    void parsesAndroidNotification() {
        var parsed = YapeMessageParser.parse(
                "Carlos Orbegoso L. te envió un pago por S/ 0.1. El cód. de seguridad es: 148");

        assertEquals(0.1, parsed.amount());
        assertEquals("148", parsed.securityCode());
        assertEquals("Carlos Orbegoso L.", parsed.senderName());
    }

    @Test
    void parsesSenderNamesOfAnyLength() {
        assertEquals("Ana", YapeMessageParser.parse("Ana te envió un pago por S/ 5").senderName());
        assertEquals("María del Pilar Quispe R.",
                YapeMessageParser.parse("María del Pilar Quispe R. te envió un pago por S/ 5").senderName());
    }

    @Test
    void stripsBrandPrefixAndTitle() {
        String text = YapeMessageParser.messageText("""
                {"title":"Confirmación de Pago","text":"Yape! Luis Pérez G. te envió un pago por S/ 1,250.50. El cód. de seguridad es: 907"}
                """);
        var parsed = YapeMessageParser.parse(text);

        assertEquals(1250.50, parsed.amount());
        assertEquals("907", parsed.securityCode());
        assertEquals("Luis Pérez G.", parsed.senderName());
    }

    @Test
    void prefersFullTextOverShortText() {
        String text = YapeMessageParser.messageText("""
                {"title":"Yape","text":"Te enviaron un pago","fullText":"José Ruiz te envió un pago por S/ 20. El código de seguridad es 031"}
                """);
        var parsed = YapeMessageParser.parse(text);

        assertEquals(20.0, parsed.amount());
        assertEquals("031", parsed.securityCode());
        assertEquals("José Ruiz", parsed.senderName());
    }

    @Test
    void parsesIosNotificationWithMaskedName() {
        String text = YapeMessageParser.messageText("""
                {"title":"Confirmación de Pago","text":"Bruno Por* te envió un pago por S/ 0.1. El cód. de seguridad es: 419"}
                """);
        var parsed = YapeMessageParser.parse(text);

        assertEquals(0.1, parsed.amount());
        assertEquals("419", parsed.securityCode());
        assertEquals("Bruno Por*", parsed.senderName());
    }

    @Test
    void stripsTitleJoinedToBodyByIos() {
        var parsed = YapeMessageParser.parse(
                "Confirmación de Pago\nBruno Por* te envió un pago por S/ 0.1. El cód. de seguridad es: 435");

        assertEquals("Bruno Por*", parsed.senderName());
        assertEquals("435", parsed.securityCode());
    }

    @Test
    void acceptsPlainTextPayload() {
        assertEquals("Ana te envió S/ 3", YapeMessageParser.messageText("Ana te envió S/ 3"));
    }

    @Test
    void returnsNullsForNonPaymentText() {
        var parsed = YapeMessageParser.parse("Activa tu Yape Card y gana premios");

        assertNull(parsed.amount());
        assertNull(parsed.securityCode());
        assertNull(parsed.senderName());
    }
}
