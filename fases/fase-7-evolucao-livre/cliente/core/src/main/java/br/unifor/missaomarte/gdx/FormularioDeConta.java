package br.unifor.missaomarte.gdx;

import java.nio.charset.StandardCharsets;

/**
 * Estado do formulário "Entrar ou criar conta", sem libGDX (testável sem janela):
 * os dois campos, qual está ativo, o modo (entrar ou criar), os caracteres
 * aceitos, o mascaramento da senha e a validação.
 *
 * Valida no cliente as mesmas regras do servidor, para o jogador ver o problema
 * na hora. Mas quem decide é o servidor: ele valida de novo, porque qualquer um
 * pode chamar a API sem passar por este formulário.
 */
final class FormularioDeConta {

    enum Campo { NOME, SENHA }

    enum Modo { ENTRAR, CRIAR }

    static final int NOME_MINIMO = 3;
    static final int NOME_MAXIMO = 20;
    static final int SENHA_MINIMA = 8;
    /** Limite do BCrypt no servidor, em bytes UTF-8. */
    static final int SENHA_MAXIMA_BYTES = 72;

    private final StringBuilder nome = new StringBuilder();
    private final StringBuilder senha = new StringBuilder();
    private Campo campoAtivo = Campo.NOME;
    private Modo modo = Modo.ENTRAR;

    /** @return true se o caractere entrou no campo ativo */
    boolean digitar(char caractere) {
        if (campoAtivo == Campo.NOME) {
            if (nome.length() >= NOME_MAXIMO || !caractereDeNome(caractere)) {
                return false;
            }
            nome.append(caractere);
            return true;
        }
        if (Character.isISOControl(caractere) || Character.isSurrogate(caractere)
                || bytes(senha.toString() + caractere) > SENHA_MAXIMA_BYTES) {
            return false;
        }
        senha.append(caractere);
        return true;
    }

    static boolean caractereDeNome(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-';
    }

    /**
     * Troca o texto do campo pelo que veio da caixa de texto nativa do celular.
     * Aplica as MESMAS regras da digitação, caractere por caractere: o que não
     * seria aceito pelo teclado (caractere inválido, excesso) é descartado.
     *
     * @return quantos caracteres entraram
     */
    int definirTexto(Campo campo, String texto) {
        Campo anterior = campoAtivo;
        campoAtivo = campo;
        (campo == Campo.NOME ? nome : senha).setLength(0);
        int aceitos = 0;
        if (texto != null) {
            for (int i = 0; i < texto.length(); i++) {
                if (digitar(texto.charAt(i))) {
                    aceitos++;
                }
            }
        }
        campoAtivo = anterior;
        return aceitos;
    }

    /** Toque no campo: ele passa a ser o ativo. */
    void selecionar(Campo campo) {
        campoAtivo = campo;
    }

    void apagar() {
        StringBuilder campo = campoAtivo == Campo.NOME ? nome : senha;
        if (campo.length() > 0) {
            campo.deleteCharAt(campo.length() - 1);
        }
    }

    void trocarCampo() {
        campoAtivo = campoAtivo == Campo.NOME ? Campo.SENHA : Campo.NOME;
    }

    void trocarModo() {
        modo = modo == Modo.ENTRAR ? Modo.CRIAR : Modo.ENTRAR;
    }

    /** @return a mensagem do primeiro problema, ou null se pode enviar */
    String validar() {
        if (nome.length() == 0) {
            return "Digite o nome do piloto.";
        }
        if (senha.length() == 0) {
            return "Digite a senha.";
        }
        if (modo == Modo.CRIAR) {
            if (nome.length() < NOME_MINIMO) {
                return "O nome deve ter de 3 a 20 caracteres: letras, números, _ ou -.";
            }
            if (senha.length() < SENHA_MINIMA) {
                return "A senha deve ter pelo menos 8 caracteres.";
            }
        }
        return null;
    }

    /** Um asterisco por caractere: a senha nunca aparece na tela. */
    String senhaMascarada() {
        // String.repeat é do Java 11 e não existe no Android 8 (API 26).
        StringBuilder mascara = new StringBuilder(senha.length());
        for (int i = 0; i < senha.length(); i++) {
            mascara.append('*');
        }
        return mascara.toString();
    }

    String getNome() { return nome.toString(); }
    String getSenha() { return senha.toString(); }
    Campo getCampoAtivo() { return campoAtivo; }
    Modo getModo() { return modo; }

    private static int bytes(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8).length;
    }
}
