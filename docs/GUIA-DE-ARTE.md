# Guia de arte de Dungeon Zero (definitivo — 1.4.1)

Guia permanente para manter a mesma identidade no menu, no protagonista, nos inimigos, nos chefes, nos mercadores e
nos cenários. Vale para todos os biomas e para todo conteúdo novo. Quando um valor abaixo vier do código, o nome da
constante está entre parênteses para conferência.

## 1. Princípios

1. **Leitura antes de detalhe.** Todo ataque se anuncia por forma *e* cor (nunca só cor): círculo ou linha no chão,
   pose de preparação e "!" sobre o inimigo. Preparação mínima de 0,30 s (`Enemy.MIN_WINDUP_SECONDS`); todo perigo no
   chão nasce com aviso de pelo menos 0,30 s (conferido nos testes BD01–BD08).
2. **Pixel art nítida.** Desenho sempre por vizinho mais próximo, sem suavização nem filtro bilinear no mundo.
3. **Arte original.** Nada copiado de outros jogos. O protagonista vem das duas referências aprovadas do "Modelo D —
   Assimétrico" (`tools/art/reference/heroi-modelo-d.png` e `heroi-animacoes-d.png`); inimigos, chefes e tiles vêm
   das imagens oficiais do projeto em `tools/art/reference/`. Animação move a arte existente; não se inventa outro
   personagem por cima.
4. **HUD fora do caminho.** Painéis nos cantos; somem quando cobririam um aviso de ataque (`HudFrame.hidesTelegraph`).
   O cartão de apresentação dos chefes usa faixas de cinema no alto e no pé da tela, nunca o meio da arena.
5. **O menu e a capa mostram o mesmo mundo do jogo:** mesmas cores de pedra, cristal violeta, dourado de interface e
   a capa vermelha do protagonista.

## 2. Escala e resolução

| Item | Padrão |
|---|---|
| Resolução lógica | 960 × 640 (30 × 20 blocos), escalada inteira ou ajustada para a tela (`GameConfig.SCREEN_WIDTH/HEIGHT`) |
| Bloco (tile) | 32 px (`GameConfig.TILE_SIZE`) |
| Arte nativa (1 px de arte = 1 px lógico) | protagonista, inimigos e chefes das Cavernas e da Fundição, tiles das Cavernas/Fundição/Santuário, telas |
| Arte legada 2× (1 px de arte = 2 px lógicos, `PIXEL_SCALE = 2`) | tiles e decoração das Criptas (16 px), ícones de itens (16 × 16), partes da interface antiga |
| Regra | nunca misturar escalas dentro do mesmo objeto; arte nova entra nativa (1×) |

### Tamanhos de referência (px lógicos)

| Elemento | Altura visível | Célula da folha |
|---|---|---|
| Protagonista (Modelo D) | ~64 | 128 × 80, âncora (64, 76) nos pés |
| Arma na mão do protagonista | proporcional ao ícone ×4/3 (RotSprite) | 96 × 96, empunhadura no centro |
| Inimigos comuns | 40–76 | 53 × 46 a 94 × 84 |
| Chefes intermediários (5, 15, 25) | Keeper (folha das Criptas), Mantenedor ~113, Varkos ~130 | até 179 × 142 (Varkos) |
| Chefes principais (10, 20, 30) | Cavaleiro ~86, Malakar ~121, Axioma ~130 (261 de largura) | até 305 × 174 (Axioma) |
| Mercadores | 37–66 | recortes nativos em `npcs/` |
| Ícones de item | 16 × 16 (exibidos a 32 × 32) | — |

Caixa de colisão do protagonista: 20 × 14 nos pés. A arte nunca muda a caixa de colisão.

## 3. Proporções

- **Protagonista:** cabeça ≈ 1/4 da altura; armadura assimétrica (ombreira pesada de um lado, braço livre do outro),
  capa vermelha até a panturrilha, botas escuras. As 14 categorias de armas usam o mesmo corpo; a arma é desenhada
  na mão de cada quadro com o ângulo do quadro.
