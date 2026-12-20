package com.cefet.godziny.infraestrutura.rest.auth;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import com.cefet.godziny.api.auth.AuthDto;
import com.cefet.godziny.api.auth.AuthResponseDto;
import com.cefet.godziny.api.curso.CursoRecuperarDto;
import com.cefet.godziny.api.usuario.UsuarioRecuperarDto;
import com.cefet.godziny.constantes.usuario.EnumRecursos;
import com.cefet.godziny.domain.casouso.auth.LoginCasoUso;
import com.cefet.godziny.domain.casouso.auth.refreshToken.RenovarRefreshTokenCasoUso;
import com.cefet.godziny.domain.casouso.auth.refreshToken.RevogarSessaoCasoUso;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenCookieService;
import com.cefet.godziny.infraestrutura.exceptions.auth.AuthEmailOuSenhaIncorretoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioIncompletoException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import jakarta.servlet.http.Cookie;

@ExtendWith(MockitoExtension.class)
public class AuthControleTest {

    private static final String EMAIL = "usuariologado@login.com.br";

    private static final String SENHA = "123456";

    private static final String TOKEN = "access-token-teste";

    private static final String REFRESH_TOKEN = "refresh-token-teste";

    private static final String NOVO_REFRESH_TOKEN = "novo-refresh-token-teste";

    private static final String COOKIE_NAME = "refresh_token";

    private static final String CSRF_TOKEN = "csrf-token-teste";

    private static final String CSRF_HEADER_NAME = "X-XSRF-TOKEN";

    @Mock
    private LoginCasoUso loginCasoUso;

    @Mock
    private RenovarRefreshTokenCasoUso renovarRefreshTokenCasoUso;

    @Mock
    private RefreshTokenCookieService refreshTokenCookieService;

    @Mock
    private RevogarSessaoCasoUso revogarSessaoCasoUso;

    @Mock
    private CookieCsrfTokenRepository csrfTokenRepository;

    @InjectMocks
    private AuthControle controler;

    private AuthDto authDto;

    private AuthResponseDto authResponseDto;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void inicializarDados() {
        authDto = new AuthDto(EMAIL, SENHA);
        authResponseDto = createAuthResponseDto(REFRESH_TOKEN);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @Test
    @DisplayName("It should authenticate the user and return the authentication response")
    void deveRealizarLoginComSucesso() throws Exception {
        ResponseCookie cookie = createRefreshTokenCookie(REFRESH_TOKEN);
        when(loginCasoUso.loginUsuario(authDto)).thenReturn(authResponseDto);
        when(refreshTokenCookieService.createCookie(REFRESH_TOKEN)).thenReturn(cookie);

        ResponseEntity<AuthResponseDto> resultado = controler.loginUsuario(authDto);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resultado.getBody()).isSameAs(authResponseDto);
        assertThat(resultado.getBody().getToken()).isEqualTo(TOKEN);
        assertThat(resultado.getBody().getUsuario()).isEqualTo(authResponseDto.getUsuario());
        assertThat(resultado.getBody().getRefreshToken()).isEqualTo(REFRESH_TOKEN);
        assertThat(resultado.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).isEqualTo(cookie.toString());
        assertThat(resultado.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        InOrder ordem = inOrder(loginCasoUso, refreshTokenCookieService);
        ordem.verify(loginCasoUso).validarLogin(authDto);
        ordem.verify(loginCasoUso).loginUsuario(authDto);
        ordem.verify(refreshTokenCookieService).createCookie(REFRESH_TOKEN);
    }

    @Test
    @DisplayName("It should not authenticate the user when login validation fails")
    void naoDeveExecutarLoginQuandoValidacaoFalhar() throws Exception {
        doThrow(new CriarUsuarioIncompletoException("O email fornecido não é válido")).when(loginCasoUso).validarLogin(authDto);

        assertThrows(CriarUsuarioIncompletoException.class, () -> controler.loginUsuario(authDto));
        verify(loginCasoUso).validarLogin(authDto);
        verify(loginCasoUso, never()).loginUsuario(any());
        verifyNoInteractions(refreshTokenCookieService);
    }

    @Test
    @DisplayName("It should propagate the exception when login credentials are invalid")
    void devePropagarExceptionQuandoCredenciaisInvalidas() throws Exception {
        when(loginCasoUso.loginUsuario(authDto)).thenThrow(new AuthEmailOuSenhaIncorretoException());

        assertThrows(AuthEmailOuSenhaIncorretoException.class, () -> controler.loginUsuario(authDto));
        verify(loginCasoUso).validarLogin(authDto);
        verify(loginCasoUso).loginUsuario(authDto);
        verifyNoInteractions(refreshTokenCookieService);
    }

    @Test
    @DisplayName("It should not include the refresh token in the login JSON response")
    void naoDeveSerializarRefreshTokenNoLogin() throws Exception {
        ResponseCookie cookie = createRefreshTokenCookie(REFRESH_TOKEN);
        when(loginCasoUso.loginUsuario(authDto)).thenReturn(authResponseDto);
        when(refreshTokenCookieService.createCookie(REFRESH_TOKEN)).thenReturn(cookie);

        ResponseEntity<AuthResponseDto> resultado = controler.loginUsuario(authDto);

        verificarSerializacaoSemRefreshToken(resultado.getBody(), REFRESH_TOKEN);
    }

    @Test
    @DisplayName("It should renew the refresh token and return a new authentication response")
    void deveRenovarRefreshTokenComSucesso() throws Exception {
        AuthResponseDto novaAuthResponse = createAuthResponseDto(NOVO_REFRESH_TOKEN);
        ResponseCookie cookie = createRefreshTokenCookie(NOVO_REFRESH_TOKEN);
        when(renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN)).thenReturn(novaAuthResponse);
        when(refreshTokenCookieService.createCookie(NOVO_REFRESH_TOKEN)).thenReturn(cookie);

        ResponseEntity<AuthResponseDto> resultado = controler.renovarRefreshToken(REFRESH_TOKEN);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resultado.getBody()).isSameAs(novaAuthResponse);
        assertThat(resultado.getBody().getToken()).isEqualTo(TOKEN);
        assertThat(resultado.getBody().getRefreshToken()).isEqualTo(NOVO_REFRESH_TOKEN);
        assertThat(resultado.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).isEqualTo(cookie.toString());
        assertThat(resultado.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        InOrder ordem = inOrder(renovarRefreshTokenCasoUso, refreshTokenCookieService);
        ordem.verify(renovarRefreshTokenCasoUso).renovarRefreshToken(REFRESH_TOKEN);
        ordem.verify(refreshTokenCookieService).createCookie(NOVO_REFRESH_TOKEN);
        verify(refreshTokenCookieService, never()).createCookie(REFRESH_TOKEN);
    }

