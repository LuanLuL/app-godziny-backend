package com.cefet.godziny.infraestrutura.persistencia.auth.refreshToken;

import java.time.Instant;
import java.util.UUID;
import com.cefet.godziny.infraestrutura.persistencia.usuario.UsuarioEntidade;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "tb_refresh_token",
    indexes = {
        @Index(
            name = "idx_refresh_token_sessao",
            columnList = "sessao_id"
        ),
        @Index(
            name = "idx_refresh_token_usuario",
            columnList = "usuario_matricula"
        )
    }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefreshTokenEntidade {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "sessao_id", nullable = false)
    private UUID sessaoId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_matricula", referencedColumnName = "matricula", nullable = false)
    private UsuarioEntidade usuario;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "utilizado_em")
    private Instant utilizadoEm;

    @Column(name = "revogado_em")
    private Instant revogadoEm;
}