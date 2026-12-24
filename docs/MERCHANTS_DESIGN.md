# Santuário dos Três Mercadores — design

Versão 0.6.1. Este documento descreve como a expansão foi implementada: regras, parâmetros, arquitetura e
limitações. Todos os valores aqui saem do código (classes citadas entre crases).

## 1. Santuário do Abismo (`SAFE_ZONE`)

**Geração** (`SafeZoneGenerator`, `SanctuaryLayout`):
- Todo andar (1 a 5) ganha **uma sala extra**: o Santuário. Ele é sorteado **depois** de todas as outras salas,
  com o mesmo gerador da seed. Por isso a sequência de sorteios dos andares seguintes mudou em relação à 0.5.0 (a
  mesma seed gera andares diferentes dos da versão anterior, mas sempre iguais entre si).
- Ele ocupa uma célula livre vizinha de qualquer sala **que não seja a saída nem a arena do chefe**. A sala mais
  distante do início nunca separa outra sala do início, então o Santuário é sempre alcançável **sem passar pelo
  chefe** (teste S04 com 120 seeds).
- O Santuário fica sempre **acima** da sala vizinha: a única entrada é a escadaria de baixo, como na imagem oficial
  (a parede do fundo tem as lojas e as laterais têm barris, plantas e colunas). Se nenhuma sala além da saída tiver o
  espaço de cima livre (raro: andar em coluna com a saída no topo), o andar inteiro é sorteado de novo com o mesmo
  gerador — continua determinado pela seed (testes S01 e S10).
- É um beco sem saída (uma porta): não faz parte do caminho obrigatório e não conta como sala de combate.

**Regras dentro do Santuário** (`GameManager.updatePlaying`):

| Regra | Como é garantida |
|---|---|
| Sem inimigos | `Room.addEnemy` lança exceção em sala segura; o gerador nunca povoa a sala |
| Sem projéteis hostis | a lista de projéteis da sala é esvaziada a cada quadro |
| Sem dano | não há fonte de dano; combate, IA e efeitos de área não são atualizados |
| Sem golpes, esquiva, bloqueio ou habilidades | `PlayerController.update(..., combatAllowed=false)` |
| Sem Ressonância e sem eventos de combate | nenhuma ação de combate acontece; o rastreador não recebe nada |
| IA não aprende | `AISystem.update` não é chamado na sala segura |
| Frequências, habilidade preparada e efeitos congelados | `ResonanceSystem.update`, `AreaEffectSystem.update` e `PlayerBuffs.update` não rodam |
| Tempo da partida | continua enquanto o jogador anda; para com loja ou conversa abertas (estados `SHOP`/`DIALOGUE`) |
| Fugir de sala de combate | impossível: as portas ficam trancadas até a sala ser limpa |

Ao entrar aparece a faixa **"SANTUÁRIO DO ABISMO / Você está em segurança."** (3 s) e toca um tema curto e calmo.

**Cenário em camadas** (`Decoration`): 35 decorações independentes recortadas da imagem oficial do Santuário,
cada uma um PNG próprio em `assets/environment/sanctuary/`, na mesma posição da imagem:
- `FLOOR`: piso e paredes (objetos removidos e fundo reconstruído) e os três tapetes;
- `WALL`: fundo de cada loja (prateleiras, armas, cortinas), trepadeiras, as três placas e as partes animadas
  presas ao fundo — fornalha, duas lanternas, velas, caldeirão com fumaça, fios de Ressonância, cristais e
  astrolábio;
- `OBJECT`: os três balcões (com recorte onde as mãos dos mercadores ficam por cima), barris, braseiros animados,
  plantas e estandartes, ordenados pela base junto com as entidades.

Layout (30×20 tiles): linhas 0–13 são a parede do fundo, as lojas e os balcões; o salão ocupa as linhas 14–17;
a linha 18 é o patamar da escadaria e a porta fica embaixo (colunas 14–15), no tapete de entrada da imagem.
O atendimento é na linha 14, logo à frente de cada balcão.

