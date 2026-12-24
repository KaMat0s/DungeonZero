# Relatório de aceite — Dungeon Zero 1.4.0 "Refinamento do Abismo"

Ambiente de trabalho: Linux x86-64, OpenJDK 21 (`--release 17`), **sem tela e sem saída de áudio**; o Windows só é
exercitado pelo workflow do GitHub Actions. Nenhum número deste relatório foi estimado: cada um vem de um teste, de
uma simulação com seed ou de uma medição, com o arquivo de origem indicado. O que não pôde ser verificado está
marcado como tal.

Classificação usada em todo o relatório:
**Implementado** (código pronto) · **Validado automaticamente** (teste ou simulação passou aqui) · **Validado em
ambiente real** (Windows, tela, som, controle físico ou pessoas) · **Parcialmente implementado** · **Pendente**.

## 1. Resumo executivo

A 1.4 não acrescenta conteúdo novo de campanha (30 andares, 3 biomas, 14 categorias, nenhuma história). Ela corrige,
mede e refina:

- **Salvamento**: escrita durável, reserva protegida, nova tentativa com aviso, checkpoint síncrono na troca de andar,
  gravação depois de qualquer mudança consolidada, regra do "golpe derradeiro" e auxílio da forja contra travamento
  num andar — tudo com testes de regressão.
- **Combate medido por uma arena de armas** (mesma seed, mesmo ponto de partida, só a arma muda): a besta passou de
  índice 32 (31,5% de mortes) para 104 (6,8%), a dispersão entre categorias caiu de 32–182 para 86–127, adagas e
  besta ganharam mecânicas (flanco, coronhada, mira travada) em vez de dano bruto, os chefes foram revisados (o Keeper agora dura o
  dobro e derrota o bot às vezes).
- **Visual**: herói quadro a quadro com o impacto no exato momento do dano, inimigos das Criptas e o Keeper animados
  por estado, folha das 14 categorias, cenário com arte por bioma.
- **Áudio**: síntese em 44,1 kHz estéreo, motivo do Dungeon Zero, ambiente separado, mixer com prioridade e limitador.
- **Controle XInput** e **acessibilidade** (tamanho do texto, legendas de sons, ambiente).
- **Desempenho**: o pico do Axioma da 1.3 foi investigado; todos os picos medidos eram pausas do coletor de lixo e
  duas causas foram corrigidas (imagem da sala recriada a cada porta; heap inicial pequena demais para as folhas de
  animação). Quadros acima de 33 ms nas medições: 7 → 1.
- **684 testes** aprovados (647 + 37), sem ciclos entre pacotes; JAR gerado e aberto no teste de fumaça.

O que continua pendente de validação real: controle físico, escuta do áudio, animações vistas em movimento numa
tela, desempenho no Windows e playtest com pessoas (roteiro e planilha entregues).

## 2. Problemas encontrados

