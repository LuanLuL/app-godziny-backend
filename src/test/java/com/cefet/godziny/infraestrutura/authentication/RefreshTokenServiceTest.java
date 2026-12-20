package com.cefet.godziny.infraestrutura.authentication;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

public class RefreshTokenServiceTest {

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService();
    }

    @Test
    @DisplayName("Should generate a valid refresh token")
    void testGenerateToken() {
        String token = refreshTokenService.generateToken();

        assertThat(token)
            .isNotNull()
            .isNotBlank()
            .hasSize(43)
            .matches("^[A-Za-z0-9_-]+$");
    }

    @Test
    @DisplayName("Should generate different refresh tokens")
    void testGenerateDifferentTokens() {
        String token1 = refreshTokenService.generateToken();
        String token2 = refreshTokenService.generateToken();

        assertThat(token1).isNotEqualTo(token2);
    }

    @Test
    @DisplayName("Should generate a valid SHA-256 hash")
    void testGenerateHash() {
        String token = refreshTokenService.generateToken();

        String hash = refreshTokenService.generateHash(token);

        assertThat(hash)
            .isNotNull()
            .hasSize(64)
            .matches("^[a-f0-9]{64}$");
    }

    @Test
    @DisplayName("Should generate the same hash for the same token")
    void testGenerateSameHash() {
        String token = refreshTokenService.generateToken();

        String hash1 = refreshTokenService.generateHash(token);
        String hash2 = refreshTokenService.generateHash(token);

        assertThat(hash1).isEqualTo(hash2);
    }

    @Test
    @DisplayName("Should generate different hashes for different tokens")
    void testGenerateDifferentHashes() {
        String hash1 = refreshTokenService.generateHash("token1");
        String hash2 = refreshTokenService.generateHash("token2");

        assertThat(hash1).isNotEqualTo(hash2);
    }

    @Test
    @DisplayName("Should generate the expected SHA-256 hash")
    void testGenerateExpectedHash() {
        String hash = refreshTokenService.generateHash("abc");

        assertThat(hash).isEqualTo(
            "ba7816bf8f01cfea414140de5dae2223" +
            "b00361a396177a9cb410ff61f20015ad"
        );
    }

    @Test
    @DisplayName("Should throw IllegalStateException when hash algorithm is unavailable")
    void testGenerateHash_whenAlgorithmIsUnavailable() {

        try (MockedStatic<MessageDigest> mockedDigest =
            Mockito.mockStatic(MessageDigest.class)) {

            mockedDigest
                .when(() -> MessageDigest.getInstance("SHA-256"))
                .thenThrow(new NoSuchAlgorithmException());

            assertThatThrownBy(
                () -> refreshTokenService.generateHash("token")
            )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Não foi possível gerar o hash do Refresh Token.")
                .hasCauseInstanceOf(NoSuchAlgorithmException.class);
        }
    }
}