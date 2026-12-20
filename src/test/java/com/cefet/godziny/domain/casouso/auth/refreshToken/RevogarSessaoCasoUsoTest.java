package com.cefet.godziny.domain.casouso.auth.refreshToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenService;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevogarSessaoCasoUsoTest {

    private static final String REFRESH_TOKEN = "refresh-token-teste";

    private static final String TOKEN_HASH = "refresh-token-hash-teste";

    private static final UUID SESSAO_ID = UUID.randomUUID();

    @Mock
    private RefreshTokenRepositorioJpa refreshTokenRepositorioJpa;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private RefreshTokenEntidade refreshTokenEntidade;

    @Mock
    private UsuarioEntidade usuario;

    @InjectMocks
    private RevogarSessaoCasoUso revogarSessaoCasoUso;

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "   ",
        "\t",
        "\n"
    })
    @DisplayName("It should not revoke a session with a null or blank refresh token")
    void naoDeveRevogarSessaoComRefreshTokenInvalido(String refreshToken) {
        assertDoesNotThrow(() -> revogarSessaoCasoUso.revogarSessao(refreshToken));

        verifyNoInteractions(refreshTokenService, refreshTokenRepositorioJpa);
    }

    @Test
    @DisplayName("It should not revoke a session when no user is associated with the refresh token")
    void naoDeveRevogarSessaoQuandoUsuarioNaoForEncontrado() throws Exception {
        when(refreshTokenService.generateHash(REFRESH_TOKEN)).thenReturn(TOKEN_HASH);
        when(refreshTokenRepositorioJpa.bloquearUsuarioPorTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        revogarSessaoCasoUso.revogarSessao(REFRESH_TOKEN);

        verify(refreshTokenService).generateHash(REFRESH_TOKEN);
        verify(refreshTokenRepositorioJpa).bloquearUsuarioPorTokenHash(TOKEN_HASH);
        verify(refreshTokenRepositorioJpa, never()).findByTokenHash(anyString());
        verify(refreshTokenRepositorioJpa, never()).revogarSessao(any(), any());
        verifyNoMoreInteractions(refreshTokenService, refreshTokenRepositorioJpa);
    }

    @Test
    @DisplayName("It should revoke the session associated with the refresh token")
    void deveRevogarSessaoComSucesso() throws Exception {
        configurarRefreshTokenValido();
        Instant inicio = Instant.now();

        revogarSessaoCasoUso.revogarSessao(REFRESH_TOKEN);

        Instant fim = Instant.now();
        ArgumentCaptor<Instant> captor =  ArgumentCaptor.forClass(Instant.class);
        InOrder ordem = inOrder(refreshTokenService, refreshTokenRepositorioJpa, refreshTokenEntidade);
        ordem.verify(refreshTokenService).generateHash(REFRESH_TOKEN);
        ordem.verify(refreshTokenRepositorioJpa).bloquearUsuarioPorTokenHash(TOKEN_HASH);
        ordem.verify(refreshTokenRepositorioJpa).findByTokenHash(TOKEN_HASH);
        ordem.verify(refreshTokenEntidade).getSessaoId();
        ordem.verify(refreshTokenRepositorioJpa).revogarSessao(eq(SESSAO_ID), captor.capture());
        Instant dataRevogacao = captor.getValue();
        assertNotNull(dataRevogacao);
        assertFalse(dataRevogacao.isBefore(inicio));
        assertFalse(dataRevogacao.isAfter(fim));
        verifyNoMoreInteractions(refreshTokenService, refreshTokenRepositorioJpa, refreshTokenEntidade);
    }

    @Test
    @DisplayName("It should propagate the exception when refresh token hash generation fails")
    void devePropagarExceptionQuandoGeracaoHashFalhar() {
        RuntimeException exception = new RuntimeException("Erro ao gerar hash");
        when(refreshTokenService.generateHash(REFRESH_TOKEN)).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> revogarSessaoCasoUso.revogarSessao(REFRESH_TOKEN));
        assertSame(exception, resultado);
        verify(refreshTokenService).generateHash(REFRESH_TOKEN);
        verifyNoInteractions(refreshTokenRepositorioJpa);
    }

    @Test
    @DisplayName("It should propagate the exception when session revocation fails")
    void devePropagarExceptionQuandoRevogacaoSessaoFalhar() throws Exception {
        configurarRefreshTokenValido();
        RuntimeException exception = new RuntimeException("Erro ao revogar sessão");
        doThrow(exception).when(refreshTokenRepositorioJpa).revogarSessao(eq(SESSAO_ID), any(Instant.class));

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> revogarSessaoCasoUso.revogarSessao(REFRESH_TOKEN));
        assertSame(exception, resultado);
        verify(refreshTokenService).generateHash(REFRESH_TOKEN);
        verify(refreshTokenRepositorioJpa).bloquearUsuarioPorTokenHash(TOKEN_HASH);
        verify(refreshTokenRepositorioJpa).findByTokenHash(TOKEN_HASH);
        verify(refreshTokenEntidade).getSessaoId();
        verify(refreshTokenRepositorioJpa).revogarSessao(eq(SESSAO_ID), any(Instant.class));
    }

    private void configurarRefreshTokenValido() throws Exception {
        when(refreshTokenService.generateHash(REFRESH_TOKEN)).thenReturn(TOKEN_HASH);
        when(refreshTokenRepositorioJpa.bloquearUsuarioPorTokenHash(TOKEN_HASH)).thenReturn(Optional.of(usuario));
        when(refreshTokenRepositorioJpa.findByTokenHash(TOKEN_HASH)).thenReturn(refreshTokenEntidade);
        when(refreshTokenEntidade.getSessaoId()).thenReturn(SESSAO_ID);
    }
}