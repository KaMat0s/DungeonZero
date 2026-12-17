# Dungeon Zero — Projeto da IA adaptativa

Este documento descreve como a IA observa o jogador, decide, aprende e se mantém justa.
Tudo roda **localmente, no GameLoop**: não há serviços externos, internet, modelos de linguagem nem redes neurais.
O aprendizado é feito com **contagens observadas, perfis normalizados, n-gramas e pesos limitados**. A aleatoriedade
(com seed) entra só como ruído pequeno de desempate e na geração das personalidades.

## 1. Visão geral

```
eventos reais do jogo ──► PlayerBehaviorTracker (global)  ──► relatório e memória coletiva (fim do combate)
                     └──► fila com atraso de reação ──► testemunha de cada inimigo que VIU o evento
                                                              │
percepção (alcance, FOV, LOS, som) ──► AIController ──► AIContext ──► UtilityEvaluator ──► estratégia
                                           │                                   ▲
                                           │                       pesos adaptativos (por estilo)
                                           ▼
                        máquina de estados (movimento, preparação, guarda, recuperação)
                                           │
                                 resultado do golpe ──► recompensa/penalidade (aprendizado)
```

Pacotes (sem ciclos, verificado por script):

| Subpacote | Responsabilidade |
|---|---|
| `ai.core` | `AIConfig` (parâmetros), `AIState`, `Strategy`, `CombatRole`, `Personality`, `AIStatistics` |
| `ai.behavior` | `BehaviorEvent`, `ActionToken`, `PatternDetector` (n-gramas), `PlayerSample`, `PlayerBehaviorTracker`, `PlayerBehaviorProfile`, `PlayStyle`, `BehaviorPattern` |
| `ai.memory` | `EnemyMemory` (individual), `DungeonMemory` (coletiva), `StrategyHistory` |
| `ai.decision` | `AIContext`, `AIDecision`, `UtilityEvaluator`, `AdaptiveWeightSystem` |
| `ai.perception` | `PerceptionSystem` (alcance, campo de visão, linha de visão, audição) |
| `ai.navigation` | `NavigationSystem` (A*), `NavigationPath` |
| `ai.coordination` | `AttackReservationSystem` (permissões de ataque), `EnemyCoordinator` (papéis) |
| `ai.control` | `AIController` (estados e execução), `EnemyBehavior` (contrato das espécies), `AIWorld`, `AIEvents` |
| `ai.enemies` | `SlimeAI`, `SkeletonAI`, `GoblinArcherAI`, `DungeonKeeperAI`, `BaseBehavior` |
| `ai` | `AISystem` (fachada), `AINotices` (mensagens), `AIReport` (relatório final) |

## 2. Observação do jogador

**Fontes (nunca a entrada do teclado):**
- bordas de estado do `Player`: início do ataque (exceto especiais), início da esquiva, início e fim do bloqueio;
- eventos de combate: golpe que acertou (1 por golpe), esquiva perfeita, bloqueio bem-sucedido, dano recebido,
  frequência gerada, combinação e habilidade usada;
- amostras a cada 0,25 s: posição, velocidade, vida, distância ao inimigo mais próximo, parede próxima, cobertura.

**Deduplicação:** cada evento tem `(tipo, id)`; os últimos 256 ids são lembrados. Um golpe segurado por vários
quadros, ou que atinge vários inimigos, conta uma vez.

**Três níveis de memória:**

| Nível | Onde | Duração |
|---|---|---|
| Imediata | `PatternDetector` (até 24 ações) | janela de 10 s |
| Individual | testemunha + `EnemyMemory` de cada inimigo | até a morte do inimigo (então é descartada; os resultados vão para o histórico do combate) |
| Coletiva | `DungeonMemory` | atualizada **só no fim de cada combate** (sala limpa, saída da sala, troca de andar, fim da partida); preservada entre andares; zerada em novo jogo; nada é gravado em disco |

Um inimigo só recebe um evento se tinha **visão do jogador** naquele momento, e o recebe **0,20 s depois**
(tempo de reação). Assim, a informação não é compartilhada instantaneamente.

## 3. Perfil comportamental

