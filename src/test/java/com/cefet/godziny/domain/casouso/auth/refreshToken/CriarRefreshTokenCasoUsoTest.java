package com.cefet.godziny.domain.casouso.auth.refreshToken;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenService;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenRepositorioJpa;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CriarRefreshTokenCasoUsoTest {

    @Mock
    private RefreshTokenRepositorioJpa refreshTokenRepositorioJpa;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private UsuarioEntidade usuario;

    private CriarRefreshTokenCasoUso criarRefreshTokenCasoUso;

    private static final String TOKEN = "refresh-token-teste";

    private static final String TOKEN_HASH = "refresh-token-hash-teste";

    private static final long DIAS_EXPIRACAO = 7;

    @BeforeEach
    void setUp() {
        criarRefreshTokenCasoUso = CriarRefreshTokenCasoUso.builder()
            .refreshTokenRepositorioJpa(refreshTokenRepositorioJpa)
            .refreshTokenService(refreshTokenService)
            .diasExpiracao(DIAS_EXPIRACAO)
            .build();
    }

    @Test
    @DisplayName("It should create a refresh token with a new sessaoId")
    void deveCriarRefreshTokenComNovaSessao() {
        when(refreshTokenService.generateToken()).thenReturn(TOKEN);
        when(refreshTokenService.generateHash(TOKEN)).thenReturn(TOKEN_HASH);
        Instant antesCriacao = Instant.now();

        String resultado = criarRefreshTokenCasoUso.createRefreshToken(usuario);
        Instant depoisCriacao = Instant.now();

        ArgumentCaptor<RefreshTokenEntidade> captor = ArgumentCaptor.forClass(RefreshTokenEntidade.class);
        verify(refreshTokenRepositorioJpa).createRefreshToken(captor.capture());
        RefreshTokenEntidade entidade = captor.getValue();
        assertEquals(TOKEN, resultado);
        assertEquals(TOKEN_HASH, entidade.getTokenHash());
        assertSame(usuario, entidade.getUsuario());
        assertNotNull(entidade.getSessaoId());
        assertNotNull(entidade.getCriadoEm());
        assertNotNull(entidade.getExpiraEm());
        assertFalse(entidade.getCriadoEm().isBefore(antesCriacao));
        assertFalse(entidade.getCriadoEm().isAfter(depoisCriacao));
        assertEquals(
            entidade.getCriadoEm().plus(
                DIAS_EXPIRACAO,
                ChronoUnit.DAYS
            ),
            entidade.getExpiraEm()
        );
        assertNull(entidade.getId());
        assertNull(entidade.getUtilizadoEm());
        assertNull(entidade.getRevogadoEm());
        verify(refreshTokenService).generateToken();
        verify(refreshTokenService).generateHash(TOKEN);
    }

    @Test
    @DisplayName("It should create a refresh token kepping the sessaoId")
    void deveCriarRefreshTokenMantendoSessaoExistente() {
        UUID sessaoId = UUID.randomUUID();
        when(refreshTokenService.generateToken()).thenReturn(TOKEN);
        when(refreshTokenService.generateHash(TOKEN)).thenReturn(TOKEN_HASH);

        String resultado = criarRefreshTokenCasoUso.createRefreshToken(usuario, sessaoId);

        ArgumentCaptor<RefreshTokenEntidade> captor = ArgumentCaptor.forClass(RefreshTokenEntidade.class);
        verify(refreshTokenRepositorioJpa).createRefreshToken(captor.capture());
        RefreshTokenEntidade entidade = captor.getValue();
        assertEquals(TOKEN, resultado);
        assertEquals(TOKEN_HASH, entidade.getTokenHash());
        assertEquals(sessaoId, entidade.getSessaoId());
        assertSame(usuario, entidade.getUsuario());
        assertNotNull(entidade.getCriadoEm());
        assertNotNull(entidade.getExpiraEm());
        assertEquals(
            entidade.getCriadoEm().plus(
                DIAS_EXPIRACAO,
                ChronoUnit.DAYS
            ),
            entidade.getExpiraEm()
        );
        assertNull(entidade.getId());
        assertNull(entidade.getUtilizadoEm());
        assertNull(entidade.getRevogadoEm());
        verify(refreshTokenService).generateToken();
        verify(refreshTokenService).generateHash(TOKEN);
    }

    @Test
    @DisplayName("It should respect the quantidadeDeDiasExpiracao")
    void deveRespeitarQuantidadeDeDiasExpiracaoConfigurada() {
        long diasExpiracaoPersonalizados = 30;
        CriarRefreshTokenCasoUso casoUso = CriarRefreshTokenCasoUso.builder()
            .refreshTokenRepositorioJpa(refreshTokenRepositorioJpa)
            .refreshTokenService(refreshTokenService)
            .diasExpiracao(diasExpiracaoPersonalizados)
            .build();
        when(refreshTokenService.generateToken()).thenReturn(TOKEN);
        when(refreshTokenService.generateHash(TOKEN)).thenReturn(TOKEN_HASH);

        String resultado = casoUso.createRefreshToken(usuario);

        ArgumentCaptor<RefreshTokenEntidade> captor = ArgumentCaptor.forClass(RefreshTokenEntidade.class);
        verify(refreshTokenRepositorioJpa).createRefreshToken(captor.capture());
        RefreshTokenEntidade entidade = captor.getValue();
        assertEquals(TOKEN, resultado);
        assertEquals(
            entidade.getCriadoEm().plus(
                diasExpiracaoPersonalizados,
                ChronoUnit.DAYS
            ),
            entidade.getExpiraEm()
        );
    }

    @Test
    @DisplayName("It should throw an exception when the refresh token' persistence fails")
    void devePropagarExceptionQuandoFalharAoPersistirRefreshToken() {
        when(refreshTokenService.generateToken()).thenReturn(TOKEN);
        when(refreshTokenService.generateHash(TOKEN)).thenReturn(TOKEN_HASH);
        RuntimeException exception = new RuntimeException("Erro ao persistir refresh token");
        doThrow(exception).when(refreshTokenRepositorioJpa).createRefreshToken(any(RefreshTokenEntidade.class));

        RuntimeException resultado = assertThrows(
            RuntimeException.class,
            () -> criarRefreshTokenCasoUso.createRefreshToken(usuario)
        );

        assertSame(exception, resultado);
        verify(refreshTokenService).generateToken();
        verify(refreshTokenService).generateHash(TOKEN);
        verify(refreshTokenRepositorioJpa).createRefreshToken(any(RefreshTokenEntidade.class));
    }
}