| # | Problema | Onde | Como foi achado |
|---|---|---|---|
| P1 | Salvamento sem `fsync`: uma queda de energia logo depois da troca podia deixar o arquivo vazio | `RunSave.write` | auditoria |
| P2 | Um principal danificado era copiado por cima da reserva boa | `RunSave.write` | auditoria + SS01 |
| P3 | Quarentena do `checkpoint.properties` recebia o nome do salvamento da partida | `RunSave.quarantine` | auditoria + SS02 |
| P4 | Gravação que falhava era descartada (sem nova tentativa) | `SaveWriter` | auditoria + SS03 |
| P5 | Checkpoint do andar novo era assíncrono: fechar na transição podia deixar o salvo à frente do checkpoint | `GameManager.recordCheckpoint` | auditoria + SS04 |
| P6 | Sem gravação depois de forja paga com crédito, fusão, equipar/desequipar, poção, descarte, nível, técnica | `GameManager` | auditoria + SS05 |
| P7 | Chefe e herói no mesmo quadro: o último chefe dava vitória com o herói morto; os outros, recompensa e derrota juntas | `updatePlaying` | auditoria + SS06 |
| P8 | Contador de sons tocados contava antes de a saída abrir | `SoundSystem` | auditoria |
| P9 | **Golpe saía para a direção do quadro anterior** quando o jogador apertava direção e golpe juntos (70% dos virotes do bot saíam sem alvo) | `PlayerController` | arena de armas (contagem de virotes) |
| P10 | Mira da besta apontava para onde o inimigo estava, não para onde ia estar | `WeaponAbilitySystem.aim` | arena |
| P11 | Besta sem defesa de perto; adagas sem armas acima de incomum; besta só a partir do andar 9 | catálogo e combate | arena + experimento por categoria da 1.3 |
| P12 | Manoplas e sabres dominavam (índice 182 e 160); machados, manguais e lanças abaixo | catálogo | arena |
| P13 | Espadas lendárias abaixo das raras | catálogo | laboratório e arena |
| P14 | Keeper morria em 11 s (mediana) e nunca derrotava o bot; Mantenedor e Varkos curtos | chefes | arena |
| P15 | Avisos de Ressonância no centro da tela | `ResonanceHUD` | revisão contra a especificação |
| P16 | Comuns sem caminho no fim da campanha (Recompensas desfavoráveis: 0%, andar médio 17,7) | forja | BalanceBot |
| P17 | Folha de poses da 1.3 com 12 das 14 categorias | documentação | revisão |
| P18 | Controle desconectado no meio de uma ação deixaria a ação "segurada" | `GameManager.update` | revisão do código do controle |
| P19 | Besta sem como recuar atirando: andar virava o herói, então afastar-se de quem avança significava parar de mirar (experimento por categoria: 1/20 vitórias mesmo depois de P9–P11) | `PlayerController` | experimento por categoria + depuração do bot |
| P20 | "Como jogar" dizia que Malakar (andar 20) é o chefe final; desde a 1.2 é Axioma (30) | `HowToPlayScreen` | captura da tela |
| P21 | Imagem nova da sala (2,3 MB) a cada porta: objeto "humongous" para o G1, coletas de ~25 ms na troca de sala | `WorldRenderer.buildRoomImage` | Flight Recorder + registro do coletor |
| P22 | Memória ocupada acima do limiar de marcação do G1 (folhas de animação inteiras, ~190 MB): ciclos de marcação emendados, pausas "Remark" no meio do jogo | JVM empacotada | registro do coletor |

Também investigado e **descartado como bug do jogo**: os "tempos esgotados" do bot na 1.3 — o chefe do andar 15 com
a espada inicial sem forja (dano baixo para 180 s) e o bot fugindo sem poções com metade da vida; nenhuma sala
travada (posições e inimigos registrados com `-Dbot.debug=2`).

## 3. Correções realizadas

Ver `docs/ALTERACOES.md` (por marco). Cada problema acima tem teste de regressão: P1–P7 em `SaveSafetyTest`
(SS01–SS08), P9–P11 em `Refinement14Test` (RF14-01–RF14-12), P19 em `AimLock14Test` (AL01–AL02), P14 em `KeeperDesignTest`/`RefinementTest`, P15 e
P18 em `Access14Test`, P16 em `ForgeTest`, ataques e defesas em `Refinement14Test` RF14-12.

| Funcionalidade | Classificação |
|---|---|
| Salvamento durável, reserva protegida, quarentena, nova tentativa e aviso | Validado automaticamente |
| Checkpoint síncrono, gravação por mudança consolidada, golpe derradeiro | Validado automaticamente |
| Auxílio da forja (uma vez por andar, não na Clássica, persistido) | Validado automaticamente |
| Relatório de erros (`erros.log`) | Validado automaticamente |
| Salvamento no Windows real (fechar à força, atualizar a versão) | Pendente (o workflow D12 verifica salvar/continuar no Windows) |

## 4. Arquivos modificados e criados

