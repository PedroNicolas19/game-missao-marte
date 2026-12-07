package br.unifor.missaomarte.gdx;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Confere os arquivos de core/assets contra o catálogo, lendo direto do disco
 * (sem libGDX, OpenGL nem áudio). O Gradle roda os testes na pasta do módulo
 * core, por isso o caminho começa em "assets".
 */
class AssetsTest {

    private static final Path ASSETS = Paths.get("assets");

    @ParameterizedTest
    @EnumSource(Imagem.class)
    void imagemTemOTamanhoDoCatalogo(Imagem imagem) throws IOException {
        Path arquivo = ASSETS.resolve(imagem.getCaminho());
        assertTrue(Files.isRegularFile(arquivo), "falta " + arquivo);

        BufferedImage png = ImageIO.read(arquivo.toFile());
        assertNotNull(png, arquivo + " não é uma imagem válida");
        assertEquals(imagem.getLarguraQuadro() * imagem.getQuadros(), png.getWidth(),
                "largura = quadro x quantidade de quadros");
        assertEquals(imagem.getAlturaQuadro(), png.getHeight(), "faixa de uma linha só");
    }

    @ParameterizedTest
    @EnumSource(Imagem.class)
    void imagemAnimadaTemTempoPorQuadro(Imagem imagem) {
        if (imagem.isAnimada()) {
            assertTrue(imagem.getSegundosPorQuadro() > 0f, imagem + " precisa de tempo por quadro");
        }
    }

    @ParameterizedTest
    @EnumSource(Som.class)
    void somExisteEEhAudioValido(Som som) throws IOException {
        Path arquivo = ASSETS.resolve(som.getCaminho());
        assertTrue(Files.isRegularFile(arquivo), "falta " + arquivo);

        byte[] inicio = Arrays.copyOf(Files.readAllBytes(arquivo), 64);
        String cabecalho = new String(inicio, StandardCharsets.ISO_8859_1);
        if (som.getCaminho().endsWith(".ogg")) {
            assertTrue(cabecalho.startsWith("OggS") && cabecalho.contains("vorbis"), arquivo + " não é Ogg Vorbis");
        } else {
            assertTrue(cabecalho.startsWith("RIFF") && cabecalho.startsWith("WAVE", 8), arquivo + " não é WAV");
            assertEquals(1, inicio[20], "WAV em PCM sem compressão");
        }
    }

    @Test
    void existeUmaUnicaMusica() {
        long musicas = Arrays.stream(Som.values()).filter(Som::isMusica).count();
        assertEquals(1, musicas);
    }

    @Test
    void creditosRegistramAOrigem() throws IOException {
        String creditos = Files.readString(Paths.get("..", "CREDITOS.md"));
        assertTrue(creditos.contains("CC0"), "licença dos assets de terceiros");
    }
}
