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
