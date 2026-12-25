# Relatório de aceite — Dungeon Zero 1.4.3 "Identidade visual, animações e refinamento de combate"

Três colunas em todo o relatório:

- **Implementado** — o código/arte está no jogo.
- **Testado automaticamente** — coberto por teste automático que roda no `mvn verify` (Linux aqui; Windows no workflow)
  ou por medição/captura feita com o renderizador real do jogo.
- **Validado por pessoas** — **nada** desta versão: nenhuma sessão de playtest foi feita. O roteiro está em
  `docs/PLAYTEST-1.4.3.md`.

Restrições respeitadas: nenhum andar além do 30, nenhum bioma, NPC ou história novos, nenhum sistema novo; nenhuma vida
ou dano de chefe aumentado; nenhum multiplicador de ressonância alterado; recursos visuais gerados localmente a partir da
arte original do projeto (sem serviços externos de IA, sem arte de outros jogos); nenhum teste removido.

## 1. Critérios de aceite (§13)

| Critério | Situação | Implementado | Testado automaticamente | Validado por pessoas |
|---|---|---|---|---|
| Direcionais restantes do Modelo D | **concluído com ressalva** | esquiva, queda, poção e ressonância em ↑↓←→, corrida de 6 quadros | HD01–HD04, DF01–DF02, HR01–HR03, `HeroModelD141Test`; captura no jogo (`docs/1.4.3/heroi-direcionais-1.4.3.gif`) | não |
| Inimigos revistos integrados e demonstrados | concluído | os 4 aprovados e depois os outros 14 | CB01, CB04; capturas no jogo dos 18 (`inimigos-cavernas/fundicao-1.4.3.gif`) | não |
| Seis chefes revistos | **parcial** | folhas, fase, vulnerabilidade, derrota, impacto e áreas | CB03, CB05, CK03, AR04; capturas no jogo dos 6 (`chefe-*-1.4.3.gif`) | não |
| Ataques sincronizados com efeitos e hitboxes | concluído | quadro do impacto = dano; golpe frontal; área do corpo desenhado | CB01–CB03, AN05 (existente); captura (número de dano no quadro do golpe) | não |
| Legibilidade nos 3 biomas | implementado | bordas de obstáculos, contorno de perigos, rastro/brilho de projéteis, tom das arenas | AR01–AR04; capturas `arenas-antes-depois-1.4.3.png` | não |
| Checkpoints funcionando | concluído | sem mudança de formato | CK01–CK03 + CP01–CP19, SV01–SV23 (existentes) | não |
| Ressonâncias investigadas e refinadas com evidência | **concluído com ressalva** | prioridade da esquiva precisa | RD01–RD04; 720 partidas simuladas (60 seeds × 4 perfis × 3 variantes) | não |
| Testes passando sem remoção injustificada | concluído | — | **775/775** (753 antigos + 22 novos); 10 testes antigos ajustados com motivo (`docs/TESTES.md`) | — |
| Pipeline do Windows com sucesso e executáveis baixáveis | concluído | — | execução 51701789596 verde (775/775 no Windows, D01–D14, medição de quadros); links na seção 9 | download e instalação por pessoas: não |

Ressalvas:
- **Herói:** as referências "Animações D — Parte 2A/2B" não vieram anexadas. As direcionais foram montadas a partir das
  vistas aprovadas do Modelo D (cortes das partes e poses), preservando cabelo, cachecol, capa, armadura com bronze,
  assimetria e proporções, mas não são desenho à mão; alguns quadros de queda de frente/de costas ficam "achatados".
  Precisam de avaliação visual de uma pessoa e da troca pelas referências quando chegarem.
- **Chefes:** a investida e a conjuração do Cavaleiro Profanado e a conjuração do Mantenedor Fúngico continuam com as
  poses fixas da 1.4.1 (`poseSpriteOverride`); o resto das lutas usa as folhas novas.
- **Ressonâncias:** a maestria aumenta muito o uso e o acerto das habilidades, mas no bot ainda não encurta as lutas
  nem aumenta as vitórias (seção 5).

## 2. O que mudou (resumo; lista completa em `docs/ALTERACOES.md`)

- **Inimigos (§2):** motor articulado `tools/art/enemy143.py` (18 criaturas). Estados: parado, andar, correr,
  preparação, ataque, recuperação, dano, atordoamento, postura, morte e especial. Peso por espécie. Golpe frontal
  (`Enemy.getStrikeArea`/`frontArea`), área atingível do corpo desenhado (`Enemy.getHurtBounds`), direção travada na
  preparação.
