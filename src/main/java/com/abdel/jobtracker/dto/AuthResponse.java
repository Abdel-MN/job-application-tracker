package com.abdel.jobtracker.dto;

/**
 * @param expiresIn token lifetime in seconds
 */
public record AuthResponse(String accessToken, String tokenType, long expiresIn) {

    public static AuthResponse bearer(String accessToken, long expiresIn) {
        return new AuthResponse(accessToken, "Bearer", expiresIn);
    }
}
