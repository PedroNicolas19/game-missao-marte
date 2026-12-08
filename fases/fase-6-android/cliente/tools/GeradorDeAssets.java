import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Random;

/**
 * Gera as imagens e os sons de core/assets a partir dos originais do Kenney (CC0)
 * em tools/kenney e de desenhos e sons feitos aqui mesmo, por código.
 *
 * Rode na pasta da fase (Java 17 executa o arquivo direto, sem compilar antes):
 *
 *   java tools/GeradorDeAssets.java
 *
 * Imagens com vários quadros saem como faixas horizontais de quadros do mesmo
 * tamanho, no formato que o catálogo (gdx/Imagem.java) espera. Os sorteios usam
 * sementes fixas, então rodar de novo gera as mesmas imagens e a mesma música.
 */
public class GeradorDeAssets {

    private static final Path KENNEY = Paths.get("tools", "kenney");
    private static final Path IMAGENS = Paths.get("core", "assets", "imagens");
    private static final Path SONS = Paths.get("core", "assets", "sons");

    private static final int Q = 64; // lado padrão de um quadro

    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true");
        if (!Files.isDirectory(KENNEY)) {
            throw new IllegalStateException("Rode na pasta da fase: não achei " + KENNEY.toAbsolutePath());
        }
        Files.createDirectories(IMAGENS);
        Files.createDirectories(SONS);

        // ---- imagens a partir do Kenney (Space Shooter Redux)
        salvar("nave.png", quadroComKenney("playerShip1_blue.png", 60, 0));
        salvar("asteroide.png", quadroComKenney("meteorBrown_big1.png", 56, 0));
        salvar("inimigo.png", inimigo());
        salvar("propulsor.png", propulsor());
        salvar("brilho.png", brilho());
        salvar("icone_vida.png", iconeVida(false));
        salvar("icone_vida_vazia.png", iconeVida(true));

        // ---- imagens desenhadas por código
        salvar("fundo.png", fundo());
        salvar("terreno.png", terreno());
        salvar("base.png", base());
        salvar("passageiro_professor.png", passageiro(TipoPassageiro.PROFESSOR));
        salvar("passageiro_engenheiro.png", passageiro(TipoPassageiro.ENGENHEIRO));
        salvar("passageiro_astronauta.png", passageiro(TipoPassageiro.ASTRONAUTA));
        salvar("desconhecido.png", desconhecido());
        salvar("explosao.png", explosao());
        salvar("faiscas.png", faiscas());
        salvar("icone_vaga_ocupada.png", iconeVaga(true));
        salvar("icone_vaga_livre.png", iconeVaga(false));

        // ---- sons: efeitos do Kenney (OGG) e música gerada (WAV)
        copiarSom("interface-sounds/drop_002.ogg", "mover.ogg");
        copiarSom("interface-sounds/select_004.ogg", "selecionar.ogg");
        copiarSom("space-shooter-redux/sfx_shieldUp.ogg", "embarcar.ogg");
        copiarSom("interface-sounds/confirmation_002.ogg", "entregar.ogg");
        copiarSom("sci-fi-sounds/explosionCrunch_000.ogg", "colisao.ogg");
        copiarSom("music-jingles/jingles_NES00.ogg", "vitoria.ogg");
        copiarSom("space-shooter-redux/sfx_lose.ogg", "derrota.ogg");
        Files.write(SONS.resolve("musica.wav"), musica());
        System.out.println("  sons/musica.wav (gerada)");

