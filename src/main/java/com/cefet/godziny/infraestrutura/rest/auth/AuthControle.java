package com.cefet.godziny.infraestrutura.rest.auth;

import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.RestController;
import com.cefet.godziny.api.auth.AuthDto;
import com.cefet.godziny.api.auth.AuthResponseDto;
import com.cefet.godziny.api.auth.IAuthApi;
import com.cefet.godziny.domain.casouso.auth.LoginCasoUso;
import com.cefet.godziny.domain.casouso.auth.refreshToken.RenovarRefreshTokenCasoUso;
import com.cefet.godziny.domain.casouso.auth.refreshToken.RevogarSessaoCasoUso;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenCookieService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequiredArgsConstructor
public class AuthControle implements IAuthApi {

    private final LoginCasoUso loginCasoUso;

    private final RenovarRefreshTokenCasoUso renovarRefreshTokenCasoUso;

    private final RefreshTokenCookieService refreshTokenCookieService;

    private final RevogarSessaoCasoUso revogarSessaoCasoUso;

    private final CookieCsrfTokenRepository csrfTokenRepository;

    @Override
    public ResponseEntity<AuthResponseDto> loginUsuario(@Valid AuthDto dto) throws Exception {
        loginCasoUso.validarLogin(dto);
        return criarRespostaAutenticacao(loginCasoUso.loginUsuario(dto));
    }

    @Override
    public ResponseEntity<AuthResponseDto> renovarRefreshToken(String refreshToken) throws Exception {
        AuthResponseDto response = renovarRefreshTokenCasoUso.renovarRefreshToken(refreshToken);
        return criarRespostaAutenticacao(response);
    }

    @Override
    public ResponseEntity<Map<String, String>> recuperarCsrfToken(CsrfToken csrfToken) {
        return ResponseEntity.ok()
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(Map.of(
                "token", csrfToken.getToken(),
                "headerName", csrfToken.getHeaderName()
            ));
    }

    @Override
    public ResponseEntity<Void> logoutUsuario(String refreshToken, HttpServletRequest request, HttpServletResponse response) throws Exception {
        revogarSessaoCasoUso.revogarSessao(refreshToken);

        ResponseCookie cookie = refreshTokenCookieService.removeCookie();
        csrfTokenRepository.saveToken(null, request, response);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return ResponseEntity.noContent()
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .build();
    }

    private ResponseEntity<AuthResponseDto> criarRespostaAutenticacao(AuthResponseDto response) {
        ResponseCookie cookie = refreshTokenCookieService.createCookie(response.getRefreshToken());

        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(response);
    }
}