`PlayerBehaviorProfile` tem pontuações **independentes** de 0 a 1:

| Pontuação | Sinais principais |
|---|---|
| Agressivo | taxa de ataques, tempo perto de inimigos, Fúria, pouco recuo após atacar |
| Defensivo | taxa e duração de bloqueios, bloqueios bem-sucedidos, Fortaleza |
| Evasivo | taxa de esquivas, esquivas perfeitas, Reflexo, movimento lateral |
| Cauteloso | distância média, tempo em cobertura, recuo após atacar |
| Cura | poções bebidas à vista dos inimigos (desde a 0.5.0; a IA nunca vê o inventário) |
| Equilibrado | nenhuma dominante (máx. < 0,35, ou ≥ 3 relevantes com diferença < 0,12) |

- As somas decaem com **meia-vida de 25 s**: o perfil acompanha o estilo atual.
- **Confiança** = observações ÷ 12 (máx. 1). As pontuações são multiplicadas pela confiança e, abaixo de 1, o
  estilo é "indefinido". Poucas ações não geram conclusões.

**Padrões (`PatternDetector`):** trigramas e bigramas de ações. A confiança é a **previsibilidade**: a fração de vezes
em que o início da sequência foi seguido pela mesma ação, vezes `min(1, ocorrências/4)`, com peso maior para o que
é recente. Uma rotina fixa ("ataque → ataque → esquiva") chega perto de 100%; ações variadas, não.

## 4. Decisão (Utility AI + máquina de estados)

**Ciclo:** a cada 0,20–0,50 s (sorteado com seed) o inimigo monta um `AIContext` só com o que percebe e avalia as
estratégias da sua espécie:

```
utilidade = base(situação) + 0,15·personalidade − penalidade_de_troca + ruído(±0,06) + emergência(+1)
          + adaptação × clamp(termo_adaptativo(perfil) + 1,5·(peso − 1), −1,5, +1,5)
```

- `adaptação` = limite do andar × personalidade (0,8–1,2) × fase (Guardião), **sem passar do limite do andar**.
- **Permanência mínima** de 0,40 s antes de reconsiderar, e **penalidade de troca** de 0,12, para evitar oscilação.
- **Emergência:** sair do Véu Glacial e recuar com vida muito baixa ganham +1.
- **Ações indisponíveis** (recarga, sem permissão de ataque, guarda em recarga) não entram na avaliação.
- A decisão é marcada como **adaptada** quando difere da que seria tomada sem o termo aprendido. Isso alimenta as
  estatísticas e o ícone de olho.

**Estados:** IDLE, PATROL, ALERT, INVESTIGATE, CHASE, ATTACK, WINDUP, RECOVERY, RETREAT, FLANK, DEFEND, REPOSITION,
STUNNED, DEAD.
- WINDUP, DEFEND e RECOVERY travam a decisão e o giro: o golpe vai na direção anunciada.
- Após cada golpe há **recuperação** de 0,3–0,9 s (janela de vulnerabilidade).

**Limite do andar:**

| Andar | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Influência máxima da adaptação | 10% | 25% | 40% | 55% | 70% |

## 5. Aprendizado

- **Pesos por estratégia e estilo** (`AdaptiveWeightSystem`): começam em 1,0 e ficam entre **0,60 e 1,60**.
  - Acerto: +0,12. Golpe bloqueado ou esquivado: −0,10. Golpe no vazio: metade disso.
  - 20% da mudança vai para os outros estilos (generalização leve).
  - Sem novos resultados, voltam ao neutro (constante de 40 s).
- **Predisposição coletiva:** um inimigo novo nasce com o perfil coletivo (confiança = combates/6) e pesos
  iniciais de 0,85–1,15 conforme a taxa de sucesso histórica de cada estratégia.
- **Enganar a IA é possível** (AI39):
  - o perfil é recente (decai), e os pesos foram aprendidos para o estilo antigo e voltam ao neutro;
  - quando o jogador muda de estratégia, o contexto muda e a resposta aprendida perde espaço;
  - o próprio padrão pode virar isca: um padrão repetido atrai a resposta prevista, que pode então ser punida.

## 6. Espécies