**Criados (código):** `core/ErrorReport`, `dungeon/BiomeDecor`, `systems/SfxMixer`, `systems/SoundCaptions`,
`systems/gamepad/Gamepads`, `systems/gamepad/XInputBackend`, `ui/ControlPrompts`, `ui/HeroFrames`.
**Criados (testes e ferramentas):** `SaveSafetyTest`, `Refinement14Test`, `Access14Test`, `Music14Test`,
`ErrorReportTest`, `AimLock14Test`, `WeaponLab`, `WeaponArena`. **Criados (arte):** `tools/art/hero_anim.py`, `crypt_anim.py`,
`decor_14.py`, `arsenal_14.py`; 39 quadros do herói (`assets/hero`), 4 folhas das Criptas
(`assets/enemies/crypts/anim`), 29 peças de cenário (`assets/environment/decor14`), 3 ícones de armas.
**Criados (documentos):** este relatório, `AUDIO-LICENCAS.md`, `PLAYTEST-1.4.md`, `playtest-1.4-avaliacao.csv`,
`packaging/LICENCAS-TERCEIROS.txt`, CSVs de balanceamento da 1.4 e as imagens/GIFs listados na seção 9.

**Modificados (principais):** `RunSave`, `SaveWriter`, `CheckpointManager`, `GameManager`, `PlayerController`,
`CombatSystem`, `WeaponAbilitySystem`, `WeaponEffectRules`, `BuildTuning`, `Player`, `Enemy`, `DungeonKeeper`,
`DungeonKeeperAI`, `AIController`, `AISystem`, `ItemCatalog`, `ComboSystem`, `WeaponCategory`, `WeaponAbility`,
`WeaponEffect`, `Weapon`, `ShopConfig`, `FungalKeeper`, `Varkos`, `Axioma`, `MusicTrack`, `AudioMixer`,
`MusicManager`, `MusicPreview`, `SoundSystem`, `MessageSystem`, `GameOptions`, `OptionsStore`, `InputHandler`,
`MenuController`, `ResonanceHUD`, `HUD`, `HowToPlayScreen`, `WorldRenderer`, `AssetManager`, `AnimationLibrary`, `pom.xml`, scripts
de empacotamento e o `.iss`. Ajustes de testes antigos e a justificativa de cada um: `docs/TESTES.md`.

## 5. Balanceamento anterior e atual

Duas medições, com as mesmas seeds da 1.3:

**BalanceBot, 9 perfis × 60 seeds (1001–1060), 30 andares** — `docs/BALANCEAMENTO.md`:

| Perfil | Clássica 1.3 | Clássica 1.4 | Andar médio 1.3 → 1.4 | Checkpoints 1.4: limpas / após retomada (1.3) |
|---|---:|---:|---|---|
| Espada inicial sem forja | 0% | 0% | 13,1 → 12,6 | 0% / 0% (0% / 0%) |
| Espada inicial com forja | 2% | 2% | 18,0 → 21,8 | 2% / 42% (2% / 3%) |
| Evolução equilibrada | 72% | 78% | 27,3 → 28,0 | 78% / 17% (77% / 17%) |
| Build ofensiva | 52% | 48% | 23,5 → 22,3 | 47% / 43% (52% / 40%) |
| Build defensiva | 75% | 75% | 27,8 → 28,2 | 77% / 22% (73% / 18%) |
| Build de mobilidade | 53% | 62% | 23,7 → 25,5 | 65% / 27% (50% / 38%) |
| Ressonâncias intencionais | 53% | 57% | 25,4 → 24,3 | 57% / 35% (55% / 30%) |
| Recompensas desfavoráveis | 0% | 0% | 18,8 → 20,4 | 0% / 37% (0% / 5%) |
| Raridade elevada | 98% | 98% | 30,0 → 29,9 | 98% / 2% (98% / 2%) |

Vitórias limpas e conclusões depois de retomadas nunca são somadas. As duas rodadas foram feitas antes da mira
travada da besta, que só muda partidas com besta (10 de 12.772 salas na Clássica); as demais categorias dão resultado
idêntico byte a byte com a versão final (verificado).

