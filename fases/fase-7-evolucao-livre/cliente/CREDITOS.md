# Créditos dos assets

As imagens e os sons de `core/assets` são gerados por `tools/GeradorDeAssets.java`
(`java tools/GeradorDeAssets.java`, na pasta da fase), e as da Fase 7 por
`tools/GeradorDeNovosAssets.java`, que não altera as anteriores. Uma parte vem de arte do
Kenney, sob licença CC0 (domínio público), e o resto é desenhado ou sintetizado
pelo próprio gerador.

Os arquivos originais do Kenney usados estão em `tools/kenney/`, cada pacote com o
seu `License.txt`. A CC0 não exige atribuição; registramos mesmo assim.

## Kenney (www.kenney.nl), licença CC0 1.0

| Arquivo em `core/assets` | Original | Pacote | Alteração |
|---|---|---|---|
| `imagens/nave.png` | `playerShip1_blue.png` | Space Shooter Redux | reduzida para caber em 64 x 64 |
| `imagens/asteroide.png` | `meteorBrown_big1.png` | Space Shooter Redux | reduzida para 64 x 64 |
| `imagens/inimigo.png` | `ufoRed.png` | Space Shooter Redux | 4 quadros girando + halo vermelho |
| `imagens/perseguidor.png` (Fase 7) | `ufoRed.png` | Space Shooter Redux | pintado de roxo, 4 quadros girando + halo roxo e mira amarela desenhada por código |
| `imagens/propulsor.png` | `fire01.png`, `fire04.png`, `fire05.png` | Space Shooter Redux | 3 quadros, virados para baixo |
| `imagens/brilho.png` | `star3.png` | Space Shooter Redux | 4 quadros crescendo e sumindo + halo |
| `imagens/icone_vida.png` | `playerLife1_blue.png` | Space Shooter Redux | 32 x 32 |
| `imagens/icone_vida_vazia.png` | `playerLife1_blue.png` | Space Shooter Redux | cinza e transparente |
| `imagens/fundo.png` (céu) | `darkPurple.png` | Space Shooter Redux | repetido em 800 x 600; estrelas e Marte desenhados por código |
| `sons/mover.ogg` | `drop_002.ogg` | Interface Sounds | nenhuma |
| `sons/selecionar.ogg` | `select_004.ogg` | Interface Sounds | nenhuma |
| `sons/entregar.ogg` | `confirmation_002.ogg` | Interface Sounds | nenhuma |
| `sons/embarcar.ogg` | `sfx_shieldUp.ogg` | Space Shooter Redux (Bonus) | nenhuma |
| `sons/derrota.ogg` | `sfx_lose.ogg` | Space Shooter Redux (Bonus) | nenhuma |
| `sons/colisao.ogg` | `explosionCrunch_000.ogg` | Sci-Fi Sounds | nenhuma |
| `sons/vitoria.ogg` | `jingles_NES00.ogg` | Music Jingles (8-Bit) | nenhuma |

Páginas dos pacotes:

- Space Shooter Remastered (antes chamado Space Shooter Redux; o `License.txt` do pacote diz "Space Shooter (Remastered, plus fonts and sounds)"): https://kenney.nl/assets/space-shooter-remastered
- Interface Sounds: https://kenney.nl/assets/interface-sounds
- Sci-Fi Sounds: https://kenney.nl/assets/sci-fi-sounds
- Music Jingles: https://kenney.nl/assets/music-jingles

## Feitos pela equipe (gerados por código em `tools/GeradorDeAssets.java`)

| Arquivo | Como é feito |
|---|---|
| `imagens/terreno.png` | solo marciano com grãos sorteados (semente fixa) e uma cratera |
| `imagens/base.png` | plataforma L com luzes girando (4 quadros) |
| `imagens/passageiro_professor.png` | boneco com terno, gravata, óculos e capelo |
| `imagens/passageiro_engenheiro.png` | boneco com colete refletivo e capacete de obra |
| `imagens/passageiro_astronauta.png` | boneco com traje branco e capacete com visor |
| `imagens/desconhecido.png` | quadrado com "?" (símbolo que a interface não conhece) |
| `imagens/explosao.png` | bola de fogo com estilhaços (6 quadros) |
| `imagens/faiscas.png` | faíscas da entrega (5 quadros) |
| `imagens/icone_vaga_ocupada.png`, `imagens/icone_vaga_livre.png` | capacete preenchido e contorno tracejado |
| `sons/musica.wav` | 8 compassos em lá menor (Am, F, C, G), onda quadrada + triangular + ruído, 22050 Hz mono |