| Inimigo | Inteligência | Adaptações |
|---|---|---|
| Slime | instintiva | ritmo do salto variável (0,32–0,75 s) contra quem esquiva no aviso; espera a esquiva acabar; recua ou rodeia após pancadas seguidas |
| Skeleton | tática | guarda frontal (1 s, recarga 3 s, 120°; deixa passar 40% do dano) contra pressão frontal; contra-ataque após defender; golpe pesado (×1,5, aviso ≥ 0,6 s) e flanco contra quem bloqueia; finta (0,28 s + golpe real anunciado) contra quem esquiva no aviso; ritmo variável |
| Goblin Archer | espacial | disparo antecipado: velocidade × tempo de voo × fator, **máx. 64 px**, mais desvio para a esquiva preferida; flecha reta; mira variável (0,35–0,8 s); procura posição a 150–240 px com visão, ≥ 3 saídas e cobertura; evita ficar atrás de aliados depois de ver a Ruptura |
| Dungeon Keeper | adaptativa | ver seção 8 |

**Personalidade:** 7 traços (agressividade, coragem, paciência, precisão, defesa, flanqueio, adaptabilidade),
gerados da seed em torno do perfil da espécie, com variação de ±0,2.

## 7. Percepção, navegação e coordenação

- **Percepção:**
  - antes do alerta: alcance de detecção, campo de visão de 140° e linha de visão;
  - depois do alerta: alcance ×1,3, sem cone, mas ainda exige linha de visão;
  - ALERT dura o tempo de reação;
  - sem visão, o inimigo vai à **última posição conhecida** e investiga por 3 s;
  - golpes do jogador fazem **som** (raio de 170 px): inimigos desatentos vão investigar o local.
- **Navegação:**
  - em linha reta quando há visão livre e nenhuma área perigosa no caminho;
  - caso contrário, A* de 8 direções sem cortar quinas;
  - recalcula a cada 0,4–0,8 s ou quando o alvo anda mais de 48 px;
  - limite de 4 buscas por quadro;
  - o Véu Glacial custa 6× (é evitado quando há alternativa);
  - destino inalcançável: vai ao ponto alcançável mais próximo;
  - **preso** (menos de 1,5 px em 1 s): desvio lateral; após 3 vezes, reposiciona.
- **Coordenação:**
  - no máximo **2 atacantes corpo a corpo** com permissão ao mesmo tempo (3 a partir do 4º andar com 5+ inimigos);
  - a permissão é pega no início do golpe e liberada na recuperação, interrupção, morte, troca de estratégia ou
    após 3 s;
  - papéis redistribuídos a cada 0,5 s: atacante principal, até 2 flanqueadores (lados opostos), suporte à
    distância, recuperando, aguardando;
  - os flanqueadores atacam pelos lados, nunca pelas costas, para não haver cerco inevitável.

**Reações à Ressonância:**
- Ruptura → evitar alinhamento com aliados;
- Colapso → evitar agrupamento;
- Véu → sair da área e evitá-la quando houver caminho.

As reações valem só depois de o inimigo **ver** a habilidade. Nenhuma janela de esquiva, bloqueio, dano ou duração
é alterada.

## 8. Dungeon Keeper

- Arena própria no 5º andar (sala mais distante), com 4 pilares de cobertura.
- HP 350, ataque 15, defesa 2; imune a repulsão; lentidão máx. 20%.

| Fase | Vida | Comportamento |
|---|---|---|
| 1 — Observação | 100–70% | golpe, golpe pesado, golpe em área, guarda; mais espera; adaptação ×0,5; confia 60% na memória coletiva |
| 2 — Adaptação | 70–35% | + rajada (3 projéteis), investida, finta, contra-ataque; adaptação ×0,85; **abandona** a estratégia que falhar 3× sem acerto na fase |
| 3 — Ruptura | 35–0% | mais agressivo (+0,12 nas ofensivas), recargas ×0,75, rajada de 5, avisos ainda ≥ 0,65 s; adaptação ×1,0 |

**Ataques (todos anunciados):**

