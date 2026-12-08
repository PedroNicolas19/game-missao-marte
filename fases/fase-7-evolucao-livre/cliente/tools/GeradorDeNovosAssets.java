import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Gera as imagens novas da Fase 7, sem alterar as que o GeradorDeAssets já criou.
 *
 * Rode na pasta do cliente (Java 17 executa o arquivo direto, sem compilar antes):
 *
 *   java tools/GeradorDeNovosAssets.java
 *
 * Hoje gera só o perseguidor (perseguidor.png): o mesmo disco voador do inimigo
 * (ufoRed, do Kenney, CC0) pintado de roxo e com uma mira amarela que gira. Assim
 * o jogador reconhece que é "um inimigo", mas de outro tipo. São 4 quadros de 64 x 64
 * numa faixa horizontal, como o catálogo (gdx/Imagem.java) espera.
 */
public class GeradorDeNovosAssets {

    private static final Path KENNEY = Paths.get("tools", "kenney", "space-shooter-redux");
    private static final Path IMAGENS = Paths.get("core", "assets", "imagens");
    private static final int Q = 64;

    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true");
        if (!Files.isDirectory(KENNEY) || !Files.isDirectory(IMAGENS)) {
            throw new IllegalStateException("Rode na pasta do cliente: não achei " + KENNEY.toAbsolutePath());
        }
        salvar("perseguidor.png", perseguidor());
    }

    /** 4 quadros: disco roxo girando, brilho pulsando e a mira girando no sentido contrário. */
    private static BufferedImage perseguidor() throws IOException {
        BufferedImage disco = roxo(ImageIO.read(KENNEY.resolve("ufoRed.png").toFile()));
        BufferedImage faixa = new BufferedImage(Q * 4, Q, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gf = faixa.createGraphics();
        for (int i = 0; i < 4; i++) {
            BufferedImage quadro = new BufferedImage(Q, Q, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = pincel(quadro);
            brilho(g, Q / 2.0, Q / 2.0, 31, new Color(190, 90, 255, 55 + 30 * (i % 2)));
            encaixar(g, disco, Q / 2.0, Q / 2.0, 50, 50, i * 22.5);
            mira(g, Q / 2.0, Q / 2.0, 27, -i * 22.5);
            g.dispose();
            gf.drawImage(quadro, i * Q, 0, null);
        }
        gf.dispose();
        return faixa;
    }

    /** Troca o vermelho do disco por roxo, mantendo o claro e o escuro de cada pixel. */
    private static BufferedImage roxo(BufferedImage origem) {
        BufferedImage img = new BufferedImage(origem.getWidth(), origem.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < origem.getHeight(); y++) {
            for (int x = 0; x < origem.getWidth(); x++) {
                int argb = origem.getRGB(x, y);
                int a = argb >>> 24, r = (argb >> 16) & 0xff, g = (argb >> 8) & 0xff, b = argb & 0xff;
                int novoR = limitar((int) (r * 0.62 + b * 0.2));
                int novoG = limitar((int) (g * 0.55));
                int novoB = limitar((int) (r * 0.95 + b * 0.3));
                img.setRGB(x, y, (a << 24) | (novoR << 16) | (novoG << 8) | novoB);
            }
        }
        return img;
    }

    /** Círculo com quatro traços, como a mira de um alvo. */
    private static void mira(Graphics2D g, double cx, double cy, double raio, double graus) {
        AffineTransform antes = g.getTransform();
        g.rotate(Math.toRadians(graus), cx, cy);
        g.setColor(new Color(255, 220, 60, 230));
        g.setStroke(new BasicStroke(2.2f));
        g.draw(new Ellipse2D.Double(cx - raio, cy - raio, 2 * raio, 2 * raio));
        for (int k = 0; k < 4; k++) {
            double ang = Math.toRadians(45 + 90 * k);
            g.draw(new Line2D.Double(cx + Math.cos(ang) * (raio - 6), cy + Math.sin(ang) * (raio - 6),
                    cx + Math.cos(ang) * (raio + 3), cy + Math.sin(ang) * (raio + 3)));
        }
        g.setTransform(antes);
    }

    private static Graphics2D pincel(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    private static void encaixar(Graphics2D g, BufferedImage img, double cx, double cy,
                                 double maxL, double maxA, double graus) {
        double escala = Math.min(maxL / img.getWidth(), maxA / img.getHeight());
        AffineTransform t = new AffineTransform();
        t.translate(cx, cy);
        t.rotate(Math.toRadians(graus));
        t.scale(escala, escala);
        t.translate(-img.getWidth() / 2.0, -img.getHeight() / 2.0);
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(img, t, null);
    }

    private static void brilho(Graphics2D g, double cx, double cy, float raio, Color cor) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), raio, new float[]{0f, 1f},
                new Color[]{cor, new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 0)}));
        g.fill(new Ellipse2D.Double(cx - raio, cy - raio, 2 * raio, 2 * raio));
    }

    private static void salvar(String nome, BufferedImage img) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ImageIO.write(img, "png", saida);
        Files.write(IMAGENS.resolve(nome), saida.toByteArray());
        System.out.println("  imagens/" + nome + " " + img.getWidth() + "x" + img.getHeight());
    }

    private static int limitar(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
