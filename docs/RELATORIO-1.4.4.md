# Relatório de aceite — Dungeon Zero 1.4.4 "Maestria, Imersão e Qualidade de Combate"

Três colunas em todo o relatório:

- **Implementado** — o código/arte está no jogo.
- **Testado automaticamente** — coberto por teste automático que roda no `mvn verify` (Linux aqui; Windows no workflow)
  ou por medição/simulação/captura feita com o código real do jogo.
- **Validado por pessoas** — **nada** desta versão: nenhuma sessão de playtest foi feita. Roteiro com teclado e controle
  em `docs/PLAYTEST-1.4.4.md`.

Restrições respeitadas: 30 andares, três biomas, seis chefes, história, identidade visual e sistemas aprovados
preservados; escopo não expandido (nenhum andar, bioma, NPC, inimigo ou sistema novo — a habilidade harmonizada usa a
postura exposta que já existia); nenhuma vida, dano ou multiplicador alterado; arte gerada localmente a partir da arte
original do projeto; nenhum teste removido; ferramentas de diagnóstico só no JAR de desenvolvimento (conferido no D14).

## 1. Critérios de aceite

| Critério | Situação | Implementado | Testado automaticamente | Validado por pessoas |
|---|---|---|---|---|
| Testes passando | concluído | — | **803/803** no Linux e no Windows (775 antigos + 28 novos; 1 teste antigo ajustado com motivo, `docs/TESTES.md`) | — |
| Nenhum defeito crítico conhecido sem tratamento | concluído | defeitos achados nesta versão corrigidos (seção 2) | testes de regressão para cada um | não |
| Checkpoints íntegros | concluído | ouro gravado em até 2 s; configuração fora do salvo; frequência estável gravada | PS01–PS04 + CP/SV/CK antigos | não |
| Animações sincronizadas | concluído com ressalva | investida/conjuração do Cavaleiro e do Mantenedor, investida vertical, especial depois do impacto | BS01–BS05, AI01–AI02; capturas do renderizador real | não |
| Ressonâncias com benefício demonstrável | **concluído (simulação)** | habilidade harmonizada; correção do salvo | HM01–HM03, PS04; arena controlada: 4 perfis × 720 andares × 3 regras | não |
| Pipeline do Windows aprovado | concluído | — | execução 51843990290 verde (803/803 no Windows, D01–D14, medição de quadros); a primeira (51842714103) falhou num teste novo dependente da fonte, corrigido — seção 9 | download e instalação por pessoas: não |

Ressalvas:
- **Investida vertical:** a preparação continua de perfil (não existe desenho de frente/de costas da espada recuando);
  o avanço já sai de frente/de costas e a linha de aviso mostra a direção.
- **Herói:** quedas e poção refeitas pelo esqueleto de partes das vistas aprovadas (as referências 2A/2B nunca
  chegaram); precisam do olhar de uma pessoa.
- **Ressonâncias:** a vantagem foi medida com o bot; a habilidade harmonizada, sozinha, acrescenta pouco aos números.
- **Som:** só a sincronia foi revista; nenhuma escuta real.

## 2. O que mudou (resumo; lista completa em `docs/ALTERACOES.md`)

| Item do pedido | O que foi feito | Defeito encontrado e corrigido |
|---|---|---|
| 1. Herói | queda (ajoelhar, tombar, deitar inteiro) e poção (braço pelo ombro até a boca; de lado, o braço de trás) nas 4 direções | corpo deitado cortado na borda da célula; ajoelhar achatado (71 → 54 px); braço da poção abrindo 56 px para o lado |
| 2. Chefes | investida (6+4 quadros) e conjuração (6) do Cavaleiro, conjuração (4) do Mantenedor, pelo progresso real do aviso; revisão dos seis chefes | investida vertical com quadro de perfil e rastro para o lado; especial do Varkos começando em cima do quadro do impacto |
| 3. Arenas | sarcófagos/velas (Keeper), estandartes/pilares/braseiros (Cavaleiro), cogumelos luminosos (Mantenedor), cristais/veios (Malakar); até 12 brilhos por arena junto às paredes | — |
| 4. Ressonâncias | arena controlada (mesmo andar, mesma seed, 3 regras); habilidade harmonizada | salvo guardava a configuração e trazia números de balanceamento antigos; marca de frequência estável não era gravada |
| 5. Armas | auditoria de 21 traços (sequência inteira); Sabre com Talho em arco de 150° | Espada × Sabre: par quase idêntico (0,46 da distância mediana) |
| 6. Persistência e economia | ida e volta em partidas reais, fechamento à força, temporário largado | ouro podia ficar fora do salvo num fechamento à força; texto nulo voltava vazio; ids de sessão gravados |
| 7. Desempenho | carga das folhas sem cópia ARGB; medição com P95/P99/memória/coletas/causa dos picos | medição do Windows não usava as opções da JVM do jogo empacotado |
| 8. Som | golpe das armas pesadas no impacto; som de dano no herói; impacto pesado dos chefes | som do golpe no começo da preparação; dano no herói sem som |
| 9. HUD e acessibilidade | revisão em 8 resoluções e texto 100–150% | número da vida passando da borda do painel; linhas da dica sobrepostas com texto 150% |
| 10. Playtest | roteiro com seções de teclado e de controle, gravidade e reprodução | — |

