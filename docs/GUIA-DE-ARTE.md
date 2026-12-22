# Guia visual de Dungeon Zero

Guia permanente para manter a identidade visual ao acrescentar conteúdo. Vale para todos os biomas.

## Princípios

1. **Leitura antes de detalhe.** Todo ataque se anuncia por forma *e* cor (nunca só cor): círculos e linhas no chão,
   pose de preparação e o "!" sobre o inimigo. A opção "Reduzir clarões" desacelera as piscadas sem esconder avisos.
2. **Pixel art nítida.** Tudo é desenhado com vizinho mais próximo (sem suavização). Tiles de 32 px; personagens em
   recortes nativos; o jogo espelha o lado direito para a esquerda.
3. **Arte oficial como referência.** Inimigos, chefes, tiles e props da Fundição foram recortados das três imagens
   oficiais (`tools/art/reference/bioma3/`) e reduzidos para a escala do jogo. Nada é redesenhado à mão; animações
   movem partes da própria arte.
4. **HUD fora do caminho.** Painéis ficam nos cantos, somem quando cobririam um ataque anunciado e só mostram
   checkpoint, circuito, prova ou risco quando há algo a mostrar.

## Paleta por região

| Região | Base | Acentos | Luz |
|---|---|---|---|
| Criptas | pedra fria, cinza-azulada | vermelho de estandarte | tochas amarelas |
| Cavernas | rocha escura | violeta de cristal, dourado de esporo | brilho violeta |
| Fundição | basalto e ferro escuro | bronze/cobre (estrutura), laranja/amarelo (metal fundido), azul-ciano (relés e ecos) | fornalhas laranja; escuridão `FOUNDRY_DARKNESS` (16, 9, 6, α150) |

**Símbolos dos relés:** ofensivo = triângulo vermelho, esquiva = círculo azul, defensivo = quadrado cinza.
Perigos da Fundição: calor (laranja, brasas subindo), correntes (cinza-aço, elos cruzados), prensa (sombra escura que
cresce + contorno vermelho), eco (prateado-ciano com cruz no centro).

## Pipeline

```
cd tools/art && python3 build_assets.py
```

| Módulo | Gera |
|---|---|
| `foundry_ref.py` | recortes dos 8 inimigos, de Varkos e Axioma; tiles (piso, placa, marcas, grade, runas, faixas), parede e topo (desenhados no código com a paleta da referência), metal fundido contínuo (2 quadros), props (bigorna, carrinho, engrenagem 4 quadros, fornalha 2 quadros, cano, estandarte, relés aceso/apagado) |
| `foundry_anim.py` | folhas de animação da Fundição (`enemies/foundry/anim/fdy_<nome>.png` + `.properties`) |
| `foundry_items.py` | ícones 16×16 dos equipamentos da Fundição |
| `icons.py` | ícones das modificações (inclui Ruptura Condutora e Colapso Estabilizador) |

O `build_assets.py` refaz todos os PNGs; os que já existiam saem idênticos (conferido por md5 a cada mudança).

## Animações

- **Método:** cada recorte é dividido em partes (pernas, braços, arma, escudo, cabeça, núcleo, anéis) por polígonos;
  as partes giram com Scale2x + vizinho mais próximo (estilo RotSprite), sem inventar pixels novos.
- **Estados de todas as espécies:** repouso, caminhada, corrida, preparação e ataque em três direções (lado, cima,
  baixo — o jogo espelha o lado), recuperação, dano, desequilíbrio, morte e habilidade.
- **Chefes:** além desses, entrada, transição de fase e vulnerabilidade (armadura aberta de Varkos, núcleo exposto
  de Axioma). Os braços dos chefes giram menos (o mesmo ângulo levaria a mão para fora da célula).
- **Sincronia:** a preparação segue o progresso real do golpe; o quadro 0 do ataque é o quadro do dano
  (`IMPACT`). Morte não recebe dano. Quadros vêm de cache (nenhuma imagem é carregada por quadro).

## Para acrescentar um bioma

1. Referência em `tools/art/reference/<bioma>/`.
2. Recortes e tiles num módulo `<bioma>_ref.py`; rigs num `<bioma>_anim.py` (reaproveitando `cavern_anim.Rig`).
3. Pasta nativa em `AssetManager` se os tiles já vierem em 32 px.
4. `Biome` (andares e prefixo de tiles), `BiomeRoster` (elenco e cenário), layouts em `RoomLayouts`.