| Ataque | Aviso | Efeito |
|---|---|---|
| Golpe em área | 0,9 s (0,75 na fase 3) | círculo roxo, raio 90 |
| Rajada | 0,6 s | brilho; projéteis retos com antecipação ≤ 48 px |
| Investida | 0,8/0,65 s | faixa roxa com a direção **travada**; 320 px/s por 0,7 s; para em paredes; recuperação 0,9 s |

**Prioridades por perfil (com base na memória coletiva):**
- contra jogador agressivo: guarda, contra-ataque e área;
- contra defensivo: golpe pesado e investida;
- contra evasivo ou cauteloso: rajada, investida e finta.

**Mudança de fase:**
- aviso "O GUARDIÃO ESTÁ SE ADAPTANDO";
- onda de choque, tremor de tela e partículas violetas;
- **som original sintetizado** (estrondo grave + tom descendente).

## 9. Justiça (regras que a IA não pode quebrar)

- Nenhum aviso abaixo de **0,30 s** (`Enemy.MIN_WINDUP_SECONDS`).
- Recargas e recuperação sempre respeitadas; a guarda tem recarga e protege só a frente.
- Projéteis nunca perseguem; a investida não muda de direção.
- Atributos (vida, dano, velocidade, defesa, alcance, intervalo) **nunca** mudam com a adaptação (AI38).
- A IA não lê o teclado nem a posição do jogador sem linha de visão (exceto som de combate, que dá só o local).
- Pausa e inventário congelam a IA. Salas inativas não são processadas.
- **Santuário (0.6.0):** a IA não é atualizada na sala segura e não recebe nenhum evento de lá. Ela nunca acessa
  ouro, inventário, compras, estoques, equipamentos não usados, modificações não demonstradas nem o Santuário: o
  teste SI01 varre o bytecode do pacote `ai` para garantir isso. As armas e modificações chegam à IA só pelas
  consequências reais no combate (dano, alcance, áreas do Véu com raio e duração verdadeiros, uso da habilidade).

## 10. Retorno ao jogador

- **Ícones:** "!" (golpe a caminho), "?" (investigando), olho (decisão adaptada), arco de guarda.
- **Avisos no chão:** área do golpe pesado, círculo do golpe em área, faixa da investida, brilho da rajada.
- **Mensagens ocasionais** (cada uma no máx. 1× por andar, com intervalo mínimo de 18 s):
  - "A MASMORRA ESTÁ APRENDENDO";
  - "SEUS MOVIMENTOS FORAM OBSERVADOS";
  - "O INIMIGO RECONHECEU SEU PADRÃO";
  - "MUDE SUA ESTRATÉGIA";
  - "O GUARDIÃO ESTÁ SE ADAPTANDO" (sempre mostrada, por ser um marco).
- **F3 (desligado por padrão):**
  - custo da IA por quadro (último, média, máximo);
  - buscas A*, reservas, limite do andar;
  - perfil, padrão atual e memória coletiva;
  - por inimigo: estado, estratégia, utilidade, papel, adaptação e decisão adaptada (*).
  - **F4** (com o F3 aberto) mostra o campo de visão, a linha de visão, a rota, a última posição conhecida e o
    nome da estratégia sobre cada inimigo.
- **Relatório final** "O que a masmorra aprendeu sobre você" (Game Over e Vitória), só com dados registrados.

## 11. Parâmetros (`ai.core.AIConfig.DEFAULT`)

| Parâmetro | Valor |
|---|---|
| Intervalo de decisão / permanência mínima / penalidade de troca / ruído | 0,20–0,50 s / 0,40 s / 0,12 / ±0,06 |
| Tempo de reação | 0,20 s |
| Recalcular rota / buscas por quadro | 0,4–0,8 s / 4 |
| Atacantes corpo a corpo | 2 (+1 a partir do 4º andar com 5+ inimigos) |
| Memória imediata / histórico de ações / observações mínimas / meia-vida do perfil | 10 s / 24 / 12 / 25 s |
| Pesos: mín / máx / acerto / falha / retorno ao neutro | 0,60 / 1,60 / +0,12 / −0,10 / 40 s |
| Antecipação máxima / investigação / audição | 64 px / 3 s / 170 px |
| Limites por andar | 10 / 25 / 40 / 55 / 70% |
