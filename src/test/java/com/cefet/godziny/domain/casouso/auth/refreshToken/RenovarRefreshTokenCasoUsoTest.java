package com.cefet.godziny.domain.casouso.auth.refreshToken;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cefet.godziny.api.auth.AuthResponseDto;
import com.cefet.godziny.infraestrutura.authentication.JwtService;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenService;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenInvalidoException;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenReutilizadoException;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import java.time.LocalDateTime;
import com.cefet.godziny.constantes.usuario.EnumRecursos;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class RenovarRefreshTokenCasoUsoTest {

    private static final String REFRESH_TOKEN = "refresh-token-anterior";

    private static final String TOKEN_HASH = "hash-refresh-token-anterior";

    private static final String NOVO_ACCESS_TOKEN = "novo-access-token";

    private static final String NOVO_REFRESH_TOKEN = "novo-refresh-token";

    private static final UUID SESSAO_ID = UUID.randomUUID();

    @Mock
    private RefreshTokenRepositorioJpa refreshTokenRepositorioJpa;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private JwtService jwtService;

    @Mock
    private CriarRefreshTokenCasoUso criarRefreshTokenCasoUso;

    private final UsuarioEntidade usuario = new UsuarioEntidade(
        99999,
        null,
        "Usuario teste",
        "usuario@teste.com",
        "123456",
        EnumRecursos.ADM,
        LocalDateTime.of(2026, 1, 1, 10, 0)
    );

    private RenovarRefreshTokenCasoUso renovarRefreshTokenCasoUso;

    private RefreshTokenEntidade refreshTokenEntidade;

    @BeforeEach
    void inicializarDados() {
        renovarRefreshTokenCasoUso = RenovarRefreshTokenCasoUso.builder()
            .refreshTokenRepositorioJpa(refreshTokenRepositorioJpa)
            .refreshTokenService(refreshTokenService)
            .jwtService(jwtService)
            .criarRefreshTokenCasoUso(criarRefreshTokenCasoUso)
            .build();

        refreshTokenEntidade = RefreshTokenEntidade.builder()
            .id(UUID.randomUUID())
            .tokenHash(TOKEN_HASH)
            .sessaoId(SESSAO_ID)
            .usuario(usuario)
            .criadoEm(Instant.now().minus(1, ChronoUnit.DAYS))
            .expiraEm(Instant.now().plus(6, ChronoUnit.DAYS))
            .build();
    }

    @Test
    @DisplayName("It should renew the refresh token successfully")
    void deveRenovarRefreshTokenComSucesso() throws Exception {
        mockBuscaRefreshToken();
        mockMarcacaoRefreshTokenComoUtilizado();
        when(jwtService.generateToken(usuario)).thenReturn(NOVO_ACCESS_TOKEN);
        when(criarRefreshTokenCasoUso.createRefreshToken(usuario, SESSAO_ID)).thenReturn(NOVO_REFRESH_TOKEN);
        Instant antesRenovacao = Instant.now();

        AuthResponseDto resultado = renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN);

        Instant depoisRenovacao = Instant.now();
        assertNotNull(resultado);
        assertEquals(NOVO_ACCESS_TOKEN, resultado.getToken());
        assertEquals(NOVO_REFRESH_TOKEN, resultado.getRefreshToken());
        assertThat(resultado.getUsuario())
            .isNotNull()
            .hasFieldOrPropertyWithValue("nome", usuario.getNome())
            .hasFieldOrPropertyWithValue("email", usuario.getEmail());
        ArgumentCaptor<Instant> captor = ArgumentCaptor.forClass(Instant.class);
        InOrder ordem = inOrder(refreshTokenService, refreshTokenRepositorioJpa, jwtService, criarRefreshTokenCasoUso);
        ordem.verify(refreshTokenService).generateHash(REFRESH_TOKEN);
        ordem.verify(refreshTokenRepositorioJpa).bloquearUsuarioPorTokenHash(TOKEN_HASH);
        ordem.verify(refreshTokenRepositorioJpa).findByTokenHash(TOKEN_HASH);
        ordem.verify(refreshTokenRepositorioJpa).marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), captor.capture());
        ordem.verify(jwtService).generateToken(usuario);
        ordem.verify(criarRefreshTokenCasoUso).createRefreshToken(usuario, SESSAO_ID);
        Instant utilizadoEm = captor.getValue();
        assertNotNull(utilizadoEm);
        assertFalse(utilizadoEm.isBefore(antesRenovacao));
        assertFalse(utilizadoEm.isAfter(depoisRenovacao));
        verify(refreshTokenRepositorioJpa, never()).revogarSessao(any(UUID.class), any(Instant.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    @DisplayName("It should not renwew refresh token when is null or blank")
    void naoDeveRenovarRefreshTokenNuloOuVazio(String refreshToken) {
        assertThrows(RefreshTokenInvalidoException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(refreshToken));
        verifyNoInteractions(
            refreshTokenService,
            refreshTokenRepositorioJpa,
            jwtService,
            criarRefreshTokenCasoUso
        );
    }

    @Test
    @DisplayName("It should not renew a unexistent refresh token")
    void naoDeveRenovarRefreshTokenInexistente() throws Exception {
        when(refreshTokenService.generateHash(REFRESH_TOKEN)).thenReturn(TOKEN_HASH);
        when(refreshTokenRepositorioJpa.bloquearUsuarioPorTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        assertThrows(RefreshTokenInvalidoException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));
        verify(refreshTokenRepositorioJpa, never()).findByTokenHash(anyString());
        verify(refreshTokenRepositorioJpa, never()).marcarRefreshTokenComoUtilizado(anyString(), any(Instant.class));
        verifyNoInteractions(jwtService, criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should not renew a expired refresh token")
    void naoDeveRenovarRefreshTokenExpirado() throws Exception {
        refreshTokenEntidade.setExpiraEm(Instant.now().minusSeconds(60));
        mockBuscaRefreshToken();

        assertThrows(RefreshTokenInvalidoException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));
        verify(refreshTokenRepositorioJpa, never()).marcarRefreshTokenComoUtilizado(anyString(), any(Instant.class));
        verify(refreshTokenRepositorioJpa, never()).revogarSessao(any(UUID.class), any(Instant.class));
        verifyNoInteractions(jwtService, criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should not revoke the refresh token when it has already been revoked")
    void naoDeveRenovarRefreshTokenRevogado() throws Exception {
        refreshTokenEntidade.setRevogadoEm(Instant.now().minusSeconds(60));
        mockBuscaRefreshToken();

        assertThrows(RefreshTokenInvalidoException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));
        verify(refreshTokenRepositorioJpa, never()).marcarRefreshTokenComoUtilizado(anyString(), any(Instant.class));
        verify(refreshTokenRepositorioJpa, never()).revogarSessao(any(UUID.class), any(Instant.class));
        verifyNoInteractions(jwtService, criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It shoud revoke the session when the refresh token is reused")
    void deveRevogarSessaoQuandoRefreshTokenForReutilizado() throws Exception {
        Instant utilizadoEm = Instant.now().minusSeconds(60);
        refreshTokenEntidade.setUtilizadoEm(utilizadoEm);
        mockBuscaRefreshToken();
        Instant antesRevogacao = Instant.now();

        assertThrows(RefreshTokenReutilizadoException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));
        Instant depoisRevogacao = Instant.now();
        ArgumentCaptor<Instant> captor =ArgumentCaptor.forClass(Instant.class);
        verify(refreshTokenRepositorioJpa).revogarSessao(eq(SESSAO_ID), captor.capture());
        Instant revogadoEm = captor.getValue();
        assertNotNull(revogadoEm);
        assertFalse(revogadoEm.isBefore(antesRevogacao));
        assertFalse(revogadoEm.isAfter(depoisRevogacao));
        assertEquals(utilizadoEm, refreshTokenEntidade.getUtilizadoEm());
        verify(refreshTokenRepositorioJpa, never()).marcarRefreshTokenComoUtilizado(anyString(), any(Instant.class));
        verifyNoInteractions(jwtService, criarRefreshTokenCasoUso);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    @DisplayName("Não deve renovar quando atualização não afetar exatamente um registro")
    void naoDeveRenovarQuandoMarcacaoComoUtilizadoFalhar(int registrosAtualizados) throws Exception {
        mockBuscaRefreshToken();
        when(refreshTokenRepositorioJpa.marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class))).thenReturn(registrosAtualizados);

        assertThrows(RefreshTokenInvalidoException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));
        verify(refreshTokenRepositorioJpa).marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class));
        verifyNoInteractions(jwtService, criarRefreshTokenCasoUso );
    }

    @Test
    @DisplayName("Deve propagar exceção quando atualização do refresh token falhar")
    void devePropagarExceptionQuandoAtualizacaoRefreshTokenFalhar() throws Exception {
        mockBuscaRefreshToken();
        RuntimeException exception = new RuntimeException("Erro ao marcar refresh token como utilizado");
        when(refreshTokenRepositorioJpa.marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class))).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));

        assertSame(exception, resultado);
        verify(refreshTokenRepositorioJpa).marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class));
        verifyNoInteractions(jwtService,criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should throw an exception when JWT generation fails ")
    void devePropagarExceptionQuandoGeracaoJwtFalhar() throws Exception {
        mockBuscaRefreshToken();
        mockMarcacaoRefreshTokenComoUtilizado();
        RuntimeException exception = new RuntimeException("Erro ao gerar access token");
        when(jwtService.generateToken(usuario)).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));

        assertSame(exception, resultado);
        verify(refreshTokenRepositorioJpa).marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class));
        verify(jwtService).generateToken(usuario);
        verifyNoInteractions(criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should throw a exception when the creation's process of refresh token fails")
    void devePropagarExceptionQuandoCriacaoRefreshTokenFalhar() throws Exception {
        mockBuscaRefreshToken();
        mockMarcacaoRefreshTokenComoUtilizado();
        when(jwtService.generateToken(usuario)) .thenReturn(NOVO_ACCESS_TOKEN);
        RuntimeException exception = new RuntimeException("Erro ao criar refresh token");
        when(criarRefreshTokenCasoUso.createRefreshToken(usuario, SESSAO_ID)).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN));

        assertSame(exception, resultado);
        verify(refreshTokenRepositorioJpa).marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class));
        verify(jwtService).generateToken(usuario);
        verify(criarRefreshTokenCasoUso) .createRefreshToken(usuario, SESSAO_ID);
    }

    private void mockBuscaRefreshToken() throws Exception {
        when(refreshTokenService.generateHash(REFRESH_TOKEN)).thenReturn(TOKEN_HASH);
        when(refreshTokenRepositorioJpa
            .bloquearUsuarioPorTokenHash(TOKEN_HASH))
            .thenReturn(Optional.of(usuario));
        when(refreshTokenRepositorioJpa.findByTokenHash(TOKEN_HASH)).thenReturn(refreshTokenEntidade);
    }

    private void mockMarcacaoRefreshTokenComoUtilizado() {
        when(refreshTokenRepositorioJpa.marcarRefreshTokenComoUtilizado(eq(TOKEN_HASH), any(Instant.class))).thenReturn(1);
    }
}