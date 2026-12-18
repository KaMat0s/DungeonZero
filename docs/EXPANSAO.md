# Expansão 1.0.0 — 20 andares, Cavernas da Corrupção e chefes

Referência de conteúdo da expansão para a game jam. Os números vêm do código e do
`src/main/resources/balance.properties`. O que mudou de versão para versão está em
[`ALTERACOES.md`](ALTERACOES.md); as medições de balanceamento, em [`BALANCEAMENTO.md`](BALANCEAMENTO.md).

| Cavernas (andar 8) | HUD | Forja da Chloe | Acessórios da Chrys |
|---|---|---|---|
| ![](cavernas.png) | ![](hud.png) | ![](forja.png) | ![](chrys-acessorios.png) |

| Cavaleiro Profanado (10) | Mantenedor Fúngico (15) | Malakar: cristais (20) | Malakar: onda de choque |
|---|---|---|---|
| ![](cavaleiro-profanado.png) | ![](mantenedor-fungico.png) | ![](malakar-corrupcao.png) | ![](malakar-onda.png) |

As imagens foram geradas renderizando o jogo sem janela (modo headless), não capturadas de uma sessão jogada.

## Estrutura da campanha

| Andares | Bioma | Inimigos | Chefe |
|---|---|---|---|
| 1–4 | Criptas | Slime, Skeleton, Goblin Archer (inalterados) | – |
| 5 | Criptas | idem | **Dungeon Keeper** (chefe intermediário) |
| 6–9 | Cavernas da Corrupção | os 10 inimigos novos, entrando aos poucos | – |
| 10 | Cavernas | idem | **Cavaleiro Profanado** (chefe principal) |
| 11–14 | Cavernas | idem, com mais elites | – |
| 15 | Cavernas | idem | **Mantenedor Fúngico** (chefe intermediário) |
| 16–19 | Cavernas | idem | – |
| 20 | Cavernas | idem | **Malakar, o Coração Corrompido** (chefe final) |

Regra: chefes intermediários nos múltiplos de 5, chefes principais nas dezenas. Nos andares 5, 10 e 15 a escada
fica na arena do chefe e só abre depois da vitória. Vencer Malakar encerra a campanha.

Curva por andar (`floor.N` do balanceamento): vida dos inimigos ×1,0 no andar 1 até ×4,6 no 20, dano ×1,0 até
×2,7, postura ×1,0 até ×2,1, chance de elite 0% (1–5) e de 5% (6) a 28% (19–20), e de 2–3 até 6–8 inimigos por sala.

## Inimigos das Cavernas

Sprites recortados da folha oficial (`inimigos_bioma.png`), na resolução da imagem. Vida e ataque abaixo são a
base, antes do multiplicador do andar.

| Inimigo | Desde | Vida | Ataque | Postura | Como luta |
|---|---|---|---|---|---|
| Corrupted Slime | 6 | 48 | 8 | – | Mais resistente; ao morrer deixa uma poça de corrupção (5 s). |
| Crystal Bug | 6 | 18 | 6 | – | Rápido e pequeno (difícil de acertar); vem em bandos de 3. |
| Corrupted Skeleton | 6 | 72 | 12 | 36 | Guarda, finta e contra-ataque do esqueleto, com golpes mais rápidos. |
| Corrupted Goblin | 6 | 46 | 10 | – | Atira de longe e muda de posição depois de cada disparo. |
| Corrupted Golem | 6 | 135 | 17 | 80 | Lento; golpe em área. +20% de dano por golem próximo (até 2). |
| Crystal Crawler | 6 | 44 | 11 | 24 | Investidas curtas mirando onde você vai estar; exposto na recuperação. |
| Corrupted Knight | 7 | 120 | 15 | 72 | Defesa 4, bloqueia de frente, golpe pesado; postura exposta depois dele. |
| Void Caster | 7 | 56 | 12 | 22 | Estilhaços de cristal e áreas do vazio anunciadas (0,9 s de aviso). |
| Corrupted Stalker | 8 | 58 | 13 | 26 | Chega pelos flancos; golpe pelas costas ×1,5; recua depois de atacar. |
| Crystal Sentinel | 9 | 150 | 16 | 110 | Frente recebe só 35% do dano; protege aliados com cristal (metade do dano). |

### Elites (andar 6 em diante)

Contorno colorido e título embaixo do inimigo; no máximo 2 por sala, 1 Comandante. Elites dão o dobro de ouro e
×2,5 de XP.

| Elite | Desde | Efeito |
|---|---|---|
| Guardião | 6 | +60% de vida, +80% de postura, +4 de defesa, mais lento. Pede quebra de postura. |
| Frenético | 6 | +30% de velocidade, ataca mais vezes com preparação mais curta (nunca abaixo do mínimo de reação). |
| Corrompido | 7 | +25% de dano; ao morrer solta 6 estilhaços de cristal em leque e uma poça. |
| Comandante | 8 | Aliados a até 170 px: +15% de dano e mais ataques; quando cai, os aliados vacilam 0,8 s. |
| Ressonante | 9 | Recebe metade do dano das habilidades de Ressonância; quase imune a lentidão. |

### Corrupção cristalina

Barra no HUD, a partir do andar 6. Enche dentro de regiões contaminadas (24/s), poças (30/s) e áreas do vazio
(36/s), reduzida pela resistência a efeitos; esvazia 14/s fora delas. Em 100: efeito **Corrompido** por 6 s (defesa
×0,70, cura ×0,50, frequências de Ressonância mais curtas) e a barra volta a 35. Combatem a corrupção: Anel da
Pureza, Poção de Purificação, melhoria Pureza e armadura média.

