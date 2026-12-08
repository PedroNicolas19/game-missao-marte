package br.unifor.missaomarte.servidor.usuario;

/** O que a API devolve de um usuário: nunca a senha nem o hash. */
public record UsuarioResposta(Long id, String nome) {

    static UsuarioResposta de(Usuario usuario) {
        return new UsuarioResposta(usuario.getId(), usuario.getNome());
    }
}