**Leitura:** a correção da direção do golpe (P9) vale para todas as armas e para qualquer jogador, então parte do
ganho do perfil equilibrado é o jogo deixando de atrapalhar — o bot da 1.3 errava golpes que uma pessoa não erraria.
A forja por raridade (P16) abriu o caminho das comuns (Espada inicial com forja e Recompensas desfavoráveis chegam
bem mais fundo) sem dar vitória fácil. **A raridade elevada continua vencendo quase sempre**: o perfil recebe o
melhor item de cada raridade em todo andar (sorte perfeita); a 1.4 aproximou as comuns pela forja e cortou a forja
das épicas e lendárias, mas não enfraqueceu os achados raros — decisão de design registrada como limitação.

## 6. Resultados por categoria de arma

**Arena de armas** (`WeaponArena`; 16 seeds × 12 andares × todas as armas liberadas no andar; o bot equilibrado
joga até o começo do andar, grava, e cada arma recomeça do mesmo ponto com o mesmo nível de forja). Índice: 100 =
mediana do andar, combinando dano recebido (60%) e tempo de combate (40%), zerado nas mortes. Dados:
`docs/balanceamento-1.4.0-arena-antes.csv` e `-depois.csv`.

| Categoria | Índice antes | Índice depois | Mortes antes | Mortes depois | Dano recebido (× mediana) antes → depois |
|---|---:|---:|---:|---:|---|
| Manoplas | 182 | 127 | 0,4% | 1,8% | 0,55 → 0,83 |
| Lâminas duplas | 116 | 115 | 1,7% | 0,3% | 0,95 → 1,00 |
| Sabre | 160 | 115 | 0,0% | 1,0% | 0,64 → 0,84 |
| Rapier | 116 | 114 | 2,6% | 1,0% | 0,89 → 0,90 |
| Adaga | 123 | 114 | 0,5% | 1,7% | 0,87 → 0,96 |
| Alabarda | 113 | 105 | 1,3% | 1,3% | 0,93 → 0,98 |
| Besta | 32 | 104 | 31,5% | 6,8% | 2,61 → 1,07 |
| Espadão | 108 | 101 | 0,5% | 1,0% | 0,94 → 0,99 |
| Foice | 96 | 96 | 0,7% | 1,0% | 1,06 → 1,05 |
| Martelo | 103 | 95 | 1,8% | 1,6% | 0,97 → 1,06 |
| Espada | 99 | 95 | 1,3% | 1,1% | 1,02 → 1,13 |
| Machado | 80 | 91 | 3,4% | 2,2% | 1,29 → 1,13 |
| Lança | 87 | 91 | 3,4% | 2,1% | 1,26 → 1,26 |
| Mangual | 85 | 86 | 0,9% | 2,2% | 1,22 → 1,19 |

Dispersão **32–182 → 86–127**. Só as manoplas ficam acima de 115 na arena (no experimento por categoria ficam no
meio, 75%). Antes = 1.4 antes dos ajustes numéricos; depois = versão final.

O que mudou para cada categoria e por quê está em `docs/BALANCEAMENTO.md`. Destaques:

- **Besta** — causa no jogo, não só no bot: direção do golpe (P9), mira sem previsão (P10), nenhuma defesa de perto e
  categoria inexistente antes do andar 9. Correções medidas uma a uma (acerto dos virotes 30% → ~60%; luta contra o
  Cavaleiro de 95–145 s para 35–60 s). Faltava **recuar atirando**: andar virava o herói (P19). Com a mira
  travada (segurar o golpe), o acerto foi a 69–71%, o índice a 104 e o experimento por categoria de 5% para 60%.
  Continua a arma com mais mortes na arena (6,8%) — a mais exigente.
- **Adagas** — sem dano bruto: flanco +25%, esquiva 15% mais rápida, corte pelo flanco (rara) e crítico depois da
  esquiva (épica). No experimento da 1.3 a adaga ficava presa a uma arma incomum o jogo inteiro (10% de vitórias).
