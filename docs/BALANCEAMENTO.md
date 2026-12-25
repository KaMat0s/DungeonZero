# Balanceamento

## 1.4.4 — Maestria das ressonâncias (§4) e auditoria das 14 armas (§5)

**Simulação, não partidas humanas.** Nenhum multiplicador de ressonância, arma, armadura ou chefe mudou (Ruptura 300%,
Colapso 260%, como na 1.4.2). Duas mudanças de regra, ambas sem número novo de dano (a melhoria de nível "Harmonia" e o encantamento "Harmonia do Abismo" não mudaram):

- **Habilidade harmonizada:** uma habilidade formada com uma frequência **estável** (esquiva perfeita precisa ou bloqueio perfeito)
  sai "harmonizada" e, ao acertar, abre a guarda de cada inimigo atingido por 2,5 s — a mesma postura exposta (pressão
  de postura em dobro) das janelas de quebra dos chefes. Aviso "GUARDA ABERTA".
- **Sabre:** o golpe final da sequência (Talho) virou um arco de 150° com até 3 alvos (antes uma cópia estreita do golpe
  final da Espada). Mesmo dano, mesma postura, mesmo avanço.

### Por que outro método

Na 1.4.3 a conclusão foi "a maestria não encurta as lutas nem aumenta as vitórias". As partidas inteiras do bot não
conseguem mostrar diferenças pequenas: ~90–95% vencem em qualquer variante, e qualquer diferença de regra muda o resto
da partida (outro equipamento, outra sala, outro nível), então duas partidas com a mesma seed deixam de ser comparáveis
depois dos primeiros andares. As partidas inteiras desta versão confirmam isso (tabela E abaixo): as vitórias sobem e
descem até 4 entre variantes sem direção estável.

**Arena de ressonância** (`src/test/java/dungeonzero/core/ResonanceArena.java`, ferramenta de desenvolvimento, fora da
build comercial): para cada seed o bot joga uma partida normal e grava o começo dos andares 3, 5, 8, 10, 13, 15, 18, 20,
23, 25, 28 e 30 (nível, equipamento, poções e ouro reais). Cada andar gravado é jogado **três vezes do mesmo ponto**, com
a mesma seed e a mesma arma; só a ressonância muda:

- `maestria` — regra da 1.4.4 (habilidades + habilidade harmonizada);
- `sem_harmonia` — regra da 1.4.3 (habilidades sem a guarda aberta da habilidade harmonizada);
- `sem_habilidades` — Ruptura e Colapso neutralizados (multiplicador 0,01) e sem harmonização.

60 seeds (1101–1160) × 12 andares = 720 andares por perfil, 3 vezes cada; quatro perfis: habilidade do bot 0,70 e 0,55,
com e sem **decisões de maestria** (o bot busca as frequências no combate, espera o tempo perfeito e guarda a
habilidade para o chefe — `-Dbot.res.combat=true`). Diferença pareada por andar, intervalo de confiança de 95% por
reamostragem (4000). Dados: `docs/balanceamento-1.4.4-arena-ressonancia-{s70,m70,s55,m55}.csv` (uma linha por andar,
seed e variante) e `-resumo.csv`.

**Achado ao montar a arena (corrigido):** o salvamento guardava a **configuração** da ressonância junto com a partida
(`res.config` e `res.tracker.config`). Ao continuar, os números do salvo substituíam os da versão — um salvo feito
antes de uma mudança de balanceamento continuava com os multiplicadores antigos (a 1.4.2 mudou Ruptura/Colapso; um
salvo da 1.4.1 aberto na 1.4.2 ou 1.4.3 seguia com os valores antigos até uma partida nova). Agora a configuração é
`transient` (não vai ao salvo) e um salvo antigo abre com os números da versão (teste PS04). As partidas inteiras
(E1–E3) não foram afetadas: todos os salvamentos delas eram da própria variante.

### Resultado: lutas contra chefes (andares 5, 10, 15, 20, 25 e 30; 360 pares por perfil)

Diferença das habilidades: `maestria − sem_habilidades` (negativo = melhor com as ressonâncias).

| Perfil | dano recebido | poções | duração da luta (vencidas nas 3) | mortes (de 360) maestria / sem harmonia / sem habilidades |
|---|---|---|---|---|
| 0,70 **com decisões de maestria** | **−15,2 [−20,4; −9,9]** (−7,2%) | **−0,24 [−0,33; −0,14]** | **−2,3 s [−3,6; −1,0]** (−4,8%) | 2 / 1 / 5 |
| 0,55 **com decisões de maestria** | **−10,3 [−15,4; −5,2]** (−4,3%) | **−0,16 [−0,25; −0,07]** | **−2,1 s [−3,2; −0,8]** (−4,4%) | 11 / 11 / 16 |
| 0,70 sem decisões de maestria | −2,2 [−6,8; +2,4] | −0,06 [−0,15; +0,02] | +0,1 s [−0,9; +1,2] | 6 / 7 / 5 |
| 0,55 sem decisões de maestria | **−4,2 [−8,2; −0,3]** | **−0,09 [−0,16; −0,01]** | −0,7 s [−1,5; +0,0] | 9 / 10 / 9 |

Andares comuns (3, 8, 13, 18, 23, 28): com decisões de maestria −6,6 [−10,8; −2,3] (0,70) e −5,6 [−10,0; −1,4] (0,55) de
dano recebido por andar e −2,2 s de combate; sem decisões de maestria −8,1 [−12,3; −3,8] (0,70) e −2,8 [−6,4; +0,7]
(0,55).

Harmonização isolada (`maestria − sem_harmonia`): **pequena**. Quebras de postura +0,03 [+0,00; +0,07] por luta de chefe e
+0,12 [+0,07; +0,18] por andar comum (0,70 com maestria); dano recebido nas lutas de chefe −3,5 [−6,8; −0,2] no perfil
0,70 sem decisões de maestria e sem diferença nos outros três (intervalos cruzando zero); mortes 33 × 33 no total. Ela
só aparece em 10–35% das lutas de chefe, conforme o perfil (o bot precisa da esquiva precisa ou do bloqueio perfeito antes de formar a
habilidade).

**Conclusão honesta:**
- **A maestria dá vantagem real e mensurável** quando as habilidades são usadas de propósito: lutas de chefe ~5% mais
  curtas, 4–7% menos dano recebido, menos poções e menos mortes (13 contra 21 em 720 lutas, somando os dois perfis com maestria),
  sem multiplicador novo. É uma vantagem moderada — não decide a luta sozinha nem torna as outras escolhas inúteis.
- Sem as decisões de maestria (usar a habilidade assim que fica pronta) a vantagem nos chefes some ou fica pequena; nas
  salas comuns continua.
- A conclusão da 1.4.3 ("a maestria não encurta as lutas") era limitação do método (partidas inteiras), não do jogo.
- A **harmonização** acrescenta pouco aos números; fica pela leitura ("GUARDA ABERTA" diz ao jogador que a perfeita
  "carregou" a habilidade) e pelas quebras de postura a mais. Precisa de playtest (`docs/PLAYTEST-1.4.4.md`, R1–R3).

### Partidas inteiras (E1–E3) — mantidas como registro

`BalanceBot`, andares 1–30, perfil Equilibrado, 40 seeds por linha; "soma" = soma das medianas das seis lutas de chefe.
Dados: `docs/balanceamento-1.4.4-ressonancias-partidas.csv`.

| Experimento | Variante | Vitórias | Soma das durações (s) | Soma do dano | Dano das habilidades |
|---|---|---|---|---|---|
| E1 (1001–1040), habilidade 0,55 | regra 1.4.3 / sem habilidades | 36 / 31 | 257 / 256 | 833 / 782 | 3,6% / 0% |
| E1, habilidade 0,70 | regra 1.4.3 / sem habilidades | 38 / 39 | 255 / 257 | 747 / 778 | 4,5% / 0% |
| E1, habilidade 0,85 | regra 1.4.3 / sem habilidades | 40 / 39 | 257 / 266 | 644 / 685 | 5,0% / 0% |
| E2 (1001–1040), 0,55 | harmonizada / sem harmonização | 32 / 36 | 247 / 257 | 783 / 833 | 3,7% / 3,6% |
| E2, 0,70 | harmonizada / sem harmonização | 39 / 38 | 252 / 255 | 696 / 747 | 4,5% / 4,5% |
| E2, 0,85 | harmonizada / sem harmonização | 38 / 40 | 255 / 257 | 694 / 644 | 4,9% / 5,0% |
| E2, 0,70 com maestria | harmonizada / sem harmonização | 38 / 37 | 247 / 255 | 751 / 767 | 5,9% / 6,0% |
| E3 (1041–1080), 0,70 | harmonizada / sem harmonização | 35 / 38 | 248 / 251 | 691 / 797 | 4,6% / 4,6% |
| E3, 0,70 com maestria | harmonizada / sem harmonização | 36 / 38 | 247 / 247 | 772 / 744 | 6,1% / 6,3% |
| E3, 0,55 | harmonizada / sem habilidades | 32 / 33 | 245 / 256 | 776 / 839 | 3,9% / 0% |

Leitura: com 40 partidas, uma partida = 2,5 pontos e o desvio da diferença entre duas variantes é ~2–3 vitórias. As
mortes a mais em algumas linhas com a habilidade harmonizada foram em salas comuns e não se repetiram na arena controlada (mortes 33 ×
33). Nenhuma linha muda a conclusão acima.

### Auditoria das 14 categorias (§5)

`src/test/java/dungeonzero/core/WeaponAudit.java` (ferramenta de desenvolvimento) mede 21 traços de cada categoria a
partir do próprio código — DPS e alcance relativos à mediana da mesma raridade, área coberta pelo golpe, tempo
comprometido, empurrão, postura por segundo, interrupção, perfuração, velocidade de passo, eficiência do bloqueio,
recarga/dano/postura/abertura/avanço/defesa da habilidade da arma, afinidade de ressonância e (novo na 1.4.4) o tamanho
da sequência e a área do golpe final. Os traços são padronizados (média 0, desvio 1) e comparados por distância
euclidiana. Tabela completa: `docs/balanceamento-1.4.4-auditoria-armas.csv`.

| Categoria | Papel (o que nenhuma outra faz igual) | Habilidade |
|---|---|---|
| Adaga | rapidíssima, curta, pune pelas costas | Investida entre inimigos (atravessa sem levar dano) |
| Espada | equilibrada; sequência termina em estocada | Corte de abertura |
| Sabre | rápida e móvel; **sequência termina em talho de 150°** | Corte em retirada (recua cortando em arco) |
| Machado | arco largo, pesado, interrompe | Golpe de execução (dano alto em quem está fraco ou quebrado) |
| Lança | alcance longo em linha | Estocada penetrante (atravessa a fila) |
| Martelo | lento, empurrão e postura altíssimos, perfura armadura | Impacto sísmico (onda que interrompe todos) |
| Foice | o maior alcance corpo a corpo em arco, lenta | Corte circular |
| Lâminas duplas | o maior DPS, alterna os lados, curtíssimo | Sequência de lâminas |
| Espadão | arco pesado, postura alta | Golpe devastador |
| Rapier | estocada estreita de alvo único, perfura | Contra-ataque preciso (aparar e responder) |
| Alabarda | varre em arco e estoca à distância | Varredura e estocada |
| Mangual | giro quase circular, recuperação longa | Giro crescente |
| Manoplas | alcance mínimo, sequência rápida, postura enorme no fim | Sequência de impactos |
| Besta | à distância com virotes e recarga | Disparo carregado |

**Pares mais próximos** (distância ÷ mediana de todos os pares; "mútuo" = um é o vizinho mais próximo do outro):

| Par | antes da mudança | depois | mútuo? |
|---|---|---|---|
| Espada × Sabre | **0,46** | 0,50 | sim |
| Espada × Lança | 0,54 | 0,54 | não |
| Lança × Alabarda | 0,57 | 0,57 | não |
| Alabarda × Mangual | 0,63 | 0,63 | não |
| Machado × Foice | 0,75 | 0,75 | não |

Só **Espada × Sabre** ficava abaixo de 0,5 e era par mútuo: o golpe básico já era parecido (frente, 34 × 40 px de
largura, 0,12 × 0,15 s) e o golpe final do Sabre era uma estocada estreita como a da Espada. Correção mínima: o Talho
virou arco de 150° com até 3 alvos (mesmo dano 1,25, postura 1,3 e avanço 8 — só a geometria). Alabarda × Mangual e
Machado × Foice, que pareciam próximos contando só o primeiro golpe (0,55 e 0,63), se separam quando a sequência
inteira entra na conta (0,63 e 0,75) e têm habilidades de papéis diferentes; não foram mexidos.

**Força não mudou** (arena de armas, `WeaponArena`, mesmo ponto de partida, 40 seeds × andares 4 e 10, código antes e
depois do Talho novo; `docs/balanceamento-1.4.4-sabre-antes.csv` e `-depois.csv`):

| Andar 10 | dano recebido antes → depois | combate (s) | luta do chefe (s) |
|---|---|---|---|
| Sabre Carmesim | 126 → 131 | 53,6 → 53,4 | 33,2 → 33,0 |
| Sabre de Cristal | 115 → 111 | 47,4 → 46,8 | 28,7 → 28,3 |
| Espada amaldiçoada (referência) | 153 → 150 | 57,5 → 57,4 | 36,2 → 36,0 |
| Espada de ferro (referência) | 146 → 146 | 58,9 → 58,7 | 37,8 → 37,7 |

No andar 4 os números ficaram iguais (±0,3 s). Nenhuma morte em nenhuma das 800 jogadas. Os sabres já estavam entre as
armas fortes desses andares; a mudança dá identidade sem deixar a categoria mais forte. Testes: WI01 (o Talho pega três
inimigos à frente e dos lados; a Espada só o da frente) e WI02 (o par mais próximo não volta abaixo de 0,48).

## 1.4.3 — Ressonâncias defensivas (§7): investigação e ajuste pontual; nenhum multiplicador mudou

**Simulação, não partidas humanas.** `BalanceBot`, andares 1–30, **60 seeds (1001–1060)** por perfil e variante,
mesmas seeds e mesmo equipamento inicial em todas as variantes. Com 60 partidas, uma partida = 1,7 ponto; diferenças de
até ~3 vitórias entre variantes estão dentro do ruído. Contagens das ressonâncias vêm de uma cópia instrumentada das
classes de combate (fora do repositório, só conta eventos; não muda nenhuma regra). Dados:
`docs/balanceamento-1.4.3-ressonancias-antes.csv`, `-depois.csv` (uma linha por andar e partida) e `-resumo.csv`.

Perfis: **Equilibrado** (`BALANCED`), **Equilibrado com maestria** (mesmos atributos e equipamento; só muda a decisão de
combate: prefere bloquear para o cinza, espera o tempo perfeito, guarda a habilidade para o chefe —
`-Dbot.res.combat=true`), **Defensivo** e **Ressonâncias intencionais** (`RESONANT`).

### Por que as frequências defensivas eram raras (medido)

| Equilibrado, 60 partidas (antes) | Quantidade |
|---|---|
| Frequência vermelha (golpes) gerada | 27.118 |
| Esquivas perfeitas / bloqueios perfeitos | 1.728 / 562 |
| Ruptura Carmesim (azul + vermelho) | 1.673 |
| Colapso Titânico (cinza + vermelho) | 584 |
| **Véu Glacial (azul + cinza)** | **17** (menos de 1 a cada 3 partidas) |

