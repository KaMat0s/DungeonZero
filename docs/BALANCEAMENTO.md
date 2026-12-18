# Balanceamento — etapa 10

## O que foi medido e como

O documento da expansão (seção 31) pede testes com 8 perfis de jogador. **Não foram feitas sessões reais de
jogo com pessoas.** Os números abaixo vêm de uma **simulação**: o `BalanceBot`
(`src/test/java/dungeonzero/core/BalanceBot.java`) joga o jogo de verdade (mesmo `GameManager`, combate, IA,
XP, loot, corrupção, chefes, forja) apertando teclas pelo `InputHandler`, a 60 quadros por segundo simulados.

O que o bot faz como um jogador faria:

- anda até o inimigo (contorna pilares com o A* do jogo) e ataca no alcance da arma;
- reage aos golpes anunciados (esquiva ou bloqueio) e aos projéteis com uma probabilidade fixa: 70% na maioria dos
  perfis e 78% no de mobilidade;
- sai das áreas de perigo (cogumelos, poças, explosões, zonas do vazio) e atravessa as ondas de choque esquivando;
- bebe poção abaixo de 35% de vida; escolhe melhorias de nível conforme o perfil; contra Malakar fortalecido,
  quebra os cristais primeiro.

O que foi simplificado (e muda os números):

- vai de sala em sala sendo colocado na entrada (não anda pelos corredores);
- compra no fim de cada andar direto nos sistemas: forja da Chloe (até o limite do andar) e poções do Luke;
- recolhe ouro e itens automaticamente quando a sala acaba;
- não usa as habilidades de Ressonância de propósito (só o que sai das próprias ações).

Por isso os tempos servem para **comparar andares e perfis entre si**, não como duração real de uma partida.
Com uma pessoa jogando, o resultado depende de quanto ela acerta as esquivas.

Execução: 8 perfis × 5 sementes (1001–1005) × até 20 andares = 40 partidas. Dados completos, partida por
partida: [`BALANCEAMENTO_DADOS.md`](BALANCEAMENTO_DADOS.md). Para refazer:

```
java -cp <classes de main + test> dungeonzero.core.BalanceBot docs/BALANCEAMENTO_DADOS.md 5 20
```

## Perfis

| Perfil | Como o bot joga |
|---|---|
| Equipamento inicial | Nunca troca a espada nem a armadura iniciais; vende todo o resto e só forja a espada. |
| Evolução equilibrada | Troca pelo item com melhor soma de ataque, defesa e vida. |
| Build ofensiva | Prioriza ataque e crítico; melhorias de nível de dano. |
| Build defensiva | Prioriza defesa, vida e armadura pesada; melhorias de vida e bloqueio. |
| Build de mobilidade | Prioriza velocidade e recuperação da esquiva, adagas e lâminas duplas; reage melhor (78%). |
| Especialista em ressonâncias | Prioriza acessórios com bônus de Ressonância e melhorias de Harmonia. |
| Poucas recompensas úteis | Só aceita itens comuns e não usa a forja. |
| Raridade elevada | No início de cada andar recebe o melhor item raro, épico ou lendário disponível naquele andar. |

## Resultado final (depois dos ajustes)

| Perfil | Vitórias | Andar médio alcançado |
|---|---|---|
| Equipamento inicial | 0/5 | 14,4 |
| Evolução equilibrada | 4/5 | 18,0 |
| Build ofensiva | 3/5 | 19,4 |
| Build defensiva | 3/5 | 19,2 |
| Build de mobilidade | 3/5 | 18,0 |
| Especialista em ressonâncias | 4/5 | 19,8 |
| Poucas recompensas úteis | 0/5 | 12,8 |
| Raridade elevada | 5/5 | 20,0 |

Com reação de 90% (um jogador que esquiva bem), o perfil **só com equipamento inicial venceu 1 de 8 partidas**
e chegou aos andares 16–19 nas outras. Ou seja, vencer só com a espada inicial é possível, mas muito difícil, como
pede o documento ("não tornar matematicamente impossível").

Resumo por andar (média de todas as partidas que chegaram ao andar):

