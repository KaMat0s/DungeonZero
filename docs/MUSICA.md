# Trilha sonora e música adaptativa (1.2.0)

## Origem e licença

**Toda a música é original e gerada pelo próprio jogo.** Não há arquivos de áudio no projeto, nem amostras,
bibliotecas de som ou serviços externos: cada trilha é composta e sintetizada em tempo real pelo código em
`src/main/java/dungeonzero/audio` (sequenciador + sintetizador simples). A licença é a mesma do código do jogo.

**O que não foi feito:** ninguém ouviu as trilhas neste ambiente (não há saída de som). A qualidade musical **não foi
validada de ouvido**. Foram verificados por medição: duração, estrutura, ausência de saturação e de valores inválidos,
diferença entre camadas e custo de processamento (testes MU01–MU09 e a ferramenta de prévias). Se o resultado
sonoro não agradar, os parâmetros de cada trilha ficam num lugar só (`BiomeMusicProfile`).

## Trilhas

| Trilha | Onde toca | Andamento | Escala | Duração da composição | Identidade |
|---|---|---|---|---|---|
| Tema de Dungeon Zero | menu | 70 | menor | 2 min 45 s | cordas graves, sino arcano, percussão discreta |
| Criptas do Esquecimento | andares 1–5 | 72 | menor | 6 min 13 s | percussão discreta, cordas graves, vento grave |
| Cavernas da Corrupção | andares 6–20 | 78 | dórica | 5 min 45 s | cristais (sinos agudos), pulsos suaves, textura atmosférica |
| Fundição das Frequências | andares 21–30 | 92 | frígia | 4 min 52 s | percussão metálica (bigorna), cordas graves, pulsos rítmicos, vapor, sino FM |
| Santuário do Abismo | Santuário | 66 | maior | 3 min 53 s | calma, sem percussão |
| Guardião das Criptas | chefe do 5 | 112 | menor harmônica | 2 min 51 s | percussão de guerra |
| Coração das Cavernas | chefes 10, 15, 20 | 116 | menor harmônica | 2 min 46 s | guerra + cristais |
| Varkos, Mestre das Prensas | chefe do 25 | 104 | frígia | 3 min 5 s | marcha de prensas, metais graves |
| Axioma, o Motor de Mil Ecos | chefe do 30 | 126 | menor harmônica | 2 min 32 s | pulsos rápidos, sinos FM, harmonia instável |
| Vitória / Derrota | fim da partida | 84 / 60 | maior / menor | 17 s / 16 s | vinhetas (não repetem) |

As trilhas das regiões seguem um plano longo com seções diferentes (introdução, A, B, ponte, A', C, respiro, A'',
clímax e final), com progressões de acordes próprias por seção e o motivo da trilha variado (original, invertido,
aumentado, fragmentado ou ausente). Não é um laço curto: a composição só recomeça depois de 4–6 minutos.

## Música adaptativa

Estados (`MusicState`): menu, exploração, combate, combate intenso, área segura, miniboss, chefe, transição de fase,
vitória e derrota. O jogo informa o estado a cada quadro (`GameManager.updateMusic`):

| Situação no jogo | Estado | Trilha |
|---|---|---|
| Menu | MENU | Tema de Dungeon Zero |
| Sala aberta ou limpa | EXPLORATION | trilha da região |
| Sala trancada com inimigos | COMBAT | a mesma trilha, com mais camadas |
| ≥ 6 inimigos, elite presente ou vida < 35% | INTENSE | a mesma trilha, todas as camadas |
| Santuário | SAFE | Santuário do Abismo |
| Arena de chefe | MINIBOSS / BOSS | tema do chefe (Varkos e Axioma têm temas próprios) |
| Troca de fase do chefe | BOSS_PHASE (≈ 6 s) | o tema do chefe com a camada de fase |
| Vitória / Game Over | VICTORY / DEFEAT | vinhetas |

Cada trilha tem cinco camadas sincronizadas (base: baixo, cordas e textura; pulso; percussão; tema; reforço de
fase). Exploração e combate **não reiniciam** a música: só os ganhos das camadas mudam (0,8 s de transição). Ao trocar
de trilha há um *crossfade* de 2 s. Volume da música e dos efeitos são independentes e ficam gravados nas opções.

## Arquitetura

| Classe | Papel |
|---|---|
| `MusicState` | estados pedidos pelo jogo |
| `BiomeMusicProfile` | parâmetros de cada trilha (andamento, escala, progressões, seções, timbres, percussão) |
| `MusicTrack` | sequenciador por semicolcheias + vozes pré-alocadas (sem alocação durante a síntese) |
| `AudioMixer` | trilha atual + anterior (crossfade), ganhos por camada suavizados, volume com curva quadrática, limitador suave |
| `MusicManager` | escolhe trilha e camadas pelo estado; uma única linha de áudio (daemon) escreve na saída |
| `SoundEffectManager` | fachada dos efeitos sonoros (já existentes, sintetizados) com volume próprio |

**Sem bloquear o jogo:** `MusicManager.update` só troca alvos. Quem escreve na saída é uma única linha de áudio
(não há linha por efeito, inimigo ou animação). Sem saída de áudio (servidor, testes, placa ausente) nada é aberto e o
jogo segue normalmente. Funciona dentro do JAR (nada é lido do disco).

**Custo medido** (contêiner Linux, 2 vCPUs, sem saída de som): sintetizar 75 s de cada trilha levou 0,5–0,8 s,
ou seja **0,5–1,0% do tempo real** de um núcleo (ferramenta `MusicPreview`).

## Prévias

`java -cp DungeonZero.jar dungeonzero.audio.MusicPreview <pasta> [segundos]` grava um WAV por trilha (síntese do
próprio jogo) e mostra o custo. As prévias não são distribuídas com o jogo.