1. **Oportunidades existem:** o bot faz ~29 esquivas perfeitas e ~9 bloqueios perfeitos por partida.
2. **A causa é estrutural, não de recompensa:** o vermelho fica ativo quase o tempo todo (três golpes seguidos o
   geram) e toda frequência nova combina **na hora** com a que estiver ativa. Uma esquiva perfeita vira Ruptura e um
   bloqueio vira Colapso antes de existir a chance de juntar azul com cinza. O Véu só sai quando o jogador passa vários
   segundos sem golpear — exatamente o contrário do que o combate pede.
3. **Tempo para preparar:** a frequência dura o mesmo para todas; aumentar a duração só faria o vermelho esperar mais.
4. **Utilidade contra chefes:** o Colapso é a habilidade que mais acerta chefes (contagem `dano_habilidade_em_chefe`);
   o Véu (área que desacelera) quase não entra nas lutas porque quase nunca existe.

### Variantes testadas (nenhuma mexe em multiplicador, duração ou janela)

| Variante | Regra |
|---|---|
| antes | regra da 1.4.2 |
| **adotada** | só a **esquiva perfeita precisa** (frequência azul estável) descarta o vermelho pendente; o próximo bloqueio forma o Véu. Esquiva perfeita comum continua formando a Ruptura; bloqueio perfeito continua formando o Colapso |
| descartada | qualquer defesa perfeita estável (inclui o bloqueio perfeito) descarta o vermelho |

| Perfil | Vitórias antes / adotada / descartada | Véu antes / adotada / descartada | Colapso antes / adotada / descartada | Acertos de habilidade em chefes antes / adotada / descartada | Dano das habilidades (% do total) antes / adotada / descartada |
|---|---|---|---|---|---|
| Equilibrado | 59 / 57 / 58 | 17 / **30** / 40 | 584 / 536 / 500 | 191 / 172 / 171 | 4,8 / 4,5 / 4,3 |
| Equilibrado com maestria | 54 / 52 / 58 | 16 / **19** / 50 | 1.439 / 1.477 / 1.301 | 371 / 361 / 323 | 6,2 / 6,1 / 5,1 |
| Defensivo | 57 / 60 / 56 | 19 / **42** / 60 | 798 / 800 / 715 | 248 / 232 / 242 | 5,4 / 5,5 / 4,8 |
| Ressonâncias intencionais | 44 / 48 / 46 | 17 / **37** / 47 | 1.488 / 1.593 / 1.386 | 360 / 415 / 359 | 8,1 / 8,2 / 6,9 |
| **Total (240 partidas)** | **214 / 217 / 218** | **69 / 128 / 197** | **4.309 / 4.406 / 3.902** | **1.170 / 1.180 / 1.095** | — |

**Decisão:** adotada a regra da esquiva precisa (`ResonanceSystem.generate`, testes RD01–RD04). O Véu fica **1,9x mais
frequente** sem tirar o Colapso (o caminho que mais acerta chefes, +2%) e sem mudar as vitórias além do ruído. A
variante descartada deixa o Véu 2,9x mais frequente, mas corta 9% dos Colapsos e 6% dos acertos em chefes, porque o
bloqueio perfeito passava a jogar fora o vermelho que viraria Colapso.

Sem combos infinitos nem invulnerabilidade: a regra não cria frequência nova (só descarta uma), o Véu continua sendo
uma área de lentidão com a duração da 1.4.2, e a esquiva precisa exige o mesmo tempo apertado de antes.

### Atributos × decisões de combate (mesmas seeds, mesmo equipamento)

- **Só decisões de combate** (Equilibrado → Equilibrado com maestria, 60 seeds): acertos de habilidade em chefes
  **191 → 371 (1,9x)** e dano das habilidades **4,8% → 6,2%**; duração mediana das lutas contra os seis chefes
  praticamente igual (25/34/40/49/35/66 s → 24/35/40/47/35/65 s) e **vitórias 59 → 54** (a diferença de 5 fica perto
  de 2 desvios; as derrotas a mais foram em salas comuns, onde bloquear para gerar o cinza custa vida).
- **Só escolha de atributos** (Ressonâncias intencionais com a escolha de nível/equipamento do perfil e o combate
  padrão, 20 seeds, indicativo): 16/20 contra 19/20 do mesmo perfil só com as decisões de combate — escolher Harmonia
  primeiro custa vitórias.

**Conclusão honesta:** a maestria **aumenta o uso e o acerto das habilidades** (quase o dobro em chefes), mas, no bot,
**ainda não encurta as lutas nem aumenta as vitórias**. O requisito "vantagem real baseada em habilidade" fica
**parcial**: o bot reage sempre com a mesma probabilidade (0,70) e não mira as habilidades como uma pessoa; a
verificação com pessoas está no roteiro (`docs/PLAYTEST-1.4.3.md`, itens R1–R4). Não foi feito outro aumento de
multiplicador para forçar o número — o pedido proíbe aumentos indiscriminados, e os valores da 1.4.2 (Ruptura 300%,
Colapso 260%) continuam.

## 1.4.2 — Polimento Final e Playtest (investigação das ressonâncias; nenhum valor de arma, armadura ou chefe mudou)

**Simulação, não partidas humanas.** Mesmo bot e mesmo método da 1.4.1 (`BalanceBot`, andares 1–30, **20 seeds
1001–1020**). Com 20 partidas, **diferenças de até ~15 pontos são ruído** (uma partida = 5 pontos). Dados:
`docs/balanceamento-1.4.2-categorias.csv`, `-classica.csv` e `-checkpoints.csv` (uma linha por andar e partida).

### O que mudou (só isto)

| Valor | 1.4.1 | 1.4.2 | Onde |
|---|---|---|---|
| Dano da Ruptura Carmesim | 150% do ataque | **300%** | `ResonanceConfig.DEFAULT` |
| Dano do Colapso Titânico | 130% do ataque | **260%** | `ResonanceConfig.DEFAULT` |
| Melhoria de nível "Harmonia" | +8% duração das frequências e dano das habilidades | **+15%** | `balance.properties` (`upgrade.harmony`) |

Alcance, área, duração, lentidão do Véu, quantidade de golpes/bloqueios para gerar frequências, janelas de esquiva e
bloqueio perfeitos, raridades, armas, armaduras, vida e dano de inimigos e chefes: **iguais à 1.4.1**.

### Investigação: por que "Ressonâncias intencionais" vencia 55% e "Evolução equilibrada" 95% (1.4.1)

O documento pediu para separar estratégia do bot, custo das frequências, disponibilidade das combinações, eficiência
das habilidades e exposição a dano. Método: o mesmo perfil com cada comportamento próprio desligado por vez
(`-Dbot.res.off=…`, nova opção do bot) e um diagnóstico de dano por fonte (fora do repositório; contagens abaixo).

**1) Estratégia do bot (ablação, perfil Ressonâncias, 20 seeds, código da 1.4.1):**

| Variante | Vitórias | Andar médio | Vida média (andares 11–20) |
|---|---|---|---|
| Evolução equilibrada (referência) | 95% | 28.9 | 182 |
| Ressonâncias (como na 1.4.1) | 55% | 25.1 | 144 |
| sem as escolhas de nível próprias (Harmonia primeiro) | **95%** | 29.4 | 183 |
| sem o critério de equipamento próprio | 60% | 25.6 | 144 |
| sem bloquear de propósito / sem esperar o bloqueio perfeito | 65% / 65% | 24.4 / 25.6 | 144 / 139 |
| sem segurar a habilidade / sem sobrecarga nos relés | 55% / 60% | 25.3 / 25.1 | 143 / 144 |
| sem os 4 comportamentos de combate | 55% | 23.9 | 143 |
| sem nível e equipamento próprios | 90% | 28.9 | 182 |

A diferença inteira vinha das **escolhas de nível**: o perfil pegava Harmonia antes de Vitalidade e chegava ao meio da
campanha com **~38 de vida a menos** (exposição a dano). Os comportamentos de combate (bloquear, esperar o perfeito,
segurar a habilidade) ficaram dentro do ruído.

**2) Custo das frequências e disponibilidade das combinações** (Evolução equilibrada, 20 partidas, ~578 andares):
vermelha **8.489** (~14,7 por andar), azul **619** (~1,1), cinza **271** (~0,5). Habilidades preparadas: Ruptura 598,
Colapso 255, **Véu Glacial 8** (azul + cinza quase nunca coincidem). Quase nenhuma habilidade expirou sem uso (1 Ruptura,
1 Véu): o gargalo não é o tempo, é a raridade de azul/cinza — mudar isso exigiria mexer em esquiva/bloqueio perfeitos,
que o documento manda preservar.

**3) Eficiência das habilidades:** as habilidades eram **3,4% do dano total** (Evolução equilibrada) e 4,1% com o
"domínio" das ressonâncias ligado (`-Dbot.res.combat=true`: o perfil equilibrado usando os comportamentos do perfil
Ressonâncias). Dominar não trazia benefício medido: 95% = 95% de vitórias, mesma duração mediana de chefe (44,6 s ×
44,4 s) e **mais** dano recebido no chefe (134 × 143).

**4) Teste de multiplicadores** (mesmas seeds): Ruptura/Colapso 2,5/2,2 → parte das habilidades 4,4% (sem domínio) e
6,0% (com domínio), chefe mediano 42,3 s × 40,3 s; 4,0/3,0 → 9,1% no perfil Ressonâncias. Escolhido o meio-termo
**3,0/2,6** (o dobro da 1.4.1, abaixo do teto testado) mais Harmonia 15%, para que quem domina as ressonâncias ganhe
tempo de luta sem tornar as habilidades a fonte principal de dano.

### Resultado com os valores da 1.4.2 (Expedição Clássica)

| Perfil | 1.4.1 | **1.4.2** | Andar médio 1.4.1 → 1.4.2 |
|---|---|---|---|
| Evolução equilibrada | 19/20 (95%) | **19/20 (95%)** | 28.9 → 29.4 |
| Build ofensiva | 15/20 (75%) | **17/20 (85%)** | 26.4 → 28.1 |
| Build defensiva | 14/20 (70%) | **17/20 (85%)** | 27.4 → 28.9 |
| Build de mobilidade | 12/20 (60%) | **11/20 (55%)** | 23.9 → 24.5 |
| Ressonâncias intencionais | 11/20 (55%) | **15/20 (75%)** | 25.1 → 27.6 |
| Recompensas desfavoráveis | 0/20 (0%) | **1/20 (5%)** | 19.8 → 21.8 |
| Raridade elevada | 19/20 (95%) | **20/20 (100%)** | 29.6 → 30.0 |
| Espada inicial com forja | 1/20 (5%) | **1/20 (5%)** | 20.6 → 23.4 |
| Espada inicial sem forja | 0/20 (0%) | **0/20 (0%)** | 12.2 → 13.9 |

Duração mediana das lutas de chefe (s), andares 5/10/15/20/25/30:

| Perfil | 1.4.1 | 1.4.2 |
|---|---|---|
| Evolução equilibrada | 26 / 40 / 46 / 55 / 37 / 68 | 25 / 35 / 41 / 55 / 37 / 67 |
| Ressonâncias intencionais | 25 / 40 / 55 / 58 / 46 / 75 | **21 / 39 / 42 / 50 / 37 / 73** |

Leitura honesta: o perfil Ressonâncias subiu de 55% para 75% e encurtou as lutas de chefe (Mantenedor −13 s,
Malakar −8 s, Varkos −9 s). A distância que sobra para o equilibrado (20 pontos, perto do limite do ruído) continua
vindo das escolhas de nível do próprio bot (Harmonia antes de Vitalidade), não das habilidades. Nenhuma categoria ou
raridade foi enfraquecida.

### Por categoria (perfil equilibrado com a categoria forçada)

| Categoria | 1.4.1 | **1.4.2** | Andar médio 1.4.1 → 1.4.2 |
|---|---|---|---|
| Martelo | 18/20 (90%) | **19/20 (95%)** | 28.8 → 29.9 |
| Espada | 19/20 (95%) | **19/20 (95%)** | 29.1 → 29.4 |
| Lâminas duplas | 15/20 (75%) | **18/20 (90%)** | 28.5 → 28.5 |
| Machado | 16/20 (80%) | **17/20 (85%)** | 28.1 → 27.9 |
| Besta | 15/20 (75%) | **17/20 (85%)** | 27.6 → 28.9 |
| Foice | 18/20 (90%) | **17/20 (85%)** | 28.6 → 28.9 |
| Espadão | 19/20 (95%) | **16/20 (80%)** | 29.4 → 27.6 |
| Alabarda | 16/20 (80%) | **15/20 (75%)** | 27.2 → 27.4 |
| Adaga | 16/20 (80%) | **15/20 (75%)** | 28.7 → 27.9 |
| Mangual | 13/20 (65%) | **14/20 (70%)** | 26.4 → 26.6 |
| Lança | 14/20 (70%) | **14/20 (70%)** | 25.9 → 26.1 |
| Rapier | 12/20 (60%) | **13/20 (65%)** | 25.6 → 26.1 |
| Sabre | 15/20 (75%) | **13/20 (65%)** | 29.3 → 28.9 |
| Manoplas | 13/20 (65%) | **12/20 (60%)** | 26.1 → 27.9 |

Todas as variações estão dentro do ruído de 20 partidas (a maior queda, Espadão −15, é de 3 partidas; o andar médio de
Manoplas subiu 1,8). Por isso nenhuma categoria foi mexida.

### Campanha com checkpoints (recuperação com equipamento desfavorável)

| Perfil | Vitórias limpas | Vitórias com retomada | Sem vitória | Retomadas médias |
|---|---|---|---|---|
| Evolução equilibrada | 18 | 2 | 0 | 0.2 |
| Ressonâncias intencionais | 15 | 5 | 0 | 0.3 |
| Raridade elevada | 20 | 0 | 0 | 0.0 |
| Recompensas desfavoráveis | 1 | 11 | 8 | 3.9 |
| Espada inicial com forja | 1 | 14 | 5 | 3.6 |
| Espada inicial sem forja | 0 | 0 | 20 | 4.2 |

Com checkpoints, as duas situações de equipamento desfavorável (recompensas só comuns; espada inicial com forja)
terminam a campanha em 12/20 e 15/20 das partidas. A espada inicial **sem** forja continua sem vitória — é o caso
extremo de propósito (sem trocar de arma e sem forjar), mantido como limite inferior.

## 1.4.1 — Identidade e Acabamento (controlado: nenhum valor de arma ou armadura mudou; chefes com padrões novos e a mesma vida)

**Simulação, não partidas humanas.** Mesmo bot e mesmo método da 1.4 (`BalanceBot`, Expedição Clássica, andares 1–30),
**20 seeds (1001–1020)** por categoria e por perfil. A 1.4 usou 60 seeds nos perfis; para comparar de igual para
igual, as colunas "1.4.0 (seeds 1001–1020)" usam só as mesmas 20 seeds dos dados da 1.4. Com 20 partidas, **uma
diferença de até ~15 pontos é ruído** (uma partida = 5 pontos; mudar só a estratégia do bot, com as mesmas seeds, já
mexeu ±15 pontos em categorias que nada tinham a ver com a mudança — Lâminas duplas 90 → 75%).

