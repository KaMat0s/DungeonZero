# Relatório de aceite — Dungeon Zero 1.2.0 "A Fundição das Frequências"

**Como ler:** ✅ feito e validado por teste automatizado, bot ou captura inspecionada · ◐ feito, com validação
parcial · ⏳ não validado neste ambiente. Ambiente: Linux x86-64, 2 vCPUs, OpenJDK 21, `--release 17`, **sem tela
real nem saída de som**. Nada foi executado no Windows por esta sessão.

## Critérios de aceitação (Etapa 14)

| # | Critério | Situação | Evidência |
|---|---|---|---|
| 1 | Campanha funcional com 30 andares | ✅ | AI50 (vitória no 30), FG02–FG03; bot: 44 vitórias em 180 partidas clássicas |
| 2 | Preservação dos 20 andares anteriores | ✅ | os 491 testes da 1.1.0 passam; arte das Cavernas idêntica byte a byte; mudanças intencionais: Malakar abre a escada, Keeper 520/17 |
| 3 | Checkpoints funcionais | ✅ | CP01–CP10; bot com retomadas (90 partidas) |
| 4 | Retomada após morte sem duplicação | ✅ | CP03, CP04, CP05, CP09, LG04 |
| 5 | Modo clássico opcional | ✅ | CP06, CP07; tela `modo-expedicao.png` |
| 6 | Novo bioma exclusivo 21–30 | ✅ | FG01–FG05; capturas `fundicao-21/27/evento.png` (render sem janela) |
| 7 | Oito inimigos completamente integrados | ✅ | FE01–FE10, FE15, AF01–AF03; bot enfrenta todos; capturas e GIF |
| 8 | Varkos no andar 25 | ✅ | FE11–FE12, FG03; `varkos.png`; bot: vence em 40–75% dos perfis fortes |
| 9 | Axioma no andar 30 | ✅ | FE13–FE14, FG03, AI50; `axioma.png` |
| 10 | Circuitos e sobrecarga | ✅ | CI01–CI06, FI02, FI04; bot usa 3–11 relés por partida |
| 11 | Ecos de combate | ✅ | FE08, FE09, FE14 |
| 12 | Memória adaptativa expandida | ✅ | FG06, DE01 (relés, sobrecargas, arma preferida → diretor e eventos) |
| 13 | Novos tipos de salas e eventos | ✅ | FG01, DE01–DE07 |
| 14 | Progressão permanente controlada | ✅ | LG01–LG04 |
| 15 | Novos equipamentos | ✅ | FI01–FI05, CI04 (Armadura de Escória), CI06 (Amuleto), MO02 (Grevas) |
| 16 | Mercadores atualizados | ✅ | FI05 (faixas 21–25 e 26–30) |
| 17 | Animações próprias e coerentes | ◐ | AF01–AF04 e GIFs inspecionados; 3 direções desenhadas + oeste espelhado; não vistas em movimento numa tela real |
| 18 | Trilhas distintas por bioma | ◐ | MU01, MU07 (andamento, escala e timbre diferem — medido); **não ouvidas** |
| 19 | Música adaptativa e transições | ◐ | MU04–MU06, MU09 (camadas e crossfade medidos); **não ouvidas** |
| 20 | HUD legível | ◐ | capturas 1280×720 inspecionadas; corrigidos sobreposição na derrota e nome longo de andar; sem teste com jogador |
| 21 | Balanceamento dos 30 andares | ◐ | bot 270 partidas; 3 dos 5 problemas da 1.1.0 continuam (ver item 5) |
| 22 | Testes automatizados | ✅ | 561 testes, 561 aprovados (Linux); nenhum ciclo entre pacotes |
| 23 | Executável Windows validado | ⏳ | o workflow gera e testa EXE e instalador no Windows, mas **a 1.2.0 ainda não foi enviada**; nada foi testado no Windows aqui |
| 24 | Ausência de novos sistemas narrativos | ✅ | só textos de interface (títulos dos chefes, frase da vitória, descrições de eventos); nenhum diálogo, missão ou história nova |

---

## 1. Resumo das funcionalidades

- **Fundição das Frequências (21–30):** tileset a partir das 3 imagens de referência, metal fundido animado, 9 tipos
  de sala (fornalhas, prensas, relés, corredor industrial, engrenagens, evento, arenas de Varkos e Axioma).
