package com.cefet.godziny.infraestrutura.authentication;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.core.userdetails.UserDetails;
import com.cefet.godziny.constantes.usuario.EnumRecursos;
import com.cefet.godziny.infraestrutura.persistencia.curso.CursoEntidade;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JwtServiceTest {

    private static final long JWT_EXPIRATION = 86400000L;
    private static final String TEST_SECRET_KEY = generateTestSecretKey();

    private static final UsuarioEntidade USUARIO =
        new UsuarioEntidade(
            99999,
            new CursoEntidade(
                UUID.randomUUID(),
                "ENG_ELET_BH",
                "Engenharia Elétrica",
                500,
                new UsuarioEntidade(
                    99999,
                    null,
                    "nome TESTE",
                    "teste@test.com",
                    "senha TESTE",
                    EnumRecursos.ADM,
                    LocalDateTime.now()
                )
            ),
            "Usuario teste",
            "usuarioteste@gmail.com",
            "123456",
            EnumRecursos.NORMAL,
            LocalDateTime.now()
        );

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
            TEST_SECRET_KEY,
            JWT_EXPIRATION
        );
    }

    @Test
    @DisplayName("Should generate access token correctly")
    void testGenerateToken() {
        String token = generateToken();

        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("Should extract username from the token")
    void testExtractUsername() {
        String token = generateToken();

        String username = jwtService.extractUsername(token);

        assertThat(username)
            .isEqualTo(USUARIO.getEmail());
    }

    @Test
    @DisplayName("Should return false when username does not match")
    void testIsTokenValid_whenUsernameDoesNotMatch() {
        String token = generateToken();

        UserDetails userDetails = Mockito.mock(UserDetails.class);

        Mockito.when(userDetails.getUsername())
            .thenReturn("diferente@gmail.com");

        boolean isValid = jwtService.isTokenValid(
            token,
            userDetails
        );

        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("Should validate token correctly")
    void testIsTokenValid() {
        String token = generateToken();

        boolean isValid = jwtService.isTokenValid(
            token,
            USUARIO
        );

        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("Should generate token with correct expiration")
    void testTokenExpiration() {
        String token = generateToken();

        Date issuedAt = jwtService.extractClaim(
            token,
            Claims::getIssuedAt
        );

        Date expiration = jwtService.extractClaim(
            token,
            Claims::getExpiration
        );

        assertThat(issuedAt).isNotNull();
        assertThat(expiration).isNotNull();

        long duration =
            expiration.getTime() - issuedAt.getTime();

        assertThat(duration).isBetween(
            JWT_EXPIRATION - 1000L,
            JWT_EXPIRATION + 1000L
        );
    }

    @Test
    @DisplayName("Should reject token signed with another secret key")
    void testTokenWithInvalidSignature() {
        JwtService anotherJwtService = new JwtService(
            generateTestSecretKey(),
            JWT_EXPIRATION
        );

        String invalidToken =
            anotherJwtService.generateToken(USUARIO);

        assertThatThrownBy(() ->
            jwtService.extractUsername(invalidToken)
        ).isInstanceOf(JwtException.class);
    }

    private String generateToken() {
        return jwtService.generateToken(USUARIO);
    }

    private static String generateTestSecretKey() {
        byte[] bytes = new byte[32];

        new SecureRandom().nextBytes(bytes);

        return Base64.getEncoder().encodeToString(bytes);
    }
}