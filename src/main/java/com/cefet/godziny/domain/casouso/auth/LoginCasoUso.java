package com.cefet.godziny.domain.casouso.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import com.cefet.godziny.api.auth.AuthDto;
import com.cefet.godziny.api.auth.AuthResponseDto;
import com.cefet.godziny.domain.casouso.auth.refreshToken.CriarRefreshTokenCasoUso;
import com.cefet.godziny.infraestrutura.authentication.JwtService;
import com.cefet.godziny.infraestrutura.exceptions.auth.AuthEmailOuSenhaIncorretoException;
import com.cefet.godziny.infraestrutura.exceptions.usuario.CriarUsuarioIncompletoException;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioRepositorioJpa;
import com.cefet.godziny.infraestrutura.rest.auth.AuthRestConverter;
import com.cefet.godziny.utils.validation.EmailUtils;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class LoginCasoUso {
   private final UsuarioRepositorioJpa usuarioRepositorioJpa;

    private final AuthenticationManager authenticationManager;

    private final JwtService jwtService;

    private final CriarRefreshTokenCasoUso criarRefreshTokenCasoUso;

    public void validarLogin(AuthDto dto) throws Exception {
        if (!EmailUtils.isValid(dto.getEmail())) {
            throw new CriarUsuarioIncompletoException("O email fornecido não é válido");
        }
        if (dto.getSenha() == null || dto.getSenha().length() < 6) {
            throw new CriarUsuarioIncompletoException("A senha deve ter no mínimo 6 caracteres");
        }
    }

    public AuthResponseDto loginUsuario(AuthDto dto) throws Exception {
        autenticarUsuario(dto);

        UsuarioEntidade usuario = usuarioRepositorioJpa.findByEmail(dto.getEmail());

        return AuthRestConverter.jwtTokenToAuthResponseDto(
            jwtService.generateToken(usuario),
            usuario,
            criarRefreshTokenCasoUso.createRefreshToken(usuario)
        );
    }

    private void autenticarUsuario(AuthDto dto) throws Exception {
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                   dto.getEmail(),
                dto.getSenha()
                )
            );
        } catch (BadCredentialsException e) {
            throw new AuthEmailOuSenhaIncorretoException();
        }
    }
}