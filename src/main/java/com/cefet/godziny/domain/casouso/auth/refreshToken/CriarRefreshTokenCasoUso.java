package com.cefet.godziny.domain.casouso.auth.refreshToken;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenService;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;

@Builder
@AllArgsConstructor
@Setter
public class CriarRefreshTokenCasoUso {

    private final RefreshTokenRepositorioJpa refreshTokenRepositorioJpa;

    private final RefreshTokenService refreshTokenService;

    private final long diasExpiracao;

    public String createRefreshToken(UsuarioEntidade usuario) {
        return createRefreshToken(usuario, UUID.randomUUID());
    }

    public String createRefreshToken(UsuarioEntidade usuario, UUID sessaoId) {
        Instant now = Instant.now();
        String token = refreshTokenService.generateToken();
        String tokenHash = refreshTokenService.generateHash(token);

        RefreshTokenEntidade refreshToken = RefreshTokenEntidade.builder()
            .tokenHash(tokenHash)
            .sessaoId(sessaoId)
            .usuario(usuario)
            .criadoEm(now)
            .expiraEm(now.plus(diasExpiracao, ChronoUnit.DAYS))
            .build();

        refreshTokenRepositorioJpa.createRefreshToken(refreshToken);

        return token;
    }
}