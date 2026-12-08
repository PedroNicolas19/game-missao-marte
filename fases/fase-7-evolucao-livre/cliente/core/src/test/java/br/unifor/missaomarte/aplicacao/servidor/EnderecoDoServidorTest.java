package br.unifor.missaomarte.aplicacao.servidor;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Servidor em uso: precedência, leitura preguiçosa, salvar, restaurar e o que vai para o armazém. */
class EnderecoDoServidorTest {

    /** Armazém na memória que conta quantas vezes foi confirmado. */
    static final class ArmazemEmMemoria implements ArmazemDeTexto {
        final Map<String, String> valores = new HashMap<>();
        int confirmacoes;

        @Override public String ler(String chave) { return valores.get(chave); }
        @Override public void gravar(String chave, String valor) { valores.put(chave, valor); }
        @Override public void remover(String chave) { valores.remove(chave); }
        @Override public void confirmar() { confirmacoes++; }
    }

    private static final ConfiguracaoDoServidor PADRAO = new ConfiguracaoDoServidor("10.0.2.2", 8080, false);
    private static final ConfiguracaoDoServidor OUTRO = new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true);

    private final ArmazemEmMemoria armazem = new ArmazemEmMemoria();

    @Test
    void semValorSalvoUsaOPadraoDoLancador() {
        assertEquals(PADRAO, new EnderecoDoServidor(PADRAO, () -> armazem).atual());
    }

    @Test
    void valorSalvoTemPrecedenciaSobreOPadrao() {
        armazem.gravar("servidor.endereco", "192.168.0.10");
        armazem.gravar("servidor.porta", "9090");
        armazem.gravar("servidor.https", "false");
        assertEquals(new ConfiguracaoDoServidor("192.168.0.10", 9090, false),
                new EnderecoDoServidor(PADRAO, () -> armazem).atual());
    }

    @Test
    void padraoDoLancadorSemUrlOuComUrlInvalidaViraLocalhost() {
        List<String> avisos = new ArrayList<>();
        assertEquals(ConfiguracaoDoServidor.LOCAL, EnderecoDoServidor.padraoDoLancador(null, avisos::add));
        assertEquals(ConfiguracaoDoServidor.LOCAL, EnderecoDoServidor.padraoDoLancador("  ", avisos::add));
        assertTrue(avisos.isEmpty());
        assertEquals(ConfiguracaoDoServidor.LOCAL, EnderecoDoServidor.padraoDoLancador("http://x/a@b", avisos::add));
        assertEquals(1, avisos.size());
        assertEquals(PADRAO, EnderecoDoServidor.padraoDoLancador("http://10.0.2.2:8080", avisos::add));
    }

    @Test
    void armazemSoEAbertoNaPrimeiraLeitura() {
        int[] aberturas = {0};
        Supplier<ArmazemDeTexto> fonte = () -> {
            aberturas[0]++;
            return armazem;
        };
        EnderecoDoServidor endereco = new EnderecoDoServidor(PADRAO, fonte);
        assertEquals(0, aberturas[0], "o construtor não pode abrir as Preferences (ainda não existem)");
        endereco.atual();
        endereco.atual();
        endereco.salvar(OUTRO);
        assertEquals(1, aberturas[0]);
    }

    @Test
    void salvarGravaConfirmaEPassaAValerNaHora() {
        EnderecoDoServidor endereco = new EnderecoDoServidor(PADRAO, () -> armazem);
        endereco.salvar(OUTRO);
        assertEquals(OUTRO, endereco.atual());
        assertTrue(endereco.isPersonalizado());
        assertEquals(1, armazem.confirmacoes);
        // Uma nova execução do jogo (outro objeto, mesmo armazém) lê o valor salvo.
        assertEquals(OUTRO, new EnderecoDoServidor(PADRAO, () -> armazem).atual());
    }

    @Test
    void restaurarApagaOValorSalvoEVoltaAoPadrao() {
        EnderecoDoServidor endereco = new EnderecoDoServidor(PADRAO, () -> armazem);
        endereco.salvar(OUTRO);
        endereco.restaurarPadrao();
        assertEquals(PADRAO, endereco.atual());
        assertFalse(endereco.isPersonalizado());
        assertTrue(armazem.valores.isEmpty());
        assertEquals(PADRAO, new EnderecoDoServidor(PADRAO, () -> armazem).atual());
    }

    @Test
    void valorSalvoInvalidoEIgnorado() {
        armazem.gravar("servidor.endereco", "http://x/a@b");
        armazem.gravar("servidor.porta", "8080");
        assertEquals(PADRAO, new EnderecoDoServidor(PADRAO, () -> armazem).atual());

        armazem.gravar("servidor.endereco", "localhost");
        armazem.gravar("servidor.porta", "99999");
        assertEquals(PADRAO, new EnderecoDoServidor(PADRAO, () -> armazem).atual());

        armazem.valores.remove("servidor.porta");
        assertEquals(PADRAO, new EnderecoDoServidor(PADRAO, () -> armazem).atual());
    }

    @Test
    void gravaSoEnderecoPortaEHttpsNuncaSenhaOuToken() {
        new EnderecoDoServidor(PADRAO, () -> armazem).salvar(OUTRO);
        assertEquals(3, armazem.valores.size());
        assertEquals("jogo.exemplo.com", armazem.valores.get("servidor.endereco"));
        assertEquals("443", armazem.valores.get("servidor.porta"));
        assertEquals("true", armazem.valores.get("servidor.https"));
        for (String chave : armazem.valores.keySet()) {
            String minuscula = chave.toLowerCase();
            assertFalse(minuscula.contains("senha") || minuscula.contains("token") || minuscula.contains("password"),
                    chave);
        }
    }
}