- **Circuito de ressonância:** relés ofensivo/esquiva/defensivo que gastam a frequência ativa; placa de pressão como
  alternativa; **sobrecarga** (habilidade preparada → efeito dobrado e consequência anunciada).
- **8 inimigos** com funções distintas e **elite Temperado**; **Varkos** (25, duas fases) e **Axioma** (30, três
  fases, núcleo exposto por relé, placa, quebra de postura ou eco).
- **Ecos de combate** compartilhados por Espelho e Axioma; **memória** ampliada; **diretor de encontros**;
  **4 eventos de decisão**.
- **Expedição** (checkpoints 1/6/11/16/21/26) e **Expedição Clássica**, estatísticas separadas, vitórias limpas e com
  retomada contadas à parte; compatível com saves da 1.1.0.
- **Legado do Zero** (3 desbloqueios), **6 equipamentos** + 2 modificações, mercadores 21–30.
- **Música original sintetizada** e adaptativa, temas de Varkos e Axioma; opção **Reduzir clarões**.
- Balanceamento: ímpeto pós-esquiva, Harmonia nas habilidades, forja mínima +3, Keeper mais forte.
- Correções achadas na validação: laço infinito no puxão do arpão; cache de luz sem teto de memória; camada de luz
  lenta (≈ 5 ms a menos por quadro no Axioma); cone do Fole desenhado com os cogumelos das Cavernas; Sino que não
  badalava; painéis sobrepostos na derrota; nome longo de andar encostando em "SALAS".

## 2. Arquivos criados e modificados (em relação à 1.1.0)

**Criados (código):**
`audio/` (MusicState, BiomeMusicProfile, MusicTrack, AudioMixer, MusicManager, SoundEffectManager, MusicPreview);
`entities/foundry/` (FoundrySprites, BronzeWarden, RivetCrawler, CopperHarpooner, SlagBellows, CrackedBell,
IronPresser, ChainWeaver, MercuryMirror, Varkos, Axioma); `ai/enemies/` BellowsAI, BellAI, WeaverAI, MirrorAI,
VarkosAI, AxiomaAI; `combat/` CombatEchoSystem, FoundrySystem; `core/` CheckpointManager, DecisionEventSystem,
ExpeditionMode; `dungeon/` BiomeRoster, FoundryRoster, ResonanceCircuit, ResonanceRelay, DecisionEvent,
EncounterDirector; `systems/LegacyProgression`; `ui/` FoundryRenderer, VisualComfort.

**Criados (testes):** CheckpointTest, DecisionEventTest, LegacyTest, MusicIntegrationTest, FoundryEnemyTest,
FoundryGenerationTest, FoundryItemsTest, FoundryCircuitTest, MomentumTest, MusicTest, FoundryAnimationTest,
LightingCacheTest.

**Criados (arte e docs):** `assets/enemies/foundry/`, `assets/environment/foundry/`, `boss_varkos_front.png`,
`boss_axioma_front.png`, 8 ícones de itens; `tools/art/foundry_ref.py`, `foundry_anim.py`, `foundry_items.py`,
`tools/art/reference/bioma3/`; `docs/MUSICA.md`, `GUIA-DE-ARTE.md`, este relatório, GIFs, capturas e CSVs do bot.

**Modificados:** AISystem, AIWorld, EnemyCoordinator, Strategy, CrawlerAI, GoblinArcherAI, GolemAI, StalkerAI,
VoidCasterAI, DungeonMemory, AnimationController, AnimationLibrary, CombatSystem, EliteSystem, IncomingAttack,
ResonanceAbilities, ResonanceModifier, CombatEventHandler, GameManager, MenuController, RunSave, Biome, BossSchedule,
DungeonGenerator, Hazard, Room, RoomLayouts, Tile, DungeonKeeper, EliteModifier, Enemy, GoblinArcher, Player,
Projectile, CorruptedGolem, CrystalCrawler, VoidCaster, ItemCatalog, Weapon, WeaponEffect, ShopConfig,
StockGenerator, CorruptionSystem, GameAction, GameOptions, InputHandler, OptionsStore, RunRecords, GameOverScreen,
GameView, HUD, LightingRenderer, MenuLayout, MenuScreen, MenuView, VictoryScreen, WorldRenderer, AssetManager,
GameConfig, Palette; `balance.properties`, `assets/index.txt`; `tools/art/build_assets.py`, `cavern_anim.py`,
`icons.py`; `pom.xml`, `DungeonZero.iss`, `package-*.bat` (versão 1.2.0); testes ajustados listados em
`docs/TESTES.md`; README e docs.

