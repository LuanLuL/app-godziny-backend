package com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Component;
import com.cefet.godziny.domain.porta.auth.refreshToken.IRefreshTokenRepositorio;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import com.cefet.godziny.infraestrutura.rest.auth.refreshToken.RefreshTokenRestConverter;
import org.springframework.transaction.annotation.Propagation;

@Component
public class RefreshTokenRepositorioJpa implements IRefreshTokenRepositorio{

    private final RefreshTokenRepositorioJpaSpring repositorio;

    public RefreshTokenRepositorioJpa(RefreshTokenRepositorioJpaSpring repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    @Transactional
    public RefreshTokenEntidade findByTokenHash(String tokenHash) throws Exception {
        Optional<RefreshTokenEntidade> refreshToken = repositorio.findByTokenHash(tokenHash);
        return RefreshTokenRestConverter.OptionalToRefreshTokenEntidade(refreshToken);
    }

    @Override
    @Transactional
    public List<RefreshTokenEntidade> findAllBySessaoId(UUID sessaoId) {
        return repositorio.findAllBySessaoId(sessaoId);
    }

    @Override
    @Transactional
    public List<RefreshTokenEntidade> findAllByUsuarioMatricula(Integer matricula) {
        return repositorio.findAllByUsuarioMatricula(matricula);
    }

    @Override
    public void createRefreshToken(RefreshTokenEntidade newRefreshToken) {
        repositorio.save(newRefreshToken);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<UsuarioEntidade> bloquearUsuarioPorTokenHash(String tokenHash) {
        return repositorio.bloquearUsuarioPorTokenHash(tokenHash);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int revogarSessao(UUID sessaoId, Instant revogadoEm) {
        return repositorio.revogarSessao(sessaoId, revogadoEm);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int marcarRefreshTokenComoUtilizado(String tokenHash, Instant utilizadoEm) {
        return repositorio.marcarRefreshTokenComoUtilizado(tokenHash, utilizadoEm);
    }
}
