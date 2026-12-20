package com.cefet.godziny.infraestrutura.rest.auth.refreshToken;

import java.util.Optional;
import org.springframework.beans.BeanUtils;
import com.cefet.godziny.infraestrutura.exceptions.auth.refreshToken.RefreshTokenInvalidoException;
import com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken.RefreshTokenEntidade;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class RefreshTokenRestConverter {
    public static RefreshTokenEntidade OptionalToRefreshTokenEntidade(Optional<RefreshTokenEntidade> optional) throws Exception {
        if(!optional.isPresent()){
            throw new RefreshTokenInvalidoException();
        }
        var refreshToken = new RefreshTokenEntidade();
        BeanUtils.copyProperties(optional.get(), refreshToken);
        return refreshToken;
    }
}
