package com.cefet.godziny.infraestrutura.authentication;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
public class RefreshTokenCookieService {

    public static final String COOKIE_NAME = "refresh_token";

    private static final String COOKIE_PATH = "/auth";

    @Value("${godziny.auth.refresh-token.expiration-days}")
    private long diasExpiracao;

    @Value("${godziny.auth.cookie.secure:true}")
    private boolean secureCookie;

    public ResponseCookie createCookie(String refreshToken) {
        return buildCookie(
            refreshToken,
            Duration.ofDays(diasExpiracao)
        );
    }

    public ResponseCookie removeCookie() {
        return buildCookie(
            "",
            Duration.ZERO
        );
    }

    private ResponseCookie buildCookie(
        String refreshToken,
        Duration maxAge
    ) {
        return ResponseCookie
            .from(COOKIE_NAME, refreshToken)
            .httpOnly(true)
            .secure(secureCookie)
            .sameSite("Strict")
            .path(COOKIE_PATH)
            .maxAge(maxAge)
            .build();
    }
}