A colisão vem do layout (tile `b` = mobília sólida), não da arte: trocar um PNG não muda a jogabilidade.
As animações (fornalha, fumaça do caldeirão, velas, cristais, fios, astrolábio, lanternas, braseiros, respiração dos
mercadores e o animal) são quadros calculados a partir de **um relógio central** (`GameManager.animationTime`). Não há
thread nem timer por objeto. As decorações estáticas de chão e parede são desenhadas uma única vez na imagem da sala.

Placas (texto exato, sem nada além): **A Forja da Chloe**, **O Caldeirão do Luke**, **O Ateliê da Chrys**. A imagem
oficial dizia "de"; o gerador corrige o texto na própria arte. A linha pequena de cada placa (com ~4 px de altura na
escala do jogo) é reescrita com uma fonte pixel art compacta, porque a redução da imagem deixava letras ambíguas (o
"ê" de "Ateliê" virava "ë"); os nomes grandes (Chloe, Luke, Chrys) são os da imagem. Nada é texto desenhado pelo Java.

## 2. Interação

- `InteractionSystem`: o alvo é o **ponto de atendimento** à frente de cada balcão (alcance 52 px) ou o centro do
  dragão-de-komodo (50 px). Exige linha livre (paredes e mobília bloqueiam). Com vários alvos, vence o mais próximo.
- Dicas: `[E] Conversar com Chloe/Luke/Chrys` e `[E] Interagir com o dragão-de-komodo`.
- Ao abrir/fechar uma tela, as teclas presas são **suprimidas** (`InputHandler.suppressHeld`): segurar E não abre,
  confirma e fecha em sequência, e segurar uma direção não faz o herói andar sozinho ao fechar.
- Menus: Chloe e Luke — Comprar, Vender, Conversar, Sair. Chrys — Modificar Ressonâncias, Adquirir encantamentos,
  Consultar modificações, Conversar, Sair.
- Teclado: setas/WASD navegam, Enter/E/Espaço confirmam, X faz a ação secundária (restaurar/remover), ESC volta
  (ou fecha no menu). Mouse: passar o cursor seleciona, clicar confirma (mesma geometria do desenho, `ShopLayout`).

## 3. Economia

`Wallet` separa **disponível**, **coletado** (exploração), **recebido em vendas** e **gasto**. Gastar nunca reduz o
coletado. Invariante: disponível = coletado + vendas − gasto ≥ 0.

**Compra** (`ShopSystem.buy`, atômica — verifica tudo antes de mudar qualquer coisa): quantidade (1 a 5) →
produto existe neste andar → estoque → saldo → espaço considerando pilhas (`Inventory.capacityFor`).
**Venda** (`ShopSystem.sell`): uma unidade por vez, a **40% do preço base** (arredondado para baixo, mínimo 1 e sempre
abaixo do preço de compra). Luke compra consumíveis; Chloe compra equipamentos guardados na mochila (o equipado
não está na mochila, portanto não pode ser vendido); Chrys não compra nada. Itens vendidos **não voltam** ao estoque.

**Estoque progressivo** (`ShopConfig`, `StockGenerator`): gerado na primeira visita de cada andar, com um gerador
próprio para (seed, mercador, andar). Não muda ao fechar a loja, sair do Santuário ou voltar ao andar; zera na nova
partida.

| Andar | Chloe | Luke |
|---|---|---|
| 1 | Adaga e Espada de Ferro | Cura Menor (4–6), Fúria, Fortaleza, Agilidade (2–3) |
| 2 | Espada de Ferro + 3 entre Adaga, Sabre, Machado, Lança | + Cura Maior, Reflexo; 2 dos básicos |
| 3 | 4 entre Sabre, Machado, Lança, Martelo, Presas, Foice | + Regeneração, Elixir Vital; 2 de atributo |
| 4 | Martelo, Presas, Foice + 1 entre Lâmina do Abismo, Sabre, Lança | + Elixir de Ressonância; 3 de atributo |
| 5 | Espada da Ressonância, Lâmina do Abismo + 2 raras | + Elixir do Abismo; 3 de atributo |

Chrys: cada modificação e encantamento tem um andar mínimo (tabela na seção 6).

