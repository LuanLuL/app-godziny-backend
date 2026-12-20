package com.cefet.godziny.domain.porta.auth.refreshToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;

public interface IRefreshTokenRepositorio {

    RefreshTokenEntidade findByTokenHash(String tokenHash) throws Exception;

    List<RefreshTokenEntidade> findAllBySessaoId(UUID sessaoId);

    List<RefreshTokenEntidade> findAllByUsuarioMatricula(Integer matricula);

    void createRefreshToken(RefreshTokenEntidade newRefreshToken);

    Optional<UsuarioEntidade> bloquearUsuarioPorTokenHash(String tokenHash);

    int revogarSessao(UUID sessaoId, Instant revogadoEm);

    int marcarRefreshTokenComoUtilizado(String tokenHash, Instant utilizadoEm);
}