Dados: `docs/balanceamento-1.4.1-categorias.csv` e `docs/balanceamento-1.4.1-classica.csv` (uma linha por andar e
partida, com a sala e o layout onde cada derrota aconteceu).

### O que mudou no jogo e no bot (nenhum número de arma, armadura ou vida)

1. **Defeito do jogo corrigido — esquiva contra golpes do chão.** Investigando a besta (pedido do item 9), o dano no
   Malakar foi separado por mecanismo (diagnóstico fora do repositório, 6 seeds): a besta levava **2 948 de dano da
   onda de choque (79 acertos) contra 760 (20) da espada**. Causa: os perigos de golpe único do chão (onda de choque,
   cristais, explosões, prensas, ecos) só olhavam a proteção depois de apanhar; **a invulnerabilidade da esquiva não
   valia contra eles**, embora o jogo prometa que "esquivar no momento certo atravessa a onda". Corrigido
   (`CorruptionSystem`; teste HD01–HD03). Isso vale para todas as armas e para o jogador humano.
2. **Estratégia do bot revista (ferramenta, não jogo).** Depois da correção a besta ainda levava ~4× mais ondas: com
   a mira travada o bot atirava sem parar e estava **no meio de um disparo em 55% dos quadros em que precisava
   esquivar** (golpe em andamento impede a esquiva — regra de todas as armas), e esquivava para fora, acompanhando
   o anel. Agora o bot não começa golpe novo com um anel a menos de 110 px e esquiva para dentro do anel — o que um
   jogador faz ao ver a onda chegando. Diagnóstico (20 seeds até o andar 20): mortes da besta no Malakar 6 → 3.
3. Salas: 8 layouts novos (as derrotas por layout estão nos CSVs; nenhum layout concentrou derrotas — ver lança).

### Experimento por categoria (bot equilibrado com a categoria travada desde o andar 1; 20 seeds)

| Categoria | 1.4.0 | 1.4.1 antes das correções | **1.4.1 final** | Andar médio | Mortes no Malakar (1.4.0 → antes → final) |
|---|---|---|---|---|---|
| Espadão | 95% | 90% | **95%** | 29,4 | 0 → 0 → 0 |
| Espada | 85% | 90% | **95%** | 29,1 | 0 → 1 → 0 |
| Martelo | 100% | 95% | **90%** | 28,8 | 0 → 0 → 0 |
| Foice | 100% | 90% | **90%** | 28,6 | 0 → 0 → 0 |
| Machado | 70% | 70% | **80%** | 28,1 | 0 → 0 → 0 |
| Alabarda | 70% | 75% | **80%** | 27,2 | 0 → 0 → 0 |
| Adaga | 75% | 75% | **80%** | 28,7 | 0 → 1 → 0 |
| Besta | 60% | 50% | **75%** | 27,6 | **7 → 9 → 3** |
| Lâminas duplas | 95% | 90% | **75%** | 28,5 | 0 → 0 → 0 |
| Sabre | 60% | 65% | **75%** | 29,3 | 0 → 0 → 0 |
| Lança | 85% | 60% | **70%** | 25,9 | 0 → 0 → 0 |
| Mangual | 70% | 70% | **65%** | 26,4 | 2 → 2 → 1 |
| Manoplas | 75% | 55% | **65%** | 26,1 | 0 → 0 → 0 |
| Rapier | 65% | 50% | **60%** | 25,6 | 2 → 1 → 1 |

("Antes das correções" = código da 1.4.1 com os chefes e as salas novos, antes da correção da esquiva e do bot.
Só a correção da esquiva, com o bot antigo, deu besta 65% e 6 mortes no Malakar.)

### Perfis (Expedição Clássica, 20 seeds)

| Perfil | 1.4.0 (60 seeds) | 1.4.0 (seeds 1001–1020) | 1.4.1 antes das correções | **1.4.1 final** | Andar médio |
|---|---|---|---|---|---|
| Evolução equilibrada | 78% | 85% | 90% | **95%** | 28,9 |
| Build ofensiva | 48% | 55% | 70% | **75%** | 26,4 |
| Build defensiva | 75% | 85% | 70% | **70%** | 27,4 |
| Build de mobilidade | 62% | 70% | 55% | **60%** | 23,9 |
| Ressonâncias intencionais | 57% | 60% | 60% | **55%** | 25,1 |
| Recompensas desfavoráveis | 0% | 0% | 0% | **0%** | 19,8 |
| Raridade elevada | 98% | 100% | 100% | **95%** | 29,6 |
| Espada inicial com forja | 2% | 0% | 0% | **5%** | 20,6 |
| Espada inicial sem forja | 0% | 0% | 0% | **0%** | 12,2 |

Duração dos chefes (mediana, evolução equilibrada): Guardião 26 s, Cavaleiro 40 s, Mantenedor 46 s, Malakar 55 s,
Varkos 37 s, Axioma 69 s — mais longos que na 1.4 nos que ganharam fases novas (Cavaleiro, Mantenedor, Axioma),
**sem nenhum aumento de vida** (vidas iguais às da 1.4, conferidas no teste BD10).

### Os pontos que o pedido mandou acompanhar

- **Martelo e foice (100% na 1.4):** 90% e 90%; as derrotas (2 cada) ficaram espalhadas (Cavernas e Fundição). Sem
  mudança: continuam entre as mais fortes, sem domínio isolado (espadão e espada também em 95%).
- **Manoplas (índice alto na arena da 1.4):** 75% → 55% → 65% no experimento por categoria; 5 das 7 derrotas nas
  Cavernas. A arena de armas não foi rodada de novo nesta versão (nenhum valor de arma mudou); pelo experimento, as
  manoplas não estão acima da faixa. Sem mudança.
- **Besta (maior taxa de mortes):** a concentração no Malakar (7 de 8 derrotas na 1.4, 9 de 10 antes das correções)
  tinha **causa no jogo** (esquiva sem efeito contra a onda) e na estratégia do bot. Depois: 75%, 3 mortes no
  Malakar. Ainda é a categoria que mais apanha da onda (o disparo trava a esquiva por cerca de 0,37 s); **não mexemos em
  valores**: o próximo passo honesto é ver pessoas jogando o Malakar com a besta.
- **Rapier e sabre:** rapier 60% (5 de 8 derrotas nas Cavernas), sabre 75% (todas as 5 derrotas na Fundição, nenhuma
  em chefe). Dentro do ruído das últimas versões (rapier 50–65%, sabre 60–75%); sem mudança.
- **Lança:** 85% (1.4) → 60–70%. Só com os layouts da 1.4 a lança fez 75% (diagnóstico antes da correção); as
  derrotas caíram em salas antigas e novas na proporção em que aparecem. Mudança dentro do ruído; acompanhar.
- **Raridade elevada (98%):** é o cenário artificial de receber sempre o melhor raro/épico/lendário — mas a diferença
  para quem joga com o que acha é pequena: no andar 29, ATK 75 / DEF 33 / vida 214 (raridade) contra 77 / 27 / 203
  (evolução equilibrada, que forja o que encontra), e a evolução equilibrada também vence 85–95%. **O número alto
  vem do bot em geral, não da raridade** — por isso nenhum item raro foi enfraquecido (o pedido proíbe enfraquecer
  "indiscriminadamente", e os dados não apontam um alvo).
- **Recompensas desfavoráveis:** 0% (andar médio 19,8; derrotas nos andares 18–22 e no Malakar), com DEF 6 contra 19
  da evolução equilibrada no andar 20. A campanha continua **exigindo evolução**: só comuns, sem trocar de
  equipamento, não basta — como pedido.

### Limites

- Bot: reação de 70% aos ataques anunciados, compras diretas no fim do andar, colocado na entrada de cada sala; não
  substitui pessoas. **Nenhum teste com pessoas** nesta versão.
- 20 seeds por linha: diferenças pequenas não são conclusivas; as tabelas servem para achar concentrações (como a
  besta no Malakar), não para afinar porcentagens.

---

# Balanceamento 1.4.0 — arena de armas, laboratório e bot (30 andares)

**Simulação, não partidas humanas.** Nenhum teste humano foi feito neste ambiente. Os números comparam armas, perfis
e versões entre si; a estratégia do bot pesa nos resultados — por isso a 1.4 mediu cada arma também numa **arena**
(mesmo ponto de partida, só a arma muda) e num **laboratório** estático (sem bot), e investigou o bot antes de mudar
o jogo.

Dados: `docs/balanceamento-1.4.0-arena-antes.csv`, `docs/balanceamento-1.4.0-arena-depois.csv`,
`docs/balanceamento-1.4.0-laboratorio.csv`, `docs/balanceamento-1.4.0-classica.csv`,
`docs/balanceamento-1.4.0-checkpoints.csv` e `docs/balanceamento-1.4.0-categorias.csv`.

## Método

- **Arena de armas** (`src/test/java/dungeonzero/core/WeaponArena.java`): para cada seed (16) e andar (4, 5, 9, 10,
  14, 15, 19, 20, 24, 25, 28, 30), o bot equilibrado joga desde o andar 1 até o começo do andar (nível, armadura,
  acessórios, poções e ouro de uma partida real), grava o ponto e, para **cada arma liberada no andar** (até duas
  raridades abaixo do teto), recarrega o mesmo ponto, troca só a arma (mesmo nível de forja que o bot tinha) e joga o
  andar inteiro, incluindo o chefe. A arma fica travada (o bot não troca pelo que achar). Medidas por andar e arma:
  mortes, dano recebido (fração da vida), tempo de combate, tempo e dano do chefe, virotes disparados/acertados,
  golpes pelo flanco. **Índice da categoria:** 100 = mediana do andar; 60% dano recebido + 40% tempo de combate,
  zerado nas mortes; média dos andares em que a categoria aparece.
- **Laboratório** (`WeaponLab`): sem bot e sem IA, tempo para derrubar um alvo resistente, um grupo de 4, um alvo
  blindado e a primeira quebra de postura, com o herói andando até o alvo na velocidade dele.
- **BalanceBot**: os mesmos 9 perfis e as **mesmas seeds da 1.3** (1001–1060), Clássica e com checkpoints; e o
  experimento por categoria (perfil equilibrado forçado a uma categoria, 20 seeds).
- **Investigação do bot antes de mudar o jogo:** a besta foi depurada virote a virote (`-Dbot.debug`), e o que era
  defeito do jogo (direção do golpe, mira) foi corrigido no jogo; o que era do bot (usar a coronhada quando colado)
  foi ensinado ao bot. Os "tempos esgotados" da 1.3 foram rastreados até a causa (nenhuma sala travada).

## Arena de armas — antes e depois (índice por categoria)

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

Antes = código da 1.4 antes do ajuste numérico (já com as armas novas e o flanco das adagas); depois = **versão
final** (todos os ajustes, inclusive chefes e a mira travada da besta). A dispersão caiu de **32–182** para
**86–127**. Fora da faixa 85–115 fica só **manoplas (127)**, fortes contra os chefes dos andares 10 e 20 — mas no
experimento por categoria (abaixo) elas ficam no meio (75%); as duas medidas discordam e a decisão fica para o
playtest humano. A **besta** chega a 104 na arena (acerto dos virotes 51–61% → 69–71% com a mira travada), mas tem
a maior taxa de mortes (6,8%): é a arma mais exigente.

Entre a penúltima rodada e a final, os índices das outras categorias mudaram 3–7 pontos sem nenhuma mudança nelas:
o índice é relativo à mediana do andar, e a besta subir e os chefes ficarem mais longos mexem nessa mediana.

## Chefes na arena (todas as armas liberadas no andar)

| Andar | Chefe | Luta (mediana) antes | depois | Faixa depois | Dano do chefe (× vida) antes → depois | Mortes no andar antes → depois |
|---:|---|---:|---:|---|---|---|
| 5 | Dungeon Keeper | 11,3 s | 23,2 s | 12–77 s | 0,55 → 1,00 | 0,0% → 0,0% |
| 10 | Cavaleiro Profanado | 36,4 s | 35,7 s | 17–82 s | 0,93 → 0,71 | 4,2% → 0,5% |
| 15 | Mantenedor Fúngico | 33,8 s | 47,3 s | 11–132 s | 0,32 → 0,35 | 0,7% → 0,0% |
| 20 | Malakar | 47,8 s | 47,8 s | 23–124 s | 0,97 → 0,98 | 8,3% → 4,9% |
| 25 | Varkos | 22,8 s | 32,9 s | 15–69 s | 0,82 → 1,07 | 2,7% → 1,1% |
| 30 | Axioma | 52,6 s | 61,8 s | 27–125 s | 0,93 → 1,02 | 7,5% → 3,2% |

"Depois" já inclui os ajustes do Mantenedor (1000 → 1500), de Varkos (2300 → 3300) e de Axioma (4600 → 5400).
Axioma é a luta mais longa (62 s de mediana, até 125 s); o Keeper dobrou (11 → 23 s).

## O que mudou e por quê (cada número veio da arena)

| Categoria | Mudança | Motivo medido |
|---|---|---|
| Besta | golpe na direção segurada; mira no ponto de encontro; coronhada; mira travada (segurar o golpe: anda sem virar e dispara sozinho); carga 4; recarga 1,1 s; virote ×1,7; queda a 200 px; virote 640 px/s; Besta de Caça (incomum, 3+) | 70% dos virotes do bot saíam sem alvo e o acerto era ~30%; sem defesa de perto; nenhuma besta antes do andar 9; sem como recuar atirando (experimento por categoria: 1/20) |
| Adaga | flanco +25%; esquiva −15%; golpe final 1,35 → 1,25; Adaga de Cristal Partido (rara, 6+) e Estilete de Cobre (épico, 21+) | sem nenhuma adaga acima de incomum (o experimento da 1.3 ficava com a incomum até o fim) |
| Manoplas | 17/0,22 → 11/0,31 (rara), 32/0,22 → 23/0,31 (épica); golpes do meio sem desconto de recuperação; golpe final 1,5 → 1,35 e postura 2,0 → 1,7 | índice 182, dano recebido 0,55× da mediana |
| Sabre | 10/0,35 → 9/0,42 e 19/0,34 → 16/0,41; golpe final 1,35 → 1,25; habilidade 1,4 → 1,2 | índice 160 |
| Machado | intervalos 0,85/0,86/0,82 → 0,74/0,75/0,72, +1/+2 de ataque; recuperação do golpe final 1,5 → 1,35 | índice 80, mortes 3,4% |
| Mangual | 1,05 → 0,86 | índice 85 |
| Lança | intervalos −0,05; golpe 14 → 18 px de largura | índice 87 |
| Foice | 0,80 → 0,74 | índice 96 (abaixo da média em alvo único) |
| Rapier, alabarda | intervalos +0,03/+0,04; ataque −1/−2 | índices 116–119 |
| Espadas lendárias | Lâmina do Abismo 24/0,60 → 28/0,52; Espada da Ressonância 16/0,50 → 22/0,48 | abaixo das raras no laboratório e na arena |
| Forja | passo por raridade: comum ≥ 5, incomum ≥ 4, rara 14%, épica 12%, lendária 10% | Recompensas desfavoráveis sem caminho (andar médio 17,7) |

## BalanceBot — Expedição Clássica (60 seeds por perfil, 1001–1060, as mesmas da 1.3)