**Balanceamento:** as recompensas de ouro **não foram aumentadas**. Os preços seguem o documento da expansão e a
revenda a 40% evita lucro com compra e venda. A ideia é que o ouro não pague tudo: o jogador escolhe entre arma,
poções e Tecelagem. A renda real por andar **não foi medida em partidas jogadas**; ajustes finos de preço devem vir
de testes de jogo.

## 4. Chloe — armas (`ItemCatalog`, `WeaponCategory`, `Attack`)

| Arma | Bônus | Recarga | Alcance | Preço | Categoria | Raridade |
|---|---|---|---|---|---|---|
| Adaga de Ferro | +4 | 0,25 s | 30 px | 45 | Adaga | Comum |
| Espada de Ferro | +7 | 0,45 s | 44 px | 65 | Espada | Comum |
| Sabre Carmesim | +10 | 0,35 s | 48 px | 110 | Sabre | Incomum |
| Machado de Guerra | +15 | 0,85 s | 48 px | 140 | Machado | Incomum |
| Lança do Guardião | +11 | 0,65 s | 85 px | 135 | Lança | Incomum |
| Martelo Titânico | +20 | 1,10 s | 42 px | 180 | Martelo | Rara |
| Presas Gêmeas | +9 | 0,20 s | 32 px | 170 | Lâminas duplas | Rara |
| Foice Espectral | +18 | 0,80 s | 72 px | 220 | Foice | Rara |
| Lâmina do Abismo | +24 | 0,60 s | 60 px | 260 | Espada | Lendária |
| Espada da Ressonância | +16 | 0,50 s | 55 px | 300 | Espada | Lendária |

| Categoria | Área | Largura/abertura | Janela do golpe | Repulsão | Alvos por golpe |
|---|---|---|---|---|---|
| Adaga | frontal | 26 px | 0,10 s | 8 px | 1 |
| Espada | frontal | 40 px | 0,15 s | 12 px | até 3 |
| Sabre | frontal | 34 px | 0,12 s | 10 px | até 2 |
| Machado | arco | 150° | 0,24 s | 16 px | todos |
| Lança | estocada | 14 px | 0,20 s | 10 px | até 2 |
| Martelo | frontal | 44 px | 0,28 s | 36 px | até 3 |
| Foice | arco | 170° | 0,24 s | 14 px | todos |
| Lâminas duplas | frontal alternado | 24 px | 0,09 s | 6 px | 1 |

- A fórmula de dano não mudou: o bônus entra no ataque efetivo, que passa pelo `DamageCalculator`.
- Nenhum golpe atinge através de paredes (linha de visão por alvo). Com limite de alvos, os mais próximos vêm primeiro.
- Repulsão respeita colisões; inimigos imunes (o Guardião) não se movem.
- A Fúria conta **ações válidas**: um golpe que acerta vários inimigos conta uma vez.
- Espada da Ressonância: +15% no dano das habilidades, nunca gera frequências, exclusiva da loja (só andar 5); o golpe
  muda de cor conforme a frequência ativa.
- A espada inicial (enferrujada) e a Espada amaldiçoada (só em baús) continuam com o golpe original.
- Raridades: **Comum ◆, Incomum ◆◆, Rara ◆◆◆, Lendária ◆◆◆◆** — cor e símbolo (losangos desenhados).
- A comparação da loja mostra arma equipada × selecionada: dano, alcance, recarga, velocidade (golpes/s), **DPS
  estimado** (rotulado como estimativa, sem defesa inimiga), categoria, área, alvos, efeito e raridade, com ▲/▼.

## 5. Luke — poções (`ItemCatalog`, `BuffType`, `PlayerBuffs`)

| Poção | Efeito | Duração | Preço |
|---|---|---|---|
| Poção de Cura Menor | 25 de vida | — | 25 |
| Poção de Cura Maior | 60 de vida | — | 55 |
| Elixir Vital | 50% da vida máxima | — | 85 |
| Poção de Fúria | +25% de ataque | 20 s | 45 |
| Poção de Fortaleza | +30% de defesa | 25 s | 45 |
| Poção de Agilidade | +20% de velocidade | 20 s | 40 |
| Poção de Reflexo | −25% na recarga da esquiva | 20 s | 55 |
| Poção de Regeneração | 3 de vida por segundo | 10 s | 60 |
| Elixir de Ressonância | frequências duram +50% | 30 s | 90 |
| Elixir do Abismo | +40% de ataque, −20% de defesa | 20 s | 100 |

