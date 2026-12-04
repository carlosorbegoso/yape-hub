package org.sky.dto.response.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.sky.dto.response.common.UserInfo;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

@RegisterForReflection
public record LoginResponse(
    String accessToken,
    String refreshToken,
    Long expiresIn,
    UserInfo user
) {

    public LoginResponse {
        if (accessToken == null || accessToken.trim().isEmpty()) {
            throw new IllegalArgumentException("Access token cannot be null or empty");
        }
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            throw new IllegalArgumentException("Refresh token cannot be null or empty");
        }
        if (user == null) {
            throw new IllegalArgumentException("User info cannot be null");
        }
        if (expiresIn == null || expiresIn <= 0) {
            expiresIn = 3600L; // Default 1 hour
        }

        accessToken = accessToken.trim();
        refreshToken = refreshToken.trim();
    }

    public static LoginResponse create(String accessToken, String refreshToken, UserInfo user) {
        return new LoginResponse(accessToken, refreshToken, secondsUntilExpiry(accessToken), user);
    }

    private static Long secondsUntilExpiry(String accessToken) {
        try {
            String payload = new String(Base64.getUrlDecoder().decode(accessToken.split("\\.")[1]), StandardCharsets.UTF_8);
            JsonNode claims = new ObjectMapper().readTree(payload);
            long seconds = claims.get("exp").asLong() - Instant.now().getEpochSecond();
            return seconds > 0 ? seconds : null;
        } catch (Exception e) {
            return null;
        }
    }
    
    public static LoginResponse create(String accessToken, String refreshToken, UserInfo user, Long expiresIn) {
        return new LoginResponse(accessToken, refreshToken, expiresIn, user);
    }
}