- **Inimigos:** silhueta legível a 1× — membros e armas separados do tronco por pelo menos 1 px de contorno ou de
  contraste.
- **Chefes:** mais altos que o protagonista (≈1,3× ou mais) e com uma parte que se abre ou muda (escudo, núcleo,
  armadura, anéis) para mostrar a janela de vulnerabilidade; os principais também se destacam pela largura e pela
  apresentação ampliada.

## 4. Paletas dos biomas

| Bioma (andares) | Base | Acentos | Luz / escuridão |
|---|---|---|---|
| Criptas (1–9) | pedra fria cinza-azulada | vermelho de estandarte | tochas amarelas `TORCH_GLOW (255,140,50,α40)` |
| Cavernas da Corrupção (11–19) | rocha escura arroxeada | violeta de cristal, dourado de esporo, verde-pálido de micélio | `CAVERN_DARKNESS (14,6,22,α158)` |
| Fundição das Frequências (21–30) | basalto e ferro escuro | bronze/cobre (estrutura), laranja de metal fundido `FOUNDRY_GOLD (255,176,70)`, ciano de relé/eco `FOUNDRY_TEAL (90,220,205)` | `FOUNDRY_DARKNESS (16,9,6,α150)` |
| Santuário (zona segura) | madeira e pedra quente | dourado de interface | luz quente constante |

Cor exclusiva de cada perigo: corrupção = violeta; calor = laranja; correntes = cinza-aço; prensa = sombra + contorno
vermelho; eco/varredura do Axioma = ciano; micélio = verde-pálido com fios claros.

## 5. Iluminação, sombras, contornos e contraste

- **Luz:** fontes por entidade (chefe: raio 110, α 0,6; inimigo: 46, α 0,4; projéteis e relés: pequenas), sobre a
  camada de escuridão do bioma; o mapa de luz é cacheado.
- **Sombras:** elipse `ENTITY_SHADOW (0,0,0,α90)` sob os pés de todo personagem, centrada na caixa de colisão.
- **Contornos:** protagonista com contorno de 1 px `(18,11,19)`; inimigos e chefes mantêm o contorno das imagens
  oficiais. Efeitos e partículas não têm contorno (para não competir com personagens).
- **Contraste:** personagem sempre mais claro ou mais saturado que o chão em volta; avisos de ataque com borda
  clara. A opção "Reduzir clarões" desacelera piscadas sem remover avisos.

## 6. Partículas e efeitos

- Sistema com reaproveitamento (sem thread nem timer por partícula/efeito/animação).
- Cores fixas: impacto `FX_IMPACT`, faísca `FX_EMBER`, sangue `FX_BLOOD`, fumaça `FX_SMOKE`, poeira `FX_DUST`,
  arcano `FX_ARCANE`, dourado `FX_GOLD`.
- Por espécie (camada `tools/art/anim_fx.py`, desenhada por quadro): brilho que corre nos cristais, calor pulsando no
  metal, runas piscando, onda de mercúrio, engrenagens girando, correntes balançando, vapor, gotas de escória, ondas do
  sino, esporos, brasas, fiapos, poeira; quebra de postura = estilhaços dourados; atordoamento = estrelas girando;
  morte conforme a anatomia (respingo, estilhaço, desmoronar, faíscas, partículas).

## 7. Efeitos de ressonância

| Frequência | Cor | Símbolo |
|---|---|---|
| Fúria | `RES_RED (226,52,52)` | triângulo |
| Reflexo | `RES_BLUE (84,170,255)` | círculo |
| Fortaleza | `RES_GRAY (196,202,214)` | quadrado |
| Combinação pronta | `RES_COMBO (236,190,92)` | os dois símbolos |