- Pilhas de 5 nos 12 espaços. Cura nunca acima do máximo e não é gasta com a vida cheia. 0,5 s entre poções.
- Efeitos iguais **não acumulam**: beber de novo renova a duração. Efeitos diferentes somam percentuais.
- **Ordem de cálculo:** base + equipamentos (valores fixos) → × (1 + soma das poções) → Ressonância (habilidades
  multiplicam o ataque resultante) → limite global de 2×.
- Os atributos são sempre recalculados a partir da base, então nada precisa ser "desfeito" ao expirar.
- Temporizadores congelados na pausa, inventário, lojas e Santuário. Nova partida limpa tudo.
- HUD: ícone, nome, tempo restante e descrição curta de cada efeito, acima do painel da Ressonância.
- A tecla R continua usando apenas poções de cura; as de efeito são bebidas pelo inventário.

## 6. Chrys — Tecelagem de Ressonâncias

`ResonanceModifier`, `ResonanceEnchantment`, `ResonanceLoadout`, `ResonanceWeavingSystem`, `WeavingLimits`.

| Modificação | Combinação | Preço | Andar | Benefícios | Penalidades |
|---|---|---|---|---|---|
| Ruptura Voraz | Fúria + Reflexo | 140 | 1 | +25% de dano | −20% de alcance |
| Ruptura Espectral | Fúria + Reflexo | 120 | 2 | +40% de alcance, vários alvos | −15% de dano |
| Ruptura Vital | Fúria + Reflexo | 170 | 3 | cura 10% do dano causado (máx. 15% da vida) | −20% de dano |
| Véu Eterno | Reflexo + Fortaleza | 120 | 1 | +75% de duração | −10 pontos de lentidão |
| Véu Expansivo | Reflexo + Fortaleza | 140 | 2 | +50% de raio | −25% de duração |
| Véu Estilhaçado | Reflexo + Fortaleza | 160 | 3 | duas áreas (início e fim da esquiva) | 65% do raio, −25% de duração, −5 pontos |
| Colapso Brutal | Fúria + Fortaleza | 160 | 1 | +40% de dano | −30% de raio |
| Colapso Gravitacional | Fúria + Fortaleza | 180 | 2 | atrai os inimigos | −25% de dano |
| Colapso Ecoante | Fúria + Fortaleza | 200 | 3 | 2ª onda no mesmo local após 0,6 s | dano dividido 60% + 40% |

| Encantamento | Preço | Andar | Efeito |
|---|---|---|---|
| Fúria Persistente | 90 | 1 | Vermelha +50% de duração |
| Reflexo Arcano | 110 | 1 | Azul +50% de duração |
| Fortaleza Ancestral | 90 | 1 | Cinza +50% de duração |
| Harmonia do Abismo | 200 | 4 | habilidades preparadas +30% de duração |

Regras:
- Uma modificação ativa por combinação; as três podem ser modificadas. Restaurar o original e reequipar são gratuitos.
- Modificações ficam no `ResonanceLoadout` (fora do inventário), duram a partida e zeram na nova partida.
- Só é possível alterar no Ateliê (a interface só existe lá).
- **Sem efeito retroativo:** a modificação é fixada no `ResonanceState` no instante em que a habilidade é preparada.
- Nada gera frequências automaticamente; as condições de geração (golpes válidos, esquivas perfeitas, bloqueios) não
  mudam com encantamentos.
- Ruptura Vital não cura em paredes, objetos ou inimigos já mortos (só alvos vivos atingidos).
- Véu Estilhaçado: a 2ª área nasce quando a esquiva termina; áreas sobrepostas não acumulam lentidão (vale a maior).
- Gravitacional: puxa até 30 px, mantendo 26 px do jogador, respeitando paredes; imunes não se movem; inimigos
  puxados que se sobrepõem são separados.