- **Herói (§3):** `tools/art/hero_rig143.py` + `hero_build.py`; `ui/HeroAnimator.java` (corrida 6 quadros, queda 4,
  poção/ressonância 3); queda antes da tela de derrota (`GameManager.DEATH_REVEAL_SECONDS`, `GameView.getDeathSeconds`,
  `GamePanel`).
- **Chefes (§4):** `tools/art/boss143.py`; folhas `boss_dknight`, `boss_fungal`, `boss_malakar` (novas), `crypt_keeper`,
  `fdy_varkos`, `fdy_axioma` (refeitas); `BossBehavior` toca a troca de fase; `Malakar.exposeCore` toca o núcleo
  exposto; `CombatEventHandler.bossImpact` e derrota proporcional.
- **Arenas (§5):** `ui/ArenaRenderer.java` (composição, luzes, tom, escuridão por chefe).
- **Legibilidade (§6):** `ui/WorldRenderer.java` (bordas, contorno de perigos, rastro e luzes de projéteis).
- **Ressonâncias (§7):** `combat/ResonanceSystem.java` (prioridade da esquiva precisa).
- **Interface e sensação (§8/§9):** `ui/HUD.java` (marcas de fase, vulnerabilidade), `CavernBoss.getThresholds`,
  crítico com pausa extra.
- **Medição (§11):** `core/GameLoop.FrameObserver`, `Game.startMeasured`, `DevDiagnostics --medir-fps` (só no JAR de
  desenvolvimento), passo novo no workflow.

## 3. Antes × depois

| O quê | Arquivo |
|---|---|
| Inimigos das Cavernas, 1.4.2 × 1.4.3 na mesma escala | `docs/1.4.3/inimigos-antes-depois-cavernas-1.4.3.png` |
| Inimigos da Fundição, 1.4.2 × 1.4.3 | `docs/1.4.3/inimigos-antes-depois-fundicao-1.4.3.png` |
| Herói: corrida, esquiva, queda, poção e ressonância, 1.4.2 × 1.4.3 | `docs/1.4.3/heroi-antes-depois-1.4.3.png` |
| Arenas e salas comuns, 1.4.2 × 1.4.3 | `docs/1.4.3/arenas-antes-depois-1.4.3.png` |

GIFs reais (renderizador do jogo, IA de verdade, 15 quadros por segundo, tela virtual):
`docs/1.4.3/inimigos-cavernas-1.4.3.gif`, `inimigos-fundicao-1.4.3.gif`, `chefe-keeper-1.4.3.gif`,
`chefe-cavaleiro-1.4.3.gif`, `chefe-mantenedor-1.4.3.gif`, `chefe-malakar-1.4.3.gif`, `chefe-varkos-1.4.3.gif`,
`chefe-axioma-1.4.3.gif`, `heroi-direcionais-1.4.3.gif`.

## 4. Testes

775 testes, 775 aprovados, 0 falhas no Linux (detalhes e ajustes em `docs/TESTES.md`). Nenhum ciclo entre pacotes.
No Windows (execução 51701789596): `Tests run: 775, Failures: 0, Errors: 0, Skipped: 0`.

## 5. Simulações (ressonâncias)

60 seeds por perfil e variante (seção 1.4.3 de `docs/BALANCEAMENTO.md`, CSVs `docs/balanceamento-1.4.3-*.csv`):

| | Antes | Depois |
|---|---|---|
| Véu Glacial (4 perfis, 240 partidas) | 69 | **128** |
| Colapso Titânico | 4.309 | 4.406 |
| Acertos de habilidade em chefes | 1.170 | 1.180 |
| Vitórias | 214/240 | 217/240 |

Maestria (mesmos atributos, só decisões de combate): acertos de habilidade em chefes 191 → 371 e dano das habilidades
4,8% → 6,2%, mas lutas de chefe com a mesma duração e 59 → 54 vitórias em 60. **Requisito "vantagem real da maestria":
parcial.**

## 6. Desempenho medido

- Linux (contêiner, software, só referência): renderização por quadro da 1.4.3 igual à da 1.4.2 dentro da variação
  do ambiente (`docs/DESEMPENHO.md`).
- Windows (máquina virtual do GitHub, 1024×768, janela real): ~60 quadros por segundo nas quatro cenas medidas, trabalho
  por quadro com p99 ≤ 15,5 ms (seção 9). Não vale para outras máquinas nem resoluções maiores.

## 7. Problemas conhecidos

- Herói: quadros de queda de frente e de costas achatados; o braço da poção na vista lateral é fino (montagem por
  partes, seção 1).
