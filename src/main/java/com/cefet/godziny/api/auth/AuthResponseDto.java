package com.cefet.godziny.api.auth;

import com.cefet.godziny.api.usuario.UsuarioRecuperarDto;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Builder
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@AllArgsConstructor
@Getter
@Setter
public class AuthResponseDto{
    
    @NotBlank
    private String token;

    @NotNull
    private UsuarioRecuperarDto usuario;

    @NotBlank
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String refreshToken;

}