- Ecoante: cada onda valida a própria área e acerta cada inimigo uma vez; a 2ª onda fica no local da 1ª e é
  cancelada ao sair da sala ou no fim da partida.
- **Limites globais** (`WeavingLimits`): durações de frequências, habilidades preparadas e áreas nunca passam de
  **2× a original**; o produto dos bônus de dano das habilidades nunca passa de **2×**.
- A interface mostra as três combinações ("Fúria + Reflexo = Ruptura Carmesim"…), original × modificada lado a lado,
  benefícios em verde ▲ e penalidades em vermelho ▼, estados (equipada, adquirida, preço, andar mínimo) e os botões
  Comprar/Equipar/Restaurar. A modificação ativa aparece no painel da Ressonância e no nome da habilidade preparada.

## 7. Dragão-de-komodo (`KomodoDragon`, `PetState`)

- Estados: descansando, dormindo, observando, andando, reagindo à Chrys, reagindo ao jogador, voltando ao tapete.
- Começa deitado no tapete do Ateliê, na posição da imagem oficial, e fica sempre dentro da área do tapete
  (linha 14, colunas ~22–28). Não é sólido (nunca bloqueia passagem, nem o atendimento da Chrys), não ataca e não
  recebe dano.
- Sprite recortado da imagem oficial; quadros: respiração, piscada, cauda, sono, passada (4 quadros), língua
  recolhida/esticada e cabeça erguida.
- `[E] Interagir`: reação curiosa e uma fala da Chrys. Nada é concedido (ouro, itens ou efeitos).

## 8. Integração com a IA

- A IA só recebe eventos de combate e enxerga as entidades da sala. O teste SI01 varre o **bytecode** de todas as
  classes `dungeonzero.ai` e falha se alguma referenciar lojas, carteira, inventário, efeitos de poções, Tecelagem,
  mercadores, o animal ou o Santuário.
- Ela observa as consequências reais: dano das habilidades modificadas, uso da habilidade, áreas do Véu com o raio e a
  duração verdadeiros (o mesmo `AreaEffectSystem` que a percepção consulta).
- Nada é aprendido dentro do Santuário. O Guardião não ganhou imunidades novas.

## 9. Assets

- Fonte: as **imagens oficiais** enviadas com a expansão, guardadas em `tools/art/reference/` (Santuário, Chloe,
  Luke e Chrys). Nenhuma arte foi baixada ou gerada por serviço externo.
- Gerador: `python3 tools/art/build_assets.py` (Pillow, NumPy e OpenCV, tudo local). Módulos:
  - `refscene.py` — reduz a imagem do Santuário para a grade do jogo (média de cada bloco de ~3,5 px; 1 pixel de
    arte = 2 pixels de tela) e corrige as placas;
  - `sanctuary_ref.py` — recorta as camadas, remove mercadores e dragão do fundo (o tapete e a base do balcão sob o
    dragão são refeitos por espelhamento, porque ambos são simétricos), reconstrói o piso sob os objetos e gera os
    quadros das animações alterando só os pixels emissivos (chama, fumaça, fios, cristais, brilho do metal);
  - `merchants_ref.py` — sprites dos mercadores e do dragão (máscara por GrabCut a partir de um contorno
    aproximado) e retratos das imagens individuais (fundo branco/xadrez removido, redução para a grade de pixels de
    cada imagem — ~7 px por pixel na Chloe e na Chrys, ~10,5 px no Luke);
  - `pixelize.py` — paleta controlada: k-means no espaço Lab por camada (128 cores no cenário inteiro, para não haver
    emenda entre camadas; 32 por mercador e pelo dragão; 40 por retrato). Sem pontilhado e sem suavização.
- 150 PNGs em `src/main/resources/assets/` (pastas `environment/sanctuary`, `npcs/chloe|luke|chrys|portraits`,
  `pets/komodo`, `items/...`), listados em `assets/index.txt` e lidos pelo `AssetManager` com `getResourceAsStream`
  (funciona dentro do JAR). O resultado é determinístico (mesmo MD5 entre execuções).