## Chefes

Todos os ataques são anunciados. Barra de chefe no topo da tela com marcas das fases, postura e status. A
postura dos chefes quebra por menos tempo (1,1 s) e depois fica imune por 6 s.

| Chefe | Andar | Vida | Ataque | Fases | Destaques |
|---|---|---|---|---|---|
| Dungeon Keeper | 5 | 350 | 15 | 2 (50%) | Usa o que a masmorra aprendeu sobre você. Fase 1: golpes horizontal e vertical, investida, onda de impacto, guarda e contra-ataque. Fase 2: combo investida + onda, rajadas em duas levas e fintas; cada combo expõe a postura. |
| Cavaleiro Profanado | 10 | 1800 | 30 | 3 (70% / 35%) | Fase 1: horizontal e pesado. Fase 2: investida e linha de cristais de corrupção; arena contaminada. Fase 3: anel de cristais, três linhas em leque, combo investida + pesado; postura exposta depois. |
| Mantenedor Fúngico | 15 | 1000 | 28 | 2 (50%) | Esporos em leque (3 / 5), cogumelos explosivos com 1,3 s de aviso (anel em volta de você na fase 2), poças de infestação. Mantém distância média. |
| Malakar | 20 | 3400 | 42 | 3 (70% / 35%) | Despertar: esmagamentos, ondas de choque (esquive através), leque de cristais, investidas. Corrupção: 4 cristais destrutíveis (Malakar recebe metade do dano enquanto existirem; quebrar todos expõe o núcleo). Colapso: ondas de corrupção, ondas duplas e núcleo exposto (×1,6) depois de cada combinação. |

Sprites e animações dos três chefes das Cavernas foram recortados das folhas oficiais (`tools/art/cavern_bosses.py`).

Recompensa: chefe intermediário dá 1 equipamento raro ou melhor; chefe principal, 2 épicos ou melhores; os dois dão
uma Poção de Cura Grande e bastante ouro.

## Equipamento e progressão

### Armas novas das Cavernas

| Arma | Categoria | Raridade | Ataque | Desde |
|---|---|---|---|---|
| Sabre de Cristal | Sabre | Rara | 19 | 6 |
| Machado de Esporos | Machado | Rara | 24 | 6 |
| Lança Cristalina | Lança | Épica | 26 | 8 |
| Presas do Vazio | Lâminas duplas | Épica | 20 | 9 |
| Espadão Profanado | Espadão | Épica | 32 | 11 |
| Martelo do Núcleo | Martelo | Lendária | 40 | 14 |

As categorias diferem em mais que dano: preparação (machado, lança, martelo, foice, espadão), pressão de postura,
força de interrupção e perfuração de defesa (machado 25%, lança 15%, martelo 50%). O Espadão é a categoria nova:
arco de 120°, até 4 alvos.

### Armaduras e acessórios

| Item | Tipo | Raridade | Efeito | Desde |
|---|---|---|---|---|
| Manto de Esporos | Armadura leve | Rara | Defesa 9 | 6 |
| Cota do Vigia | Armadura média | Épica | Defesa 15 | 9 |
| Couraça de Cristal | Armadura pesada | Lendária | Defesa 22 | 13 |
| Anel da Pureza | Acessório | Raro | +2 defesa, +10 vida, +15% resistência a efeitos | 6 |
| Coração de Cristal | Acessório | Épico | +3 ataque, +8% crítico, +25% dano crítico | 10 |

Classes de armadura: **leve** (+10 de velocidade, esquiva recarrega 0,12 s mais rápido), **média** (+5% de
resistência a efeitos), **pesada** (+8% de bloqueio, −12 de velocidade, esquiva 0,15 s mais lenta).

### Raridades

Comum, Incomum, Rara, **Épica** (nova) e Lendária. A tabela de loot cobre os 20 andares; as Criptas (1–5) continuam
com as chances de antes. Uma proteção contra azar (`LootLuck`) garante um item bom (raro; épico a partir do andar 9)
depois de 5 sorteios ruins seguidos.

### Experiência e níveis

XP por inimigo (+15% do valor base a cada andar), sala concluída, desafio "sala sem dano" e chefes. Nível máximo 30. A cada nível:
3 melhorias sorteadas (13 no total, Pureza a partir do andar 6) e 25% de cura.

### Mercadores nas Cavernas

| Mercador | O que muda |
|---|---|
| Chloe | Estoque por faixa (6–8, 9–12, 13–16, 17–20), sempre com uma arma nova da faixa. **Forja**: aprimora a arma equipada (+15% do ataque base por nível, mínimo +2). Limite: nível 2 nas Criptas, 3 até o andar 10, 4 até o 15, 5 depois. Preço: (40 + 35% do preço da arma) × próximo nível. |
| Luke | Mais curas grandes e elixires; Poção de Purificação a partir do andar 6. |
| Chrys | Vende acessórios em todos os andares; nas Cavernas, Anel da Pureza sempre e Coração de Cristal a partir da faixa 13–16. |

## Interface e opções

- HUD reorganizado: vida, XP e nível no canto superior esquerdo; andar, ouro e minimapa no superior direito;
  poções embaixo à esquerda; Ressonância embaixo à direita; barra de corrupção nas Cavernas.
- Opções novas: **Escala da interface** (90%, 100%, 115%, 130%) e **Reduzir tremor**.
- Hitstop (pausa curta) em acertos, críticos, quebras de postura e na derrota de chefes.
