package br.unifor.missaomarte.servidor.autenticacao;

import br.unifor.missaomarte.servidor.erro.CredenciaisInvalidasException;
import br.unifor.missaomarte.servidor.seguranca.ServicoDeToken;
import br.unifor.missaomarte.servidor.usuario.RepositorioUsuarios;
import br.unifor.missaomarte.servidor.usuario.Usuario;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Login: confere nome e senha e emite o token.
 *
 * Usuário inexistente e senha errada dão a mesma exceção (e o mesmo 401), para a
 * resposta não revelar quais nomes estão cadastrados. Para o tempo de resposta
 * também não revelar, a senha é conferida contra um hash falso quando o nome não
 * existe: sem isso, o "não existe" responderia na hora e o "senha errada"
 * demoraria o tempo do BCrypt.
 */
@Service
public class ServicoAutenticacao {

    private final RepositorioUsuarios usuarios;
    private final PasswordEncoder codificador;
    private final ServicoDeToken servicoDeToken;
    private final String hashFalso;

    public ServicoAutenticacao(RepositorioUsuarios usuarios, PasswordEncoder codificador,
                               ServicoDeToken servicoDeToken) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.servicoDeToken = servicoDeToken;
        // Mesmo custo dos hashes reais, de uma senha que ninguém conhece.
        this.hashFalso = codificador.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public TokenResposta entrar(LoginRequisicao requisicao) {
        Optional<Usuario> encontrado = usuarios.findByNomeNormalizado(Usuario.normalizar(requisicao.nome()));
        String hash = encontrado.map(Usuario::getHashSenha).orElse(hashFalso);
        boolean senhaConfere = codificador.matches(requisicao.senha(), hash);
        if (encontrado.isEmpty() || !senhaConfere) {
            throw new CredenciaisInvalidasException();
        }
        Usuario usuario = encontrado.get();
        ServicoDeToken.TokenEmitido token = servicoDeToken.emitir(usuario);
        return new TokenResposta(token.valor(), "Bearer", token.expiraEm(), usuario.getNome());
    }
}