As rodadas Clássica e com checkpoints foram feitas antes da **mira travada da besta** (última mudança da 1.4). Ela só
muda partidas em que o bot está com uma besta, o que aconteceu em 10 de 12.772 salas (Clássica) e 10 de 14.906
(checkpoints); as outras categorias dão resultados idênticos byte a byte (verificado com a espada, 20 seeds).

| Perfil | Vitórias 1.3.0 | Vitórias 1.4.0 | Andar médio 1.3 → 1.4 |
|---|---|---|---|
| Espada inicial sem forja | 0% | 0% | 13,1 → 12,6 |
| Espada inicial com forja | 2% | 2% | 18,0 → 21,8 |
| Evolução equilibrada | 72% | 78% | 27,3 → 28,0 |
| Build ofensiva | 52% | 48% | 23,5 → 22,3 |
| Build defensiva | 75% | 75% | 27,8 → 28,2 |
| Build de mobilidade | 53% | 62% | 23,7 → 25,5 |
| Ressonâncias intencionais | 53% | 57% | 25,4 → 24,3 |
| Recompensas desfavoráveis | 0% | 0% | 18,8 → 20,4 |
| Raridade elevada | 98% | 98% | 30,0 → 29,9 |

## Resultados por perfil

| Perfil | Vitórias | Andar médio | Keeper (5) vencido | Cavaleiro (10) vencido | Malakar (20) vencido | Varkos (25) vencido | s/inimigo comum | Dano/andar | Poções/partida | Quebras de postura/partida | Habilidades/partida |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 0/60 (0%) | 12.6 | 97% | 68% | 2% | 0% | 5.5 | 174 | 31.2 | 57.0 | 29.2 |
| Espada inicial com forja | 1/60 (2%) | 21.8 | 97% | 95% | 60% | 30% | 4.1 | 185 | 54.8 | 30.6 | 41.2 |
| Evolução equilibrada | 47/60 (78%) | 28.0 | 98% | 97% | 88% | 85% | 3.8 | 146 | 49.7 | 71.8 | 41.1 |
| Build ofensiva | 29/60 (48%) | 22.3 | 92% | 85% | 58% | 48% | 3.4 | 120 | 33.9 | 42.7 | 27.9 |
| Build defensiva | 45/60 (75%) | 28.2 | 98% | 97% | 92% | 83% | 4.1 | 152 | 52.5 | 78.7 | 51.6 |
| Build de mobilidade | 37/60 (62%) | 25.5 | 100% | 98% | 73% | 70% | 3.5 | 132 | 42.7 | 73.6 | 34.8 |
| Ressonâncias intencionais | 34/60 (57%) | 24.3 | 93% | 87% | 70% | 67% | 3.8 | 153 | 49.3 | 65.2 | 43.4 |
| Recompensas desfavoráveis | 0/60 (0%) | 20.4 | 100% | 97% | 50% | 15% | 4.0 | 178 | 49.0 | 29.8 | 38.3 |
| Raridade elevada | 59/60 (98%) | 29.9 | 100% | 100% | 100% | 98% | 4.3 | 121 | 38.2 | 182.6 | 30.8 |

## Chefes: duração e dano recebido (mediana das lutas vencidas e perdidas)

| Perfil | Keeper (5) s | Keeper dano | Cavaleiro (10) s | Cavaleiro dano | Mantenedor (15) s | Mantenedor dano | Malakar (20) s | Malakar dano | Varkos (25) s | Varkos dano | Axioma (30) s | Axioma dano |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 45 | 235 | 78 | 149 | 154 | 140 | 96 | 266 | - | - | - | - |
| Espada inicial com forja | 27 | 142 | 40 | 100 | 70 | 66 | 55 | 167 | 43 | 247 | 75 | 158 |
| Evolução equilibrada | 27 | 142 | 37 | 97 | 41 | 39 | 45 | 122 | 36 | 222 | 68 | 192 |
| Build ofensiva | 24 | 138 | 34 | 100 | 30 | 45 | 42 | 114 | 31 | 194 | 56 | 183 |
| Build defensiva | 31 | 128 | 39 | 90 | 45 | 37 | 52 | 132 | 42 | 264 | 82 | 243 |
| Build de mobilidade | 28 | 144 | 39 | 122 | 36 | 36 | 46 | 113 | 36 | 253 | 69 | 128 |
| Ressonâncias intencionais | 26 | 144 | 35 | 147 | 37 | 51 | 48 | 145 | 41 | 278 | 71 | 251 |
| Recompensas desfavoráveis | 28 | 138 | 40 | 100 | 60 | 68 | 55 | 162 | 43 | 280 | - | - |
| Raridade elevada | 14 | 60 | 30 | 57 | 65 | 60 | 63 | 173 | 51 | 335 | 93 | 321 |

**Keeper:** na 1.3 o bot vencia o Keeper em 100% das partidas de todos os perfis; agora ele é vencido em 92–100%
(o bot perde para ele em até 8% das partidas, conforme o perfil) e a luta dura 24–31 s nos perfis com equipamento
normal (mediana; na 1.3, cerca de 15 s).

## Causa das derrotas

| Perfil | Causas (partidas) |
|---|---|
| Espada inicial sem forja | sala comum (11–15) (28); sala comum (6–10) (9); Cavaleiro Profanado (8); tempo esgotado (6); sala comum (16–20) (4); Dungeon Keeper (2); Mantenedor Fúngico (2); sala comum (21–25) (1) |
| Espada inicial com forja | sala comum (26–30) (16); sala comum (16–20) (15); sala comum (21–25) (14); Varkos (4); Malakar (3); Dungeon Keeper (2); Axioma (1); Mantenedor Fúngico (1); sala comum (11–15) (1); sala comum (6–10) (1); tempo esgotado (1) |
| Evolução equilibrada | sala comum (16–20) (4); sala comum (26–30) (3); Axioma (1); Dungeon Keeper (1); Malakar (1); Varkos (1); sala comum (21–25) (1); sala comum (6–10) (1) |
| Build ofensiva | sala comum (16–20) (9); Dungeon Keeper (5); sala comum (11–15) (5); sala comum (21–25) (4); sala comum (6–10) (3); Malakar (2); Varkos (2); Cavaleiro Profanado (1) |
| Build defensiva | Axioma (4); Varkos (4); Malakar (2); Cavaleiro Profanado (1); Dungeon Keeper (1); sala comum (16–20) (1); sala comum (21–25) (1); sala comum (26–30) (1) |
| Build de mobilidade | sala comum (11–15) (9); sala comum (16–20) (5); sala comum (26–30) (5); Malakar (1); Varkos (1); sala comum (21–25) (1); sala comum (6–10) (1) |
| Ressonâncias intencionais | sala comum (16–20) (7); Dungeon Keeper (4); sala comum (6–10) (4); Axioma (3); sala comum (26–30) (3); sala comum (11–15) (2); Mantenedor Fúngico (1); Varkos (1); sala comum (21–25) (1) |
| Recompensas desfavoráveis | sala comum (16–20) (20); sala comum (21–25) (18); sala comum (26–30) (9); sala comum (11–15) (6); Varkos (3); Malakar (2); sala comum (6–10) (2) |
| Raridade elevada | Varkos (1) |

## BalanceBot — Expedição com checkpoints (60 seeds, até 6 retomadas, as mesmas da 1.3)

**Vitórias limpas e conclusões depois de retomadas ficam em colunas separadas e não são somadas.**

| Perfil | Limpas 1.3 | Limpas 1.4 | Após retomada 1.3 | Após retomada 1.4 | Sem conclusão 1.3 → 1.4 | Retomadas nas vitórias (1.4) | Andar médio 1.3 → 1.4 |
|---|---:|---:|---:|---:|---|---:|---|
| Espada inicial sem forja | 0% | 0% | 0% | 0% | 60 → 60 | — | 16,8 → 15,9 |
| Espada inicial com forja | 2% | 2% | 3% | 42% | 57 → 34 | 3,6 | 23,6 → 27,5 |
| Evolução equilibrada | 77% | 78% | 17% | 17% | 4 → 3 | 0,2 | 29,4 → 29,8 |
| Build ofensiva | 52% | 47% | 40% | 43% | 5 → 6 | 0,9 | 29,1 → 28,9 |
| Build defensiva | 73% | 77% | 18% | 22% | 5 → 1 | 0,3 | 29,1 → 30,0 |
| Build de mobilidade | 50% | 65% | 38% | 27% | 7 → 5 | 0,5 | 28,7 → 29,4 |
| Ressonâncias intencionais | 55% | 57% | 30% | 35% | 9 → 5 | 0,9 | 28,5 → 29,3 |
| Recompensas desfavoráveis | 0% | 0% | 5% | 37% | 57 → 38 | 3,9 | 24,1 → 27,7 |
| Raridade elevada | 98% | 98% | 2% | 2% | 0 → 0 | 0,0 | 30,0 → 30,0 |

O que mudou: **ajuda de recuperação** (depois de 2 derrotas no mesmo andar, uma vez por andar, só com checkpoints:
crédito de forja de um nível) e passo de forja maior nas raridades baixas. Os perfis fracos agora **concluem
depois de várias retomadas** (3,6–3,9 por vitória), mas **não vencem limpo** (0–2%) e a espada inicial sem forja
continua sem concluir — o checkpoint reduz a frustração sem virar vitória gratuita. A causa das derrotas desses perfis
continua nas salas comuns dos andares 26–30 (20 e 23 partidas), não nos chefes.

## Experimento por categoria (perfil equilibrado travado numa categoria, 20 seeds, 1001–1020)

O bot equilibrado só pode trocar de arma **dentro** da categoria (compra e achados), do andar 1 ao 30, Clássica.
Com 20 partidas o intervalo de confiança é largo (coluna "Intervalo 95%", Wilson): diferenças de 10–15 pontos não
são significativas.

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

Na 1.3 a faixa era **0–100%** (besta 0%, adaga 10%, manoplas 100%); na 1.4 é **60–100%**. A besta usa a mira
travada (segurar o golpe e recuar atirando), que o bot aprendeu nesta versão; sem ela, o mesmo experimento dava 5%
(1/20). O CSV publicado é o da versão final.
Martelo e foice venceram 20/20: no índice da arena ficam na mediana (100 e 101), ou seja, são armas seguras para o
estilo do bot (golpe largo, recua entre golpes), não as mais rápidas; ficaram como estão e são pontos de atenção do
playtest humano.

## Critérios — o que os números mostram

- **Espada inicial sem forja não trivializa** (0%, andar médio 12,6). **Com forja** e **comuns** chegam bem mais
  fundo (Malakar vencido em 60% e 50% das partidas, contra 15% e 28% na 1.3; Varkos em 30% e 15%, contra 2% e 5%),
  sem vitória fácil.
- **Raridade elevada continua quase sempre vitoriosa (98%)** — é sorte perfeita (o melhor item de cada raridade em
  todo andar). A 1.4 aproximou as comuns pela forja e cortou a forja das épicas e lendárias em vez de enfraquecer os
  achados raros. Fica registrado como limitação e para o playtest.
- **Categorias entre 86 e 127 na arena** (eram 32–182) e **entre 60% e 100% no experimento por categoria** (eram
  0–100%). A besta é viável (índice 104, 60% no experimento, mortes 31,5% → 6,8%) e a adaga tem progressão (10% →
  75%). Manoplas seguem acima da faixa na arena (127), não no experimento (75%).
- **Checkpoints**: os perfis fracos passaram a concluir depois de várias retomadas (37–42%), sem vitória limpa
  (0–2%); a espada inicial sem forja continua sem concluir.
- **Chefes**: Axioma é a luta mais longa; o Keeper deixou de cair em 11 s.
- Estes números são do bot. As pessoas decidem (roteiro em `docs/PLAYTEST-1.4.md`).

---

# Balanceamento 1.3.0 — simulação com bot, 30 andares

**Simulação, não partidas humanas.** Nenhum teste humano foi feito neste ambiente (sem tela real). Os números
comparam perfis, modos e categorias entre si; as estratégias do bot pesam nos resultados.

Dados por partida e andar: `docs/balanceamento-1.3.0-classica.csv`, `docs/balanceamento-1.3.0-checkpoints.csv` e
`docs/balanceamento-1.3.0-categorias.csv`. Programa: `src/test/java/dungeonzero/core/BalanceBot.java`; tabelas
geradas a partir dos CSV.

## Método

- **60 seeds por perfil** (1001–1060), 9 perfis, **os mesmos 30 andares**, mesma reação (0,70), mesmas condições
  iniciais, nos dois modos: **Clássica** (morte permanente) e **com checkpoint em todo andar** (até 6 retomadas por
  partida; depois disso a simulação desiste). 1 080 partidas.
- **Experimento por categoria de arma:** perfil equilibrado, 20 seeds, uma categoria forçada por vez (14 × 20 = 280
  partidas).
- **O que o bot passou a usar na 1.3:** combos (golpes seguidos na janela), habilidade da arma [F] quando pronta e
  com o alvo no alcance, besta (dispara de longe, recua recarregando), **bloqueio perfeito** nos perfis defensivo e de
  ressonâncias (espera o golpe chegar e bloqueia nos últimos ~0,14 s — sem dano, em vez de bloquear cedo e vazar
  dano), contra-ataques (ataca na janela aberta), Cadência (efeito automático das ações variadas), fusão de
  equipamento na Chloe (crédito da forja) e retomada pelo checkpoint de cada andar.
- **Perfil de ressonâncias** não toma dano de propósito: o bloqueio que gera o cinza é o perfeito (0 de dano).
- **Comparação com a 1.2:** a 1.2 mediu 20 seeds por perfil nos mesmos 30 andares (Clássica) e checkpoints só nos
  andares 1/6/11/16/21/26. As taxas de vitória dos 30 andares podem ser comparadas entre si; **não compare com as
  campanhas de 20 andares** de versões anteriores.

| Perfil | Vitórias 1.2.0 (20 seeds) | Vitórias 1.3.0 (60 seeds) |
|---|---|---|
| Espada inicial sem forja | 0% | 0% |
| Espada inicial com forja | 0% | 2% |
| Evolução equilibrada | 55% | 72% |
| Build ofensiva | 55% | 52% |
| Build defensiva | 50% | 75% |
| Build de mobilidade | 25% | 53% |
| Ressonâncias intencionais | 10% | 53% |
| Recompensas desfavoráveis | 0% | 0% |
| Raridade elevada | 25% | 98% |

## Resultado — Expedição Clássica (60 seeds por perfil, 1001–1060)