        System.out.println("Pronto: assets em " + IMAGENS.getParent().toAbsolutePath());
    }

    // =========================================================== imagens Kenney

    /** Um quadro 64 x 64 com a imagem do Kenney centralizada e reduzida para caber em lado x lado. */
    private static BufferedImage quadroComKenney(String arquivo, double lado, double graus) throws IOException {
        BufferedImage img = novo(Q, Q);
        Graphics2D g = pincel(img);
        encaixar(g, kenney(arquivo), Q / 2.0, Q / 2.0, lado, lado, graus, 1f);
        g.dispose();
        return img;
    }

    /** Disco voador girando: 4 quadros com o ufoRed rodado 0, 22,5, 45 e 67,5 graus. */
    private static BufferedImage inimigo() throws IOException {
        BufferedImage ufo = kenney("ufoRed.png");
        BufferedImage[] quadros = new BufferedImage[4];
        for (int i = 0; i < quadros.length; i++) {
            quadros[i] = novo(Q, Q);
            Graphics2D g = pincel(quadros[i]);
            // brilho vermelho pulsando atrás do disco
            brilhoRadial(g, Q / 2.0, Q / 2.0, 30, new Color(255, 60, 40, 40 + 25 * (i % 2)));
            encaixar(g, ufo, Q / 2.0, Q / 2.0, 54, 54, i * 22.5, 1f);
            g.dispose();
        }
        return tira(quadros);
    }

    /** Chama do propulsor: 3 quadros 16 x 32 com as chamas azuis do Kenney, ponta para baixo. */
    private static BufferedImage propulsor() throws IOException {
        String[] chamas = {"fire01.png", "fire04.png", "fire05.png"};
        BufferedImage[] quadros = new BufferedImage[chamas.length];
        for (int i = 0; i < chamas.length; i++) {
            quadros[i] = novo(16, 32);
            Graphics2D g = pincel(quadros[i]);
            encaixar(g, kenney(chamas[i]), 8, 16, 16, 32, 180, 1f);
            g.dispose();
        }
        return tira(quadros);
    }

    /** Brilho de embarque e entrega: a estrela do Kenney cresce, gira e some (4 quadros). */
    private static BufferedImage brilho() throws IOException {
        BufferedImage estrela = kenney("star3.png");
        double[] escala = {0.7, 1.1, 1.5, 1.7};
        float[] alfa = {0.95f, 0.8f, 0.5f, 0.22f};
        int[] halo = {150, 120, 80, 35};
        BufferedImage[] quadros = new BufferedImage[4];
        for (int i = 0; i < 4; i++) {
            quadros[i] = novo(Q, Q);
            Graphics2D g = pincel(quadros[i]);
            brilhoRadial(g, Q / 2.0, Q / 2.0, 12 + 6 * i, new Color(255, 220, 90, halo[i]));
            double lado = 24 * escala[i];
            encaixar(g, estrela, Q / 2.0, Q / 2.0, lado, lado, i * 20, alfa[i]);
            g.dispose();
        }
        return tira(quadros);
    }

    /** Ícone de vida do HUD (32 x 32). A versão vazia é cinza e transparente. */
    private static BufferedImage iconeVida(boolean vazia) throws IOException {
        BufferedImage img = novo(32, 32);
        Graphics2D g = pincel(img);
        BufferedImage vida = kenney("playerLife1_blue.png");
        encaixar(g, vazia ? cinza(vida) : vida, 16, 16, 30, 30, 0, vazia ? 0.4f : 1f);
        g.dispose();
        return img;
    }

    // ======================================================= imagens por código

    /** Fundo 800 x 600: céu roxo do Kenney repetido, estrelas e Marte no canto. */
    private static BufferedImage fundo() throws IOException {
        BufferedImage img = novo(800, 600);
        Graphics2D g = pincel(img);
        BufferedImage ceu = kenney("darkPurple.png");
        for (int y = 0; y < 600; y += ceu.getHeight()) {
            for (int x = 0; x < 800; x += ceu.getWidth()) {
                g.drawImage(ceu, x, y, null);
            }
        }
        Random r = new Random(7);
        for (int i = 0; i < 110; i++) {
            int a = 60 + r.nextInt(170);
            double t = r.nextDouble() < 0.12 ? 2.2 : 1.2;
            g.setColor(new Color(255, 255, 255, a));
            g.fill(new Ellipse2D.Double(r.nextInt(800), r.nextInt(600), t, t));
        }
        // Marte: um arco grande saindo pelo canto de baixo à direita
        double cx = 760, cy = 700, raio = 300;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - 90, cy - 150), (float) (raio * 1.4),
                new float[]{0f, 0.6f, 1f},
                new Color[]{new Color(222, 110, 62), new Color(170, 68, 38), new Color(90, 30, 22)}));
        g.fill(new Ellipse2D.Double(cx - raio, cy - raio, 2 * raio, 2 * raio));
        g.setColor(new Color(110, 40, 25, 120));
        double[][] crateras = {{560, 470, 46, 20}, {650, 430, 30, 13}, {700, 520, 60, 24}, {600, 560, 36, 15}};
        for (double[] c : crateras) {
            g.fill(new Ellipse2D.Double(c[0], c[1], c[2], c[3]));
        }
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) (raio + 18),
                new float[]{0.93f, 1f}, new Color[]{new Color(255, 150, 100, 0), new Color(255, 150, 100, 70)}));
        g.fill(new Ellipse2D.Double(cx - raio - 18, cy - raio - 18, 2 * raio + 36, 2 * raio + 36));
        g.dispose();
        return img;
    }

    /** Solo marciano de uma casa (64 x 64), com grãos, uma pequena cratera e borda escura. */
    private static BufferedImage terreno() {
        BufferedImage img = novo(Q, Q);
        Graphics2D g = pincel(img);
        g.setColor(new Color(146, 66, 38));
        g.fillRect(0, 0, Q, Q);
        Random r = new Random(42);
        for (int i = 0; i < 160; i++) {
            int tom = r.nextInt(40) - 20;
            g.setColor(new Color(clamp(146 + tom), clamp(66 + tom / 2), clamp(38 + tom / 3), 150));
            int t = 1 + r.nextInt(3);
            g.fillRect(r.nextInt(Q), r.nextInt(Q), t, t);
        }
        g.setColor(new Color(105, 44, 26, 160));
        g.fill(new Ellipse2D.Double(38, 40, 14, 8));
        g.setColor(new Color(190, 100, 60, 120));
        g.draw(new Ellipse2D.Double(38, 39, 14, 8));
        g.setColor(new Color(70, 28, 18, 200));
        g.setStroke(new BasicStroke(2f));
        g.drawRect(0, 0, Q - 1, Q - 1);
        g.dispose();
        return img;
    }

    /** Plataforma de pouso L: luzes girando em volta e anel pulsando (4 quadros). */
    private static BufferedImage base() {
        BufferedImage[] quadros = new BufferedImage[4];
        for (int i = 0; i < 4; i++) {
            BufferedImage img = novo(Q, Q);
            Graphics2D g = pincel(img);
            brilhoRadial(g, 32, 32, 31, new Color(255, 210, 60, 35 + 20 * (i % 2)));
            g.setColor(new Color(58, 60, 72));
            g.fill(new Ellipse2D.Double(5, 5, 54, 54));
            g.setColor(new Color(230, 190, 40, 170 + 25 * (i % 2)));
            g.setStroke(new BasicStroke(3f));
            g.draw(new Ellipse2D.Double(9, 9, 46, 46));
            g.setColor(new Color(88, 92, 108));
            g.fill(new Ellipse2D.Double(16, 16, 32, 32));
            g.setColor(new Color(240, 200, 50));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            centralizarTexto(g, "L", 32, 33);
            for (int k = 0; k < 8; k++) {
                double ang = Math.toRadians(k * 45 - 90);
                double lx = 32 + Math.cos(ang) * 23, ly = 32 + Math.sin(ang) * 23;
                boolean acesa = k % 4 == i;
                g.setColor(acesa ? new Color(120, 255, 140) : new Color(40, 90, 50));
                double t = acesa ? 6 : 4;
                g.fill(new Ellipse2D.Double(lx - t / 2, ly - t / 2, t, t));
            }
            g.dispose();
            quadros[i] = img;
        }
        return tira(quadros);
    }

    private enum TipoPassageiro { PROFESSOR, ENGENHEIRO, ASTRONAUTA }

    /** Bonequinho de 64 x 64 sobre um halo verde, para o passageiro aparecer bem no solo. */
    private static BufferedImage passageiro(TipoPassageiro tipo) {
        BufferedImage img = novo(Q, Q);
        Graphics2D g = pincel(img);
        brilhoRadial(g, 32, 34, 28, new Color(120, 255, 150, 85));
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(20, 52, 24, 6));

        Color roupa = switch (tipo) {
            case PROFESSOR -> new Color(40, 52, 115);
            case ENGENHEIRO -> new Color(240, 120, 20);
            case ASTRONAUTA -> new Color(232, 234, 240);
        };
        Color pele = new Color(240, 200, 160);
        // pernas, braços e tronco
        g.setColor(roupa.darker());
        g.fill(new RoundRectangle2D.Double(24, 44, 7, 11, 3, 3));
        g.fill(new RoundRectangle2D.Double(33, 44, 7, 11, 3, 3));
        g.setColor(roupa);
        g.fill(new RoundRectangle2D.Double(16, 30, 7, 14, 4, 4));
        g.fill(new RoundRectangle2D.Double(41, 30, 7, 14, 4, 4));
        g.fill(new RoundRectangle2D.Double(21, 28, 22, 19, 6, 6));
        g.setColor(pele);
        g.fill(new Ellipse2D.Double(16, 41, 6, 6));
        g.fill(new Ellipse2D.Double(42, 41, 6, 6));

        switch (tipo) {
            case PROFESSOR -> {
                g.setColor(Color.WHITE);
                g.fill(new java.awt.Polygon(new int[]{28, 36, 32}, new int[]{28, 28, 36}, 3));
                g.setColor(new Color(200, 30, 40));
                g.fill(new java.awt.Polygon(new int[]{31, 33, 34, 32, 30}, new int[]{30, 30, 40, 43, 40}, 5));
                cabeca(g, pele);
                // óculos
                g.setColor(new Color(30, 30, 30));
                g.setStroke(new BasicStroke(1.3f));
                g.draw(new Ellipse2D.Double(26, 18, 5, 4));
                g.draw(new Ellipse2D.Double(33, 18, 5, 4));
                // capelo
                g.setColor(new Color(25, 25, 30));
                g.fill(new java.awt.Polygon(new int[]{18, 32, 46, 32}, new int[]{10, 5, 10, 15}, 4));
                g.fill(new RoundRectangle2D.Double(25, 10, 14, 5, 2, 2));
                g.setColor(new Color(250, 200, 40));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Line2D.Double(32, 10, 44, 13));
                g.draw(new Line2D.Double(44, 13, 44, 20));
            }
            case ENGENHEIRO -> {
                g.setColor(new Color(255, 235, 60));
                g.fillRect(21, 35, 22, 3);
                g.fillRect(21, 41, 22, 3);
                cabeca(g, pele);
                // capacete de obra
                g.setColor(new Color(250, 205, 30));
                g.fill(new java.awt.geom.Arc2D.Double(21, 6, 22, 20, 0, 180, java.awt.geom.Arc2D.CHORD));
                g.fill(new RoundRectangle2D.Double(18, 15, 28, 4, 3, 3));
                g.setColor(new Color(200, 150, 10));
                g.fillRect(31, 7, 2, 9);
            }
            case ASTRONAUTA -> {
                g.setColor(new Color(60, 130, 220));
                g.fillRect(25, 33, 6, 5);
                g.setColor(new Color(220, 60, 60));
                g.fillRect(34, 33, 5, 3);
                // capacete com visor
                g.setColor(new Color(245, 246, 250));
                g.fill(new Ellipse2D.Double(19, 5, 26, 25));
                g.setColor(new Color(170, 175, 190));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Ellipse2D.Double(19, 5, 26, 25));
                g.setPaint(new RadialGradientPaint(new Point2D.Double(29, 14), 12f, new float[]{0f, 1f},
                        new Color[]{new Color(140, 200, 255), new Color(30, 70, 150)}));
                g.fill(new Ellipse2D.Double(23, 10, 18, 14));
                g.setColor(new Color(255, 255, 255, 180));
                g.fill(new Ellipse2D.Double(26, 12, 5, 3));
            }
        }
        g.dispose();
        return img;
    }

    private static void cabeca(Graphics2D g, Color pele) {
        g.setColor(pele);
        g.fill(new Ellipse2D.Double(23, 10, 18, 18));
        g.setColor(new Color(40, 30, 30));
        g.fill(new Ellipse2D.Double(28, 18, 2, 2));
        g.fill(new Ellipse2D.Double(34, 18, 2, 2));
    }

    /** Imagem genérica para um símbolo que a interface não conhece. */
    private static BufferedImage desconhecido() {
        BufferedImage img = novo(Q, Q);
        Graphics2D g = pincel(img);
        g.setColor(new Color(190, 60, 200, 220));
        g.fill(new RoundRectangle2D.Double(10, 10, 44, 44, 14, 14));
        g.setColor(new Color(255, 255, 255, 220));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new RoundRectangle2D.Double(10, 10, 44, 44, 14, 14));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        centralizarTexto(g, "?", 32, 33);
        g.dispose();
        return img;
    }

    /** Explosão em 6 quadros: bola de fogo cresce, esfria e vira fumaça, com estilhaços. */
    private static BufferedImage explosao() {
        int n = 6;
        BufferedImage[] quadros = new BufferedImage[n];
        for (int i = 0; i < n; i++) {
            double t = (i + 1) / (double) n;
            BufferedImage img = novo(Q, Q);
            Graphics2D g = pincel(img);
            int a = (int) (255 * (1 - t * 0.75));
            float raio = (float) (8 + 22 * Math.sqrt(t));
            if (t > 0.5) {
                g.setColor(new Color(90, 80, 80, (int) (140 * (1 - t) + 30)));
                g.fill(new Ellipse2D.Double(32 - raio - 3, 32 - raio - 3, 2 * raio + 6, 2 * raio + 6));
            }
            g.setPaint(new RadialGradientPaint(new Point2D.Double(32, 32), raio, new float[]{0f, 0.35f, 0.7f, 1f},
                    new Color[]{new Color(255, 255, 220, a), new Color(255, 210, 60, a),
                            new Color(240, 90, 30, (int) (a * 0.8)), new Color(160, 30, 20, 0)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g.fill(new Ellipse2D.Double(32 - raio, 32 - raio, 2 * raio, 2 * raio));
            Random r = new Random(99);
            for (int k = 0; k < 12; k++) {
                double ang = Math.toRadians(k * 30 + r.nextInt(20));
                double dist = 6 + 25 * t + r.nextInt(4);
                double tam = 4 * (1 - t) + 1.5;
                g.setColor(new Color(255, 160 - (int) (80 * t), 50, (int) (230 * (1 - t * 0.7))));
                g.fill(new Ellipse2D.Double(32 + Math.cos(ang) * dist - tam / 2, 32 + Math.sin(ang) * dist - tam / 2,
                        tam, tam));
            }
            g.dispose();
            quadros[i] = img;
        }
        return tira(quadros);
    }

    /** Faíscas da entrega (desafio 5): riscos amarelos que se afastam do centro (5 quadros). */
    private static BufferedImage faiscas() {
        int n = 5;
        BufferedImage[] quadros = new BufferedImage[n];
        for (int i = 0; i < n; i++) {
            double t = (i + 1) / (double) n;
            BufferedImage img = novo(Q, Q);
            Graphics2D g = pincel(img);
            g.setStroke(new BasicStroke((float) (3 - 1.5 * t), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int k = 0; k < 14; k++) {
                double ang = Math.toRadians(k * (360.0 / 14) + 8 * i);
                double inicio = 4 + 22 * t;
                double comprimento = 9 * (1 - t) + 3;
                g.setColor(new Color(255, 230 - (int) (90 * t), 80, (int) (255 * (1 - t * 0.75))));
                g.draw(new Line2D.Double(32 + Math.cos(ang) * inicio, 32 + Math.sin(ang) * inicio,
                        32 + Math.cos(ang) * (inicio + comprimento), 32 + Math.sin(ang) * (inicio + comprimento)));
            }
            g.dispose();
            quadros[i] = img;
        }
        return tira(quadros);
    }

    /** Ícone de vaga da nave (32 x 32): capacete preenchido (ocupada) ou só o contorno (livre). */
    private static BufferedImage iconeVaga(boolean ocupada) {
        BufferedImage img = novo(32, 32);
        Graphics2D g = pincel(img);
        if (ocupada) {
            g.setColor(new Color(245, 246, 250));
            g.fill(new Ellipse2D.Double(5, 5, 22, 22));
            g.setColor(new Color(60, 140, 230));
            g.fill(new Ellipse2D.Double(9, 10, 14, 10));
            g.setColor(new Color(120, 230, 140));
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(4, 4, 24, 24));
        } else {
            g.setColor(new Color(160, 160, 175, 200));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    new float[]{4f, 3f}, 0f));
            g.draw(new Ellipse2D.Double(5, 5, 22, 22));
        }
        g.dispose();
        return img;
    }

    // ==================================================================== música

    /**
     * Música de fundo curta para tocar em laço: 8 compassos em lá menor
     * (Am, F, C, G duas vezes), arpejo em onda quadrada, baixo em onda
     * triangular e chimbal de ruído. 22050 Hz, 16 bits, mono.
     */
    private static byte[] musica() {
        int taxa = 22050;
        double bpm = 112;
        double colcheia = 60.0 / bpm / 2;
        int[][] acordes = {{57, 60, 64}, {53, 57, 60}, {55, 60, 64}, {55, 59, 62}};
        int[] baixos = {45, 41, 48, 43};
        int[] padrao = {0, 1, 2, 3, 2, 1, 0, 2}; // índice no acorde; 3 = oitava da fundamental
        int compassos = 8;
        int amostrasColcheia = (int) Math.round(colcheia * taxa);
        int total = amostrasColcheia * 8 * compassos;
        double[] mix = new double[total];
        Random ruido = new Random(3);

        for (int c = 0; c < compassos; c++) {
            int[] acorde = acordes[c % 4];
            boolean segundaVolta = c >= 4;
            for (int e = 0; e < 8; e++) {
                int inicio = (c * 8 + e) * amostrasColcheia;
                int nota = padrao[e] == 3 ? acorde[0] + 12 : acorde[padrao[e]];
                if (segundaVolta) {
                    nota += 12;
                }
                somarNota(mix, inicio, amostrasColcheia, taxa, nota, 0.16, true);
                if (e % 2 == 0) {
                    somarNota(mix, inicio, amostrasColcheia * 2, taxa, baixos[c % 4], 0.30, false);
                }
                if (e % 2 == 1) {
                    int dur = amostrasColcheia / 4;
                    for (int k = 0; k < dur && inicio + k < total; k++) {
                        mix[inicio + k] += (ruido.nextDouble() * 2 - 1) * 0.05 * (1 - k / (double) dur);
                    }
                }
            }
        }
        ByteBuffer pcm = ByteBuffer.allocate(total * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (double v : mix) {
            pcm.putShort((short) Math.round(Math.max(-1, Math.min(1, v)) * 32767 * 0.8));
        }
        return wav(pcm.array(), taxa);
    }

    private static void somarNota(double[] mix, int inicio, int duracao, int taxa, int midi, double volume,
                                  boolean quadrada) {
        double freq = 440 * Math.pow(2, (midi - 69) / 12.0);
        int ataque = taxa / 200;
        int soltura = duracao / 4;
        for (int k = 0; k < duracao && inicio + k < mix.length; k++) {
            double fase = (k * freq / taxa) % 1.0;
            double onda = quadrada ? (fase < 0.25 ? 1 : -1) : 4 * Math.abs(fase - 0.5) - 1;
            double env = k < ataque ? k / (double) ataque
                    : k > duracao - soltura ? (duracao - k) / (double) soltura : 1 - 0.3 * k / duracao;
            mix[inicio + k] += onda * volume * env;
        }
    }

    private static byte[] wav(byte[] pcm, int taxa) {
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + pcm.length).put("WAVE".getBytes());
        b.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(taxa).putInt(taxa * 2).putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(pcm.length).put(pcm);
        return b.array();
    }

    // ============================================================ utilitários

    private static BufferedImage kenney(String arquivo) throws IOException {
        Path caminho = KENNEY.resolve("space-shooter-redux").resolve(arquivo);
        BufferedImage img = ImageIO.read(caminho.toFile());
        if (img == null) {
            throw new IOException("Não consegui ler " + caminho);
        }
        return img;
    }

    private static void copiarSom(String origem, String destino) throws IOException {
        Files.copy(KENNEY.resolve(origem), SONS.resolve(destino), StandardCopyOption.REPLACE_EXISTING);
        System.out.println("  sons/" + destino + " <- kenney/" + origem);
    }

    private static BufferedImage novo(int largura, int altura) {
        return new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
    }

    private static Graphics2D pincel(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    /** Desenha a imagem reduzida para caber em maxL x maxA, centrada em (cx, cy) e girada. */
    private static void encaixar(Graphics2D g, BufferedImage img, double cx, double cy,
                                 double maxL, double maxA, double graus, float alfa) {
        double escala = Math.min(maxL / img.getWidth(), maxA / img.getHeight());
        AffineTransform t = new AffineTransform();
        t.translate(cx, cy);
        t.rotate(Math.toRadians(graus));
        t.scale(escala, escala);
        t.translate(-img.getWidth() / 2.0, -img.getHeight() / 2.0);
        java.awt.Composite antes = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alfa));
        g.drawImage(img, t, null);
        g.setComposite(antes);
    }

    private static void brilhoRadial(Graphics2D g, double cx, double cy, float raio, Color cor) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), raio, new float[]{0f, 1f},
                new Color[]{cor, new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 0)}));
        g.fill(new Ellipse2D.Double(cx - raio, cy - raio, 2 * raio, 2 * raio));
    }

    private static void centralizarTexto(Graphics2D g, String texto, double cx, double cy) {
        FontMetrics m = g.getFontMetrics();
        g.drawString(texto, (float) (cx - m.stringWidth(texto) / 2.0),
                (float) (cy + (m.getAscent() - m.getDescent()) / 2.0));
    }

    private static BufferedImage cinza(BufferedImage origem) {
        BufferedImage img = novo(origem.getWidth(), origem.getHeight());
        for (int y = 0; y < origem.getHeight(); y++) {
            for (int x = 0; x < origem.getWidth(); x++) {
                int argb = origem.getRGB(x, y);
                int a = argb >>> 24, r = (argb >> 16) & 255, gr = (argb >> 8) & 255, b = argb & 255;
                int l = (r * 30 + gr * 59 + b * 11) / 100;
                img.setRGB(x, y, (a << 24) | (l << 16) | (l << 8) | l);
            }
        }
        return img;
    }

    /** Junta quadros do mesmo tamanho numa faixa horizontal (sprite sheet de uma linha). */
    private static BufferedImage tira(BufferedImage... quadros) {
        int l = quadros[0].getWidth(), a = quadros[0].getHeight();
        BufferedImage img = novo(l * quadros.length, a);
        Graphics2D g = img.createGraphics();
        for (int i = 0; i < quadros.length; i++) {
            g.drawImage(quadros[i], i * l, 0, null);
        }
        g.dispose();
        return img;
    }

    private static void salvar(String nome, BufferedImage img) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ImageIO.write(img, "png", saida);
        Files.write(IMAGENS.resolve(nome), saida.toByteArray());
        System.out.println("  imagens/" + nome + " " + img.getWidth() + "x" + img.getHeight());
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