- **Experimento por categoria** (perfil equilibrado forçado a uma categoria, 20 seeds), mesmo método da 1.3:

| Categoria | Vitórias 1.3 | Vitórias 1.4 | Intervalo 95% (1.4) | Andar médio 1.3 → 1.4 | Axioma (mediana) |
|---|---:|---:|---|---|---:|
| Martelo | 95% | 100% | 84–100% | 29,7 → 30,0 | 70 s |
| Foice | 95% | 100% | 84–100% | 30,0 → 30,0 | 82 s |
| Espadão | 90% | 95% | 76–99% | 29,4 → 29,4 | 70 s |
| Lâminas duplas | 95% | 95% | 76–99% | 29,4 → 29,9 | 37 s |
| Espada | 95% | 85% | 64–95% | 29,4 → 28,4 | 54 s |
| Lança | 45% | 85% | 64–95% | 23,0 → 28,2 | 40 s |
| Adaga | 10% | 75% | 53–89% | 22,8 → 28,2 | 51 s |
| Manoplas | 100% | 75% | 53–89% | 30,0 → 28,1 | 55 s |
| Machado | 45% | 70% | 48–85% | 25,6 → 26,4 | 69 s |
| Alabarda | 75% | 70% | 48–85% | 27,4 → 27,1 | 41 s |
| Mangual | 55% | 70% | 48–85% | 24,4 → 27,3 | 68 s |
| Rapier | 55% | 65% | 43–82% | 24,6 → 25,9 | 47 s |
| Sabre | 95% | 60% | 39–78% | 29,8 → 28,9 | 82 s |
| Besta | 0% | 60% | 39–78% | 10,4 → 25,4 | 57 s |

Faixa **0–100% na 1.3 → 60–100% na 1.4**; com 20 partidas o intervalo é largo (coluna de 95%).

## 7. Revisão dos seis chefes

Arena (mesmos pontos de partida, todas as armas liberadas no andar; luta = tempo até o chefe cair nas vitórias):

| Andar | Chefe | Luta (mediana) antes | depois | Faixa depois | Dano do chefe (× vida) antes → depois | Mortes no andar antes → depois |
|---:|---|---:|---:|---|---|---|
| 5 | Dungeon Keeper | 11,3 s | 23,2 s | 12–77 s | 0,55 → 1,00 | 0,0% → 0,0% |
| 10 | Cavaleiro Profanado | 36,4 s | 35,7 s | 17–82 s | 0,93 → 0,71 | 4,2% → 0,5% |
| 15 | Mantenedor Fúngico | 33,8 s | 47,3 s | 11–132 s | 0,32 → 0,35 | 0,7% → 0,0% |
| 20 | Malakar | 47,8 s | 47,8 s | 23–124 s | 0,97 → 0,98 | 8,3% → 4,9% |
| 25 | Varkos | 22,8 s | 32,9 s | 15–69 s | 0,82 → 1,07 | 2,7% → 1,1% |
| 30 | Axioma | 52,6 s | 61,8 s | 27–125 s | 0,93 → 1,02 | 7,5% → 3,2% |

- **Dungeon Keeper (5):** 520 → 860 de vida; brecha só depois de golpe pesado, onda ou réplica (0,9 s, ×1,15; antes
  1,1 s depois de qualquer golpe, ×1,25); estacas de osso já na fase 1 (3 no anel; a fúria continua com 5). A luta
  dobrou e o dano recebido também; o bot passou a perder para ele em algumas seeds (seção 5).
- **Cavaleiro Profanado (10)** e **Malakar (20):** dentro da faixa (36–48 s); não mudaram.
- **Mantenedor Fúngico (15):** era a luta mais fácil da campanha (dano de 0,32 da vida, o menor entre os chefes);
  1000 → 1500 de vida.
