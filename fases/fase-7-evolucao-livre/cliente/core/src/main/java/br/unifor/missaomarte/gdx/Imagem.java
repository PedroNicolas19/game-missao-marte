package br.unifor.missaomarte.gdx;

/**
 * Catálogo das imagens do jogo: arquivo em core/assets, tamanho de cada quadro,
 * quantidade de quadros e quanto tempo cada quadro fica na tela.
 *
 * Imagens com mais de um quadro são faixas horizontais (sprite sheet de uma
 * linha), então a largura do arquivo é larguraQuadro x quadros. O catálogo não
 * depende do libGDX: o teste confere as dimensões lendo os PNG direto do disco.
 */
enum Imagem {
    FUNDO("fundo.png", 800, 600, 1, 0f),
    TERRENO("terreno.png", 64, 64, 1, 0f),
    NAVE("nave.png", 64, 64, 1, 0f),
    PROPULSOR("propulsor.png", 16, 32, 3, 0.07f),
    BASE("base.png", 64, 64, 4, 0.22f),
    ASTEROIDE("asteroide.png", 64, 64, 1, 0f),
    INIMIGO("inimigo.png", 64, 64, 4, 0.12f),
    PERSEGUIDOR("perseguidor.png", 64, 64, 4, 0.12f),
    PASSAGEIRO_PROFESSOR("passageiro_professor.png", 64, 64, 1, 0f),
    PASSAGEIRO_ENGENHEIRO("passageiro_engenheiro.png", 64, 64, 1, 0f),
    PASSAGEIRO_ASTRONAUTA("passageiro_astronauta.png", 64, 64, 1, 0f),
    DESCONHECIDO("desconhecido.png", 64, 64, 1, 0f),
    EXPLOSAO("explosao.png", 64, 64, 6, 0.08f),
    BRILHO("brilho.png", 64, 64, 4, 0.1f),
    FAISCAS("faiscas.png", 64, 64, 5, 0.09f),
    ICONE_VIDA("icone_vida.png", 32, 32, 1, 0f),
    ICONE_VIDA_VAZIA("icone_vida_vazia.png", 32, 32, 1, 0f),
    ICONE_VAGA_OCUPADA("icone_vaga_ocupada.png", 32, 32, 1, 0f),
    ICONE_VAGA_LIVRE("icone_vaga_livre.png", 32, 32, 1, 0f);

    private final String arquivo;
    private final int larguraQuadro;
    private final int alturaQuadro;
    private final int quadros;
    private final float segundosPorQuadro;

    Imagem(String arquivo, int larguraQuadro, int alturaQuadro, int quadros, float segundosPorQuadro) {
        this.arquivo = arquivo;
        this.larguraQuadro = larguraQuadro;
        this.alturaQuadro = alturaQuadro;
        this.quadros = quadros;
        this.segundosPorQuadro = segundosPorQuadro;
    }

    /** Caminho relativo a core/assets, como o AssetManager espera. */
    String getCaminho() { return "imagens/" + arquivo; }
    int getLarguraQuadro() { return larguraQuadro; }
    int getAlturaQuadro() { return alturaQuadro; }
    int getQuadros() { return quadros; }
    float getSegundosPorQuadro() { return segundosPorQuadro; }
    boolean isAnimada() { return quadros > 1; }

    /** Duração de uma execução completa (efeitos de uma execução, como a explosão). */
    float getDuracao() { return quadros * segundosPorQuadro; }
}
