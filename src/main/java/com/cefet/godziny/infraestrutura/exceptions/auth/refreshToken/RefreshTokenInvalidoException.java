package com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken;

public class RefreshTokenInvalidoException extends RuntimeException {
    
    public RefreshTokenInvalidoException() {super("Refresh token inválido ou expirado");}

}