- **Varkos (25):** 23 s de mediana; 2300 → 3300.
- **Axioma (30):** 4600 → 5400 — **a luta mais longa** (62 s de mediana, até 125 s), com três fases e ecos;
  o andar 20 (Malakar) segue sendo o que mais derruba o bot na arena (4,9% contra 3,2%).
- A tabela acima já é da versão final (com os três ajustes): Mantenedor 34 → 47 s, Varkos 23 → 33 s, Axioma
  53 → 62 s.

## 8. Comparações visuais antes e depois

| Antes (1.3) | Depois (1.4) |
|---|---|
| `docs/poses-armas-1.3.png` — 12 categorias, poses procedurais | `docs/poses-armas-1.4.png` — **14 categorias**, quadro de estado anotado (preparo / impacto (dano) / recuperação) |
| herói: 3 quadros de caminhada por direção + deformação | `docs/heroi-estados-1.4.png` — 13 quadros de estado por direção |
| Criptas: 2 quadros (respiração) | `docs/animacoes-criptas-1.4.gif`, `docs/folha-keeper-1.4.png` — 14 clipes por espécie |
| `docs/opcoes-1.3.png` (15 opções) | `docs/opcoes-1.4.png` (18 opções: ambiente, tamanho do texto, legendas) |
| aviso de Ressonância no centro da tela | `docs/hud-ressonancia-1.4.png` — aviso junto do painel, com símbolos e o que falta para cada combinação |
| salas com o mesmo pilar em todo bioma | `docs/cenario-biomas-1.4.png` (andares 2, 8, 23 e a arena do 5) e `docs/cenario-pecas-1.4.png` |

Capturas feitas com o renderizador real do jogo numa tela virtual (Xvfb). **Não foram vistas numa tela real em
movimento.**

## 9. Spritesheets e GIFs demonstrativos

`docs/animacoes-heroi-1.4.gif` (ataque leve, pesado, esquiva, bloqueio, dano, poção, ressonância, morte),
`docs/animacoes-armas-1.4.gif` (as 14 categorias lado a lado, quadro a quadro do jogo), `docs/poses-armas-1.4.png`,
`docs/heroi-estados-1.4.png`, `docs/animacoes-criptas-1.4.gif`, `docs/folha-keeper-1.4.png`; as folhas em
`src/main/resources/assets/hero` e `assets/enemies/crypts/anim`.

| Funcionalidade | Classificação |
|---|---|
| Herói: preparação/impacto/recuperação sincronizados com a janela de dano | Validado automaticamente (o quadro vem do próprio estado do golpe; capturas) |
| Herói: esquiva, bloqueio, dano, poção, ressonância, morte | Implementado (capturas); visto em movimento: pendente |
| 14 categorias com identidade visual | Implementado (folha e GIF) |
| Inimigos das Criptas e Keeper por estado | Implementado (folhas, GIF) |
| Inimigos das Cavernas e da Fundição | já tinham folhas por estado (1.1/1.2); não redesenhados nesta versão — Parcialmente |
| Cenário dos três biomas (arte dos obstáculos, decoração plana, arenas) | Implementado; geometria dos layouts não mudou — Parcialmente |
| Mercadores: animação ociosa | já existente (1.0/0.6); não revisada — Pendente |

## 10. Prévia das trilhas e efeitos sonoros

Entregue junto com este relatório: 11 trilhas de 120 s (as curtas, inteiras) em 44,1 kHz estéreo, convertidas para
OGG Vorbis só para reduzir o tamanho, e os 21 efeitos em WAV, todos gravados pelo próprio jogo
(`MusicPreview`). Síntese entre 1,1% e 2,2% do tempo real; picos entre 0,37 e 0,90 (nada satura). Autoria e licença:
`docs/AUDIO-LICENCAS.md`.

| Funcionalidade | Classificação |
|---|---|
| 44,1 kHz estéreo (síntese, não reamostragem), panorama, reverberação | Validado automaticamente (MU14-01, AC03) |
| Motivo do Dungeon Zero em todas as trilhas | Validado automaticamente (MU14-02) |
| Volumes geral/música/efeitos/ambiente; limitador; prioridade dos avisos | Validado automaticamente (MU14-03, AC01, AC02) |
| Variação dos golpes | Implementado |
| Qualidade percebida | **Pendente** (o áudio não foi ouvido neste ambiente) |

