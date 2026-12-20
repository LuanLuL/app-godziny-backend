package com.cefet.godziny.infraestrutura.persistencia.auth;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenInvalidoException;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpaSpring;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RefreshTokenRepositorioJpaTest {

    private static final String TOKEN_HASH = "refresh-token-hash-teste";

    private static final UUID SESSAO_ID = UUID.randomUUID();

    private static final Integer MATRICULA = 99999;

    private static final Instant DATA_REVOGACAO = Instant.parse("2026-01-01T10:00:00Z");

    private static final Instant DATA_UTILIZACAO = Instant.parse("2026-01-01T09:00:00Z");

    @Mock
    private RefreshTokenRepositorioJpaSpring repositorioSpring;

    @Mock
    private RefreshTokenEntidade refreshTokenEntidade;

    @Mock
    private UsuarioEntidade usuarioEntidade;

    @InjectMocks
    private RefreshTokenRepositorioJpa refreshTokenRepositorio;

    @Test
    @DisplayName("It should find a refresh token by its token hash")
    void deveBuscarRefreshTokenPorTokenHash() throws Exception {
        when(refreshTokenEntidade.getSessaoId()).thenReturn(SESSAO_ID);
        when(repositorioSpring.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.of(refreshTokenEntidade));

        RefreshTokenEntidade resultado = refreshTokenRepositorio.findByTokenHash(TOKEN_HASH);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isInstanceOf(RefreshTokenEntidade.class);
        assertThat(resultado.getSessaoId()).isEqualTo(SESSAO_ID);
        verify(repositorioSpring).findByTokenHash(TOKEN_HASH);
    }

    @Test
    @DisplayName("It should throw an exception when the refresh token is not found")
    void deveLancarExceptionQuandoRefreshTokenNaoForEncontrado() {
        when(repositorioSpring.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        assertThrows(RefreshTokenInvalidoException.class, () -> refreshTokenRepositorio.findByTokenHash(TOKEN_HASH));

        verify(repositorioSpring).findByTokenHash(TOKEN_HASH);
    }

    @Test
    @DisplayName("It should find all refresh tokens associated with a session")
    void deveBuscarTodosRefreshTokensPorSessaoId() {
        List<RefreshTokenEntidade> refreshTokens = List.of(refreshTokenEntidade);
        when(repositorioSpring.findAllBySessaoId(SESSAO_ID)).thenReturn(refreshTokens);

        List<RefreshTokenEntidade> resultado = refreshTokenRepositorio.findAllBySessaoId(SESSAO_ID);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isNotEmpty();
        assertThat(resultado).hasSize(1);
        assertThat(resultado).containsExactly(refreshTokenEntidade);
        verify(repositorioSpring).findAllBySessaoId(SESSAO_ID);
    }

    @Test
    @DisplayName("It should return an empty list when no refresh tokens are associated with the session")
    void deveRetornarListaVaziaQuandoSessaoNaoPossuirRefreshTokens() {
        when(repositorioSpring.findAllBySessaoId(SESSAO_ID)).thenReturn(List.of());

        List<RefreshTokenEntidade> resultado = refreshTokenRepositorio.findAllBySessaoId(SESSAO_ID);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isEmpty();
        verify(repositorioSpring).findAllBySessaoId(SESSAO_ID);
    }

    @Test
    @DisplayName("It should find all refresh tokens associated with a user")
    void deveBuscarTodosRefreshTokensPorMatriculaUsuario() {
        List<RefreshTokenEntidade> refreshTokens = List.of(refreshTokenEntidade);
        when(repositorioSpring.findAllByUsuarioMatricula(MATRICULA)).thenReturn(refreshTokens);

        List<RefreshTokenEntidade> resultado = refreshTokenRepositorio.findAllByUsuarioMatricula(MATRICULA);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isNotEmpty();
        assertThat(resultado).hasSize(1);
        assertThat(resultado).containsExactly(refreshTokenEntidade);
        verify(repositorioSpring).findAllByUsuarioMatricula(MATRICULA);
    }

    @Test
    @DisplayName("It should return an empty list when the user has no refresh tokens")
    void deveRetornarListaVaziaQuandoUsuarioNaoPossuirRefreshTokens() {
        when(repositorioSpring.findAllByUsuarioMatricula(MATRICULA)).thenReturn(List.of());

        List<RefreshTokenEntidade> resultado = refreshTokenRepositorio.findAllByUsuarioMatricula(MATRICULA);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isEmpty();
        verify(repositorioSpring).findAllByUsuarioMatricula(MATRICULA);
    }

    @Test
    @DisplayName("It should save a new refresh token successfully")
    void deveCriarRefreshTokenComSucesso() {
        refreshTokenRepositorio.createRefreshToken(refreshTokenEntidade);

        verify(repositorioSpring).save(refreshTokenEntidade);
    }

    @Test
    @DisplayName("It should request a lock on the user associated with the refresh token")
    void deveBloquearUsuarioPorTokenHash() {
        when(repositorioSpring.bloquearUsuarioPorTokenHash(TOKEN_HASH)).thenReturn(Optional.of(usuarioEntidade));

        Optional<UsuarioEntidade> resultado = refreshTokenRepositorio.bloquearUsuarioPorTokenHash(TOKEN_HASH);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isPresent();
        assertThat(resultado.get()).isSameAs(usuarioEntidade);
        verify(repositorioSpring).bloquearUsuarioPorTokenHash(TOKEN_HASH);
    }

    @Test
    @DisplayName("It should return an empty optional when no user is associated with the refresh token")
    void deveRetornarOptionalVazioQuandoUsuarioNaoForEncontrado() {
        when(repositorioSpring.bloquearUsuarioPorTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        Optional<UsuarioEntidade> resultado = refreshTokenRepositorio.bloquearUsuarioPorTokenHash(TOKEN_HASH);

        assertThat(resultado).isNotNull();
        assertThat(resultado).isEmpty();
        verify(repositorioSpring).bloquearUsuarioPorTokenHash(TOKEN_HASH);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3, 5})
    @DisplayName("It should revoke a session and return the number of affected refresh tokens")
    void deveRevogarSessaoERetornarQuantidadeDeTokensAfetados(int quantidadeAfetada) {
        when(repositorioSpring.revogarSessao(SESSAO_ID, DATA_REVOGACAO)).thenReturn(quantidadeAfetada);
        
        int resultado = refreshTokenRepositorio.revogarSessao(SESSAO_ID, DATA_REVOGACAO);

        assertThat(resultado).isEqualTo(quantidadeAfetada);
        verify(repositorioSpring).revogarSessao(SESSAO_ID, DATA_REVOGACAO);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("It should mark a refresh token as used and return the number of affected records")
    void deveMarcarRefreshTokenComoUtilizado(int quantidadeAfetada) {
        when(repositorioSpring.marcarRefreshTokenComoUtilizado(TOKEN_HASH, DATA_UTILIZACAO)).thenReturn(quantidadeAfetada);

        int resultado = refreshTokenRepositorio.marcarRefreshTokenComoUtilizado(TOKEN_HASH, DATA_UTILIZACAO);

        assertThat(resultado).isEqualTo(quantidadeAfetada);
        verify(repositorioSpring).marcarRefreshTokenComoUtilizado(TOKEN_HASH, DATA_UTILIZACAO);
    }
}