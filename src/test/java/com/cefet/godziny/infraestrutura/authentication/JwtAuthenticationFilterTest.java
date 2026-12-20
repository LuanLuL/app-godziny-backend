package com.cefet.godziny.infraestrutura.authentication;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import com.cefet.godziny.infraestrutura.exceptions.usuario.UsuarioNaoEncontradoException;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class JwtAuthenticationFilterTest {

    private static final String TOKEN = "jwt-token-teste";

    private static final String EMAIL = "usuario@teste.com";

    private static final String AUTHORIZATION = "Authorization";

    private static final String BEARER = "Bearer ";

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private JwtAuthenticationEntryPoint authenticationEntryPoint;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    private UserDetails userDetails;

    @BeforeEach
    void inicializarDados() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        userDetails = User.withUsername(EMAIL)
            .password("123456")
            .authorities("ROLE_USER")
            .build();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void limparContextoSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @CsvSource({
        "POST, /auth/login",
        "POST, /auth/refresh",
        "POST, /auth/logout",
        "GET, /auth/csrf"
    })
    @DisplayName("It should skip JWT authentication for authentication endpoints")
    void deveIgnorarFiltroEmEndpointsDeAutenticacao(String metodo, String path) throws Exception {
        request.setMethod(metodo);
        request.setServletPath(path);
        adicionarTokenNaRequisicao();
        assertThat(jwtAuthenticationFilter.shouldNotFilter(request)).isTrue();

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService, userDetailsService, authenticationEntryPoint);
    }

    @ParameterizedTest
    @CsvSource({
        "POST, /auth/csrf",
        "POST, /usuario",
        "GET, /auth/login",
        "GET, /auth/refresh",
        "GET, /auth/logout",
        "GET, /usuario",
        "PUT, /auth/login"
    })
    @DisplayName("It should not skip JWT authentication for non-exempt requests")
    void naoDeveIgnorarFiltroEmRequisicoesNaoIsentas(String metodo, String path) {
        request.setMethod(metodo);
        request.setServletPath(path);
        assertThat(jwtAuthenticationFilter.shouldNotFilter(request)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "InvalidToken",
        "Basic usuario:senha",
        "bearer token",
        "Bearer"
    })
    @DisplayName("It should not authenticate when the authorization header is missing or invalid")
    void naoDeveAutenticarQuandoAuthorizationForInvalido(String authorization) throws Exception {
        if (authorization != null) {
            request.addHeader(AUTHORIZATION, authorization);
        }

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService, userDetailsService, authenticationEntryPoint);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "   ",
        "\t"
    })
    @DisplayName("It should reject the JWT when the extracted username is null or blank")
    void deveRejeitarTokenQuandoUsernameForInvalido(String email) throws Exception {
        adicionarTokenNaRequisicao();
        when(jwtService.extractUsername(TOKEN)).thenReturn(email);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        AuthenticationException exception = verificarFalhaAutenticacao();
        assertThat(exception)
            .isInstanceOf(BadCredentialsException.class)
            .hasMessage("Token inválido.");
        verify(jwtService).extractUsername(TOKEN);
        verify(jwtService, never()).isTokenValid(anyString(), any(UserDetails.class));
        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("It should preserve the existing authentication in the security context")
    void devePreservarAutenticacaoExistente() throws Exception {
        adicionarTokenNaRequisicao();
        UsernamePasswordAuthenticationToken autenticacaoExistente = configurarAutenticacaoExistente();
        when(jwtService.extractUsername(TOKEN)).thenReturn(EMAIL);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(autenticacaoExistente);
        verify(jwtService).extractUsername(TOKEN);
        verify(jwtService, never()).isTokenValid(anyString(), any(UserDetails.class));
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(userDetailsService,authenticationEntryPoint);
    }

    @Test
    @DisplayName("It should authenticate the user when the JWT is valid")
    void deveAutenticarUsuarioQuandoTokenForValido() throws Exception {
        adicionarTokenNaRequisicao();
        when(jwtService.extractUsername(TOKEN)).thenReturn(EMAIL);
        when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(userDetails);
        when(jwtService.isTokenValid(TOKEN, userDetails)).thenReturn(true);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        assertThat(autenticacao).isNotNull().isInstanceOf(UsernamePasswordAuthenticationToken.class);
        assertThat(autenticacao.isAuthenticated()).isTrue();
        assertThat(autenticacao.getPrincipal()).isSameAs(userDetails);
        assertThat(autenticacao.getCredentials()).isNull();
        assertThat(autenticacao.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly("ROLE_USER");
        assertThat(autenticacao.getDetails()).isInstanceOf(WebAuthenticationDetails.class);
        verify(jwtService).extractUsername(TOKEN);
        verify(userDetailsService).loadUserByUsername(EMAIL);
        verify(jwtService).isTokenValid(TOKEN, userDetails);
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(authenticationEntryPoint);
    }

    @Test
    @DisplayName("It should reject the JWT when the token is invalid for the given user")
    void deveRejeitarTokenQuandoValidacaoFalhar() throws Exception {
        adicionarTokenNaRequisicao();
        when(jwtService.extractUsername(TOKEN)).thenReturn(EMAIL);
        when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(userDetails);
        when(jwtService.isTokenValid(TOKEN, userDetails)).thenReturn(false);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        AuthenticationException exception = verificarFalhaAutenticacao();
        assertThat(exception)
            .isInstanceOf(BadCredentialsException.class)
            .hasMessage("Token inválido.");
        verify(jwtService).extractUsername(TOKEN);
        verify(userDetailsService).loadUserByUsername(EMAIL);
        verify(jwtService).isTokenValid(TOKEN, userDetails);
    }

    @Test
    @DisplayName("It should clear the security context and reject an expired JWT")
    void deveRejeitarTokenExpirado() throws Exception {
        adicionarTokenNaRequisicao();
        configurarAutenticacaoExistente();
        ExpiredJwtException exception = new ExpiredJwtException(null, null, "Token expirado");
        when(jwtService.extractUsername(TOKEN)).thenThrow(exception);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        AuthenticationException resultado = verificarFalhaAutenticacao();
        assertThat(resultado)
            .isInstanceOf(CredentialsExpiredException.class)
            .hasMessage("Token expirado.")
            .hasCause(exception);
        verify(jwtService).extractUsername(TOKEN);
        verifyNoInteractions(userDetailsService);
    }

    @ParameterizedTest
    @MethodSource("recuperarExceptionsTokenInvalido")
    @DisplayName("It should clear the security context when JWT processing fails")
    void deveRejeitarTokenQuandoProcessamentoFalhar(RuntimeException exception) throws Exception {
        adicionarTokenNaRequisicao();
        configurarAutenticacaoExistente();
        when(jwtService.extractUsername(TOKEN)).thenThrow(exception);

        jwtAuthenticationFilter.doFilterInternal(request,response,filterChain);

        AuthenticationException resultado = verificarFalhaAutenticacao();
        assertThat(resultado)
            .isInstanceOf(BadCredentialsException.class)
            .hasMessage("Token inválido.")
            .hasCause(exception);
        verify(jwtService).extractUsername(TOKEN);
        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("It should reject the JWT when the associated user is not found")
    void deveRejeitarTokenQuandoUsuarioNaoForEncontrado() throws Exception {
        adicionarTokenNaRequisicao();
        when(jwtService.extractUsername(TOKEN)).thenReturn(EMAIL);
        when(userDetailsService.loadUserByUsername(EMAIL)).thenThrow(UsuarioNaoEncontradoException.class);

        jwtAuthenticationFilter.doFilterInternal(request,response,filterChain);

        AuthenticationException resultado = verificarFalhaAutenticacao();
        assertThat(resultado)
            .isInstanceOf(BadCredentialsException.class)
            .hasMessage("Usuário inválido.")
            .hasCauseInstanceOf(UsuarioNaoEncontradoException.class);
        verify(jwtService).extractUsername(TOKEN);
        verify(userDetailsService).loadUserByUsername(EMAIL);
        verify(jwtService, never()).isTokenValid(anyString(), any(UserDetails.class));
    }

    @Test
    @DisplayName("It should delegate authentication exceptions to the authentication entry point")
    void deveEncaminharExceptionDeAutenticacao() throws Exception {
        adicionarTokenNaRequisicao();
        DisabledException exception = new DisabledException("Usuário desabilitado");
        when(jwtService.extractUsername(TOKEN)).thenReturn(EMAIL);
        when(userDetailsService.loadUserByUsername(EMAIL)).thenThrow(exception);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        AuthenticationException resultado = verificarFalhaAutenticacao();
        assertThat(resultado).isSameAs(exception);
        verify(jwtService).extractUsername(TOKEN);
        verify(userDetailsService).loadUserByUsername(EMAIL);
        verify(jwtService, never()).isTokenValid(anyString(), any(UserDetails.class));
    }

    private void adicionarTokenNaRequisicao() {
        request.addHeader(AUTHORIZATION, BEARER + TOKEN);
    }

    private UsernamePasswordAuthenticationToken configurarAutenticacaoExistente() {
        UsernamePasswordAuthenticationToken autenticacao = new UsernamePasswordAuthenticationToken(
            "usuario-autenticado",
            null,
            List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(autenticacao);
        return autenticacao;
    }

    private AuthenticationException verificarFalhaAutenticacao() throws Exception {
        ArgumentCaptor<AuthenticationException> captor = ArgumentCaptor.forClass(AuthenticationException.class);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(authenticationEntryPoint).commence(eq(request), eq(response), captor.capture());
        verifyNoInteractions(filterChain);
        return captor.getValue();
    }

    private static Stream<RuntimeException>recuperarExceptionsTokenInvalido() {
        return Stream.of(
            new JwtException("JWT inválido"),
            new IllegalArgumentException("Argumento inválido")
        );
    }
}