## 11. Testes automatizados executados

**684 testes, 684 aprovados, 0 falhas** (647 da 1.3 + 37 novos), verificação de ciclos sem ciclos, JAR com teste de
fumaça aprovado (`--smoke-test=5`: laço ativo a 60 quadros/s, 4 ícones, estado MENU). Lista e justificativas:
`docs/TESTES.md`. O `mvn verify` completo roda no GitHub Actions (Windows).

## 12. Resultados de desempenho

Linux, 2 vCPUs, renderização por software em tela virtual; sementes 1003 e 1005, andares 2–30 (detalhes e as três
configurações em `docs/DESEMPENHO.md`). **Nada medido no Windows; nenhuma afirmação de 60 FPS.**

| Configuração final (B) | Média | p95 | p99 | Máximo | Quadros > 33 ms |
|---|---|---|---|---|---|
| 14 andares medidos (≈ 70 mil quadros) | 3,9–5,1 ms | 4,3–6,6 ms | 5,2–12,7 ms | 10,4–47,4 ms | 1 |
| Só Axioma (andar 30) | 5,0–5,1 ms | 6,5–6,6 ms | 12,2–12,7 ms | 25,4–31,7 ms | 0 |

- **Pico de 51,8 ms do Axioma (1.3):** não se repetiu com a mesma semente e opção (25,6 ms). Todos os picos medidos
  na 1.4 coincidiram com pausas do coletor de lixo; duas causas foram achadas e tratadas: **imagem nova da sala a
  cada porta** (objeto "humongous" que disparava coletas de ~25 ms na troca de sala — agora reaproveitada) e
  **memória ocupada acima do limiar de marcação** por causa das folhas de animação inteiras (versão empacotada com
  `-Xms768m`). Quadros acima de 33 ms: 7 → 4 → 1 nas três configurações.
- Sobra um quadro de 47,4 ms (uma pausa "Young" de 37,9 ms). Uma rodada por configuração: indicativo, não prova.

| Funcionalidade | Classificação |
|---|---|
| Medição com média, percentis, máximo, pausas do coletor e condições | Validado automaticamente (Linux/Xvfb) |
| Correção da imagem da sala e opção de heap | Implementado e medido (Linux) |
| Desempenho no Windows e em tela real | **Pendente** |

## 13. Validação do suporte a controle

| Item | Classificação |
|---|---|
| Leitura XInput (xinput1_4 → xinput9_1_0 → xinput1_3) pela JNA 5.14.0 | Implementado |
| Conversão de botões, gatilhos e eixos | Validado automaticamente (AC06) |
| Fora do Windows / sem JNA: só teclado, sem erro | Validado automaticamente (AC07) |
| Conexão a quente; ao desligar nada fica segurado; aviso na tela | Implementado (lógica revisada; sem hardware) |
| Dicas com os botões do controle | Validado automaticamente (AC08) |
| Zona morta radial, gatilho, histerese, mapeamento de todas as ações de jogo e dos menus | Validado automaticamente (1.3: ST08–ST10) |
| Troca de botões do controle | **Pendente** (só a troca de teclas existe) |
| **Controle físico no Windows** | **Pendente de validação real** — nenhum controle foi conectado neste ambiente |
| Biblioteca compatível com distribuição comercial | JNA sob Apache 2.0; licença incluída no pacote |

## 14. Limitações restantes

- Controle, som, animações em movimento e desempenho no Windows **não validados em ambiente real**.
- Balanceamento medido por bot e arena, sem pessoas. As manoplas seguem acima da faixa na arena (127); a besta tem
  a maior taxa de mortes (6,8%); a raridade elevada continua vencendo quase sempre (seção 5).
