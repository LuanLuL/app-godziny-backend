package com.cefet.godziny.infraestrutura.exceptions;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import com.cefet.godziny.infraestrutura.authentication.RefreshTokenCookieService;
import com.cefet.godziny.infraestrutura.exceptions.atividade.AtividadeNaoEncontradaException;
import com.cefet.godziny.infraestrutura.exceptions.atividade.AtualizarAtividadeStatusErradoException;
import com.cefet.godziny.infraestrutura.exceptions.atividade.CriarAtividadeIncompletaException;
import com.cefet.godziny.infraestrutura.exceptions.atividade.LimiteCargaHorariaExcedidoException;
import com.cefet.godziny.infraestrutura.exceptions.atividade.RemoverAtividadeSimulandoOuAprovadaException;
import com.cefet.godziny.infraestrutura.exceptions.atividade.arquivo.ArquivoInvalidoException;
import com.cefet.godziny.infraestrutura.exceptions.atividade.arquivo.ArquivoNaoEncontradoException;
import com.cefet.godziny.infraestrutura.exceptions.auth.AuthEmailOuSenhaIncorretoException;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenInvalidoException;
import com.cefet.godziny.infraestrutura.exceptions.categoria.CategoriaNaoEncontradaException;
import com.cefet.godziny.infraestrutura.exceptions.categoria.CriarCategoriaIncompletaException;
import com.cefet.godziny.infraestrutura.exceptions.categoria.RemoverCategoriaComAtividadesException;
import com.cefet.godziny.infraestrutura.exceptions.curso.CriarCursoComUsuarioNormalException;
import com.cefet.godziny.infraestrutura.exceptions.curso.CriarCursoIncompletoException;
import com.cefet.godziny.infraestrutura.exceptions.curso.CursoNaoEncontradoException;
import com.cefet.godziny.infraestrutura.exceptions.curso.RemoverCursoComCategoriasException;
import com.cefet.godziny.infraestrutura.exceptions.curso.RemoverCursoComUsuariosException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioAdmComCursoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioEmailRepetidoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioIncompletoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioNormalSemCursoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.RemoverUsuarioComAtividadesException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.UsuarioNaoEncontradoException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RestExceptionsHandlerTest {

    private static final String MENSAGEM_SESSAO_INVALIDA = "Sessão inválida ou expirada. Realize o login novamente.";

    @Mock
    private RefreshTokenCookieService refreshTokenCookieService;

    @InjectMocks
    private RestExceptionsHandler restExceptionsHandler;

    @Test
    @DisplayName("It should return bad request when course data is incomplete")
    void deveRetornarBadRequestQuandoCursoEstiverIncompleto() {
        CriarCursoIncompletoException exception = new CriarCursoIncompletoException("Curso incompleto");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarCursoInclompletoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return not found when the course does not exist")
    void deveRetornarNotFoundQuandoCursoNaoExistir() {
        CursoNaoEncontradoException exception = new CursoNaoEncontradoException("Curso não encontrado");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.cursoNaoEncontradoException(exception);

        verificarRespostaPadrao(response, HttpStatus.NOT_FOUND, exception);
    }

    @Test
    @DisplayName("It should return bad request when a regular user is assigned as course coordinator")
    void deveRetornarBadRequestQuandoCoordenadorForUsuarioNormal() {
        CriarCursoComUsuarioNormalException exception = new CriarCursoComUsuarioNormalException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarCursoComUsuarioNormalException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return conflict when removing a course with associated users")
    void deveRetornarConflictAoRemoverCursoComUsuarios() {
        RemoverCursoComUsuariosException exception = new RemoverCursoComUsuariosException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.removerCursoComUsuarioException(exception);

        verificarRespostaPadrao(response, HttpStatus.CONFLICT, exception);
    }

    @Test
    @DisplayName("It should return conflict when removing a course with associated categories")
    void deveRetornarConflictAoRemoverCursoComCategorias() {
        RemoverCursoComCategoriasException exception = new RemoverCursoComCategoriasException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.removerCursoComCategoriaException(exception);

        verificarRespostaPadrao(response, HttpStatus.CONFLICT, exception);
    }

    @Test
    @DisplayName("It should return bad request when user data is incomplete")
    void deveRetornarBadRequestQuandoUsuarioEstiverIncompleto() {
        CriarUsuarioIncompletoException exception = new CriarUsuarioIncompletoException("Usuário incompleto");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarUsuarioIncompletoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return bad request when a regular user has no associated course")
    void deveRetornarBadRequestQuandoUsuarioNormalNaoPossuirCurso() {
        CriarUsuarioNormalSemCursoException exception = new CriarUsuarioNormalSemCursoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarUsuarioNormalSemCursoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return bad request when an admin user has an associated course")
    void deveRetornarBadRequestQuandoUsuarioAdmPossuirCurso() {
        CriarUsuarioAdmComCursoException exception = new CriarUsuarioAdmComCursoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarUsuarioAdmComCursoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return conflict when the user email is already registered")
    void deveRetornarConflictQuandoEmailJaEstiverCadastrado() {
        CriarUsuarioEmailRepetidoException exception = new CriarUsuarioEmailRepetidoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarUsuarioEmailRepetidoException(exception);

        verificarRespostaPadrao(response, HttpStatus.CONFLICT, exception);
    }

    @Test
    @DisplayName("It should return not found when the user does not exist")
    void deveRetornarNotFoundQuandoUsuarioNaoExistir() {
        UsuarioNaoEncontradoException exception = new UsuarioNaoEncontradoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.usuarioNaoEncontradoException(exception);

        verificarRespostaPadrao(response, HttpStatus.NOT_FOUND, exception);
    }

    @Test
    @DisplayName("It should return conflict when removing a user with associated activities")
    void deveRetornarConflictAoRemoverUsuarioComAtividades() {
        RemoverUsuarioComAtividadesException exception = new RemoverUsuarioComAtividadesException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.removerUsuarioComAtividadesException(exception);

        verificarRespostaPadrao(response, HttpStatus.CONFLICT, exception);
    }

    @Test
    @DisplayName("It should return not found when the category does not exist")
    void deveRetornarNotFoundQuandoCategoriaNaoExistir() {
        CategoriaNaoEncontradaException exception = new CategoriaNaoEncontradaException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.categoriaNaoEncontradaException(exception);

        verificarRespostaPadrao(response, HttpStatus.NOT_FOUND, exception);
    }

    @Test
    @DisplayName("It should return bad request when category data is incomplete")
    void deveRetornarBadRequestQuandoCategoriaEstiverIncompleta() {
        CriarCategoriaIncompletaException exception = new CriarCategoriaIncompletaException("Categoria incompleta");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarCategoriaInconpletaException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return conflict when a database field has a duplicate value")
    void deveRetornarConflictQuandoCampoEstiverRepetido() {
        CampoRepetidoNoBancoException exception = new CampoRepetidoNoBancoException("Campo repetido no banco de dados");

        ResponseEntity<RestDefaultErrorMessage> response =
            restExceptionsHandler.campoRepetidoNoBancoException(exception);

        verificarRespostaPadrao(response, HttpStatus.CONFLICT, exception);
    }

    @Test
    @DisplayName("It should return conflict when removing a category with associated activities")
    void deveRetornarConflictAoRemoverCategoriaComAtividades() {
        RemoverCategoriaComAtividadesException exception = new RemoverCategoriaComAtividadesException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.removerCategoriaComAtividadesException(exception);

        verificarRespostaPadrao(response, HttpStatus.CONFLICT, exception);
    }

    @Test
    @DisplayName("It should return not found when the activity does not exist")
    void deveRetornarNotFoundQuandoAtividadeNaoExistir() {
        AtividadeNaoEncontradaException exception = new AtividadeNaoEncontradaException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.atividadeNaoEncontradaException(exception);

        verificarRespostaPadrao(response, HttpStatus.NOT_FOUND, exception);
    }

    @Test
    @DisplayName("It should return bad request when activity data is incomplete")
    void deveRetornarBadRequestQuandoAtividadeEstiverIncompleta() {
        CriarAtividadeIncompletaException exception = new CriarAtividadeIncompletaException("Atividade incompleta");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.criarAtividadeIncompletaException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return bad request when the workload limit is exceeded")
    void deveRetornarBadRequestQuandoLimiteCargaHorariaForExcedido() {
        LimiteCargaHorariaExcedidoException exception = new LimiteCargaHorariaExcedidoException("Carga horária ultrapassou o limite");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.limiteCargaHorariaExcedidoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return bad request when updating an activity with an invalid status")
    void deveRetornarBadRequestAoAtualizarAtividadeComStatusInvalido() {
        AtualizarAtividadeStatusErradoException exception = new AtualizarAtividadeStatusErradoException("Não é possível atualizar atividades em simulação");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.atualizarAtividadeStatusErradoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return bad request when removing an activity under simulation or already approved")
    void deveRetornarBadRequestAoRemoverAtividadeSimulandoOuAprovada() {
        RemoverAtividadeSimulandoOuAprovadaException exception = new RemoverAtividadeSimulandoOuAprovadaException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.removerAtividadeSimulandoOuAprovadaException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return not found when the file does not exist")
    void deveRetornarNotFoundQuandoArquivoNaoExistir() {
        ArquivoNaoEncontradoException exception = new ArquivoNaoEncontradoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.arquivoNaoEncontradoException(exception);

        verificarRespostaPadrao(response, HttpStatus.NOT_FOUND, exception);
    }

    @Test
    @DisplayName("It should return bad request when the file is invalid")
    void deveRetornarBadRequestQuandoArquivoForInvalido() {
        ArquivoInvalidoException exception = new ArquivoInvalidoException("Nome do arquivo inválido");

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.arquivoInvalidoException(exception);

        verificarRespostaPadrao(response, HttpStatus.BAD_REQUEST, exception);
    }

    @Test
    @DisplayName("It should return unauthorized when the email or password is incorrect")
    void deveRetornarUnauthorizedQuandoCredenciaisForemIncorretas() {
        AuthEmailOuSenhaIncorretoException exception = new AuthEmailOuSenhaIncorretoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.authEmailOuSenhaIncorretoException(exception);

        verificarRespostaPadrao(response, HttpStatus.UNAUTHORIZED, exception);
    }

    @Test
    @DisplayName("It should return unauthorized when the user is not authorized")
    void deveRetornarUnauthorizedQuandoUsuarioNaoForAutorizado() {
        UsuarioNaoAutorizadoException exception = new UsuarioNaoAutorizadoException();

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.usuarioNaoAutorizadoException(exception);
        
        verificarRespostaPadrao(response, HttpStatus.UNAUTHORIZED, exception);
    }

    @Test
    @DisplayName("It should return unauthorized and remove the refresh token cookie when the session is invalid")
    void deveRetornarUnauthorizedERemoverCookieQuandoSessaoForInvalida() {
        RefreshTokenInvalidoException exception = mock(RefreshTokenInvalidoException.class);
        ResponseCookie cookie = ResponseCookie
            .from("refresh_token", "")
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/auth")
            .maxAge(Duration.ZERO)
            .build();
        when(refreshTokenCookieService.removeCookie()).thenReturn(cookie);

        ResponseEntity<RestDefaultErrorMessage> response = restExceptionsHandler.refreshTokenInvalidoException(exception);

        verificarResposta(response, HttpStatus.UNAUTHORIZED,MENSAGEM_SESSAO_INVALIDA);
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).isEqualTo(cookie.toString());
        assertThat(response.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        verify(refreshTokenCookieService).removeCookie();
        verifyNoMoreInteractions(refreshTokenCookieService);
    }

    private void verificarRespostaPadrao(ResponseEntity<RestDefaultErrorMessage> response, HttpStatus statusEsperado, Exception exception) {
        verificarResposta(response, statusEsperado, exception.getMessage());
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).isNull();
        verifyNoInteractions(refreshTokenCookieService);
    }

    private void verificarResposta(ResponseEntity<RestDefaultErrorMessage> response, HttpStatus statusEsperado, String mensagemEsperada) {
        assertThat(response).isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(statusEsperado);
        assertThat(response.getBody()).isNotNull().isInstanceOf(RestDefaultErrorMessage.class);
        assertThat(response.getBody().getStatus()).isEqualTo(statusEsperado);
        assertThat(response.getBody().getDetail()).isEqualTo(mensagemEsperada);
    }
}