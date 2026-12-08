package br.unifor.missaomarte.servidor.usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Persistência dos usuários. O Spring Data cria a implementação a partir dos nomes dos métodos. */
public interface RepositorioUsuarios extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNomeNormalizado(String nomeNormalizado);

    boolean existsByNomeNormalizado(String nomeNormalizado);
}
