package com.cefet.godziny.domain.casouso.auth;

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
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.cefet.godziny.api.auth.AuthDto;
import com.cefet.godziny.api.auth.AuthResponseDto;
import com.cefet.godziny.domain.casouso.auth.refreshToken.CriarRefreshTokenCasoUso;
import com.cefet.godziny.infraestrutura.authentication.JwtService;
import com.cefet.godziny.infraestrutura.exceptions.auth.AuthEmailOuSenhaIncorretoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioIncompletoException;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioRepositorioJpa;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.time.LocalDateTime;
import com.cefet.godziny.constantes.usuario.EnumRecursos;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class LoginCasoUsoTest {

    private static final String EMAIL = "usuario@teste.com";

    private static final String SENHA = "123456";

    private static final String TOKEN = "access-token-teste";

    private static final String REFRESH_TOKEN = "refresh-token-teste";

    @Mock
    private UsuarioRepositorioJpa usuarioRepositorioJpa;

    @Mock
    private AuthenticationManager authenticationManager;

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

    @Mock
    private AuthDto dto;

    @InjectMocks
    private LoginCasoUso loginCasoUso;

    @Test
    @DisplayName("It should validate login with a valid email and password")
    void deveValidarLoginComDadosValidos() {
        configurarDtoValido();

        assertDoesNotThrow(() -> loginCasoUso.validarLogin(dto));
        verifyNoInteractions(usuarioRepositorioJpa, authenticationManager, jwtService, criarRefreshTokenCasoUso);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "email-invalido",
        "usuario@",
        "@teste.com",
        "usuario@teste",
        " "
    })
    @DisplayName("It should not validate login with an invalid email")
    void naoDeveValidarLoginComEmailInvalido(String email) {
        when(dto.getEmail()).thenReturn(email);

        assertThrows(CriarUsuarioIncompletoException.class, () -> loginCasoUso.validarLogin(dto));
        verifyNoInteractions(usuarioRepositorioJpa, authenticationManager, jwtService, criarRefreshTokenCasoUso);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "1",
        "12",
        "123",
        "1234",
        "12345"
    })
    @DisplayName("It should not validate login with an invalid password")
    void naoDeveValidarLoginComSenhaInvalida(String senha) {
        when(dto.getEmail()).thenReturn(EMAIL);
        when(dto.getSenha()).thenReturn(senha);

        assertThrows(CriarUsuarioIncompletoException.class, () -> loginCasoUso.validarLogin(dto));
        verifyNoInteractions(usuarioRepositorioJpa, authenticationManager, jwtService, criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should authenticate the user and generate access and refresh tokens")
    void deveRealizarLoginComSucesso() throws Exception {
        configurarDtoValido();
        when(usuarioRepositorioJpa.findByEmail(EMAIL)).thenReturn(usuario);
        when(jwtService.generateToken(usuario)).thenReturn(TOKEN);
        when(criarRefreshTokenCasoUso.createRefreshToken(usuario)).thenReturn(REFRESH_TOKEN);

        AuthResponseDto resultado = loginCasoUso.loginUsuario(dto);

        assertNotNull(resultado);
        assertEquals(TOKEN, resultado.getToken());
        assertEquals(REFRESH_TOKEN, resultado.getRefreshToken());
        assertThat(resultado.getUsuario())
            .isNotNull()
            .hasFieldOrPropertyWithValue("nome", usuario.getNome())
            .hasFieldOrPropertyWithValue("email", usuario.getEmail());
        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor = ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        InOrder ordem = inOrder(authenticationManager, usuarioRepositorioJpa, jwtService, criarRefreshTokenCasoUso);
        ordem.verify(authenticationManager).authenticate(captor.capture());
        ordem.verify(usuarioRepositorioJpa).findByEmail(EMAIL);
        ordem.verify(jwtService).generateToken(usuario);
        ordem.verify(criarRefreshTokenCasoUso).createRefreshToken(usuario);
        UsernamePasswordAuthenticationToken autenticacao = captor.getValue();
        assertEquals(EMAIL, autenticacao.getPrincipal());
        assertEquals(SENHA, autenticacao.getCredentials());
    }

    @Test
    @DisplayName("It should not authenticate the user with incorrect credentials")
    void naoDeveRealizarLoginComCredenciaisIncorretas() {
        configurarDtoValido();
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)
        )).thenThrow(new BadCredentialsException("Credenciais inválidas"));

        assertThrows(AuthEmailOuSenhaIncorretoException.class, () -> loginCasoUso.loginUsuario(dto));
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verifyNoInteractions(usuarioRepositorioJpa, jwtService, criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should not generate a refresh token when access token generation fails")
    void naoDeveGerarRefreshTokenQuandoGeracaoJwtFalhar() throws Exception {
        configurarDtoValido();
        RuntimeException exception = new RuntimeException("Erro ao gerar access token");
        when(usuarioRepositorioJpa.findByEmail(EMAIL)).thenReturn(usuario);
        when(jwtService.generateToken(usuario)).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> loginCasoUso.loginUsuario(dto));

        assertSame(exception, resultado);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(usuarioRepositorioJpa).findByEmail(EMAIL);
        verify(jwtService).generateToken(usuario);
        verifyNoInteractions(criarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should propagate the exception when refresh token generation fails")
    void devePropagarExceptionQuandoCriacaoRefreshTokenFalhar() throws Exception {
        configurarDtoValido();
        RuntimeException exception = new RuntimeException("Erro ao criar refresh token");
        when(usuarioRepositorioJpa.findByEmail(EMAIL)).thenReturn(usuario);
        when(jwtService.generateToken(usuario)).thenReturn(TOKEN);
        when(criarRefreshTokenCasoUso.createRefreshToken(usuario)).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> loginCasoUso.loginUsuario(dto));

        assertSame(exception, resultado);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(usuarioRepositorioJpa).findByEmail(EMAIL);
        verify(jwtService).generateToken(usuario);
        verify(criarRefreshTokenCasoUso).createRefreshToken(usuario);
    }

    private void configurarDtoValido() {
        when(dto.getEmail()).thenReturn(EMAIL);
        when(dto.getSenha()).thenReturn(SENHA);
    }
}