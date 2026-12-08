package br.unifor.missaomarte.servidor.usuario;

import br.unifor.missaomarte.servidor.erro.NomeEmUsoException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Caso de uso do cadastro: confere o nome, gera o hash da senha e grava o usuário. */
@Service
public class ServicoUsuarios {

    private final RepositorioUsuarios usuarios;
    private final PasswordEncoder codificador;
    private final Clock relogio;

    public ServicoUsuarios(RepositorioUsuarios usuarios, PasswordEncoder codificador, Clock relogio) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.relogio = relogio;
    }

    /**
     * A consulta antes de gravar dá a resposta 409 no caso comum. Dois cadastros
     * iguais ao mesmo tempo passariam pelos dois "exists"; nesse caso quem barra é
     * o índice único do banco, e a violação vira o mesmo 409.
     */
    @Transactional
    public UsuarioResposta cadastrar(CadastroRequisicao requisicao) {
        String nome = requisicao.nome().trim();
        if (usuarios.existsByNomeNormalizado(Usuario.normalizar(nome))) {
            throw new NomeEmUsoException();
        }
        Usuario usuario = new Usuario(nome, codificador.encode(requisicao.senha()), relogio.instant());
        try {
            return UsuarioResposta.de(usuarios.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException e) {
            throw new NomeEmUsoException();
        }
    }
}
