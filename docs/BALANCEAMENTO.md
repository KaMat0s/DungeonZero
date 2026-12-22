# Balanceamento 1.1.0 — simulação com bot (9 perfis × 60 partidas)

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