## 3. Antes × depois (renderizador real, tela virtual)

| O quê | Arquivo |
|---|---|
| Queda nas 4 direções, 1.4.3 × 1.4.4 | `docs/1.4.4/heroi-queda-antes-depois-1.4.4.png` |
| Poção nas 4 direções, 1.4.3 × 1.4.4 | `docs/1.4.4/heroi-pocao-antes-depois-1.4.4.png` |
| Quadros novos dos chefes (investida para baixo, conjurações) | `docs/1.4.4/chefes-quadros-1.4.4.png` |
| Arenas dos seis chefes, 1.4.3 × 1.4.4 | `docs/1.4.4/arenas-antes-depois-1.4.4.png` |
| Número da vida, 1.4.3 × 1.4.4 | `docs/1.4.4/hud-vida-antes-depois-1.4.4.png` |
| HUD em 8 resoluções | `docs/1.4.4/hud-resolucoes-1.4.4.png` |

GIFs (renderizador do jogo, IA de verdade, 30 quadros por segundo): `docs/1.4.4/chefes-investida-conjuracao-1.4.4.gif`,
`docs/1.4.4/heroi-queda-pocao-1.4.4.gif`.

## 4. Testes

803 testes, 803 aprovados, 0 falhas no Linux; nenhum ciclo entre pacotes. No Windows (execução 51843990290):
`Tests run: 803, Failures: 0, Errors: 0, Skipped: 0`.

## 5. Simulações

**Ressonâncias** (`docs/BALANCEAMENTO.md`, 1.4.4): lutas de chefe, diferença com × sem as habilidades (IC 95%):

| Perfil do bot | dano recebido | duração da luta | poções |
|---|---|---|---|
| 0,70 com decisões de maestria | −7,2% (−15,2 [−20,4; −9,9]) | −4,8% (−2,3 s [−3,6; −1,0]) | −0,24 |
| 0,55 com decisões de maestria | −4,3% (−10,3 [−15,4; −5,2]) | −4,4% (−2,1 s [−3,2; −0,8]) | −0,16 |
| 0,70 sem decisões de maestria | −2,2 (não significativo) | +0,1 s (não significativo) | −0,06 |

Mortes em 720 lutas de chefe (dois perfis com maestria): 13 com as ressonâncias, 21 sem. A habilidade harmonizada
sozinha: +0,03 a +0,12 quebras de postura, dano igual dentro do erro (exceto −3,5 num perfil). **Conclusão:** jogar com
maestria dá vantagem real e moderada; usar a habilidade assim que fica pronta quase não muda as lutas de chefe.

**Armas:** Sabre antes × depois do Talho novo com a mesma força (±5 de dano, ±0,6 s por andar, 800 jogadas).

## 6. Desempenho medido

- Linux (referência, `docs/DESEMPENHO.md` 1.4.4): piores quadros causados por coleta de lixo (34–53 ms com o padrão da
  JVM); com as opções do jogo empacotado as coletas caem para 5–17 ms e o pior quadro para 39–52 ms. Troca de sala custa
  um quadro a mais (31–42 ms em média a 1920×1080, igual à 1.4.3). Abertura: pico de memória 617–882 → 283–407 MB,
  tempo ~18–25% menor. Desenho por quadro igual à 1.4.3 dentro da variação.
- Windows (máquina virtual do GitHub, 1024×768): ~60 quadros por segundo nas quatro cenas; pior quadro do andar 23
  106 ms (1.4.3) → 48–50 ms; picos por coleta de lixo e compilação do JIT (seção 9).

## 7. Problemas conhecidos

- Investida vertical do Cavaleiro: preparação de perfil.
- Arenas da Fundição (Varkos, Axioma): só ganharam brilhos de forja/motor; sem elementos novos (a composição da 1.4.3 continua).
- Texto ampliado (opção de acessibilidade) vale para o HUD; os menus de tela inteira (lojas, inventário) continuam no
  tamanho fixo.
- `DungeonZero.jar` aberto com o Java do jogador usa as opções padrão da JVM (coletas mais longas que no instalador e
  no portátil).
- Som: nenhuma escuta real.

## 8. Limitações técnicas

- Sem Windows, sem tela real e sem controle físico neste ambiente; capturas e GIFs são do renderizador do jogo numa tela
  virtual.
- O bot reage com probabilidade fixa e não mira como uma pessoa; as simulações não substituem o playtest.
- A medição do Windows roda numa máquina virtual sem placa de vídeo dedicada.

## 9. Pipeline e artefatos

Primeira execução (**51842714103**, commit `3f42c1f`): **falhou** no D01/D02 — 803 testes, 1 falha: o HL03 (teste novo)
exigia linha de 17 px no texto normal, mas no Windows a fonte monoespaçada negrito 13 tem 18 px. O jogo estava certo
(a linha segue a fonte); o teste foi corrigido (`docs/TESTES.md`) e reenviado.