- Podem ser substituídos por artes novas **com o mesmo nome**, sem mudar o código. Mudar o tamanho de um recorte do
  cenário exige ajustar a posição em `SanctuaryLayout` (as posições são as do gerador ×2).
- Retratos: imagem individual oficial de cada mercador, ampliada 2× na interface; pisca e mexe a boca junto com o
  sprite do Santuário.
- Comparação lado a lado imagem oficial × captura do jogo: `docs/santuario-comparacao.png`.

**Animações dos mercadores.** Os sprites são a pose da imagem do Santuário (debruçados no balcão). Os quadros são
edições do próprio recorte: respiração (tronco sobe 1 px), piscada, boca aberta na fala, reação (olhos fechados e boca
aberta) e três gestos por mercador:

| Mercador | Gestos |
|---|---|
| Chloe | piscar, inclinar a cabeça (impaciência discreta), acenar com a cabeça |
| Luke | piscar, inclinar a cabeça, erguer a sobrancelha |
| Chrys | piscar, inclinar a cabeça, reflexo de luz nos óculos |

## 9.1 Gestos de trabalho (1.4.1)

| Mercador | Gesto (4 quadros, 1,4 s) | O que muda na arte |
|---|---|---|
| Luke | `potion` — ergue um frasco vermelho, olha para ele e o gira (bolha subindo) | frasco 5×6 px desenhado na mão; a mão sobe 2–3 px; cabeça inclina 1 px |
| Chloe | `whet` — adaga sobre o balcão; o brilho corre pela lâmina e solta faíscas na ponta | adaga 11×3 px; cabeça baixa 1 px nos quadros do meio |
| Chrys | `weave` — as três frequências (Fúria, Reflexo, Fortaleza) giram perto da mão | três pontos 2×2 nas cores `RES_*` com rastro; reflexo nos óculos no primeiro quadro |

Respiração em quatro tempos (meio fôlego entre repouso e fôlego cheio). O gesto de trabalho sai com o dobro da
frequência dos gestos curtos. O dragão-de-komodo ganhou respiração em quatro tempos, cauda em quatro (a ponta sobe
mais) e língua em três, inclusive "sentindo o ar" no descanso. Nada foi redesenhado: o corpo é o recorte oficial
deslocado; só os objetos pequenos são pixels novos (teste MR01: ≥ 88% da arte igual à base com tolerância de 1 px).

## 10. Limitações honestas

- **Fidelidade visual:** cenário, mercadores, dragão e retratos são derivados diretamente das imagens oficiais, na
  mesma composição, paleta, roupas e acessórios. A conferência foi visual, por capturas do jogo rodando no Xvfb
  comparadas com as imagens (`docs/santuario-comparacao.png`), não por medição pixel a pixel. Na escala do jogo o
  rosto de cada mercador no Santuário tem ~10 px de largura: óculos, piercing e tatuagens existem no recorte, mas
  com 1–2 pixels; o detalhe completo aparece nos retratos das lojas.
- **Gestos limitados à pose oficial:** cruzar os braços, examinar/afiar uma espada, apresentar poções, mexer no
  caldeirão, virar páginas e ajustar os óculos exigiriam poses novas que não existem nas referências; redesenhá-las
  à mão contrariaria a regra de não redesenhar os personagens arbitrariamente. Foram trocados pelos gestos da tabela
  acima. O caldeirão, a fornalha, os fios e os cristais continuam animados como cenário.
- **Escala:** a imagem oficial foi mantida na escala da sala, então os mercadores (bustos de 74–90 px de tela) e o
  dragão (128 px) ficam bem maiores que o herói (32 px).
- O piso reconstruído sob objetos que nunca se movem não é visível no jogo; sob o dragão (que anda) o tapete e a base
  do balcão foram refeitos por espelhamento e podem mostrar pequenas diferenças em relação à imagem.
- O tema calmo do Santuário é uma peça curta (~6 s) tocada ao entrar, não uma música contínua.
- Nenhum som foi ouvido neste ambiente (sem saída de áudio).
