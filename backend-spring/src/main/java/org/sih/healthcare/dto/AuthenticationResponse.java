package org.sih.healthcare.dto;

public record AuthenticationResponse(String accessToken, String tokenType, long expiresInSeconds, CurrentUserResponse user) { }