- Cavaleiro e Mantenedor com poses fixas na investida/conjuração.
- O Keeper ganhou só nichos e velas na parede de cima; a mudança na arena dele é pequena.
- Folha do Axioma grande (3312×5328, ~70 MB só durante o carregamento).
- Áudio: nenhuma mudança e nenhuma escuta real; impactos sonoros não foram reajustados às animações novas.

## 8. Limitações técnicas

- Sem Windows, sem tela real e sem controle físico neste ambiente; os GIFs e capturas são do renderizador do jogo numa
  tela virtual.
- O bot de balanceamento reage com probabilidade fixa (0,70) e não mira como uma pessoa; as simulações não substituem
  o playtest.
- A medição do Windows roda numa máquina virtual sem placa de vídeo dedicada.

## 9. Pipeline e artefatos

Execução **51701789596** do GitHub Actions para o commit `b091e53`: **toda verde** no Windows (job `windows` com
sucesso; job `release` pulado — **nenhuma Release foi publicada**). Página: https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596

| Verificação no Windows | Resultado no registro da execução |
|---|---|
| D01/D02 `mvn verify` | `Tests run: 775, Failures: 0, Errors: 0, Skipped: 0` |
| D03/D04, D05–D10, D11 | JAR inicia e fecha; portátil com runtime próprio; `DungeonZero.exe` sem Java no PATH e em pasta com espaços; atalho abre o jogo |
| D12 (EXE real) | `SAVE CHECK VERIFY: OK` — fechar pela janela salva e "Continuar" volta à partida |
| D13 | instalador sem administrador, atalhos, jogo abre, desinstala |
| D14 | "O JAR do jogo e o da versão portátil não contêm a ferramenta de diagnóstico."; `DIAGNOSTICO OK: andar 10 (chefe)…`; "Pasta normal intocada" |
| Medição de quadros | sucesso nas 4 cenas; pasta normal intocada (tabela abaixo) |

Artefatos (expiram em 25/03/2027; baixar exige estar logado no GitHub):

| Artefato | Link |
|---|---|
| Instalador `DungeonZero-Setup` | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17816325819 |
| Portátil `DungeonZero-Windows-x64-Portable` (com `DungeonZero.exe`) | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17816765342 |
| `DungeonZero-jar` | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17815818334 |
| `DungeonZero-DEV-diagnostico` (só desenvolvimento) | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17815717689 |
| `DungeonZero-test-reports` | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17814653606 |
| `DungeonZero-fps-windows` | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17816071520 |
| `DungeonZero-ai-benchmark` | https://github.com/KaMat0s/DungeonZero/actions/runs/51701789596/artifacts/17815333956 |

### Desempenho medido no Windows (máquina virtual do GitHub)

Windows Server 2025, Java 21.0.13, 4 núcleos, **tela do runner 1024×768** (tela cheia nessa resolução), loop normal do
jogo com alvo de 60 quadros por segundo, bot lutando, 30 s medidos depois de 3 s de aquecimento:

| Cena | Quadros em 30 s | FPS obtido | Intervalo mediana / p95 / p99 / pior (ms) | Trabalho por quadro mediana / p95 / p99 / pior (ms) | Quadros > 33,4 ms |
|---|---|---|---|---|---|
| Andar 8, sala comum (5 inimigos) | 1.801 | 60,0 | 16,67 / 16,67 / 16,67 / 16,82 | 6,69 / 8,17 / 10,95 / 12,82 | 0,00% |
| Arena do Cavaleiro (10) | 1.795 | 59,8 | 16,67 / 16,67 / 16,69 / 53,03 | 9,25 / 11,60 / 15,12 / 53,03 | 0,11% |
| Andar 23, sala comum (5 inimigos) | 1.793 | 59,8 | 16,67 / 16,67 / 16,69 / 106,14 | 8,72 / 10,11 / 14,40 / 106,13 | 0,11% |
| Arena do Axioma (30) | 1.799 | 59,9 | 16,67 / 16,67 / 16,73 / 35,05 | 9,61 / 11,86 / 15,53 / 35,05 | 0,06% |

Leitura honesta: **nessa máquina e nessa resolução** o jogo ficou em ~60 quadros por segundo nas quatro cenas, com o
trabalho de cada quadro abaixo de 16 ms em 99% dos quadros e picos raros (até 106 ms, ≤ 0,11% dos quadros). Isso não
prova 60 FPS em outros computadores nem em 1920×1080 ou mais (a imagem ampliada custa mais); a medição numa máquina
real fica no roteiro (`docs/PLAYTEST-1.4.3.md`, K1).
