import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Random;

/**
 * Gera o ícone do aplicativo Android (Fase 6) desenhando por código: fundo
 * espacial com estrelas, Marte com crateras e a nave subindo. Nenhuma imagem de
 * terceiros. O desenho é feito em 512 x 512 e reduzido para cada densidade.
 *
 * Rodar a partir de fases/fase-7-evolucao-livre/cliente:
 * <pre>
 *   java tools/GeradorDeIcone.java
 * </pre>
 * Grava android/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png
 * (48, 72, 96, 144 e 192 px). A semente das estrelas é fixa: rodar de novo gera
 * os mesmos arquivos.
 */
public class GeradorDeIcone {

    private static final Path RES = Paths.get("android", "src", "main", "res");
    private static final String[] DENSIDADES = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    private static final int[] TAMANHOS = {48, 72, 96, 144, 192};
    private static final int BASE = 512;

    public static void main(String[] args) throws IOException {
        BufferedImage original = desenhar();
        for (int i = 0; i < DENSIDADES.length; i++) {
            Path pasta = RES.resolve("mipmap-" + DENSIDADES[i]);
            Files.createDirectories(pasta);
            Path arquivo = pasta.resolve("ic_launcher.png");
            ImageIO.write(reduzir(original, TAMANHOS[i]), "png", arquivo.toFile());
            System.out.println("gerado: " + arquivo + " (" + TAMANHOS[i] + " px)");
        }
    }

    private static BufferedImage desenhar() {
        BufferedImage imagem = new BufferedImage(BASE, BASE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = imagem.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Fundo: quadrado de cantos arredondados, do azul-escuro ao roxo.
        RoundRectangle2D fundo = new RoundRectangle2D.Float(16, 16, BASE - 32, BASE - 32, 110, 110);
        g.setPaint(new GradientPaint(0, 0, new Color(12, 14, 40), 0, BASE, new Color(48, 20, 70)));
        g.fill(fundo);
        g.setClip(fundo);

        // Estrelas.
        Random sorteio = new Random(6);
        for (int i = 0; i < 70; i++) {
            float x = 16 + sorteio.nextFloat() * (BASE - 32);
            float y = 16 + sorteio.nextFloat() * (BASE - 32);
            float r = 1.5f + sorteio.nextFloat() * 3f;
            g.setColor(new Color(255, 255, 255, 120 + sorteio.nextInt(135)));
            g.fill(new Ellipse2D.Float(x, y, r, r));
        }

        // Marte, embaixo à direita, com luz vinda de cima à esquerda.
        float cx = 330, cy = 360, raio = 190;
        g.setPaint(new RadialGradientPaint(cx - 70, cy - 80, raio * 1.4f, new float[] {0f, 0.6f, 1f},
                new Color[] {new Color(255, 150, 90), new Color(205, 75, 35), new Color(95, 28, 18)}));
        g.fill(new Ellipse2D.Float(cx - raio, cy - raio, 2 * raio, 2 * raio));
        g.setColor(new Color(120, 35, 20, 150));
        g.fill(new Ellipse2D.Float(cx - 60, cy - 40, 70, 46));
        g.fill(new Ellipse2D.Float(cx + 50, cy + 30, 46, 32));
        g.fill(new Ellipse2D.Float(cx - 120, cy + 60, 38, 26));

        // Nave subindo, inclinada, com a chama do propulsor.
        g.rotate(Math.toRadians(35), 190, 220);
        Path2D chama = new Path2D.Float();
        chama.moveTo(165, 300);
        chama.quadTo(190, 395, 215, 300);
        chama.closePath();
        g.setPaint(new GradientPaint(190, 300, new Color(255, 230, 120), 190, 390, new Color(255, 90, 30, 0)));
        g.fill(chama);

        Path2D corpo = new Path2D.Float();
        corpo.moveTo(190, 80);
        corpo.curveTo(240, 130, 240, 230, 225, 300);
        corpo.lineTo(155, 300);
        corpo.curveTo(140, 230, 140, 130, 190, 80);
        corpo.closePath();
        g.setPaint(new GradientPaint(150, 0, new Color(245, 245, 250), 235, 0, new Color(170, 175, 190)));
        g.fill(corpo);

        g.setColor(new Color(230, 80, 40));
        Path2D asaEsquerda = new Path2D.Float();
        asaEsquerda.moveTo(158, 230);
        asaEsquerda.lineTo(118, 310);
        asaEsquerda.lineTo(160, 295);
        asaEsquerda.closePath();
        g.fill(asaEsquerda);
        Path2D asaDireita = new Path2D.Float();
        asaDireita.moveTo(222, 230);
        asaDireita.lineTo(262, 310);
        asaDireita.lineTo(220, 295);
        asaDireita.closePath();
        g.fill(asaDireita);

        g.setColor(new Color(60, 170, 230));
        g.fill(new Ellipse2D.Float(170, 150, 40, 40));
        g.setColor(new Color(20, 40, 70));
        g.setStroke(new BasicStroke(6f));
        g.draw(new Ellipse2D.Float(170, 150, 40, 40));

        g.dispose();
        return imagem;
    }

    /** Reduz em etapas (metade por vez): fica mais nítido que reduzir de uma vez. */
    private static BufferedImage reduzir(BufferedImage original, int lado) {
        BufferedImage atual = original;
        int tamanho = original.getWidth();
        while (tamanho / 2 >= lado) {
            tamanho /= 2;
            atual = redimensionar(atual, tamanho);
        }
        return tamanho == lado ? atual : redimensionar(atual, lado);
    }

    private static BufferedImage redimensionar(BufferedImage origem, int lado) {
        BufferedImage destino = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = destino.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(origem, 0, 0, lado, lado, null);
        g.dispose();
        return destino;
    }
}
