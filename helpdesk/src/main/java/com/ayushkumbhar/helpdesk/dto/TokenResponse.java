package com.ayushkumbhar.helpdesk.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
