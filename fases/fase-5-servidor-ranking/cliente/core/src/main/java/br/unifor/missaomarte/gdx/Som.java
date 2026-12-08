package br.unifor.missaomarte.gdx;

/**
 * Catálogo dos sons. Efeitos curtos viram Sound (ficam inteiros na memória);
 * a música vira Music (é lida aos poucos do arquivo enquanto toca).
 */
enum Som {
    MOVER("mover.ogg", false),
    SELECIONAR("selecionar.ogg", false),
    EMBARCAR("embarcar.ogg", false),
    ENTREGAR("entregar.ogg", false),
    COLISAO("colisao.ogg", false),
    VITORIA("vitoria.ogg", false),
    DERROTA("derrota.ogg", false),
    MUSICA("musica.wav", true);

    private final String arquivo;
    private final boolean musica;

    Som(String arquivo, boolean musica) {
        this.arquivo = arquivo;
        this.musica = musica;
    }

    /** Caminho relativo a core/assets. */
    String getCaminho() { return "sons/" + arquivo; }
    boolean isMusica() { return musica; }
}