    @Test
    @DisplayName("It should propagate the exception when refresh token renewal fails")
    void devePropagarExceptionQuandoRenovacaoFalhar() throws Exception {
        RuntimeException exception = new RuntimeException("Erro ao renovar refresh token");
        when(renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN)).thenThrow(exception);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> controler.renovarRefreshToken(REFRESH_TOKEN));
        assertThat(resultado).isSameAs(exception);
        verify(renovarRefreshTokenCasoUso).renovarRefreshToken(REFRESH_TOKEN);
        verifyNoInteractions(refreshTokenCookieService);
    }

    @Test
    @DisplayName("It should not include the refresh token in the renewal JSON response")
    void naoDeveSerializarRefreshTokenNaRenovacao() throws Exception {
        AuthResponseDto novaAuthResponse = createAuthResponseDto(NOVO_REFRESH_TOKEN);
        ResponseCookie cookie = createRefreshTokenCookie(NOVO_REFRESH_TOKEN);
        when(renovarRefreshTokenCasoUso.renovarRefreshToken(REFRESH_TOKEN)).thenReturn(novaAuthResponse);
        when(refreshTokenCookieService.createCookie(NOVO_REFRESH_TOKEN)).thenReturn(cookie);

        ResponseEntity<AuthResponseDto> resultado = controler.renovarRefreshToken(REFRESH_TOKEN);
        
        verificarSerializacaoSemRefreshToken(resultado.getBody(), NOVO_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("It should return the CSRF token and its header name")
    void deveRecuperarCsrfTokenComSucesso() {
        CsrfToken csrfToken = new DefaultCsrfToken(CSRF_HEADER_NAME, "_csrf", CSRF_TOKEN);

        ResponseEntity<Map<String, String>> resultado =controler.recuperarCsrfToken(csrfToken);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resultado.getBody()).containsExactlyInAnyOrderEntriesOf(Map.of(
            "token", CSRF_TOKEN,
            "headerName", CSRF_HEADER_NAME
        ));
        assertThat(resultado.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        verifyNoInteractions(loginCasoUso, renovarRefreshTokenCasoUso, refreshTokenCookieService, revogarSessaoCasoUso, csrfTokenRepository);
    }

    @Test
    @DisplayName("It should revoke the session and request removal of authentication cookies")
    void deveRealizarLogoutComSucesso() throws Exception {
        ResponseCookie cookie = createExpiredRefreshTokenCookie();
        when(refreshTokenCookieService.removeCookie()).thenReturn(cookie);

        ResponseEntity<Void> resultado = controler.logoutUsuario(REFRESH_TOKEN, request, response);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(resultado.getBody()).isNull();
        assertThat(resultado.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        Cookie cookieRetornado = response.getCookie(COOKIE_NAME);
        assertThat(cookieRetornado).isNotNull();
        assertThat(cookieRetornado.getValue()).isEmpty();
        assertThat(cookieRetornado.getMaxAge()).isZero();
        assertThat(cookieRetornado.getPath()).isEqualTo("/auth");
        assertThat(cookieRetornado.isHttpOnly()).isTrue();
        assertThat(cookieRetornado.getSecure()).isTrue();
        InOrder ordem = inOrder(revogarSessaoCasoUso, refreshTokenCookieService, csrfTokenRepository);
        ordem.verify(revogarSessaoCasoUso).revogarSessao(REFRESH_TOKEN);
        ordem.verify(refreshTokenCookieService).removeCookie();
        ordem.verify(csrfTokenRepository).saveToken(null, request, response);
        verifyNoInteractions(loginCasoUso, renovarRefreshTokenCasoUso);
    }

    @Test
    @DisplayName("It should not remove authentication cookies when session revocation fails")
    void naoDeveRemoverCookiesQuandoRevogacaoFalhar() throws Exception {
        RuntimeException exception = new RuntimeException("Erro ao revogar sessão");
        doThrow(exception).when(revogarSessaoCasoUso).revogarSessao(REFRESH_TOKEN);

        RuntimeException resultado = assertThrows(RuntimeException.class, () -> controler.logoutUsuario(
            REFRESH_TOKEN,
            request,
            response
        ));
        assertThat(resultado).isSameAs(exception);
        verify(revogarSessaoCasoUso).revogarSessao(REFRESH_TOKEN);
        verifyNoInteractions(refreshTokenCookieService, csrfTokenRepository);
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
    }

    private void verificarSerializacaoSemRefreshToken(AuthResponseDto dto, String refreshToken) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String jsonResponse = objectMapper.writeValueAsString(dto);
        JsonNode jsonNode = objectMapper.readTree(jsonResponse);

        assertThat(jsonNode.has("token")).isTrue();
        assertThat(jsonNode.has("usuario")).isTrue();
        assertThat(jsonNode.has("refreshToken")).isFalse();
        assertThat(jsonNode.get("token").asText()).isEqualTo(dto.getToken());
        assertThat(jsonResponse).doesNotContain(refreshToken);
    }

    private ResponseCookie createRefreshTokenCookie(String refreshToken) {
        return ResponseCookie.from(COOKIE_NAME, refreshToken)
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/auth")
            .maxAge(Duration.ofDays(7))
            .build();
    }

    private ResponseCookie createExpiredRefreshTokenCookie() {
        return ResponseCookie.from(COOKIE_NAME, "")
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/auth")
            .maxAge(Duration.ZERO)
            .build();
    }

    private AuthResponseDto createAuthResponseDto(String refreshToken) {
        UsuarioRecuperarDto coordenador = new UsuarioRecuperarDto(
            99999,
            null,
            "Coordenador TESTE",
            "teste@test.com",
            "senha TESTE",
            EnumRecursos.ADM,
            LocalDateTime.now()
        );

        CursoRecuperarDto cursoRecuperarDto = new CursoRecuperarDto(
            UUID.randomUUID(),
            "ENG_ELE_BH",
            "Engenharia Elétrica",
            500,
            coordenador
        );

        UsuarioRecuperarDto usuarioRecuperarDto = new UsuarioRecuperarDto(
            99999,
            cursoRecuperarDto,
            "nome TESTE",
            EMAIL,
            SENHA,
            EnumRecursos.ADM,
            LocalDateTime.now()
        );

        return AuthResponseDto.builder()
            .token(TOKEN)
            .usuario(usuarioRecuperarDto)
            .refreshToken(refreshToken)
            .build();
    }
}