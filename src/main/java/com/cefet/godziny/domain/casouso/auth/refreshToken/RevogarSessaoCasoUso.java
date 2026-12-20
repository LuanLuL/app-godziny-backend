package com.cefet.godziny.domain.casouso.auth.refreshToken;

import java.time.Instant;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenService;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Builder
@AllArgsConstructor
public class RevogarSessaoCasoUso {

    private final RefreshTokenRepositorioJpa refreshTokenRepositorioJpa;

    private final RefreshTokenService refreshTokenService;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void revogarSessao(String refreshToken) throws Exception {

        if (refreshToken == null || refreshToken.isBlank()) return;

        String tokenHash = refreshTokenService.generateHash(refreshToken);

        if (refreshTokenRepositorioJpa.bloquearUsuarioPorTokenHash(tokenHash).isEmpty()) return;
        
        RefreshTokenEntidade refreshTokenEntidade = refreshTokenRepositorioJpa.findByTokenHash(tokenHash);
        refreshTokenRepositorioJpa.revogarSessao(refreshTokenEntidade.getSessaoId(), Instant.now());
    }
}