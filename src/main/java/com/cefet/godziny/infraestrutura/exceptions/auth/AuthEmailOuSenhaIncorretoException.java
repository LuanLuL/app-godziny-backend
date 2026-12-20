package com.cefet.godziny.infraestrutura.exceptions.auth;

public class AuthEmailOuSenhaIncorretoException extends RuntimeException {
    
    public AuthEmailOuSenhaIncorretoException() {super("Credenciais inválidas: verifique seu e-mail e senha");}

}
