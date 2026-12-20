package com.cefet.godziny.domain.casouso.auth.refreshToken;

import java.time.Instant;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.cefet.godziny.api.auth.AuthResponseDto;
import com.cefet.godziny.infraestrutura.authentication.JwtService;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenService;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenInvalidoException;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenReutilizadoException;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import com.cefet.godziny.infraestrutura.rest.auth.AuthRestConverter;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Builder
@AllArgsConstructor
public class RenovarRefreshTokenCasoUso {

    private final RefreshTokenRepositorioJpa refreshTokenRepositorioJpa;

    private final RefreshTokenService refreshTokenService;

    private final JwtService jwtService;

    private final CriarRefreshTokenCasoUso criarRefreshTokenCasoUso;

    @Transactional(
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class,
        noRollbackFor = RefreshTokenReutilizadoException.class
    )
    public AuthResponseDto renovarRefreshToken(String refreshToken) throws Exception {

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new RefreshTokenInvalidoException();
        }

        String tokenHash = refreshTokenService.generateHash(refreshToken);

        UsuarioEntidade usuario = refreshTokenRepositorioJpa
            .bloquearUsuarioPorTokenHash(tokenHash)
            .orElseThrow(RefreshTokenInvalidoException::new);

        RefreshTokenEntidade refreshTokenAnterior = refreshTokenRepositorioJpa.findByTokenHash(tokenHash);

        Instant now = Instant.now();

        validarRefreshToken(refreshTokenAnterior, now);

        int registrosAtualizados = refreshTokenRepositorioJpa.marcarRefreshTokenComoUtilizado(tokenHash, now);

        if (registrosAtualizados != 1) {
            throw new RefreshTokenInvalidoException();
        }

        String novoAccessToken = jwtService.generateToken(usuario);

        String novoRefreshToken = criarRefreshTokenCasoUso.createRefreshToken(usuario, refreshTokenAnterior.getSessaoId());

        return AuthRestConverter.jwtTokenToAuthResponseDto(
            novoAccessToken,
            usuario,
            novoRefreshToken
        );
    }

    private void validarRefreshToken(RefreshTokenEntidade refreshToken, Instant now) {
        if (refreshToken.getRevogadoEm() != null) {
            throw new RefreshTokenInvalidoException();
        }

        if (refreshToken.getUtilizadoEm() != null) {
            refreshTokenRepositorioJpa.revogarSessao(refreshToken.getSessaoId(), now);
            throw new RefreshTokenReutilizadoException();
        }

        if (!refreshToken.getExpiraEm().isAfter(now)) {
            throw new RefreshTokenInvalidoException();
        }
    }
}