| Perfil | Vitórias (30) | Andar médio | Tempo de combate (vitórias) | Poções/partida | Ressonâncias/partida | Habilidade [F]/partida | Bloqueios perfeitos | Contra-ataques | Pulsos da Cadência | Quebras de postura |
|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 0/60 (0%) | 13,1 | — | 30,2 | 30 | 118 | 9 | 149 | 9 | 59 |
| Espada inicial com forja | 1/60 (2%) | 18,0 | 39 min | 41,5 | 38 | 168 | 11 | 160 | 12 | 53 |
| Evolução equilibrada | 43/60 (72%) | 27,3 | 30 min | 49,0 | 44 | 212 | 12 | 165 | 28 | 62 |
| Build ofensiva | 31/60 (52%) | 23,5 | 27 min | 37,6 | 31 | 147 | 9 | 118 | 20 | 46 |
| Build defensiva | 45/60 (75%) | 27,8 | 34 min | 53,1 | 52 | 243 | 19 | 182 | 33 | 75 |
| Build de mobilidade | 32/60 (53%) | 23,7 | 30 min | 41,4 | 35 | 167 | 9 | 141 | 21 | 58 |
| Ressonâncias intencionais | 32/60 (53%) | 25,4 | 31 min | 52,0 | 49 | 191 | 30 | 137 | 30 | 67 |
| Recompensas desfavoráveis | 0/60 (0%) | 18,8 | — | 43,9 | 39 | 176 | 11 | 168 | 13 | 51 |
| Raridade elevada | 59/60 (98%) | 30,0 | 35 min | 39,6 | 34 | 198 | 12 | 178 | 37 | 186 |

## Resultado — Expedição com checkpoint em todo andar (60 seeds, até 6 retomadas)

**Vitórias sem nenhuma derrota e conclusões depois de retomadas ficam em colunas separadas e não são somadas.**

| Perfil | Vitórias limpas | Concluídas após retomada | Sem conclusão | Retomadas médias | Andar médio |
|---|---|---|---|---|---|
| Espada inicial sem forja | 0 (0%) | 0 (0%) | 60 | 5,8 | 16,8 |
| Espada inicial com forja | 1 (2%) | 2 (3%) | 57 | 5,8 | 23,6 |
| Evolução equilibrada | 46 (77%) | 10 (17%) | 4 | 0,6 | 29,4 |
| Build ofensiva | 31 (52%) | 24 (40%) | 5 | 1,4 | 29,1 |
| Build defensiva | 44 (73%) | 11 (18%) | 5 | 0,8 | 29,1 |
| Build de mobilidade | 30 (50%) | 23 (38%) | 7 | 1,4 | 28,7 |
| Ressonâncias intencionais | 33 (55%) | 18 (30%) | 9 | 1,4 | 28,5 |
| Recompensas desfavoráveis | 0 (0%) | 3 (5%) | 57 | 5,7 | 24,1 |
| Raridade elevada | 59 (98%) | 1 (2%) | 0 | 0,0 | 30,0 |

## Mortes por andar

Clássica: andar onde a partida acabou. Checkpoints: cada derrota antes de retentar conta (mesmo andar pode aparecer várias vezes).

| Andar | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 | 29 | 30 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Clássica | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 6 | 12 | 11 | 7 | 7 | 24 | 25 | 13 | 16 | 27 | 34 | 34 | 19 | 12 | 3 | 8 | 6 | 3 | 6 | 1 | 9 | 5 | 7 |
| Checkpoints | 0 | 0 | 0 | 0 | 0 | 4 | 1 | 7 | 16 | 41 | 22 | 13 | 72 | 113 | 51 | 76 | 123 | 163 | 219 | 116 | 99 | 38 | 48 | 39 | 47 | 85 | 71 | 52 | 38 | 30 |

## Causa das derrotas (Clássica, todos os perfis)

| Causa | Derrotas |
|---|---|
| sala comum (16–20) | 116 |
| sala comum (11–15) | 71 |
| sala comum (21–25) | 28 |
| sala comum (26–30) | 21 |
| sala comum (6–10) | 20 |
| Malakar | 14 |
| Cavaleiro Profanado | 11 |
| Axioma | 7 |
| Mantenedor Fúngico | 4 |
| Varkos | 3 |
| tempo esgotado | 2 |

## Chefes (Clássica, todos os perfis)

| Chefe (andar) | Lutas | Vencidas | Tempo médio | Dano médio recebido |
|---|---|---|---|---|
| Keeper (5) | 540 | 540 (100%) | 14,9 s | 81 |
| Cavaleiro Profanado (10) | 520 | 509 (98%) | 46,2 s | 127 |
| Mantenedor Fúngico (15) | 438 | 433 (99%) | 42,8 s | 51 |
| Malakar (20) | 317 | 303 (96%) | 52,4 s | 158 |
| Varkos (25) | 274 | 271 (99%) | 29,2 s | 196 |
| Axioma (30) | 250 | 243 (97%) | 66,7 s | 214 |

## Por categoria de arma (experimento, perfil equilibrado, 20 seeds por categoria)

A partir do andar 2, a cada andar o bot recebe a melhor arma da categoria até a raridade da faixa (incomum até o 5, rara até o 10, épica até o 20, lendária depois); achados de outras categorias podem trocar a arma no meio do andar. Besta: só existe a partir do andar 9.

| Categoria | Vitórias | Andar médio | Poções/partida | Habilidade [F]/partida |
|---|---|---|---|---|
| GAUNTLETS | 20/20 (100%) | 30,0 | 33,5 | 162 |
| DUAL_BLADES | 19/20 (95%) | 29,4 | 45,4 | 167 |
| HAMMER | 19/20 (95%) | 29,7 | 39,4 | 174 |
| SABER | 19/20 (95%) | 29,8 | 42,2 | 232 |
| SCYTHE | 19/20 (95%) | 30,0 | 54,4 | 225 |
| SWORD | 19/20 (95%) | 29,4 | 44,9 | 233 |
| GREATSWORD | 18/20 (90%) | 29,4 | 49,0 | 170 |
| HALBERD | 15/20 (75%) | 27,4 | 46,5 | 202 |
| FLAIL | 11/20 (55%) | 24,4 | 45,7 | 166 |
| RAPIER | 11/20 (55%) | 24,6 | 46,6 | 184 |
| AXE | 9/20 (45%) | 25,6 | 60,0 | 193 |
| SPEAR | 9/20 (45%) | 23,0 | 45,2 | 171 |
| DAGGER | 2/20 (10%) | 22,8 | 48,4 | 162 |
| CROSSBOW | 0/20 (0%) | 10,4 | 16,4 | 61 |

## Economia (Clássica, média por partida)

| Perfil | Ouro recebido | Ouro gasto | Gasto na forja | Itens fundidos (crédito) |
|---|---|---|---|---|
| Espada inicial sem forja | 1775 | 681 | 0 | 0,0 |
| Espada inicial com forja | 2562 | 908 | 94 | 7,2 |
| Evolução equilibrada | 5814 | 2393 | 1826 | 11,5 |
| Build ofensiva | 4534 | 2044 | 1676 | 10,3 |
| Build defensiva | 5729 | 2544 | 1927 | 12,0 |
| Build de mobilidade | 4518 | 1948 | 1439 | 10,1 |
| Ressonâncias intencionais | 5203 | 2507 | 1751 | 10,9 |
| Recompensas desfavoráveis | 2854 | 976 | 108 | 7,6 |
| Raridade elevada | 6016 | 5617 | 5464 | 20,9 |

## Equipamentos (arma no fim da partida, Clássica)

Categorias: SWORD 213, HAMMER 133, SPEAR 74, SCYTHE 68, AXE 12, FLAIL 10, DUAL_BLADES 8, CROSSBOW 8, HALBERD 7, GREATSWORD 6, DAGGER 1.

Armas mais usadas: Espada enferrujada +5 (85), Martelo de Varkos (61), Espada enferrujada (60), Foice do Abismo Cristalino +5 (52), Lança Cristalina +5 (51), Lâmina do Abismo +5 (29), Martelo do Núcleo +5 (28), Martelo de Obsidiana +5 (27), Espada enferrujada +4 (26), Machado de Esporos +5 (12).


## Critérios de balanceamento — o que os números mostram

| Critério | Resultado no bot | Situação |
|---|---|---|
| Progressão de equipamento continua relevante | espada inicial sem forja 0%, com forja 2%, equilibrada 72%, raridade elevada 98% | atendido |
| Caminho de recuperação com recompensas ruins | "recompensas desfavoráveis" chega mais longe (andar 18,8 na Clássica; 24,1 com checkpoints) e conclui 5% com retomadas, mas **0% na Clássica** | **parcial** — fundição, encomenda da Chloe e garantia ajudam, não bastam para o bot |
| Nenhuma categoria domina todas | 6 categorias entre 90% e 100%; manoplas no topo (100%) | atendido (nenhuma isolada no topo), mas há categorias fracas |
| Categorias fracas | **besta 0%** (só existe do andar 9 e o bot joga mal à distância), **adaga 10%** (catálogo sem adaga rara/épica), lança e machado 45% | **não atendido** para besta e adaga |
| Mobilidade viável | 25% → 53% | atendido |
| Ressonâncias com vantagem real | 10% → 53% (mesmo nível de ofensiva e mobilidade); 30 bloqueios perfeitos por partida, mais que o dobro dos outros perfis exceto o defensivo | atendido no bot |
| Checkpoints reduzem frustração sem eliminar desafio | equilibrada 72% → 77% limpas + 17% após retomada; espada inicial continua sem concluir | atendido |
| Chefes interessantes / dificuldade por mecânica | Keeper causa 81 de dano em média (1.2: 46) e luta de 15 s; **ainda vencido em 100% das lutas**; Malakar e o Cavaleiro Profanado são os chefes que mais derrotam | **parcial** — o Keeper ficou mais perigoso, não letal para o bot |

## Mudanças de balanceamento feitas na 1.3 (medidas)

| Mudança | Motivo (medido) |
|---|---|
| Keeper: dois de cada três golpes rápidos viram sequência na fase 1 (era um de cada dois) | 40 seeds até o andar 5: dano do Keeper na espada inicial 101 → 127, sem mudar o andar médio |
| Mangual das Criptas: ataque 15 → 20 | experimento por categoria: mangual 30% → 55% |
| Besta do Vazio: ataque 18 → 22; virote ×1,35; mira assistida (cone de 46°) | besta 0% (andar 9,1 → 10,4); continua a mais fraca |
| Chefes: execução e dano secundário das armas novas pela metade | evitar que armas de efeito encerrem lutas de chefe |
| Bot: bloqueio perfeito só quando não dá para esquivar (defensivo e ressonâncias) | bloquear sempre que possível derrubou o defensivo de 7/20 para 4/20 nas mesmas seeds; só quando não dá para esquivar: 16/20 |

Os experimentos por categoria do mangual e da besta foram refeitos depois do ajuste; as outras categorias foram
medidas antes (as mudanças não as afetam, a não ser por achados dessas duas armas no meio do andar). As 1 080
partidas dos perfis foram medidas **depois** de todos os ajustes.

---

# Balanceamento 1.2.0 — simulação com bot, 30 andares

**Simulação, não partidas humanas.** Nenhum teste humano foi feito neste ambiente (sem tela real). Os números
servem para comparar perfis e versões entre si; as estratégias do bot pesam nos resultados.

Dados por partida e andar: `docs/balanceamento-1.2.0-classica.csv` (sem checkpoints) e
`docs/balanceamento-1.2.0-checkpoints.csv` (com checkpoints). Programa: `src/test/java/dungeonzero/core/BalanceBot.java`.

## Método

- **Expedição Clássica:** 20 seeds por perfil (1001–1020), 9 perfis, andares 1–30 (180 partidas).
- **Expedição com checkpoints:** 10 seeds por perfil (1001–1010), até 4 retomadas por partida (90 partidas).
  **Vitórias limpas e vitórias depois de retomadas aparecem em colunas separadas e nunca são somadas.**
- Mesma reação (0,70) em todos os perfis. Dois processos, juntados com `BalanceBot --merge`.
- Novidades do bot na 1.2: usa relés da Fundição quando tem a frequência certa (o perfil de ressonâncias também
  provoca sobrecarga), escolhe eventos de decisão por perfil, e no modo com checkpoints retoma depois de cada derrota
  (os andares refeitos substituem os da tentativa perdida).

## Resultado — Expedição Clássica (20 seeds)

| Perfil | Vitórias (30) | Andar médio | Malakar (20) vencido | Varkos (25) vencido |
|---|---|---|---|---|
| Espada inicial sem forja | 0/20 (0%) | 12,8 | 0% | 0% |
| Espada inicial com forja | 0/20 (0%) | 17,7 | 30% | 0% |
| Evolução equilibrada | 11/20 (55%) | 26,5 | 80% | 60% |
| Build ofensiva | 11/20 (55%) | 23,4 | 60% | 55% |
| Build defensiva | 10/20 (50%) | 26,3 | 85% | 75% |
| Build de mobilidade | 5/20 (25%) | 21,3 | 50% | 40% |
| Ressonâncias intencionais | 2/20 (10%) | 20,6 | 45% | 25% |
| Recompensas desfavoráveis | 0/20 (0%) | 17,0 | 15% | 0% |
| Raridade elevada | 5/20 (25%) | 27,7 | 100% | 75% |

## Resultado — com checkpoints (10 seeds)

| Perfil | Vitórias limpas | Vitórias com retomada | Sem vitória | Retomadas médias |
|---|---|---|---|---|
| Espada inicial sem forja | 0 | 0 | 10 | 3,8 |
| Espada inicial com forja | 0 | 0 | 10 | 4,0 |
| Evolução equilibrada | 3 | 5 | 2 | 1,4 |
| Build ofensiva | 3 | 6 | 1 | 1,2 |
| Build defensiva | 4 | 4 | 2 | 1,5 |
| Build de mobilidade | 0 | 4 | 6 | 3,5 |
| Ressonâncias intencionais | 0 | 5 | 5 | 3,6 |
| Recompensas desfavoráveis | 0 | 0 | 10 | 4,0 |
| Raridade elevada | 2 | 3 | 5 | 2,5 |

## Mudanças de balanceamento feitas na 1.2

| Mudança | Motivo (medido) |
|---|---|
| Andares 21–30: multiplicadores quase planos (vida 4,60 → 5,15; dano 2,70 → 2,85; 4–7 inimigos; elites 18–25%) e atributos base das 8 espécies reduzidos | Primeira medição (3 seeds): nem a "raridade elevada" passava do 25; dano por andar 400–540 |
| Varkos 2.600/46 → 2.300/38; Axioma 5.200/50 → 4.600/42 | Varkos matava 3 de 4 que chegavam a ele (dano médio 345 com vida ~210) |
| Ímpeto de esquiva: golpe até 0,8 s depois de esquivar +15%, +1% por ponto de velocidade acima da base (até +45%); Passo Ligeiro 8 → 10 | 1.1.0: mobilidade penalizada |
| Harmonia (eficiência de ressonância) passa a somar também ao dano das habilidades | 1.1.0: ressonâncias intencionais abaixo das outras builds |
| Forja: no mínimo +3 de ataque por nível (era +2) | 1.1.0: partidas com pouca sorte sem caminho de recuperação |
| Dungeon Keeper: vida 480 → 520, ataque 15 → 17 | 1.1.0: Keeper ainda fácil |
| Temperado (elite da Fundição), diretor de encontros, eventos e Legado do Zero | conteúdo da 1.2; efeitos medidos nas tabelas abaixo |

## Problemas da 1.1.0 — situação agora