As mesmas cores e símbolos aparecem no HUD, nos relés da Fundição, nas habilidades e nas reações dos chefes (anéis do
Axioma que ressoam, núcleo de Malakar desestabilizado).

## 8. Interface e tipografia

- Painéis escuros com borda `UI_BORDER_GOLD (168,124,52)`; texto principal `UI_TEXT_GOLD (236,190,92)`; texto
  secundário claro; perigo em vermelho; corrupção `CORRUPTION_TEXT (220,150,255)`.
- **Títulos e nomes** (menu, faixas, chefes): serifada em negrito (15–40 pt). **Dados do HUD** (vida, tempo, teclas):
  monoespaçada em negrito (11–14 pt). Todo texto passa por `VisualComfort.font` (escala de interface).
- Barra do chefe: nome — fase · estado; marcas das fases; postura em dourado; estados "GUARDA ABERTA", "POSTURA
  QUEBRADA", "NÚCLEO EXPOSTO", "ARMADURA ABERTA", "pressão NN%".
- Dicas de controle trocam teclas por botões quando o controle está ativo.

## 9. Ícones

16 × 16 nativos, exibidos a 32 × 32; silhueta da categoria reconhecível; cor da raridade só na moldura (o desenho da
arma não muda com a raridade). A arma na mão do protagonista é gerada do próprio ícone (mesma paleta).

## 10. Animações

| Elemento | Ritmo |
|---|---|
| Protagonista: repouso | 0,55 s por quadro (respiração) |
| Protagonista: caminhada / corrida | 0,14 s / 0,095 s por quadro (corrida a partir de 1,15× a velocidade base) |
| Protagonista: morte | 0,16 s por quadro |
| Inimigos | 0,07–0,14 s por quadro, definido em cada `.properties` |
| Preparação de golpe | segue o progresso real do golpe; o quadro de impacto é o quadro do dano |

- **Protagonista:** quadros pixelizados das referências do Modelo D (paleta de 48 cores tirada das referências); a
  arma equipada é desenhada na mão de cada quadro. Limitações registradas no relatório 1.4.1 (golpes para cima/baixo
  usam corpo de caminhada + arma; esquerda dos golpes é espelho da direita). Partes muito escuras dentro do corpo
  (peitoral, sombras do rosto) são corpo, não fundo: o recorte fecha a silhueta antes de pixelizar — conferir sempre
  que o tronco liga o cachecol ao cinto em todos os quadros.
- **Inimigos e chefes:** partes das imagens oficiais giradas por RotSprite (Scale2x + vizinho mais próximo) + camada
  de efeitos por quadro. Estados: repouso, caminhada, corrida, preparação e ataque (lado/cima/baixo), recuperação,
  dano, quebra de postura (uma vez), atordoamento (laço), morte, habilidade; chefes com entrada, fase e
  vulnerabilidade.
- Quadros vêm de cache; nenhuma imagem é carregada durante o jogo.

## 11. Pipeline

```
cd tools/art && python3 build_assets.py
```

| Módulo | Gera |
|---|---|
| `hero_modelo_d.py` (`hero_ref.py`, `hero_build.py`, `held_weapons.py`) | herói Modelo D (`assets/hero/hero_frames.*`, `hero_clips.properties`) e armas na mão (`assets/hero/weapons/`) |
| `cavern_anim.py`, `foundry_anim.py` + `anim_fx.py` | folhas dos inimigos e chefes com a camada de efeitos |
| `foundry_ref.py`, `foundry_items.py`, `icons.py` | recortes, tiles, props e ícones |

## 12. Para acrescentar conteúdo

1. Referência original em `tools/art/reference/<tema>/` (autoria registrada).
2. Arte nativa a 1×, paleta do bioma, contorno e sombra conforme as seções 4–5.
3. Toda animação de ataque com preparação visível ≥ 0,30 s e quadro de impacto sincronizado.
4. Captura em jogo + GIF em `docs/` antes de considerar pronto; comparação com a referência aprovada.
