package com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;

import jakarta.persistence.LockModeType;

public interface RefreshTokenRepositorioJpaSpring extends JpaRepository<RefreshTokenEntidade, UUID>, JpaSpecificationExecutor<RefreshTokenEntidade> {
    
    Optional<RefreshTokenEntidade> findByTokenHash(String tokenHash);

    List<RefreshTokenEntidade> findAllBySessaoId(UUID sessaoId);

    List<RefreshTokenEntidade> findAllByUsuarioMatricula(Integer matirucla);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT usuario FROM UsuarioEntidade usuario WHERE usuario.matricula = (SELECT refreshToken.usuario.matricula FROM RefreshTokenEntidade refreshToken WHERE refreshToken.tokenHash = :tokenHash)")
    Optional<UsuarioEntidade> bloquearUsuarioPorTokenHash(
        @Param("tokenHash") String tokenHash
    );

    @Modifying
    @Query("UPDATE RefreshTokenEntidade refreshToken SET refreshToken.revogadoEm = :revogadoEm WHERE refreshToken.sessaoId = :sessaoId AND refreshToken.revogadoEm IS NULL")
    int revogarSessao(
        @Param("sessaoId") UUID sessaoId,
        @Param("revogadoEm") Instant revogadoEm
    );

    @Modifying
    @Query("UPDATE RefreshTokenEntidade refreshToken SET refreshToken.utilizadoEm = :utilizadoEm WHERE refreshToken.tokenHash = :tokenHash AND refreshToken.utilizadoEm IS NULL AND refreshToken.revogadoEm IS NULL AND refreshToken.expiraEm > :utilizadoEm")
    int marcarRefreshTokenComoUtilizado(
        @Param("tokenHash") String tokenHash,
        @Param("utilizadoEm") Instant utilizadoEm
    );
}