| Problema | Situação | Evidência |
|---|---|---|
| Raridade elevada dominante | **Resolvido no bot** | 98% (20 andares, 1.1.0) → 25% nos 30 andares; ainda é o perfil que vai mais longe (andar médio 27,7) e o único que vence Malakar em 100% |
| Mobilidade penalizada | **Melhorou, ainda abaixo** | 25% (equilibrada 55%); chega a Varkos em 40% |
| Ressonância intencional mais fraca | **Não resolvido** | 10% na clássica (era 48% em 20 andares). O perfil bloqueia de propósito para gerar o cinza e recebe mais dano; com checkpoints vence 5/10 só com retomadas. Pode ser a estratégia do bot; não foi forçado a "dar certo" |
| Partidas com pouca sorte inviáveis | **Não resolvido** | Recompensas desfavoráveis: andar médio 17,0 (igual), 0 vitórias; a forja mais forte ajudou a espada inicial com forja (16,2 → 17,7; Malakar 0% → 30%), não o perfil sem achados |
| Keeper ainda fácil | **Parcial** | Continua vencido em 100% das lutas; duração mediana 14–42 s e dano 21–80 (antes 23 s / 44) |

## Critérios da 1.2

| Critério | Resultado |
|---|---|
| Campanha de 30 andares jogável do começo ao fim | Atendido: 44 vitórias em 180 partidas clássicas; 39 vitórias em 90 partidas com checkpoints (12 limpas, 27 com retomada) |
| Builds diferentes viáveis | Parcial: equilibrada, ofensiva e defensiva 50–55%; mobilidade 25%; ressonâncias 10% |
| Não é impossível vencer com a espada inicial | No bot, 0 vitórias (forjada ou não); a espada forjada chega ao 21–25. Não é matematicamente impossível (forja +15 de ataque, todas as melhorias de nível), mas o bot não consegue |
| Chefes da Fundição | Varkos: mediana 25–48 s, dano 120–304; Axioma: 55–103 s, dano 122–318 |
| Checkpoints não viram vitória gratuita | Com retomadas, 0 vitórias para os perfis fracos (espada inicial, pouca sorte); retomadas médias nas vitórias 0,8–3,2 |

---

## Relatório gerado — Expedição Clássica (20 seeds)


**Isto é uma simulação, não sessões reais de jogo.** O bot `BalanceBot` joga o jogo real (mesmo combate, IA, XP, loot, corrupção e chefes) apertando teclas, com simplificações:

- vai de sala em sala sendo colocado na entrada (não anda pelos corredores);
- compra direto nos sistemas, no fim de cada andar (forja da Chloe e poções do Luke);
- coleta itens e ouro automaticamente quando a sala acaba;
- reage aos ataques anunciados com a mesma probabilidade (0,70) em todos os perfis;
- só o perfil de ressonâncias gera frequências e guarda habilidades de propósito.

Partidas: 20 seeds por perfil (1001–1020), andares 1–30, mesmas seeds e condições iniciais em todos os perfis.

### Recursos de cada perfil

| Perfil | Troca equipamento | Forja | Raridade | Ressonâncias |
|---|---|---|---|---|
| Espada inicial sem forja | não | não | — | incidentais |
| Espada inicial com forja | não | sim | — | incidentais |
| Evolução equilibrada | sim (ATK/DEF/vida) | sim | o que achar | incidentais |
| Build ofensiva | sim (ATK, crítico) | sim | o que achar | incidentais |
| Build defensiva | sim (DEF, armadura pesada) | sim | o que achar | incidentais |
| Build de mobilidade | sim (velocidade, adagas) | sim | o que achar | incidentais |
| Ressonâncias intencionais | sim (acessórios de ressonância) | sim | o que achar | de propósito |
| Recompensas desfavoráveis | só comuns dos achados; compra na Chloe | sim | comum nos achados | incidentais |
| Raridade elevada | recebe o melhor raro/épico/lendário | sim | alta | incidentais |

Todos sobem de nível do mesmo jeito: progressão de nível e de equipamento são medidas separadas (ATK/DEF/vida abaixo incluem as duas).

**Modo: Expedição Clássica (sem checkpoints).**

### Fundição: relés e eventos (média por partida)

| Perfil | Relés usados | Eventos escolhidos | Provas cumpridas |
|---|---|---|---|
| Espada inicial sem forja | 0.0 | 0.0 | 0.0 |
| Espada inicial com forja | 0.9 | 0.5 | 0.0 |
| Evolução equilibrada | 7.4 | 5.1 | 0.1 |
| Build ofensiva | 5.8 | 4.1 | 0.1 |
| Build defensiva | 8.0 | 5.4 | 0.3 |
| Build de mobilidade | 3.9 | 2.4 | 0.1 |
| Ressonâncias intencionais | 3.4 | 2.3 | 0.0 |
| Recompensas desfavoráveis | 0.5 | 0.2 | 0.0 |
| Raridade elevada | 11.0 | 5.7 | 0.3 |

### Resultados por perfil

| Perfil | Vitórias | Andar médio | Keeper (5) vencido | Cavaleiro (10) vencido | Malakar (20) vencido | Varkos (25) vencido | s/inimigo comum | Dano/andar | Poções/partida | Quebras de postura/partida | Habilidades/partida |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 0/20 (0%) | 12.8 | 100% | 85% | 0% | 0% | 6.0 | 167 | 29.0 | 55.6 | 18.3 |
| Espada inicial com forja | 0/20 (0%) | 17.7 | 100% | 90% | 30% | 0% | 4.7 | 180 | 42.5 | 52.8 | 23.4 |
| Evolução equilibrada | 11/20 (55%) | 26.5 | 100% | 100% | 80% | 60% | 4.5 | 169 | 56.0 | 58.1 | 37.5 |
| Build ofensiva | 11/20 (55%) | 23.4 | 100% | 90% | 60% | 55% | 4.0 | 150 | 46.5 | 31.9 | 29.3 |
| Build defensiva | 10/20 (50%) | 26.3 | 100% | 90% | 85% | 75% | 4.9 | 179 | 59.7 | 65.2 | 40.2 |
| Build de mobilidade | 5/20 (25%) | 21.3 | 100% | 90% | 50% | 40% | 4.0 | 154 | 43.3 | 35.3 | 28.2 |
| Ressonâncias intencionais | 2/20 (10%) | 20.6 | 100% | 95% | 45% | 25% | 4.4 | 173 | 47.8 | 44.3 | 26.9 |
| Recompensas desfavoráveis | 0/20 (0%) | 17.0 | 100% | 100% | 15% | 0% | 4.6 | 161 | 36.0 | 45.3 | 22.5 |
| Raridade elevada | 5/20 (25%) | 27.7 | 100% | 100% | 100% | 75% | 5.6 | 161 | 54.9 | 148.9 | 31.1 |

### Causa das derrotas

| Perfil | Causas (partidas) |
|---|---|
| Espada inicial sem forja | sala comum (11–15) (15); sala comum (6–10) (3); sala comum (16–20) (2) |
| Espada inicial com forja | sala comum (16–20) (9); sala comum (21–25) (6); sala comum (11–15) (2); Cavaleiro Profanado (1); Malakar (1); sala comum (6–10) (1) |
| Evolução equilibrada | sala comum (16–20) (3); Varkos (2); sala comum (21–25) (2); Malakar (1); sala comum (26–30) (1) |
| Build ofensiva | sala comum (16–20) (4); sala comum (11–15) (2); Cavaleiro Profanado (1); sala comum (21–25) (1); sala comum (6–10) (1) |
| Build defensiva | sala comum (26–30) (3); Axioma (2); Cavaleiro Profanado (1); Varkos (1); sala comum (16–20) (1); sala comum (21–25) (1); sala comum (6–10) (1) |
| Build de mobilidade | sala comum (16–20) (5); sala comum (11–15) (3); sala comum (26–30) (3); Cavaleiro Profanado (2); sala comum (21–25) (2) |
| Ressonâncias intencionais | sala comum (16–20) (6); sala comum (11–15) (3); sala comum (26–30) (3); Varkos (2); sala comum (21–25) (2); Malakar (1); sala comum (6–10) (1) |
| Recompensas desfavoráveis | sala comum (16–20) (10); sala comum (11–15) (7); sala comum (21–25) (3) |
| Raridade elevada | sala comum (26–30) (6); Axioma (4); Varkos (4); sala comum (21–25) (1) |

### Chefes: duração e dano recebido (mediana das lutas vencidas e perdidas)

| Perfil | Keeper (5) s | Keeper dano | Cavaleiro (10) s | Cavaleiro dano | Mantenedor (15) s | Mantenedor dano | Malakar (20) s | Malakar dano | Varkos (25) s | Varkos dano | Axioma (30) s | Axioma dano |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 42 | 45 | 96 | 149 | 104 | 146 | - | - | - | - | - | - |
| Espada inicial com forja | 26 | 30 | 57 | 100 | 58 | 60 | 71 | 128 | - | - | - | - |
| Evolução equilibrada | 26 | 43 | 56 | 120 | 43 | 45 | 56 | 162 | 30 | 173 | 68 | 195 |
| Build ofensiva | 20 | 40 | 47 | 108 | 32 | 53 | 48 | 94 | 25 | 120 | 55 | 122 |
| Build defensiva | 26 | 47 | 60 | 100 | 55 | 47 | 64 | 112 | 36 | 219 | 87 | 205 |
| Build de mobilidade | 25 | 37 | 53 | 135 | 33 | 42 | 50 | 97 | 30 | 206 | 75 | 151 |
| Ressonâncias intencionais | 17 | 80 | 56 | 172 | 54 | 49 | 59 | 155 | 32 | 180 | 76 | 202 |
| Recompensas desfavoráveis | 27 | 32 | 57 | 75 | 61 | 60 | 71 | 112 | - | - | - | - |
| Raridade elevada | 14 | 21 | 47 | 65 | 71 | 88 | 85 | 245 | 48 | 304 | 103 | 318 |

### Evolução de atributos (média ao fim do andar; inclui nível e equipamento)

| Perfil | ATK 5 | ATK 10 | ATK 20 | ATK 25 | ATK 30 | DEF 5 | DEF 10 | DEF 20 | DEF 25 | DEF 30 | Vida 10 | Vida 20 | Vida 30 | Nível 10 | Nível 30 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 12 | 14 | - | - | - | 3 | 4 | - | - | - | 156 | - | - | 10 | - |
| Espada inicial com forja | 16 | 23 | 33 | - | - | 3 | 4 | 6 | - | - | 157 | 185 | - | 10 | - |
| Evolução equilibrada | 24 | 41 | 68 | 79 | 84 | 6 | 12 | 20 | 27 | 30 | 163 | 193 | 203 | 10 | 22 |
| Build ofensiva | 26 | 45 | 76 | 79 | 86 | 5 | 10 | 17 | 23 | 26 | 121 | 147 | 155 | 10 | 22 |
| Build defensiva | 23 | 38 | 63 | 67 | 75 | 7 | 14 | 25 | 27 | 31 | 168 | 220 | 233 | 10 | 22 |
| Build de mobilidade | 23 | 38 | 61 | 71 | 79 | 3 | 6 | 15 | 16 | 17 | 128 | 157 | 190 | 10 | 22 |
| Ressonâncias intencionais | 24 | 40 | 62 | 63 | 88 | 5 | 11 | 20 | 24 | 27 | 128 | 153 | 140 | 10 | 22 |
| Recompensas desfavoráveis | 17 | 24 | 34 | - | - | 3 | 4 | 8 | - | - | 158 | 185 | - | 10 | - |
| Raridade elevada | 38 | 41 | 61 | 63 | 64 | 15 | 15 | 27 | 32 | 33 | 179 | 210 | 211 | 10 | 22 |

### Economia (média por partida)

| Perfil | Ouro obtido (coleta + vendas) | Ouro gasto | Gasto na forja | Ouro por inimigo derrotado |
|---|---|---|---|---|
| Espada inicial sem forja | 1692 | 695 | 0 | 13.8 |
| Espada inicial com forja | 3196 | 1480 | 579 | 15.7 |
| Evolução equilibrada | 6267 | 3867 | 3162 | 17.7 |
| Build ofensiva | 5217 | 2921 | 2278 | 17.4 |
| Build defensiva | 6087 | 3650 | 2672 | 17.5 |
| Build de mobilidade | 4307 | 2921 | 2305 | 16.5 |
| Ressonâncias intencionais | 4004 | 2825 | 1966 | 15.9 |
| Recompensas desfavoráveis | 2773 | 1236 | 576 | 14.9 |
| Raridade elevada | 7107 | 6821 | 6358 | 19.1 |

### Equipamento final e desempenho por categoria de arma

| Categoria (arma ao fim) | Partidas | Vitórias | Andar médio |
|---|---|---|---|
| AXE | 5 | 2 (40%) | 22.2 |
| DUAL_BLADES | 3 | 0 (0%) | 13.0 |
| GREATSWORD | 16 | 10 (63%) | 25.6 |
| HAMMER | 42 | 15 (36%) | 26.2 |
| SCYTHE | 2 | 0 (0%) | 23.5 |
| SPEAR | 42 | 15 (36%) | 23.0 |
| SWORD | 70 | 2 (3%) | 17.0 |

### Por andar (todas as partidas que chegaram ao andar)

| Andar | Partidas | s/sala | s/inimigo | Dano recebido | Poções | Derrotas aqui |
|---|---|---|---|---|---|---|
| 1 | 180 | 8.0 | 3.2 | 14 | 0.0 | 0 |
| 2 | 180 | 7.8 | 3.1 | 15 | 0.0 | 0 |
| 3 | 180 | 11.1 | 3.2 | 31 | 0.1 | 0 |
| 4 | 180 | 12.4 | 3.6 | 45 | 0.4 | 0 |
| 5 | 180 | 20.0 | 3.6 | 66 | 0.7 | 0 |
| 6 | 180 | 17.3 | 3.4 | 63 | 0.6 | 0 |
| 7 | 180 | 19.5 | 4.1 | 94 | 1.1 | 0 |
| 8 | 180 | 21.9 | 4.0 | 121 | 1.4 | 1 |
| 9 | 179 | 28.8 | 4.8 | 169 | 2.2 | 5 |
| 10 | 174 | 42.8 | 5.0 | 197 | 2.6 | 6 |
| 11 | 168 | 27.1 | 4.7 | 150 | 1.6 | 2 |
| 12 | 166 | 27.3 | 4.9 | 164 | 2.1 | 4 |
| 13 | 162 | 29.2 | 4.8 | 244 | 3.4 | 14 |
| 14 | 148 | 34.6 | 5.1 | 216 | 2.9 | 11 |
| 15 | 137 | 43.6 | 2.0 | 155 | 2.0 | 1 |
| 16 | 136 | 36.4 | 5.4 | 242 | 2.9 | 9 |
| 17 | 127 | 34.2 | 5.1 | 235 | 3.1 | 8 |
| 18 | 119 | 39.9 | 5.5 | 264 | 3.5 | 8 |
| 19 | 111 | 43.7 | 5.4 | 296 | 4.3 | 13 |
| 20 | 98 | 53.6 | 3.9 | 270 | 3.9 | 5 |
| 21 | 93 | 39.4 | 5.2 | 271 | 3.4 | 8 |
| 22 | 85 | 42.0 | 5.9 | 257 | 3.7 | 4 |
| 23 | 81 | 41.7 | 6.6 | 213 | 2.9 | 5 |
| 24 | 76 | 44.7 | 6.2 | 247 | 3.5 | 0 |
| 25 | 76 | 41.2 | 6.8 | 322 | 4.6 | 10 |
| 26 | 66 | 51.7 | 5.6 | 300 | 4.3 | 2 |
| 27 | 64 | 52.1 | 5.7 | 338 | 4.8 | 10 |
| 28 | 54 | 52.5 | 6.2 | 292 | 4.1 | 2 |
| 29 | 52 | 51.7 | 5.6 | 274 | 3.7 | 2 |
| 30 | 50 | 65.6 | 6.0 | 355 | 5.1 | 6 |

