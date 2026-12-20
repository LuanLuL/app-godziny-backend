package com.cefet.godziny.api.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;

@RequestMapping("/auth")
public interface IAuthApi {
    @PostMapping("/login")
    ResponseEntity<AuthResponseDto> loginUsuario(@RequestBody @Valid AuthDto dto) throws Exception;

    @PostMapping("/refresh")
    ResponseEntity<AuthResponseDto> renovarRefreshToken(@CookieValue(name = "refresh_token", required = false) String refreshToken) throws Exception;

    @GetMapping("/csrf")
    ResponseEntity<Map<String, String>> recuperarCsrfToken(CsrfToken csrfToken);

    @PostMapping("/logout")
    ResponseEntity<Void> logoutUsuario(@CookieValue(name = "refresh_token", required = false) String refreshToken, HttpServletRequest request, HttpServletResponse response) throws Exception;
}
