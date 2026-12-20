package com.cefet.godziny.configs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationProvider;
import com.cefet.godziny.infraestrutura.authentication.JwtAuthenticationFilter;
import com.cefet.godziny.infraestrutura.authentication.JwtAuthenticationEntryPoint;
import static org.assertj.core.api.Assertions.assertThat;
import jakarta.servlet.http.Cookie;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
public class SecurityConfigurationTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthFilter;

    @Mock
    private AuthenticationProvider authenticationProvider;

    @Mock
    private JwtAuthenticationEntryPoint authenticationEntryPoint;

    @InjectMocks
    private SecurityConfiguration securityConfiguration;

    @ParameterizedTest
    @CsvSource({
        "POST, /auth/login, true",
        "POST, /auth/refresh, true",
        "POST, /auth/logout, true",
        "PUT, /auth/login, true",
        "PATCH, /auth/login, true",
        "DELETE, /auth/logout, true",

        "GET, /auth/csrf, false",
        "HEAD, /auth/csrf, false",
        "OPTIONS, /auth/login, false",
        "TRACE, /auth/login, false",

        "GET, /usuario, false",
        "POST, /usuario, false",
        "PUT, /curso, false",
        "DELETE, /categoria, false",
        "POST, /auth, false"
    })
    @DisplayName("It should determine whether a request requires CSRF protection")
    void deveVerificarNecessidadeDeProtecaoCsrf(String metodo, String path, boolean resultadoEsperado) {

        MockHttpServletRequest request =
            new MockHttpServletRequest();

        request.setMethod(metodo);
        request.setServletPath(path);

        boolean resultado =
            securityConfiguration.requiresCsrfProtection(request);

        assertThat(resultado).isEqualTo(resultadoEsperado);
    }

    @ParameterizedTest
    @CsvSource({"true, __Host-XSRF-TOKEN", "false, XSRF-TOKEN"})
    @DisplayName("It should create a CSRF cookie according to the configured security attributes")
    void deveCriarCookieCsrfConformeConfiguracaoDeSeguranca(boolean secureCookie, String nomeCookieEsperado) {
        ReflectionTestUtils.setField(securityConfiguration, "secureCookie", secureCookie);
        CookieCsrfTokenRepository repository = securityConfiguration.csrfTokenRepository();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        CsrfToken csrfToken = repository.generateToken(request);

        repository.saveToken(csrfToken, request, response);
        
        Cookie cookie = response.getCookie(nomeCookieEsperado);
        assertThat(cookie).isNotNull();
        assertThat(cookie.getName()).isEqualTo(nomeCookieEsperado);
        assertThat(cookie.getValue()).isEqualTo(csrfToken.getToken());
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isEqualTo(secureCookie);
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
            .isNotNull()
            .contains("SameSite=Strict");
    }
}