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
| Testes passando | concluído | — | **803/803** no Linux (775 antigos + 28 novos; 1 teste antigo ajustado com motivo, `docs/TESTES.md`); Windows: seção 9 | — |
| Nenhum defeito crítico conhecido sem tratamento | concluído | defeitos achados nesta versão corrigidos (seção 2) | testes de regressão para cada um | não |
| Checkpoints íntegros | concluído | ouro gravado em até 2 s; configuração fora do salvo; frequência estável gravada | PS01–PS04 + CP/SV/CK antigos | não |
| Animações sincronizadas | concluído com ressalva | investida/conjuração do Cavaleiro e do Mantenedor, investida vertical, especial depois do impacto | BS01–BS05, AI01–AI02; capturas do renderizador real | não |
| Ressonâncias com benefício demonstrável | **concluído (simulação)** | habilidade harmonizada; correção do salvo | HM01–HM03, PS04; arena controlada: 4 perfis × 720 andares × 3 regras | não |
| Pipeline do Windows aprovado | ver seção 9 | — | — | download e instalação por pessoas: não |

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

803 testes, 803 aprovados, 0 falhas no Linux; nenhum ciclo entre pacotes. Windows: seção 9.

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
- Windows: seção 9.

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

Pendente: preenchido depois da execução do workflow no GitHub Actions (sem publicação de Release definitiva).
