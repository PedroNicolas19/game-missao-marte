package br.unifor.missaomarte.servidor.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;

/**
 * Jogador cadastrado. Nunca sai pela API (as respostas usam DTOs) e só guarda o
 * hash da senha.
 *
 * O nome é guardado como foi digitado ("Levi") e também em minúsculas ("levi").
 * A coluna normalizada é única no banco: o índice impede dois cadastros "Levi" e
 * "LEVI", mesmo que cheguem ao mesmo tempo.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String nome;

    @Column(name = "nome_normalizado", nullable = false, length = 20, unique = true)
    private String nomeNormalizado;

    @Column(name = "hash_senha", nullable = false, length = 100)
    private String hashSenha;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    /** Exigido pelo JPA. */
    protected Usuario() {
    }

    public Usuario(String nome, String hashSenha, Instant criadoEm) {
        this.nome = nome;
        this.nomeNormalizado = normalizar(nome);
        this.hashSenha = hashSenha;
        this.criadoEm = criadoEm;
    }

    /** Forma usada para comparar nomes sem diferenciar maiúsculas de minúsculas. */
    public static String normalizar(String nome) {
        return nome.trim().toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getNomeNormalizado() { return nomeNormalizado; }
    public String getHashSenha() { return hashSenha; }
    public Instant getCriadoEm() { return criadoEm; }

    /** Sem o hash da senha, para não aparecer em log por engano. */
    @Override
    public String toString() {
        return "Usuario[id=" + id + ", nome=" + nome + "]";
    }
}