---

## Relatório gerado — com checkpoints (10 seeds)


**Isto é uma simulação, não sessões reais de jogo.** O bot `BalanceBot` joga o jogo real (mesmo combate, IA, XP, loot, corrupção e chefes) apertando teclas, com simplificações:

- vai de sala em sala sendo colocado na entrada (não anda pelos corredores);
- compra direto nos sistemas, no fim de cada andar (forja da Chloe e poções do Luke);
- coleta itens e ouro automaticamente quando a sala acaba;
- reage aos ataques anunciados com a mesma probabilidade (0,70) em todos os perfis;
- só o perfil de ressonâncias gera frequências e guarda habilidades de propósito.

Partidas: 10 seeds por perfil (1001–1010), andares 1–30, mesmas seeds e condições iniciais em todos os perfis.

### Recursos de cada perfil

| Perfil | Troca equipamento | Forja | Raridade | Ressonâncias |
|---|---|---|---|---|
| Espada inicial sem forja | não | não | — | incidentais |
| Espada inicial com forja | não | sim | — | incidentais |
| Evolução equilibrada | sim (ATK/DEF/vida) | sim | o que achar | incidentais |
| Build ofensiva | sim (ATK, crítico) | sim | o que achar | incidentais |
| Build defensiva | sim (DEF, armadura pesada) | sim | o que achar | incidentais |
| Build de mobilidade | sim (velocidade, adagas) | sim | o que achar | incidentais |
| Ressonâncias intencionais | sim (acessórios de ressonância) | sim | o que achar | de propósito |
| Recompensas desfavoráveis | só comuns dos achados; compra na Chloe | sim | comum nos achados | incidentais |
| Raridade elevada | recebe o melhor raro/épico/lendário | sim | alta | incidentais |

Todos sobem de nível do mesmo jeito: progressão de nível e de equipamento são medidas separadas (ATK/DEF/vida abaixo incluem as duas).

**Modo: Expedição com checkpoints.** Vitórias limpas e vitórias depois de retomadas são contadas separadamente (tabela abaixo) e nunca somadas na mesma coluna.

### Checkpoints

| Perfil | Vitórias limpas | Vitórias com retomada | Sem vitória | Retomadas médias | Retomadas nas vitórias |
|---|---|---|---|---|---|
| Espada inicial sem forja | 0 | 0 | 10 | 3.8 | 0.0 |
| Espada inicial com forja | 0 | 0 | 10 | 4.0 | 0.0 |
| Evolução equilibrada | 3 | 5 | 2 | 1.4 | 0.8 |
| Build ofensiva | 3 | 6 | 1 | 1.2 | 0.9 |
| Build defensiva | 4 | 4 | 2 | 1.5 | 0.9 |
| Build de mobilidade | 0 | 4 | 6 | 3.5 | 2.8 |
| Ressonâncias intencionais | 0 | 5 | 5 | 3.6 | 3.2 |
| Recompensas desfavoráveis | 0 | 0 | 10 | 4.0 | 0.0 |
| Raridade elevada | 2 | 3 | 5 | 2.5 | 1.2 |

### Fundição: relés e eventos (média por partida)

| Perfil | Relés usados | Eventos escolhidos | Provas cumpridas |
|---|---|---|---|
| Espada inicial sem forja | 0.0 | 0.0 | 0.0 |
| Espada inicial com forja | 6.6 | 1.2 | 0.0 |
| Evolução equilibrada | 11.6 | 6.4 | 0.0 |
| Build ofensiva | 9.2 | 6.5 | 0.0 |
| Build defensiva | 12.3 | 6.4 | 0.1 |
| Build de mobilidade | 6.7 | 3.4 | 0.1 |
| Ressonâncias intencionais | 15.4 | 5.1 | 0.1 |
| Recompensas desfavoráveis | 0.9 | 0.6 | 0.0 |
| Raridade elevada | 24.2 | 6.6 | 0.4 |

### Resultados por perfil

| Perfil | Vitórias | Andar médio | Keeper (5) vencido | Cavaleiro (10) vencido | Malakar (20) vencido | Varkos (25) vencido | s/inimigo comum | Dano/andar | Poções/partida | Quebras de postura/partida | Habilidades/partida |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 0/10 (0%) | 15.9 | 100% | 100% | 0% | 0% | 6.2 | 206 | 46.2 | 79.5 | 30.2 |
| Espada inicial com forja | 0/10 (0%) | 20.7 | 100% | 100% | 60% | 20% | 4.9 | 198 | 56.1 | 61.1 | 29.5 |
| Evolução equilibrada | 8/10 (80%) | 27.5 | 100% | 100% | 80% | 80% | 4.7 | 184 | 66.0 | 53.6 | 44.1 |
| Build ofensiva | 9/10 (90%) | 28.7 | 100% | 100% | 90% | 90% | 4.3 | 164 | 64.4 | 31.6 | 35.4 |
| Build defensiva | 8/10 (80%) | 28.5 | 100% | 100% | 90% | 90% | 5.2 | 190 | 70.7 | 49.5 | 45.0 |
| Build de mobilidade | 4/10 (40%) | 24.4 | 100% | 100% | 70% | 60% | 4.2 | 167 | 54.8 | 38.1 | 28.9 |
| Ressonâncias intencionais | 5/10 (50%) | 25.3 | 100% | 90% | 80% | 70% | 4.9 | 203 | 70.7 | 50.6 | 35.0 |
| Recompensas desfavoráveis | 0/10 (0%) | 19.5 | 100% | 100% | 50% | 0% | 4.8 | 183 | 47.8 | 52.8 | 28.1 |
| Raridade elevada | 5/10 (50%) | 28.7 | 100% | 100% | 100% | 80% | 5.8 | 162 | 58.4 | 157.7 | 34.3 |

### Causa das derrotas

| Perfil | Causas (partidas) |
|---|---|
| Espada inicial sem forja | sala comum (16–20) (5); Mantenedor Fúngico (3); sala comum (11–15) (1); tempo esgotado (1) |
| Espada inicial com forja | sala comum (16–20) (4); sala comum (21–25) (4); sala comum (26–30) (2) |
| Evolução equilibrada | sala comum (16–20) (2) |
| Build ofensiva | sala comum (16–20) (1) |
| Build defensiva | sala comum (16–20) (1); sala comum (26–30) (1) |
| Build de mobilidade | sala comum (16–20) (3); sala comum (26–30) (2); sala comum (21–25) (1) |
| Ressonâncias intencionais | sala comum (26–30) (2); Malakar (1); sala comum (21–25) (1); sala comum (6–10) (1) |
| Recompensas desfavoráveis | sala comum (16–20) (5); sala comum (21–25) (4); Varkos (1) |
| Raridade elevada | Varkos (2); Axioma (1); sala comum (26–30) (1); tempo esgotado (1) |

### Chefes: duração e dano recebido (mediana das lutas vencidas e perdidas)

| Perfil | Keeper (5) s | Keeper dano | Cavaleiro (10) s | Cavaleiro dano | Mantenedor (15) s | Mantenedor dano | Malakar (20) s | Malakar dano | Varkos (25) s | Varkos dano | Axioma (30) s | Axioma dano |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 43 | 35 | 102 | 175 | 115 | 200 | - | - | - | - | - | - |
| Espada inicial com forja | 29 | 30 | 59 | 104 | 74 | 68 | 67 | 118 | 42 | 150 | - | - |
| Evolução equilibrada | 26 | 41 | 56 | 89 | 49 | 43 | 54 | 141 | 33 | 187 | 70 | 156 |
| Build ofensiva | 20 | 38 | 47 | 107 | 32 | 54 | 48 | 94 | 25 | 145 | 63 | 177 |
| Build defensiva | 25 | 39 | 59 | 77 | 63 | 66 | 64 | 113 | 37 | 214 | 93 | 216 |
| Build de mobilidade | 23 | 40 | 51 | 186 | 43 | 46 | 53 | 101 | 31 | 208 | 78 | 170 |
| Ressonâncias intencionais | 18 | 51 | 56 | 138 | 56 | 50 | 56 | 151 | 32 | 176 | 74 | 150 |
| Recompensas desfavoráveis | 27 | 41 | 60 | 75 | 63 | 54 | 70 | 82 | 22 | 77 | - | - |
| Raridade elevada | 13 | 23 | 46 | 73 | 71 | 91 | 84 | 274 | 48 | 323 | 104 | 254 |

### Evolução de atributos (média ao fim do andar; inclui nível e equipamento)

| Perfil | ATK 5 | ATK 10 | ATK 20 | ATK 25 | ATK 30 | DEF 5 | DEF 10 | DEF 20 | DEF 25 | DEF 30 | Vida 10 | Vida 20 | Vida 30 | Nível 10 | Nível 30 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 12 | 15 | - | - | - | 3 | 4 | - | - | - | 148 | - | - | 10 | - |
| Espada inicial com forja | 15 | 24 | 33 | 36 | - | 3 | 4 | 5 | 8 | - | 148 | 180 | - | 10 | - |
| Evolução equilibrada | 25 | 41 | 70 | 75 | 81 | 5 | 11 | 16 | 24 | 28 | 158 | 193 | 206 | 10 | 22 |
| Build ofensiva | 27 | 46 | 75 | 80 | 85 | 4 | 9 | 18 | 25 | 26 | 118 | 144 | 159 | 10 | 22 |
| Build defensiva | 24 | 39 | 63 | 66 | 68 | 6 | 13 | 26 | 30 | 30 | 160 | 212 | 232 | 10 | 22 |
| Build de mobilidade | 24 | 39 | 67 | 73 | 77 | 3 | 7 | 13 | 15 | 18 | 127 | 152 | 164 | 10 | 22 |
| Ressonâncias intencionais | 25 | 41 | 66 | 68 | 77 | 4 | 10 | 19 | 25 | 25 | 132 | 152 | 167 | 10 | 22 |
| Recompensas desfavoráveis | 16 | 25 | 34 | 42 | - | 3 | 4 | 6 | 6 | - | 148 | 188 | - | 10 | - |
| Raridade elevada | 38 | 40 | 61 | 62 | 64 | 15 | 16 | 26 | 31 | 32 | 172 | 208 | 211 | 10 | 22 |

### Economia (média por partida)

| Perfil | Ouro obtido (coleta + vendas) | Ouro gasto | Gasto na forja | Ouro por inimigo derrotado |
|---|---|---|---|---|
| Espada inicial sem forja | 2406 | 1318 | 0 | 13.7 |
| Espada inicial com forja | 4164 | 1975 | 641 | 16.7 |
| Evolução equilibrada | 7025 | 3863 | 2768 | 18.7 |
| Build ofensiva | 7250 | 3755 | 2750 | 18.8 |
| Build defensiva | 6809 | 3754 | 2431 | 17.9 |
| Build de mobilidade | 5403 | 3399 | 2426 | 17.5 |
| Ressonâncias intencionais | 6123 | 3992 | 2435 | 18.2 |
| Recompensas desfavoráveis | 3702 | 1711 | 701 | 16.4 |
| Raridade elevada | 7622 | 7282 | 6686 | 19.4 |

### Equipamento final e desempenho por categoria de arma

| Categoria (arma ao fim) | Partidas | Vitórias | Andar médio |
|---|---|---|---|
| GREATSWORD | 4 | 3 (75%) | 26.5 |
| HAMMER | 21 | 15 (71%) | 28.9 |
| SCYTHE | 2 | 2 (100%) | 30.0 |
| SPEAR | 23 | 12 (52%) | 25.5 |
| SWORD | 40 | 7 (18%) | 20.8 |

### Por andar (todas as partidas que chegaram ao andar)

| Andar | Partidas | s/sala | s/inimigo | Dano recebido | Poções | Derrotas aqui |
|---|---|---|---|---|---|---|
| 1 | 90 | 8.6 | 3.5 | 14 | 0.0 | 0 |
| 2 | 90 | 7.5 | 3.1 | 15 | 0.0 | 0 |
| 3 | 90 | 11.1 | 3.3 | 29 | 0.1 | 0 |
| 4 | 90 | 12.2 | 3.6 | 44 | 0.4 | 0 |
| 5 | 90 | 20.4 | 3.7 | 63 | 0.6 | 0 |
| 6 | 90 | 16.5 | 3.4 | 64 | 0.6 | 0 |
| 7 | 90 | 20.0 | 4.2 | 104 | 1.2 | 1 |
| 8 | 89 | 22.1 | 3.8 | 136 | 1.6 | 0 |
| 9 | 89 | 27.7 | 4.7 | 145 | 1.9 | 0 |
| 10 | 89 | 43.0 | 5.0 | 197 | 2.4 | 0 |
| 11 | 89 | 28.1 | 4.8 | 162 | 1.9 | 1 |
| 12 | 88 | 28.3 | 5.1 | 149 | 2.0 | 0 |
| 13 | 88 | 31.8 | 5.2 | 255 | 3.6 | 0 |
| 14 | 88 | 39.0 | 5.6 | 232 | 3.3 | 0 |
| 15 | 88 | 51.3 | 2.0 | 197 | 2.7 | 4 |
| 16 | 84 | 38.3 | 5.7 | 271 | 3.4 | 6 |
| 17 | 78 | 34.4 | 5.3 | 229 | 3.1 | 6 |
| 18 | 72 | 40.7 | 5.5 | 245 | 3.4 | 4 |
| 19 | 68 | 43.8 | 5.4 | 311 | 4.4 | 5 |
| 20 | 63 | 55.2 | 3.9 | 284 | 4.1 | 1 |
| 21 | 62 | 38.3 | 5.2 | 265 | 3.5 | 9 |
| 22 | 53 | 45.6 | 6.6 | 264 | 4.1 | 1 |
| 23 | 52 | 40.8 | 6.5 | 194 | 2.7 | 0 |
| 24 | 52 | 46.1 | 6.7 | 259 | 3.6 | 0 |
| 25 | 52 | 45.1 | 7.8 | 341 | 5.2 | 3 |
| 26 | 49 | 57.4 | 6.4 | 329 | 4.7 | 5 |
| 27 | 44 | 58.6 | 6.4 | 315 | 4.6 | 2 |
| 28 | 42 | 50.4 | 6.0 | 287 | 3.9 | 0 |
| 29 | 42 | 51.5 | 5.5 | 320 | 4.8 | 1 |
| 30 | 41 | 73.4 | 6.8 | 370 | 5.4 | 2 |

---

# Histórico — 1.1.0


**Simulação, não partidas humanas.** Nenhum teste humano foi feito neste ambiente (sem tela real); os números servem
para comparar perfis e versões entre si. Dados por partida e andar: `docs/balanceamento-1.1.0.csv`.

Execução: seeds 1001–1060 em todos os perfis, andares 1–20, mesma habilidade de reação (0,70), dois processos
(perfis divididos) juntados com `BalanceBot --merge`. Reprodutibilidade conferida: duas execuções completas
deram as mesmas 9.127 linhas (andar, vitória, morte, duração do chefe, dano, ataque).

## Antes (1.0.6) × depois (1.1.0)