## 3. Arquitetura dos sistemas novos

| Sistema | Onde | Como se liga ao resto |
|---|---|---|
| Biomas | `Biome` + `BiomeRoster` | o gerador pergunta ao bioma do andar o elenco, o cenário e os companheiros; um bioma novo = enum + roster |
| Checkpoints | `CheckpointManager` (arquivo próprio, SHA-256, reserva, id de expedição) | `GameManager` grava ao entrar nos andares-marco; a derrota oferece retomar; `RunRecords` separa por modo |
| Circuito | `ResonanceCircuit` (estado) + `FoundrySystem` (regras) | lê `ResonanceState`, age sobre `Room` (perigos, inimigos); `CombatSystem` consulta `weaknessFor` |
| Ecos | `CombatEchoSystem` (pacote combat) | alimentado pelo `CombatActionTracker`; a IA (Espelho, Axioma) só pede "reproduzir" |
| Eventos | `DecisionEvent` (dados) + `DecisionEventSystem` | pedestais na sala; efeitos aplicados ao entrar/limpar sala de combate; salvo em `event.state` |
| Diretor | `EncounterDirector` | lê `DungeonMemory`; produz um plano (multiplicadores por espécie) gravado com o andar |
| Legado | `LegacyProgression` (`legacy.properties`) | trava itens no `ItemCatalog`; o conjunto vale da expedição seguinte em diante |
| Música | `MusicManager` → `AudioMixer` → `MusicTrack` | uma única thread de áudio; o jogo só informa o estado por quadro |

Sem threads por inimigo, partícula, animação ou efeito: tudo roda no laço do jogo, exceto a thread única de áudio.
Dependências entre pacotes verificadas: nenhum ciclo.

## 4. Testes

**561 testes automatizados, 561 aprovados, 0 falhas** (Linux, sem tela; 491 da 1.1.0 + 70 novos); verificação de dependências entre pacotes: nenhum ciclo; teste de fumaça do JAR em Xvfb: OK. Detalhes por grupo em `docs/TESTES.md`. Ajustes em testes antigos foram só onde o comportamento esperado
mudou (lista no mesmo arquivo); uma mudança de balanceamento que quebrava testes de especificação foi desfeita.

## 5. Balanceamento (bot; detalhes em `docs/BALANCEAMENTO.md`)

| Perfil | Clássica: vitórias (20 seeds) | Andar médio | Checkpoints: limpas / com retomada (10 seeds) |
|---|---|---|---|
| Espada inicial sem forja | 0% | 12,8 | 0 / 0 |
| Espada inicial com forja | 0% | 17,7 | 0 / 0 |
| Evolução equilibrada | 55% | 26,5 | 3 / 5 |
| Build ofensiva | 55% | 23,4 | 3 / 6 |
| Build defensiva | 50% | 26,3 | 4 / 4 |
| Build de mobilidade | 25% | 21,3 | 0 / 4 |
| Ressonâncias intencionais | 10% | 20,6 | 0 / 5 |
| Recompensas desfavoráveis | 0% | 17,0 | 0 / 0 |
| Raridade elevada | 25% | 27,7 | 2 / 3 |

Problemas da 1.1.0: raridade elevada dominante — **resolvido** no bot; mobilidade penalizada — **melhorou** (ainda
abaixo); ressonâncias mais fracas — **não resolvido**; pouca sorte inviável — **não resolvido**; Keeper fácil —
**parcial** (mais forte, ainda vencido em 100% das lutas simuladas). A espada inicial não é matematicamente impedida
de vencer, mas o bot não consegue.

## 6. Animações

`docs/animacoes-fundicao.gif` (8 espécies) e `docs/animacoes-chefes-fundicao.gif` (Varkos e Axioma): repouso,
caminhada, preparação, ataque, recuperação, dano, desequilíbrio, morte e clipe especial, em cima/baixo/lado (o lado
oposto é espelhado pelo jogo, como nas Cavernas). Chefes com entrada, troca de fase e exposição. Gerados por
`tools/art/foundry_anim.py` a partir da arte de referência.

