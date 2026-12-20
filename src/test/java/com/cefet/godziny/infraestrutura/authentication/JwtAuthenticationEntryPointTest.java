package com.cefet.godziny.infraestrutura.authentication;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.AuthenticationException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.params.provider.Arguments;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationEntryPointTest {
    
    private static final String MENSAGEM_TOKEN_EXPIRADO = "Token de autenticação expirado.";

    private static final String MENSAGEM_TOKEN_INVALIDO = "Token de autenticação inválido ou não informado.";

    private ObjectMapper objectMapper;

    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void inicializarDados() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        jwtAuthenticationEntryPoint = new JwtAuthenticationEntryPoint(objectMapper);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @ParameterizedTest
    @MethodSource("recuperarCenariosFalhaAutenticacao")
    @DisplayName("It should return the correct error message according to the authentication exception")
    void deveRetornarMensagemDeErroConformeException(AuthenticationException exception,String mensagemEsperada) throws Exception {
        jwtAuthenticationEntryPoint.commence(request, response, exception);

        verificarRespostaUnauthorized(mensagemEsperada);
    }

    @Test
    @DisplayName("It should not expose internal authentication exception details")
    void naoDeveExporDetalhesInternosDaException() throws Exception {
        String mensagemInterna = "Informação interna sobre a falha de autenticação";
        BadCredentialsException exception = new BadCredentialsException(mensagemInterna);

        jwtAuthenticationEntryPoint.commence(request, response, exception);

        verificarRespostaUnauthorized(MENSAGEM_TOKEN_INVALIDO);
        assertThat(response.getContentAsString()).doesNotContain(mensagemInterna);
    }

    private static Stream<Arguments> recuperarCenariosFalhaAutenticacao() {
        return Stream.of(
            Arguments.of(
                new CredentialsExpiredException("Token expirado"),
                MENSAGEM_TOKEN_EXPIRADO
            ),
            Arguments.of(
                new BadCredentialsException("Token inválido"),
                MENSAGEM_TOKEN_INVALIDO
            ),
            Arguments.of(
                new InsufficientAuthenticationException("Autenticação insuficiente"),
                MENSAGEM_TOKEN_INVALIDO
            ),
            Arguments.of(
                new AuthenticationCredentialsNotFoundException("Token não informado"),
                MENSAGEM_TOKEN_INVALIDO
            )
        );
    }

    private void verificarRespostaUnauthorized(String mensagemEsperada) throws Exception {
        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
        assertThat(response.getCharacterEncoding()).isEqualTo(StandardCharsets.UTF_8.name());
        assertThat(response.getHeader(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
        assertThat(response.getContentAsString()).isNotBlank();
        JsonNode jsonNode = objectMapper.readTree(response.getContentAsString());
        assertThat(jsonNode.has("detail")).isTrue();
        assertThat(jsonNode.get("detail").asText()).isEqualTo(mensagemEsperada);
    }
}