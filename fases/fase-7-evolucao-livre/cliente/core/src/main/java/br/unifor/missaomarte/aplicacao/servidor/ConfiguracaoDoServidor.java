package br.unifor.missaomarte.aplicacao.servidor;

import java.util.Locale;

/**
 * Onde está o servidor de ranking: endereço (IPv4 ou nome de máquina), porta e
 * se usa HTTPS. Objeto de valor imutável que se valida na criação: se existe,
 * é válido. Nunca guarda senha nem token.
 *
 * O endereço é só o nome da máquina. Texto como "http://x/a@b", com espaço,
 * barra, dois-pontos ou @, é recusado, e não interpretado: assim ninguém
 * consegue esconder outro destino dentro do campo.
 */
public record ConfiguracaoDoServidor(String endereco, int porta, boolean https) {

    public static final int PORTA_MINIMA = 1;
    public static final int PORTA_MAXIMA = 65535;
    /** Limite de um nome de máquina (DNS). */
    public static final int ENDERECO_MAXIMO = 253;

    /** Padrão quando o lançador não informa outro. */
    public static final ConfiguracaoDoServidor LOCAL = new ConfiguracaoDoServidor("localhost", 8080, false);

    public ConfiguracaoDoServidor {
        endereco = normalizar(endereco);
        validarEndereco(endereco);
        if (porta < PORTA_MINIMA || porta > PORTA_MAXIMA) {
            throw new ConfiguracaoInvalidaException("A porta deve ser um número de 1 a 65535.");
        }
    }

    /**
     * Lê uma URL completa, como a do -Dmissaomarte.servidor ou do -PservidorPadrao:
     * "http://host", "https://host:8443" ou "http://192.168.0.10:8080/". Nada de
     * caminho, usuário ou consulta. Sem porta, vale a do protocolo (80 ou 443).
     */
    public static ConfiguracaoDoServidor deUrl(String url) {
        if (url == null) {
            throw new ConfiguracaoInvalidaException("Informe o endereço do servidor.");
        }
        String texto = url.trim();
        String minusculo = texto.toLowerCase(Locale.ROOT);
        boolean https;
        if (minusculo.startsWith("https://")) {
            https = true;
            texto = texto.substring("https://".length());
        } else if (minusculo.startsWith("http://")) {
            https = false;
            texto = texto.substring("http://".length());
        } else {
            throw new ConfiguracaoInvalidaException("A URL deve começar com http:// ou https://.");
        }
        if (texto.endsWith("/")) {
            texto = texto.substring(0, texto.length() - 1);
        }
        int doisPontos = texto.indexOf(':');
        if (doisPontos < 0) {
            return new ConfiguracaoDoServidor(texto, https ? 443 : 80, https);
        }
        String endereco = texto.substring(0, doisPontos);
        return new ConfiguracaoDoServidor(endereco, lerPorta(texto.substring(doisPontos + 1)), https);
    }

    /** Converte o texto da porta. Só dígitos (no máximo 5), de 1 a 65535. */
    public static int lerPorta(String texto) {
        if (texto == null || texto.isEmpty() || texto.length() > 5) {
            throw new ConfiguracaoInvalidaException("A porta deve ser um número de 1 a 65535.");
        }
        for (int i = 0; i < texto.length(); i++) {
            if (texto.charAt(i) < '0' || texto.charAt(i) > '9') {
                throw new ConfiguracaoInvalidaException("A porta deve ser um número de 1 a 65535.");
            }
        }
        return Integer.parseInt(texto);
    }

    /** Endereço base das rotas, sem barra no fim. Por exemplo, http://localhost:8080. */
    public String url() {
        return (https ? "https" : "http") + "://" + endereco + ":" + porta;
    }

    /**
     * Esta máquina (localhost, 127.x) ou rede privada: 10.x (inclui o 10.0.2.2
     * do emulador), 172.16 a 172.31, 192.168.x e 169.254.x (link local).
     */
    public boolean isLocalOuRedePrivada() {
        if (endereco.equals("localhost") || endereco.endsWith(".localhost")) {
            return true;
        }
        int[] octetos = octetosIpv4(endereco);
        if (octetos == null) {
            return false;
        }
        int a = octetos[0];
        int b = octetos[1];
        return a == 127 || a == 10
                || (a == 172 && b >= 16 && b <= 31)
                || (a == 192 && b == 168)
                || (a == 169 && b == 254);
    }

    /**
     * @return o aviso de que senha e token iriam sem criptografia (HTTP fora da
     *         máquina e da rede local), ou null se não há o que avisar
     */
    public String avisoDeHttp() {
        if (https || isLocalOuRedePrivada()) {
            return null;
        }
        return "Atenção: HTTP fora da rede local envia senha e token sem criptografia.";
    }

    @Override
    public String toString() {
        return url();
    }

    // ------------------------------------------------------------------ validação

    private static String normalizar(String endereco) {
        if (endereco == null) {
            return "";
        }
        String texto = endereco.trim().toLowerCase(Locale.ROOT);
        // "servidor.com." é o mesmo nome que "servidor.com".
        if (texto.endsWith(".") && texto.length() > 1) {
            texto = texto.substring(0, texto.length() - 1);
        }
        return texto;
    }

    private static void validarEndereco(String endereco) {
        if (endereco.isEmpty()) {
            throw new ConfiguracaoInvalidaException("Informe o endereço do servidor.");
        }
        if (endereco.length() > ENDERECO_MAXIMO) {
            throw new ConfiguracaoInvalidaException("Endereço longo demais.");
        }
        for (int i = 0; i < endereco.length(); i++) {
            char c = endereco.charAt(i);
            boolean permitido = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '-';
            if (!permitido) {
                throw new ConfiguracaoInvalidaException(
                        "Endereço inválido: use só o nome da máquina ou o IP (letras, números, ponto e hífen).");
            }
        }
        if (pareceIpv4(endereco)) {
            if (octetosIpv4(endereco) == null) {
                throw new ConfiguracaoInvalidaException("IP inválido: use quatro números de 0 a 255 (ex.: 192.168.0.10).");
            }
            return;
        }
        for (String rotulo : endereco.split("\\.", -1)) {
            if (rotulo.isEmpty() || rotulo.length() > 63 || rotulo.startsWith("-") || rotulo.endsWith("-")) {
                throw new ConfiguracaoInvalidaException("Endereço inválido: confira os pontos e hífens do nome.");
            }
        }
    }

    /** Só dígitos e pontos: a intenção era um IP, então tem de ser um IP válido. */
    private static boolean pareceIpv4(String endereco) {
        for (int i = 0; i < endereco.length(); i++) {
            char c = endereco.charAt(i);
            if (c != '.' && (c < '0' || c > '9')) {
                return false;
            }
        }
        return true;
    }

    /** @return os quatro octetos, ou null se não é um IPv4 válido */
    private static int[] octetosIpv4(String endereco) {
        String[] partes = endereco.split("\\.", -1);
        if (partes.length != 4) {
            return null;
        }
        int[] octetos = new int[4];
        for (int i = 0; i < 4; i++) {
            String parte = partes[i];
            if (parte.isEmpty() || parte.length() > 3) {
                return null;
            }
            for (int j = 0; j < parte.length(); j++) {
                if (parte.charAt(j) < '0' || parte.charAt(j) > '9') {
                    return null;
                }
            }
            int valor = Integer.parseInt(parte);
            if (valor > 255) {
                return null;
            }
            octetos[i] = valor;
        }
        return octetos;
    }
}