Segunda execução (**51843990290**, commit `e47600c`): **toda verde** no Windows (job `windows` com sucesso; job `release`
pulado — **nenhuma Release foi publicada**). Página: https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290

| Verificação no Windows | Resultado no registro da execução |
|---|---|
| D01/D02 `mvn verify` | `Tests run: 803, Failures: 0, Errors: 0, Skipped: 0` |
| D03/D04 | `DUNGEON ZERO SMOKE TEST: OK` (JAR inicia, carrega os assets e fecha) |
| D05–D11 | portátil com runtime próprio; `DungeonZero.exe` sem Java no PATH, fora do código-fonte e em pasta com espaços; sem arquivos de desenvolvimento; atalho abre o jogo |
| D12 (EXE real) | `SAVE CHECK VERIFY: OK` — fechar pela janela salva e "Continuar" volta à partida |
| D13 | instalador sem administrador, atalhos, jogo abre, desinstala |
| D14 | "O JAR do jogo e o da versão portátil não contêm a ferramenta de diagnóstico."; `DIAGNOSTICO OK: andar 10 (chefe)…`; "Pasta normal intocada" |
| Medição de quadros | sucesso nas 5 medições; pasta normal intocada (tabela abaixo) |

Artefatos (expiram em 25/03/2027; baixar exige estar logado no GitHub):

| Artefato | Link |
|---|---|
| Instalador `DungeonZero-Setup` | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17871649090 |
| Portátil `DungeonZero-Windows-x64-Portable` (com `DungeonZero.exe`) | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17872286032 |
| `DungeonZero-jar` | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17871721928 |
| `DungeonZero-DEV-diagnostico` (só desenvolvimento, separado do jogo) | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17871677716 |
| `DungeonZero-test-reports` | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17871910390 |
| `DungeonZero-fps-windows` | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17871204434 |
| `DungeonZero-ai-benchmark` | https://github.com/KaMat0s/DungeonZero/actions/runs/51843990290/artifacts/17872385304 |

### Desempenho medido no Windows (máquina virtual do GitHub)

Windows Server 2025, Java 21.0.13, 4 núcleos, **tela do runner 1024×768**, loop normal do jogo com alvo de 60 quadros por
segundo, bot lutando, 30 s medidos depois de 3 s de aquecimento. As quatro primeiras linhas usam as opções da JVM do
jogo empacotado (`-XX:MaxGCPauseMillis=8 -Xms256m`); a última repete o andar 23 com o padrão da JVM.

| Cena | Quadros em 30 s | FPS | Intervalo mediana / p95 / p99 / pior (ms) | Trabalho por quadro média / p95 / p99 / pior (ms) | > 33,4 ms | Coletas de lixo | Heap máx. |
|---|---|---|---|---|---|---|---|
| Andar 8, sala comum (5 inimigos) | 1.801 | 60,0 | 16,67 / 16,67 / 16,67 / 18,77 | 7,06 / 8,79 / 11,65 / 18,59 | 0,00% | 10 (30 ms) | 326 MB |
| Arena do Cavaleiro (10) | 1.798 | 59,9 | 16,67 / 16,67 / 16,71 / 35,85 | 9,97 / 12,38 / 15,44 / 34,39 | 0,06% | 21 (64 ms) | 212 MB |
| Andar 23, sala comum (5 inimigos) | 1.798 | 59,9 | 16,67 / 16,67 / 16,68 / 48,30 | 8,55 / 10,84 / 14,44 / 30,93 | 0,06% | 26 (88 ms) | 269 MB |
| Arena do Axioma (30) | 1.799 | 60,0 | 16,67 / 16,67 / 16,69 / 22,93 | 9,95 / 12,33 / 15,65 / 22,46 | 0,00% | 16 (52 ms) | 269 MB |
| Andar 23, **padrão da JVM** | 1.797 | 59,9 | 16,67 / 16,67 / 16,68 / 50,48 | 8,67 / 10,67 / 14,89 / 41,80 | 0,11% | 2 (54 ms) | 388 MB |

Causas registradas dos picos (> 25 ms): coleta de lixo e compilação do JIT; nenhuma troca de sala. No andar 23 o pior
quadro foi de **106 ms na 1.4.3** (padrão da JVM) e de **48–50 ms** nesta execução; com as opções do jogo empacotado
cada coleta levou ~3–6 ms, com o padrão ~27 ms.

Leitura honesta: **nessa máquina e nessa resolução** o jogo ficou em ~60 quadros por segundo nas quatro cenas, com o
trabalho de cada quadro abaixo de 16 ms em 99% dos quadros e picos raros (≤ 0,11% dos quadros). É uma execução de
cada cena; não prova 60 FPS em outros computadores nem em 1920×1080 ou mais. A medição numa máquina real fica no
roteiro (`docs/PLAYTEST-1.4.4.md`, K1).