| Andar | s/inimigo | Dano recebido | Poções | Chefe: duração | Chefe: dano recebido |
|---|---|---|---|---|---|
| 1–2 | 3,3 | 11–13 | 0 | – | – |
| 3–4 | 3,2–3,8 | 21–46 | 0–0,3 | – | – |
| 5 (Keeper) | 3,8 | 42 | 0,2 | 13 s | 27 |
| 6–9 | 3,5–5,4 | 90–160 | 0,8–2,1 | – | – |
| 10 (Cavaleiro Profanado) | 4,9 | 130 | 1,8 | 50 s | 63 |
| 11–14 | 4,8–6,0 | 157–280 | 1,7–3,9 | – | – |
| 15 (Mantenedor Fúngico) | 4,8 | 127 | 1,7 | 38 s | 43 |
| 16–19 | 5,4–7,3 | 234–300 | 2,9–4,6 | – | – |
| 20 (Malakar) | 4,6 | 276 | 3,9 | 63 s | 137 |

## Problemas encontrados e o que foi feito

1. **Inimigo colado no jogador não levava dano (bug).** Quando o inimigo ficava exatamente em cima do jogador,
   o golpe (que começa no centro do corpo) não o alcançava, em qualquer direção. Corrigido em `Attack.touches`:
   inimigo sobreposto ao corpo sempre é atingido. Testes C23–C24.
2. **Mantenedor Fúngico (andar 15) mais longo e mortal que o chefe final.** Na primeira medição a luta durava
   em média 85–114 s (contra 49 s de Malakar), com 5 mortes e 6 partidas travadas de 40: ele recuava demais e
   cobria o chão de poças o tempo todo. Ajustes: recua só com o jogador a menos de 70 px (antes 90, com menos
   prioridade), poças a cada 12/10 s (antes 10/8) durando 5/6 s (antes 6/8), vida 1150 → 1000. Agora: 38 s.
3. **Chefes fáceis perto das salas comuns.** O Cavaleiro tirava 42 de vida e Malakar 29–65, enquanto uma sala
   comum do andar 17 tirava mais de 250. Os chefes têm valores fixos e o jogador chega muito mais forte (ATK
   38–43 no andar 10). Ajustes: Cavaleiro Profanado 1500 → 1800 de vida e 24 → 30 de ataque; Mantenedor
   Fúngico 22 → 28 de ataque; Malakar 2600 → 3400 de vida e 30 → 42 de ataque. Agora Malakar é a luta mais longa
   (63 s) e a que mais tira vida (137 em média, cerca de 60–80% da vida máxima).
4. **Bot travado em cristais fixos e pilares.** Era limitação do bot, não do jogo (desviava do cristal para
   trás e voltava). O bot passou a contornar cristais pela lateral e usar o A* do jogo.

## Observações sem alteração

- **Andares 1–5 não mudaram**, como combinado. O Keeper dura cerca de 13 s para o bot; uma pessoa erra mais
  esquivas, então deve durar mais.
- **Andares 13–14 e 18–19 são os mais perigosos**, antes dos chefes. A recompensa do chefe do 15 dá um alívio
  no 16–17. A curva sobe no geral, com esse respiro de propósito.
- **"Poucas recompensas úteis" para entre os andares 11 e 14**, e o equipamento inicial entre 11 e 18: as
  Cavernas pedem equipamento melhor e forja, como o documento pede ("equipamentos iniciais perdem eficiência").
- **A vida máxima no andar 10** é menor nos perfis ofensivo, de mobilidade e de ressonância (121–132) do que no
  de equipamento inicial (157): eles escolhem melhorias de dano, velocidade e Harmonia no lugar de Vitalidade.
  É a troca esperada de cada build.

## Limitações

- Não houve sessão real de jogo; a habilidade do bot é uma probabilidade fixa, não um jogador real.
- O bot não usa as habilidades de Ressonância de propósito: o perfil de ressonância mede só as escolhas de
  equipamento e as melhorias.
- O desempenho está em [`DESEMPENHO.md`](DESEMPENHO.md) (custo por quadro, não FPS em janela).
