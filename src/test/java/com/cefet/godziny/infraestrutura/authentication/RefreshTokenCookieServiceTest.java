package com.cefet.godziny.infraestrutura.authentication;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.ResponseCookie;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.assertThat;

public class RefreshTokenCookieServiceTest {

    private static final String REFRESH_TOKEN = "refresh-token-teste";

    private static final String COOKIE_NAME = "refresh_token";

    private static final String COOKIE_PATH = "/auth";

    private static final long DIAS_EXPIRACAO = 7;

    private RefreshTokenCookieService refreshTokenCookieService;

    @BeforeEach
    void inicializarDados() {
        refreshTokenCookieService = new RefreshTokenCookieService();
        ReflectionTestUtils.setField(refreshTokenCookieService, "diasExpiracao", DIAS_EXPIRACAO);
        ReflectionTestUtils.setField(refreshTokenCookieService, "secureCookie", true);
    }

    @Test
    @DisplayName("It should create a refresh token cookie with the correct attributes")
    void deveCriarCookieComRefreshToken() {
        ResponseCookie cookie = refreshTokenCookieService.createCookie(REFRESH_TOKEN);

        assertThat(cookie).isNotNull();
        assertThat(cookie.getName()).isEqualTo(COOKIE_NAME);
        assertThat(cookie.getValue()).isEqualTo(REFRESH_TOKEN);
        assertThat(cookie.getPath()).isEqualTo(COOKIE_PATH);
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(DIAS_EXPIRACAO));
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 7, 15, 30})
    @DisplayName("It should create a refresh token cookie according to the configured expiration days")
    void deveCriarCookieConformeDiasDeExpiracao(long diasExpiracao) {
        ReflectionTestUtils.setField(refreshTokenCookieService, "diasExpiracao", diasExpiracao);

        ResponseCookie cookie = refreshTokenCookieService.createCookie(REFRESH_TOKEN);

        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(diasExpiracao));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should create a refresh token cookie according to the secure configuration")
    void deveCriarCookieConformeConfiguracaoSecure(boolean secureCookie) {
        ReflectionTestUtils.setField(refreshTokenCookieService, "secureCookie", secureCookie);

        ResponseCookie cookie = refreshTokenCookieService.createCookie(REFRESH_TOKEN);

        assertThat(cookie.isSecure()).isEqualTo(secureCookie);
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
    }

    @Test
    @DisplayName("It should create an expired cookie to remove the refresh token")
    void deveCriarCookieExpiradoParaRemoverRefreshToken() {
        ResponseCookie cookie = refreshTokenCookieService.removeCookie();

        assertThat(cookie).isNotNull();
        assertThat(cookie.getName()).isEqualTo(COOKIE_NAME);
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getPath()).isEqualTo(COOKIE_PATH);
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("It should create an expired cookie according to the secure configuration")
    void deveCriarCookieExpiradoConformeConfiguracaoSecure(boolean secureCookie) {
        ReflectionTestUtils.setField(refreshTokenCookieService, "secureCookie", secureCookie);

        ResponseCookie cookie = refreshTokenCookieService.removeCookie();

        assertThat(cookie.isSecure()).isEqualTo(secureCookie);
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }

    @Test
    @DisplayName("It should preserve the cookie attributes when removing the refresh token")
    void devePreservarAtributosDoCookieAoRemoverRefreshToken() {
        ResponseCookie cookieCriado = refreshTokenCookieService.createCookie(REFRESH_TOKEN);

        ResponseCookie cookieRemovido = refreshTokenCookieService.removeCookie();

        assertThat(cookieRemovido.getName()).isEqualTo(cookieCriado.getName());
        assertThat(cookieRemovido.getPath()).isEqualTo(cookieCriado.getPath());
        assertThat(cookieRemovido.getDomain()).isEqualTo(cookieCriado.getDomain());
        assertThat(cookieRemovido.getSameSite()).isEqualTo(cookieCriado.getSameSite());
        assertThat(cookieRemovido.isHttpOnly()).isEqualTo(cookieCriado.isHttpOnly());
        assertThat(cookieRemovido.isSecure()).isEqualTo(cookieCriado.isSecure());
        assertThat(cookieRemovido.getValue()).isEmpty();
        assertThat(cookieRemovido.getMaxAge()).isEqualTo(Duration.ZERO);
    }
}