package br.unifor.missaomarte.aplicacao.servidor;

/**
 * Porta (padrão Port and Adapter) para guardar pequenos textos entre uma
 * execução e outra. No jogo, o adaptador usa as Preferences do libGDX (arquivo
 * na pasta do usuário no desktop, SharedPreferences privadas no Android); nos
 * testes, um mapa na memória.
 *
 * Só guarda a configuração do servidor (endereço, porta e HTTPS). Senha e token
 * nunca passam por aqui.
 */
public interface ArmazemDeTexto {

    /** @return o valor guardado, ou null se a chave não existe */
    String ler(String chave);

    void gravar(String chave, String valor);

    void remover(String chave);

    /** Grava de fato o que foi alterado (no libGDX, Preferences.flush()). */
    void confirmar();
}
