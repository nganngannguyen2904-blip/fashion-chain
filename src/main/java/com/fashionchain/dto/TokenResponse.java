package com.fashionchain.dto;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
    public static TokenResponse of(AuthTokens t, long expiresInSeconds) {
        return new TokenResponse(t.accessToken(), t.refreshToken(), "Bearer", expiresInSeconds);
    }
}
