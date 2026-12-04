package org.sky.service;

import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;
import org.sky.dto.response.notification.YapeNotificationResponse;
import org.sky.exception.ValidationException;

import java.util.Base64;

@ApplicationScoped
public class YapeDecryptionService {
    
    private static final Logger log = Logger.getLogger(YapeDecryptionService.class);
    
    
    /**
     * Desencripta la notificación de Yape y extrae los datos de la transacción
     */
    public YapeNotificationResponse decryptYapeNotification(String encryptedNotification, String deviceFingerprint) {
        try {
            // Validar que la notificación no esté vacía
            if (encryptedNotification == null || encryptedNotification.trim().isEmpty()) {
                throw ValidationException.invalidField("encryptedNotification", encryptedNotification, 
                    "Notificación no puede estar vacía");
            }
            
            // Simular desencriptación usando deviceFingerprint como clave
            String decryptedData = simulateDecryption(encryptedNotification, deviceFingerprint);
            
            // Extraer información de la transacción
            YapeTransactionData transactionData = extractTransactionData(decryptedData);
            
            // Validar datos extraídos
            validateTransactionData(transactionData);
            
            // Crear respuesta

          return new YapeNotificationResponse(
              System.currentTimeMillis(), // notificationId
              transactionData.transactionId,
              transactionData.amount,
              transactionData.senderPhone,
              transactionData.senderName,
              transactionData.receiverPhone,
              transactionData.status,
              java.time.LocalDateTime.now(),
              "Transacción procesada exitosamente"
          );

            
        } catch (Exception e) {
            log.error("❌ Error en desencriptación: " + e.getMessage());
            throw ValidationException.invalidField("encryptedNotification", encryptedNotification, 
                "Error desencriptando notificación: " + e.getMessage());
        }
    }
    
    /**
     * Desencripta la notificación usando el deviceFingerprint como clave
     */
    private String simulateDecryption(String encryptedNotification, String deviceFingerprint) {
        try {
            if (isValidBase64(encryptedNotification)) {
                byte[] decodedBytes = Base64.getDecoder().decode(encryptedNotification);
                String decodedString = new String(decodedBytes);
              return decryptWithFingerprint(decodedString, deviceFingerprint);
            } else {
                return encryptedNotification;
            }
            
        } catch (Exception e) {
            throw new IllegalArgumentException("Error procesando notificación: " + e.getMessage());
        }
    }
    
    /**
     * Simula desencriptación usando deviceFingerprint como clave
     * En producción, aquí usarías algoritmos de encriptación reales
     */
    private String decryptWithFingerprint(String encryptedMessage, String deviceFingerprint) {
        try {
            StringBuilder decrypted = new StringBuilder();
            byte[] fingerprintBytes = deviceFingerprint.getBytes();
            
            for (int i = 0; i < encryptedMessage.length(); i++) {
                char encryptedChar = encryptedMessage.charAt(i);
                byte keyByte = fingerprintBytes[i % fingerprintBytes.length];
                char decryptedChar = (char) (encryptedChar ^ keyByte);
                decrypted.append(decryptedChar);
            }
            
            String result = decrypted.toString();
            return result;
            
        } catch (Exception e) {
            log.error("❌ Error en desencriptación: " + e.getMessage());
            throw new IllegalArgumentException("Error desencriptando con fingerprint: " + e.getMessage());
        }
    }
    
    private YapeTransactionData extractTransactionData(String decryptedData) {
        String messageText = YapeMessageParser.messageText(decryptedData);
        YapeMessageParser.ParsedPayment parsed = YapeMessageParser.parse(messageText);
        if (parsed.amount() == null || parsed.securityCode() == null || parsed.senderName() == null) {
            log.warn("⚠️ Notificación de Yape incompleta: " + messageText);
        }

        YapeTransactionData data = new YapeTransactionData();
        data.amount = parsed.amount();
        data.transactionId = parsed.securityCode() == null ? null : "YAPE_" + parsed.securityCode();
        data.senderName = parsed.senderName();
        data.senderPhone = "000000000";
        data.receiverPhone = "000000000";
        data.status = "COMPLETED";
        return data;
    }

    /**
     * Valida los datos extraídos de la transacción
     */
    private void validateTransactionData(YapeTransactionData data) {
        if (data.amount == null || data.amount <= 0) {
            throw ValidationException.invalidField("amount", data.amount != null ? data.amount.toString() : "null", 
                "Monto de transacción inválido");
        }
        
        if (data.transactionId == null || data.transactionId.trim().isEmpty()) {
            throw ValidationException.invalidField("transactionId", data.transactionId, 
                "ID de transacción inválido");
        }
        
        if (data.senderName == null || data.senderName.trim().isEmpty()) {
            throw ValidationException.invalidField("senderName", data.senderName, 
                "Nombre del remitente inválido");
        }
    }
    
    /**
     * Valida si el string es Base64 válido
     */
    private boolean isValidBase64(String str) {
        try {
            Base64.getDecoder().decode(str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    
    /**
     * Clase interna para almacenar datos de transacción
     */
    private static class YapeTransactionData {
        String transactionId;
        Double amount;
        String senderPhone;
        String receiverPhone;
        String senderName;
        String status;
    }
}