"Antes" é a 1.0.6 publicada com o bot dela (8 perfis). Diferenças de método que pesam na comparação: na 1.0.6 a
build ofensiva tinha reação 0,65 e a de mobilidade 0,78 (agora todos 0,70); o perfil de ressonâncias não fazia nada
de propósito; o de recompensas desfavoráveis não podia forjar nem comprar na Chloe.

| Perfil antes → depois | Vitórias antes | Vitórias depois | Andar médio antes | Andar médio depois |
|---|---|---|---|---|
| Equipamento inicial → Espada inicial com forja | 4/60 (7%) | 2/60 (3%) | 15.6 | 15.0 |
| Evolução equilibrada → Evolução equilibrada | 48/60 (80%) | 42/60 (70%) | 19.0 | 18.8 |
| Build ofensiva → Build ofensiva | 34/60 (57%) | 38/60 (63%) | 17.4 | 17.6 |
| Build defensiva → Build defensiva | 44/60 (73%) | 46/60 (77%) | 18.8 | 18.7 |
| Build de mobilidade → Build de mobilidade | 34/60 (57%) | 27/60 (45%) | 17.6 | 17.2 |
| Especialista em ressonâncias → Ressonâncias intencionais | 37/60 (62%) | 29/60 (48%) | 17.4 | 16.3 |
| Poucas recompensas úteis → Recompensas desfavoráveis | 1/60 (2%) | 2/60 (3%) | 12.6 | 15.8 |
| Raridade elevada → Raridade elevada | 58/60 (97%) | 59/60 (98%) | 20.0 | 20.0 |
| (novo) Espada inicial sem forja | — | 0/60 (0%) | — | 12.9 |

| Chefe (andar) | Duração média antes (s) | Duração média depois (s) | Dano médio recebido antes | depois | Derrotas no andar antes | depois |
|---|---|---|---|---|---|---|
| Dungeon Keeper (5) | 12 | 23 | 26 | 44 | 0 | 1 |
| Cavaleiro Profanado (10) | 49 | 57 | 77 | 140 | 19 | 27 |
| Mantenedor Fúngico (15) | 37 | 55 | 42 | 62 | 12 | 14 |
| Malakar (20) | 59 | 63 | 125 | 163 | 11 | 17 |

## Critérios do documento (seção 32)

| Critério | Resultado | Evidência |
|---|---|---|
| Equipamento sem evolução tem desvantagem progressiva | Atendido | Espada inicial sem forja: 0/60 vitórias, andar médio 12,9; ATK no andar 10: 15 (equilibrada: 42) |
| Aprimorar traz benefício perceptível | Atendido, modesto | Sem forja → com forja: andar médio 12,9 → 15,0; Cavaleiro vencido 82% → 88% |
| Builds diferentes são viáveis | Parcial | Equilibrada 70%, defensiva 77%, ofensiva 63%; mobilidade 45% e ressonâncias 48% abaixo |
| O primeiro chefe é um desafio real | Parcial | Keeper: duração 12 → 23 s, dano recebido 26 → 44; ainda vencido em 539 de 540 lutas |
| Chefes principais mais complexos que os intermediários | Atendido (mecânicas) | Cavaleiro (3 posturas, contra-ataque) e Malakar (cristais, núcleo, arena) têm mais mecânicas; Cavaleiro é onde mais partidas param entre os chefes |
| Partidas com pouca sorte têm caminho de recuperação | Parcial | Recompensas desfavoráveis: andar médio 12,6 → 15,8 com forja e loja; vitórias 2% → 3% |
| Ressonâncias estratégicas dão vantagem relevante | **Não atendido no bot** | O perfil que usa de propósito vence 48% (equilibrada 70%): bloquear para gerar o cinza custa vida (dano no Cavaleiro 199 contra 117). Pode ser a estratégia do bot, não só o sistema; não foi ajustado para "dar certo" |
| Dificuldade não depende só de vida | Parcial | Novas mecânicas em todos os chefes; a vida do Keeper subiu 37% junto com a carapaça |

---


**Isto é uma simulação, não sessões reais de jogo.** O bot `BalanceBot` joga o jogo real (mesmo combate, IA, XP, loot, corrupção e chefes) apertando teclas, com simplificações:

- vai de sala em sala sendo colocado na entrada (não anda pelos corredores);
- compra direto nos sistemas, no fim de cada andar (forja da Chloe e poções do Luke);
- coleta itens e ouro automaticamente quando a sala acaba;
- reage aos ataques anunciados com a mesma probabilidade (0,70) em todos os perfis;
- só o perfil de ressonâncias gera frequências e guarda habilidades de propósito.

Partidas: 60 seeds por perfil (1001–1060), andares 1–20, mesmas seeds e condições iniciais em todos os perfis.

## Recursos de cada perfil

| Perfil | Troca equipamento | Forja | Raridade | Ressonâncias |
|---|---|---|---|---|
| Espada inicial sem forja | não | não | — | incidentais |
| Espada inicial com forja | não | sim | — | incidentais |
| Evolução equilibrada | sim (ATK/DEF/vida) | sim | o que achar | incidentais |
| Build ofensiva | sim (ATK, crítico) | sim | o que achar | incidentais |
| Build defensiva | sim (DEF, armadura pesada) | sim | o que achar | incidentais |
| Build de mobilidade | sim (velocidade, adagas) | sim | o que achar | incidentais |
| Ressonâncias intencionais | sim (acessórios de ressonância) | sim | o que achar | de propósito |
| Recompensas desfavoráveis | só comuns dos achados; compra na Chloe | sim | comum nos achados | incidentais |
| Raridade elevada | recebe o melhor raro/épico/lendário | sim | alta | incidentais |

Todos sobem de nível do mesmo jeito: progressão de nível e de equipamento são medidas separadas (ATK/DEF/vida abaixo incluem as duas).

## Resultados por perfil

| Perfil | Vitórias | Andar médio | Keeper (5) vencido | Cavaleiro (10) vencido | s/inimigo comum | Dano/andar | Poções/partida | Quebras de postura/partida | Habilidades/partida |
|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 0/60 (0%) | 12.9 | 100% | 82% | 5.9 | 169 | 30.3 | 57.1 | 20.4 |
| Espada inicial com forja | 2/60 (3%) | 15.0 | 100% | 88% | 4.9 | 162 | 32.8 | 55.8 | 21.1 |
| Evolução equilibrada | 42/60 (70%) | 18.8 | 100% | 93% | 4.2 | 132 | 29.6 | 48.7 | 24.6 |
| Build ofensiva | 38/60 (63%) | 17.6 | 100% | 88% | 3.9 | 120 | 27.3 | 38.5 | 20.6 |
| Build defensiva | 46/60 (77%) | 18.7 | 100% | 90% | 4.4 | 138 | 30.4 | 52.3 | 28.2 |
| Build de mobilidade | 27/60 (45%) | 17.2 | 100% | 87% | 3.9 | 127 | 27.9 | 42.7 | 23.6 |
| Ressonâncias intencionais | 29/60 (48%) | 16.3 | 98% | 75% | 4.2 | 151 | 33.0 | 46.4 | 21.7 |
| Recompensas desfavoráveis | 2/60 (3%) | 15.8 | 100% | 93% | 4.9 | 169 | 36.3 | 57.5 | 22.6 |
| Raridade elevada | 59/60 (98%) | 20.0 | 100% | 100% | 4.6 | 112 | 24.7 | 78.4 | 20.4 |

## Causa das derrotas

| Perfil | Causas (partidas) |
|---|---|
| Espada inicial sem forja | sala comum (11–15) (39); sala comum (16–20) (9); sala comum (6–10) (9); Cavaleiro Profanado (2); Mantenedor Fúngico (1) |
| Espada inicial com forja | sala comum (16–20) (28); sala comum (11–15) (21); sala comum (6–10) (4); Cavaleiro Profanado (3); Malakar (1); Mantenedor Fúngico (1) |
| Evolução equilibrada | sala comum (16–20) (6); Malakar (5); sala comum (11–15) (3); sala comum (6–10) (3); Cavaleiro Profanado (1) |
| Build ofensiva | sala comum (11–15) (9); sala comum (16–20) (4); sala comum (6–10) (4); Cavaleiro Profanado (3); Malakar (2) |
| Build defensiva | sala comum (16–20) (6); Cavaleiro Profanado (4); sala comum (6–10) (2); Malakar (1); sala comum (11–15) (1) |
| Build de mobilidade | sala comum (16–20) (13); sala comum (11–15) (8); Cavaleiro Profanado (6); Malakar (3); sala comum (6–10) (2); tempo esgotado (1) |
| Ressonâncias intencionais | Cavaleiro Profanado (7); sala comum (11–15) (7); sala comum (6–10) (7); sala comum (16–20) (6); Malakar (2); Dungeon Keeper (1); Mantenedor Fúngico (1) |
| Recompensas desfavoráveis | sala comum (16–20) (31); sala comum (11–15) (21); sala comum (6–10) (4); Malakar (1); Mantenedor Fúngico (1) |
| Raridade elevada | sala comum (16–20) (1) |

## Chefes: duração e dano recebido (mediana das lutas vencidas e perdidas)

| Perfil | Keeper (5) s | Keeper dano | Cavaleiro (10) s | Cavaleiro dano | Mantenedor (15) s | Mantenedor dano | Malakar (20) s | Malakar dano |
|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 32 | 49 | 89 | 138 | 92 | 95 | - | - |
| Espada inicial com forja | 25 | 42 | 67 | 93 | 72 | 80 | 72 | 133 |
| Evolução equilibrada | 24 | 44 | 59 | 117 | 47 | 45 | 54 | 98 |
| Build ofensiva | 21 | 39 | 52 | 147 | 36 | 39 | 44 | 119 |
| Build defensiva | 27 | 39 | 63 | 167 | 46 | 51 | 64 | 121 |
| Build de mobilidade | 24 | 47 | 60 | 175 | 34 | 44 | 51 | 117 |
| Ressonâncias intencionais | 20 | 63 | 54 | 199 | 51 | 64 | 58 | 152 |
| Recompensas desfavoráveis | 26 | 35 | 66 | 99 | 71 | 59 | 78 | 158 |
| Raridade elevada | 12 | 19 | 45 | 52 | 69 | 73 | 86 | 258 |

## Evolução de atributos (média ao fim do andar; inclui nível e equipamento)

| Perfil | ATK 5 | ATK 10 | ATK 15 | ATK 20 | DEF 5 | DEF 10 | DEF 15 | DEF 20 | Vida 10 | Vida 20 | Nível 10 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Espada inicial sem forja | 13 | 15 | 20 | - | 3 | 4 | 5 | - | 149 | - | 10 |
| Espada inicial com forja | 15 | 21 | 25 | 27 | 3 | 4 | 6 | 7 | 151 | 185 | 10 |
| Evolução equilibrada | 25 | 42 | 54 | 65 | 6 | 12 | 17 | 19 | 154 | 185 | 10 |
| Build ofensiva | 27 | 46 | 60 | 72 | 5 | 10 | 14 | 15 | 116 | 131 | 10 |
| Build defensiva | 24 | 39 | 51 | 60 | 7 | 14 | 20 | 24 | 161 | 204 | 10 |
| Build de mobilidade | 24 | 40 | 52 | 62 | 3 | 8 | 12 | 14 | 123 | 144 | 10 |
| Ressonâncias intencionais | 25 | 41 | 52 | 64 | 5 | 11 | 15 | 18 | 125 | 150 | 10 |
| Recompensas desfavoráveis | 16 | 21 | 25 | 28 | 3 | 4 | 6 | 7 | 151 | 184 | 10 |
| Raridade elevada | 39 | 41 | 59 | 61 | 15 | 16 | 28 | 27 | 172 | 203 | 10 |

## Economia (média por partida)

| Perfil | Ouro obtido (coleta + vendas) | Ouro gasto | Gasto na forja | Ouro por inimigo derrotado |
|---|---|---|---|---|
| Espada inicial sem forja | 1719 | 736 | 0 | 13.5 |
| Espada inicial com forja | 2288 | 1146 | 499 | 14.1 |
| Evolução equilibrada | 3014 | 2358 | 1985 | 13.4 |
| Build ofensiva | 2661 | 2123 | 1756 | 13.1 |
| Build defensiva | 3014 | 2379 | 1999 | 13.4 |
| Build de mobilidade | 2619 | 2151 | 1741 | 13.3 |
| Ressonâncias intencionais | 2428 | 2041 | 1460 | 12.9 |
| Recompensas desfavoráveis | 2454 | 1306 | 555 | 14.2 |
| Raridade elevada | 3634 | 3332 | 3168 | 14.4 |

## Equipamento final e desempenho por categoria de arma

| Categoria (arma ao fim) | Partidas | Vitórias | Andar médio |
|---|---|---|---|
| AXE | 15 | 10 (67%) | 17.1 |
| DAGGER | 1 | 0 (0%) | 18.0 |
| DUAL_BLADES | 38 | 30 (79%) | 19.4 |
| GREATSWORD | 31 | 28 (90%) | 19.7 |
| HAMMER | 123 | 92 (75%) | 18.6 |
| SABER | 3 | 3 (100%) | 20.0 |
| SCYTHE | 20 | 13 (65%) | 17.8 |
| SPEAR | 86 | 44 (51%) | 17.5 |
| SWORD | 223 | 25 (11%) | 14.8 |

## Por andar (todas as partidas que chegaram ao andar)

| Andar | Partidas | s/sala | s/inimigo | Dano recebido | Poções | Derrotas aqui |
|---|---|---|---|---|---|---|
| 1 | 540 | 8.0 | 3.2 | 14 | 0.0 | 0 |
| 2 | 540 | 7.9 | 3.1 | 17 | 0.0 | 0 |
| 3 | 540 | 11.8 | 3.4 | 36 | 0.1 | 0 |
| 4 | 540 | 13.0 | 3.7 | 46 | 0.5 | 0 |
| 5 | 540 | 20.2 | 3.7 | 67 | 0.7 | 1 |
| 6 | 539 | 18.2 | 3.6 | 72 | 0.7 | 1 |
| 7 | 538 | 20.1 | 4.2 | 100 | 1.2 | 3 |
| 8 | 535 | 23.7 | 4.3 | 127 | 1.6 | 8 |
| 9 | 527 | 29.5 | 5.0 | 183 | 2.4 | 19 |
| 10 | 508 | 45.0 | 5.4 | 209 | 3.1 | 30 |
| 11 | 478 | 27.9 | 4.7 | 167 | 2.0 | 6 |
| 12 | 472 | 29.4 | 4.9 | 168 | 2.2 | 19 |
| 13 | 453 | 32.2 | 5.2 | 223 | 3.1 | 40 |
| 14 | 413 | 35.7 | 5.2 | 227 | 3.1 | 34 |
| 15 | 379 | 45.4 | 2.1 | 163 | 2.2 | 15 |
| 16 | 364 | 36.7 | 5.5 | 222 | 2.8 | 16 |
| 17 | 348 | 37.1 | 5.4 | 231 | 3.1 | 27 |
| 18 | 321 | 40.9 | 5.6 | 262 | 3.6 | 31 |
| 19 | 290 | 43.1 | 5.5 | 289 | 4.0 | 28 |
| 20 | 262 | 53.7 | 3.8 | 280 | 4.2 | 17 |