- Cenário: arte e decoração novas; os moldes das salas (geometria) são os mesmos da 1.3.
- Animações: herói e Criptas novos; Cavernas e Fundição mantêm as folhas de 1.1/1.2; chefes das Cavernas mantêm os
  recortes animados da 1.1; mercadores mantêm os gestos da 0.6.
- Sem troca de botões do controle; sem ícones gráficos de botões (as dicas usam o nome do botão: A, B, X, Y, LB...).
- Tutoriais contextuais e menu inicial mantidos (o menu aprovado não foi alterado); a revisão de texto dos
  tutoriais para o controle é automática (troca de nomes), não reescrita.

## 15. Trabalhos que dependem de avaliação humana

Playtest com iniciantes, intermediários e experientes (`docs/PLAYTEST-1.4.md`, planilha
`docs/playtest-1.4-avaliacao.csv`): sensação de impacto, clareza da HUD, leitura dos ataques, variedade das armas,
qualidade dos chefes, qualidade sonora, checkpoints, vontade de continuar. Também: escutar as trilhas, ver as
animações em movimento, ligar um controle Xbox e medir o desempenho num Windows real. **Nenhum desses foi feito.**

## 16. Links dos artefatos gerados pelo GitHub Actions

**Pendente.** O código da 1.4.0 ainda não foi enviado ao GitHub (o envio depende de autorização). Depois do envio,
o workflow `windows-release.yml` compila e testa no Windows (`mvn verify`), gera `DungeonZero-Setup.exe`,
`DungeonZero-Windows-x64-Portable.zip` e `DungeonZero.jar` e publica os três como artefatos da execução. Nenhuma
Release definitiva será publicada sem autorização. Até lá, nenhum executável da 1.4 existe — o único pacote gerado
é o JAR deste ambiente (teste de fumaça aprovado no Linux).

## 17. Checklist de qualidade comercial

| Critério de aceite | Situação |
|---|---|
| Os 30 andares continuam funcionando | ✅ validado automaticamente (testes de geração, checkpoints em todos os andares, BalanceBot até o 30) |
| Nenhum andar adicional | ✅ |
| Nenhum bioma novo | ✅ |
| Nenhum sistema narrativo | ✅ |
| Checkpoints confiáveis em todos os andares | ✅ validado automaticamente (CP01–CP19, SS01–SS08) |
| Sem duplicação de recursos | ✅ validado automaticamente (retomada sem duplicar; auxílio uma vez por andar) |
| 14 categorias revisadas | ✅ arena, laboratório e experimento por categoria; ajustes em 11 categorias |
| Besta e adagas viáveis | ✅ no bot (besta 60%, adaga 75% no experimento; arena 104 e 114); validação humana pendente |
| Raridade elevada não trivializa | ⚠️ parcial — comuns ganharam caminho; o perfil de sorte perfeita ainda vence 98–100% |
| Seis chefes revisados | ✅ medidos; 4 ajustados |
| Animações de todos os inimigos refinadas | ⚠️ parcial — Criptas e Keeper novos; Cavernas e Fundição com as folhas anteriores |
| Três biomas com melhorias ambientais | ✅ arte e decoração; ⚠️ geometria igual |
| HUD não prejudica a visibilidade | ✅ avisos fora do centro; painéis somem sobre ataques anunciados (1.1) |
| Ressonâncias funcionais e equilibradas | ✅ testes (1.3 + 1.4); clareza nova no painel |
| Áudio com melhorias comprováveis | ✅ por medição; escuta pendente |
| Controle físico funciona ou está explicitamente pendente | ✅ explicitamente pendente de validação real |
| Testes automatizados aprovados | ✅ 684/684 |
| Desempenho medido e documentado | ✅ Linux/Xvfb (pico do Axioma investigado; 2 causas corrigidas); Windows pendente |
| Instalador, portátil e JAR gerados | JAR gerado aqui; instalador e portátil pelo GitHub Actions — pendente do envio ao GitHub |
| Limitações documentadas | ✅ seção 14 |