## 7. Capturas do novo bioma (render real do jogo, sem janela)

`docs/fundicao-21.png`, `fundicao-27.png`, `fundicao-evento.png`, `varkos.png`, `axioma.png`; telas:
`modo-expedicao.png`, `derrota-checkpoint.png`, `vitoria-1.2.png`, `estatisticas-1.2.png`, `opcoes-1.2.png`.
São quadros desenhados pelo `GamePanel` do jogo em 1280×720, não montagens. **Fidelidade numa tela real não foi
verificada.**

## 8. Música e licenças

Não há arquivos de música: as 12 trilhas (menu, Criptas, Cavernas, Fundição, Santuário, 4 temas de chefe, Varkos,
Axioma, vitória e derrota) são compostas e sintetizadas pelo código em `src/main/java/dungeonzero/audio`. Licença:
a do próprio jogo. Sem amostras, bibliotecas de som, serviços externos nem IA. Tabela completa em `docs/MUSICA.md`.
**Ninguém ouviu as trilhas**; só foram medidas.

## 9. Desempenho

Linux, 2 vCPUs, render fora da tela, bot jogando (detalhes em `docs/DESEMPENHO.md`). **Não é medição de FPS no
Windows.**

| Andar | Média por quadro | p99 | Máximo |
|---|---|---|---|
| 14 (Cavernas) | 6,7 ms | 9,6 ms | 68 ms |
| 22 | 7,2–7,7 ms | 11,6–11,9 ms | 55–66 ms |
| 25 (Varkos) | 7,3–8,7 ms | 10,9–12,3 ms | 53–76 ms |
| 30 (Axioma) | 8,0–8,8 ms | 15,0–16,1 ms | 86 ms |

A medição achou e corrigiu dois problemas: falta de memória com `-Xmx512m` no Axioma (cache de luz sem teto) e a
camada de luz como ~75% do custo do quadro (agora escrita direto nos pixels; antes: Axioma 13,7 ms de média e p99
de 37 ms). Memória: ~168 MB de imagens carregadas; 278–285 MB ocupados depois da coleta no fim da campanha.

## 10. Limitações conhecidas

- Nada foi executado no Windows nem numa tela real por esta sessão; o EXE e o instalador da 1.2.0 só existirão
  depois do envio ao GitHub (o workflow os gera e testa).
- A música não foi ouvida.
- Balanceamento só por bot: ressonâncias intencionais (10%) e pouca sorte (0%) continuam fracos; o Keeper continua
  vencido sempre; a espada inicial não vence no bot.
- Animações: 3 direções desenhadas (o oeste é espelho); os inimigos da Fundição têm menos quadros por estado que o
  herói.
- O diretor de encontros e os eventos foram validados por testes e pelo bot, não por jogadores.
- Tag e Release no GitHub não podem ser criados desta sessão.

## 11. Instalação

- **Windows (sem Java):** baixar `DungeonZero-Setup.exe` (instala na pasta do usuário, sem administrador) ou
  `DungeonZero-Windows-x64-Portable.zip` (extrair e abrir `DungeonZero.exe`) nos artefatos do GitHub Actions.
- **Com Java 17+:** `java -jar DungeonZero.jar`.
- Saves e opções da 1.1.0 continuam valendo; a partida salva da 1.1.0 entra como Expedição.

## 12. Próximas recomendações técnicas

1. Rodar a 1.2.0 no Windows (workflow) e medir FPS numa tela real, inclusive nas lutas de Varkos e Axioma.
2. Ouvir as trilhas e ajustar `BiomeMusicProfile`; acrescentar um teste de escuta humana à lista de aceite.
3. Ressonâncias intencionais: revisar a estratégia do bot antes de mexer nos números (o perfil bloqueia de
   propósito e apanha mais); depois, testar custo/benefício do cinza.
4. Pouca sorte: piso de recompensa por andar (ex.: garantia de uma arma de categoria nova até o 8).
5. Keeper: medir com jogadores; o bot reage melhor que uma pessoa nas primeiras salas.
6. Animações com mais quadros para Vigia, Prensador e Axioma; quinta direção (diagonais) não é necessária.
7. Testes de interface com teclado real (Robot + Xvfb) para os menus novos, como os da 1.0.x.
