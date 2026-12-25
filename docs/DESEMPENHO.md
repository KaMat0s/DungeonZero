# Desempenho

## 1.4.4 — Picos de quadro, carga das folhas e coleta de lixo (§7)

**Onde foi medido:** contêiner Linux, 2 vCPUs, OpenJDK 21, tela virtual Xvfb, renderização por software. **Não vale como
medição de Windows** — a do Windows sai do passo "Medição de quadros no Windows" do workflow (seção "Pipeline" do
relatório da versão). Nenhuma afirmação de "60 FPS no Windows" é feita aqui.

### O pico de 106 ms da Fundição (andar 23, Windows, 1.4.3)

A ferramenta de medição (`DevDiagnostics --medir-fps`) passou a registrar, além de média, mediana, P95, P99 e pior
quadro: memória (início e pico), número e tempo das coletas de lixo, trocas de sala, opções da JVM e coletor, e os **25
piores** picos (> 25 ms) com a causa provável de cada um — troca de sala, coleta de lixo, compilação do JIT (tempo do
compilador no mesmo intervalo) ou "outra".

Medição local (30 s por cena depois de 3 s de aquecimento, 1024×768, perfil Equilibrado):

| Cena | Opções da JVM | FPS | média / P95 / P99 (ms) | pior quadro | coletas (tempo) | heap máx. |
|---|---|---|---|---|---|---|
| Andar 23 (Fundição) | padrão (G1, pausa-alvo 200 ms) | 59,6 | 16,8 / 16,7 / 20,0 | 58 ms | 2 (75 ms) | 427 MB |
| Andar 23 | **as do jogo empacotado** (`-XX:MaxGCPauseMillis=8 -Xms256m`) | 59,4 | 16,8 / 17,0 / 21,0 | 52 ms | 18 (115 ms) | 334 MB |
| Arena do Cavaleiro (10) | padrão | 58,5 | 17,1 / 19,0 / 21,9 | 72 ms | 2 (84 ms) | 345 MB |
| Arena do Cavaleiro (10) | as do jogo empacotado | 58,2 | 17,2 / 19,5 / 22,4 | 39 ms | 19 (105 ms) | 192 MB |
| Andar 8 (Cavernas) | padrão | 59,5 | 16,8 / 16,7 / 19,8 | 67 ms | 1 (53 ms) | 472 MB |
| Andar 8 | as do jogo empacotado | 59,6 | 16,8 / 16,7 / 20,3 | 53 ms | 13 (72 ms) | 235 MB |

**Causa principal dos piores quadros:** coleta de lixo. Com as opções padrão da JVM cada coleta jovem levou 34–53 ms e
o quadro em que ela cai é o pior da medição (o seguinte herda o atraso); o resto dos picos são compilação do JIT
(10–55 ms de compilador no intervalo) e casos isolados sem causa registrada. **Nenhuma troca de sala** aconteceu nas
janelas de 30 s.

**Achado:** o jogo empacotado (instalador e portátil, `scripts/package-windows.bat`) roda com
`-XX:MaxGCPauseMillis=8 -Xms256m` desde a 1.3.0, mas a medição do Windows da 1.4.3 rodava o JAR de desenvolvimento com
o **padrão** da JVM — o pior quadro medido (106 ms) não era o do jogo instalado. O passo do workflow agora mede as
quatro cenas com as mesmas opções do jogo empacotado e repete o andar 23 com o padrão (quem abre o `DungeonZero.jar`
com o próprio Java). Resultado do Windows logo abaixo.

**Troca de sala** (ferramenta `RoomSwitch144`, todas as salas do andar 23, 1920×1080): o primeiro quadro numa sala nova
custa em média 31–42 ms (pior 46–75 ms) contra 12–17 ms dos seguintes — imagem estática da sala e luzes. Igual na
1.4.3 (32–36 ms, pior 59–63 ms). É um quadro a mais na passagem pela porta, não os 106 ms.

**Windows** (execução 51843990290, máquina virtual do GitHub, 1024×768, opções do jogo empacotado): andar 8 60,0 FPS
(pior 18,8 ms), Cavaleiro 59,9 (pior 35,9 ms), andar 23 59,9 (pior 48,3 ms), Axioma 60,0 (pior 22,9 ms); andar 23 com o
padrão da JVM 59,9 (pior 50,5 ms). Os picos registrados foram coleta de lixo e compilação do JIT; cada coleta levou
~3–6 ms com as opções do jogo e ~27 ms com o padrão. O pior quadro do andar 23 caiu de 106 ms (1.4.3) para 48–50 ms
nesta execução (uma execução por cena). Tabela completa em `docs/RELATORIO-1.4.4.md`, seção 9.

### Carga das folhas (Axioma)

`AssetManager.readSheet` usa a folha como o PNG vem (RGBA de 4 bytes) em vez de compô-la numa cópia ARGB do tamanho da
folha inteira (a do Axioma tem 3312×5328), e o recorte lê o alfa por linha direto do raster. Os quadros recortados são
os mesmos pixels do PNG (SL02; e o EA05 agora compara com o próprio PNG, mais estrito que antes).

`new AssetManager()` (todas as folhas e sprites), 6 cargas na mesma JVM, duas rodadas por versão:

| | 1.4.3 | 1.4.4 |
|---|---|---|
| Primeira carga | 4967 / 4041 ms | 3579 / 3571 ms |
| Mediana das cargas 2–6 | 3946 / 3019 ms | 2993 / 2479 ms |
| Pico de heap acima da base durante a carga | 617–882 MB | 283–407 MB |

O pico de memória da abertura caiu pela metade; o tempo, ~18–25%.

### Custo de desenho (sem regressão mensurável)

`Bench142` (300 quadros de `renderFrame` em 1920×1080), 1.4.3 e 1.4.4 alternados no mesmo contêiner. Mediana em ms:

| Cena | 1.4.3 (rodadas) | 1.4.4 (rodadas) |
|---|---|---|
| Andar 8 | 10,65 · 9,15 | 13,12 · 8,27 |
| Andar 23 | 12,18 · 11,18 | 10,91 · 9,15 |
| Arena do Cavaleiro (10) | 13,24 · 10,88 · 16,21 · 14,76 · 14,49 | 14,93 · 15,31 · 17,97 · 13,02 · 10,30 |
| Arena de Malakar (20) | 15,38 · 13,85 · 10,85 | 16,03 · 10,24 · 10,88 |
| Arena do Axioma (30) | 13,15 · 10,80 | 12,80 · 14,49 |

A variação entre rodadas da mesma versão (até 6 ms) é maior que qualquer diferença entre versões. Custos novos por
quadro: até 12 brilhos de arena (só nas salas de chefe), o rastro da investida vertical (3 cópias do quadro, só durante
a investida) e o número da vida medido a cada quadro.

## 1.4.3 — Identidade visual, animações e refinamento de combate

### Windows (janela real) — medição nova

O workflow do GitHub Actions ganhou o passo **"Medição de quadros no Windows"**: a ferramenta de desenvolvimento abre a
**janela de verdade do jogo** no runner Windows (`windows-latest`), com o **loop normal do jogo** (alvo de 60 quadros
por segundo, o mesmo da versão comercial), deixa o bot lutar na sala e cronometra **cada quadro** pelo próprio loop
(`GameLoop.FrameObserver`, desligado no jogo normal). Descarta os 3 primeiros segundos e mede 30 s em quatro cenas:
andar 8 (sala comum das Cavernas), arena do Cavaleiro (10), andar 23 (sala comum da Fundição) e arena do Axioma (30).
O resultado vai para o artefato **DungeonZero-fps-windows** (`fps-windows.txt`).

Execução 51701789596 (Windows Server 2025, Java 21.0.13, 4 núcleos, **tela do runner 1024×768**):

| Cena | FPS obtido | Intervalo mediana / p99 / pior (ms) | Trabalho por quadro mediana / p95 / p99 / pior (ms) | Quadros > 33,4 ms |
|---|---|---|---|---|
| Andar 8, sala comum (5 inimigos) | 60,0 | 16,67 / 16,67 / 16,82 | 6,69 / 8,17 / 10,95 / 12,82 | 0,00% |
| Arena do Cavaleiro (10) | 59,8 | 16,67 / 16,69 / 53,03 | 9,25 / 11,60 / 15,12 / 53,03 | 0,11% |
| Andar 23, sala comum (5 inimigos) | 59,8 | 16,67 / 16,69 / 106,14 | 8,72 / 10,11 / 14,40 / 106,13 | 0,11% |
| Arena do Axioma (30) | 59,9 | 16,67 / 16,73 / 35,05 | 9,61 / 11,86 / 15,53 / 35,05 | 0,06% |

Nessa máquina e nessa resolução o jogo ficou em ~60 quadros por segundo nas quatro cenas; picos raros de até 106 ms.

Limites desta medição: é a máquina virtual do GitHub (sem placa de vídeo dedicada, tela do runner), não o computador
de um jogador; vale como piso de referência e para comparar versões. A verificação numa máquina real continua no
roteiro (`docs/PLAYTEST-1.4.3.md`, item K1, com a mesma ferramenta).

### Linux (contêiner, só referência)

Mesmo ambiente das versões anteriores (2 vCPUs, OpenJDK 21, Xvfb, renderização por software). **Não vale como
medição de Windows.**

`Bench142` (300 quadros de `GamePanel.renderFrame` em 1920×1080 depois de 120 de aquecimento, perfil "raridade
elevada", semente 1001), **1.4.2 e 1.4.3 rodados em sequência no mesmo contêiner, duas rodadas cada**
(mediana / p95 em ms):

| Cena | 1.4.2 rodada 1 | 1.4.3 rodada 1 | 1.4.2 rodada 2 | 1.4.3 rodada 2 |
|---|---|---|---|---|
| Andar 8, sala comum (5 inimigos) | 9,29 / 14,59 | 9,62 / 15,88 | 15,94 / 17,19 | 10,00 / 15,25 |
| Andar 23, sala comum (5–6) | 15,01 / 17,52 | 11,50 / 17,75 | 12,17 / 16,18 | 15,10 / 17,40 |
| Arena do Cavaleiro (10) | 15,36 / 18,72 | 15,88 / 19,90 | 10,55 / 19,33 | 11,06 / 18,06 |
| Arena do Axioma (30) | 12,16 / 23,12 | 11,31 / 19,41 | 11,20 / 20,80 | 11,96 / 18,18 |

A variação entre rodadas da **mesma** versão (até 6 ms na mediana) é maior que a diferença entre as versões: não há
regressão mensurável no desenho com as folhas novas, as arenas e as luzes. Custos novos por quadro: até 12 luzes de
projéteis inimigos (raio 26 px), rastro curto dos projéteis inimigos, contorno escuro das áreas de perigo, marcador de
vulnerabilidade; as estruturas e o tom das arenas são pintados **uma vez** na imagem da sala.

Janela real no Xvfb (`DevDiagnostics --andar=10 --chefe --medir-fps=10`, tela cheia 1920×1080 por software):
27,4 quadros por segundo, intervalo mediano 36 ms — o custo dominante aqui é copiar a imagem de 1920×1080 para a tela
virtual sem aceleração; serve só para provar que a ferramenta funciona, não como número de desempenho.

### Memória
A maior folha nova é a do Axioma (3312×5328, ~70 MB decodificada só durante o carregamento; os quadros são recortados
e a folha inteira é descartada, como desde a 1.4.1).

## 1.4.2 — Polimento Final e Playtest

**A medição completa da 1.4.1 (30 andares, duas configurações de heap) não foi refeita nesta versão.** O que mudou no
custo de desenho e uma conferência rápida no mesmo ambiente (contêiner Linux, 2 vCPUs, OpenJDK 21, Xvfb, renderização
por software). **O Windows não foi medido**; nada aqui permite dizer que o jogo mantém 60 FPS no Windows.

| Mudança | Custo |
|---|---|
| Contorno de leitura dos inimigos | 4 `drawImage` pequenos por inimigo comum (a silhueta é gerada uma vez por quadro de animação e cor e reaproveitada, a mesma cache dos elites) |
| Círculo e bordas da arena | pintados **uma vez** na imagem da sala ao entrar (nenhum custo por quadro) |
| Aura dos chefes 10/20/30 | 2 elipses por quadro |
| Piscar translúcido do herói | troca de `Composite` só nos quadros do piscar |
| Keeper ampliado | folha com 4x os pixels (640×960 → 1280×1920); recortada ao carregar como as demais |

Conferência (`Bench142`, ferramenta de desenvolvimento; 300 quadros de `GamePanel.renderFrame` em 1920×1080 depois
de 120 de aquecimento, perfil "raridade elevada", semente 1001):

| Cena | Inimigos | Mediana (ms) | p95 (ms) | p99 (ms) |
|---|---|---|---|---|
| Andar 8, sala de combate | 5 | 8,75 | 9,38 | 13,78 |
| Andar 23, sala de combate | 6 | 9,49 | 15,48 | 16,27 |
| Andar 10, arena do Cavaleiro | 1 | 9,53 | 11,76 | 12,31 |
| Andar 30, arena do Axioma | 1 | 10,76 | 11,57 | 12,96 |

São números de referência de uma única rodada, sem a lógica do jogo no cronômetro, e não substituem a medição no
Windows prevista no roteiro de playtest (`docs/PLAYTEST-1.4.2.md`, item K).

## 1.4.1 — Identidade e Acabamento

**Medido, não estimado** — mesmo método e mesmo ambiente da 1.4 (bot "raridade elevada" com reação de 90% nos 30
andares; em cada andar medido, cada quadro é desenhado com `GamePanel.renderFrame` e cronometrado com a lógica;
contêiner Linux x86-64, 2 vCPUs, OpenJDK 21, renderização por software numa tela virtual Xvfb, `-Xlog:gc`). **O
Windows não foi medido, nem FPS numa janela real**: nada aqui permite dizer que o jogo mantém 60 FPS no Windows.

### O que mudou no custo

1. **Folhas de animação recortadas ao carregar** (`AssetManager.animationSprite`): cada quadro guarda só os pixels
   ocupados e o deslocamento dentro da célula, em vez da folha inteira. Folhas de inimigos e chefes na memória:
   **111 MB → 39 MB**. Cópia pixel a pixel (sem conversão), conferida pelo teste EA05 contra a folha original.
2. **Pico novo no andar 30, achado e corrigido.** A primeira medição da 1.4.1 (B, semente 1003) teve **16 quadros
   acima de 33 ms no Axioma (máx. 77,6 ms)**. O cronômetro por etapa do desenho (`WorldRenderer.render`) apontou a
   iluminação: na Fundição os perigos acendem luz (o mesmo código das Cavernas), e (a) a **onda de choque** acendia
   um disco de luz de raio 1,5 × o anel — até ~300 px, recortado pixel a pixel na máscara: 11–19 ms por quadro só
   nisso, justo na troca de fase; (b) a **varredura da Recalibração** (nova na 1.4.1) somava ~190 luzes. Correção:
   a onda (um anel já desenhado claro) e a varredura não acendem luz; a luz de um perigo tem raio máximo de 96 px e
   no máximo 24 por quadro; a varredura é desenhada como trechos contínuos por coluna. Na cena fixa do Axioma
   (semente 171, 4 200 quadros): quadros acima de 25 ms **22–23 → 4–11**, máximo **52,1 → 33,9–41,9 ms**; os que
   sobraram coincidem com pausas "Young" do coletor ou com picos da lógica (16 ms), não com o desenho.
3. **Heap inicial revisto: `-Xms768m` → `-Xms256m`** na versão empacotada (`scripts/package-windows.bat`), mantendo
   `-XX:MaxGCPauseMillis=8`. Motivo e medição abaixo.

### Custo por quadro — 1.4.1 (depois da correção), duas configurações

**B** = `-XX:MaxGCPauseMillis=8 -Xms768m` (a da 1.4); **C** = `-XX:MaxGCPauseMillis=8 -Xms256m` (a nova). Sementes
1003 e 1005, andares 2, 8, 15, 22, 25, 28 e 30, uma rodada por configuração e semente. Valores em ms.

| Andar | Semente | Quadros | B: média / p95 / p99 / máx. | C: média / p95 / p99 / máx. |
|---|---|---|---|---|
| 2 | 1003 | 362 | 6,99 / 10,59 / 11,84 / 21,8 | 6,30 / 7,45 / 14,59 / 18,1 |
| 8 | 1003 | 2 278 | 6,71 / 10,30 / 11,26 / 28,4 | 6,01 / 9,24 / 10,20 / 20,4 |
| 15 | 1003 | 3 682 | 6,94 / 8,58 / 11,47 / 25,2 | 6,92 / 8,86 / 13,26 / 29,6 |
| 22 | 1003 | 9 888 | 6,58 / 10,11 / 11,35 / 30,9 | 6,40 / 9,21 / 11,62 / 20,8 |
| 25 (Varkos) | 1003 | 6 285 | 7,66 / 11,62 / 12,73 / 25,3 | 7,03 / 10,44 / 12,21 / 20,9 |
| 28 | 1003 | 4 834 | 6,60 / 9,84 / 11,66 / 23,5 | 6,94 / 10,59 / 11,77 / 18,3 |
| 30 (Axioma) | 1003 | 8 899 | 7,09 / 10,93 / 13,58 / 28,7 | 7,59 / 11,88 / 14,29 / 25,4 |
| 2 | 1005 | 552 | 7,08 / 10,43 / 12,19 / 28,7 | 8,65 / 11,29 / 13,45 / 25,7 |
| 8 | 1005 | 3 420 | 6,54 / 9,89 / 10,66 / 26,2 | 6,68 / 9,94 / 11,54 / 19,3 |
| 15 | 1005 | 6 597 | 7,33 / 11,26 / 13,50 / 27,3 | 9,26 / 13,87 / 17,12 / **33,2** |
| 22 | 1005 | 7 593 | 6,73 / 10,06 / 11,77 / 23,8 | 7,89 / 11,24 / 12,42 / 24,8 |
| 25 (Varkos) | 1005 | 6 847 | 6,71 / 9,74 / 11,42 / 25,6 | 6,61 / 8,71 / 11,46 / 19,8 |
| 28 | 1005 | 4 847 | 6,86 / 11,13 / 11,96 / 22,8 | 6,29 / 7,29 / 10,37 / 19,5 |
| 30 (Axioma) | 1005 | 7 801 | 6,92 / 10,85 / 13,53 / 28,9 | 6,42 / 7,83 / 11,97 / 27,1 |

Quadros acima de 33 ms em cerca de 83 mil por configuração: **B 0, C 1** (33,2 ms). Antes da correção da luz, B
tinha 16 só no andar 30 da semente 1003.

**As médias deste ambiente estão mais altas que as da 1.4 (4–5 ms) também com o JAR da 1.4.** Na mesma cena fixa
(`FrameBench`, mesmo contêiner, mesmo dia), o JAR da 1.4.0 e o código da 1.4.1 deram médias de 6,3–7,8 e 6,4–8,2 ms:
a diferença para as tabelas da 1.4 é da máquina naquele dia, não regressão do jogo. Por isso a comparação válida é
dentro da mesma tabela (B x C, antes x depois da correção).

### Coletor de lixo e memória (registro `-Xlog:gc`)

| | B 1003 | B 1005 | C 1003 | C 1005 |
|---|---|---|---|---|
| Heap reservada/comprometida (máx.) | 770 MB | 770 MB | 409 MB | 524 MB |
| Heap ocupada (pico relatado pelo bot) | 453 MB | 599 MB | 314 MB | 257 MB |
| Depois da coleta no fim | 175 MB | 176 MB | 173 MB | 175 MB |
| Pausas "Young" | 244 | 240 | 471 | 374 |
| Duração média da "Young" | 7,4 ms | 7,1 ms | 4,6 ms | 5,1 ms |
| Ciclos de marcação (com "Remark") | 0 | 0 | 2 | 3 |
| Pausas acima de 15 ms durante o jogo | 1 | 0 | 0 | 0 |

(A pausa "Full" de 68–83 ms de cada rodada é o `System.gc()` que a ferramenta chama **depois** do andar 30 para medir
a memória final; não acontece no jogo.)

**Decisão sobre o heap inicial.** Na 1.4, `-Xms768m` existia porque a memória ocupada (~420–500 MB, com as folhas
inteiras) ficava acima do limiar de marcação do G1 e ele emendava dezenas de ciclos. Com as folhas recortadas, a
memória viva depois da coleta é ~175 MB nas quatro rodadas; com heap inicial de 256 MB os ciclos de marcação caíram
para 2–3 por partida (Remark de até 14,9 ms), as pausas "Young" ficaram mais curtas (4,6–5,1 ms em média, contra
7,1–7,4) e o processo deixa de reservar 768 MB logo ao abrir (máximo de 409–524 MB nestas partidas). Como o custo
por quadro ficou equivalente (1 quadro de 33,2 ms em C contra 0 em B, uma rodada cada — diferença dentro do ruído),
a versão empacotada passa a usar `-Xms256m`. Em computadores com pouca memória isso evita ocupar 768 MB sem
necessidade; o limite máximo continua o padrão da JVM (1/4 da memória do computador). **Não medido em Windows nem
num computador modesto real.**

### O quadro residual de 47,4 ms da 1.4

Era uma única pausa "Young" de 37,9 ms (B, semente 1005, andar 25). Nas quatro rodadas da 1.4.1, nenhuma pausa do
coletor durante o jogo passou de 15 ms, e o andar 25 da semente 1005 ficou em 25,6 ms (B) e 19,8 ms (C). Com uma
rodada por configuração não dá para provar que não volta; o que mudou e explica a melhora é a memória viva menor (as
folhas recortadas), que deixa cada coleta com menos objetos para copiar.

### Outros pontos avaliados

- **Carregamento de sprites:** o recorte acontece uma vez, ao carregar cada folha; o herói Modelo D é um atlas de
  47 quadros (128 × 80) e as armas na mão são geradas sob demanda com cache de 6 armas (`HeroAtlas`).
- **Sessão longa:** cada rodada joga os 30 andares seguidos (cerca de 5 min de relógio neste ambiente, com o jogo
  acelerado pelo bot); a memória viva depois da coleta final ficou em 173–176 MB nas quatro rodadas — sem sinal de
  vazamento ao longo da campanha. Não houve teste de horas seguidas numa janela real.
- **Tempo de inicialização:** teste de fumaça do JAR (abre, roda 5 s, fecha, numa tela virtual), duas vezes cada:
  1.4.1 8,4–8,6 s; JAR da 1.4.0 7,8–8,0 s — cerca de 0,5 s a mais para abrir, provavelmente o recorte dos quadros
  ao carregar (não isolado). Com `-Xms768m` e com `-Xms256m` o teste passou (8,3–9,2 s).
- Threads: nenhuma nova; nada por inimigo, partícula, animação, poção ou efeito (mesma regra da 1.3/1.4).

---

# Desempenho — 1.4.0 (Refinamento do Abismo)

**Medido, não estimado.** Mesmo método da 1.3: bot "raridade elevada" (reação 90%) jogando os 30 andares; em cada
andar medido, todo quadro é desenhado com `GamePanel.renderFrame` e cronometrado junto com a lógica; o início do
andar é descartado. Contêiner Linux x86-64, 2 vCPUs, OpenJDK 21, renderização por software numa tela virtual
(Xvfb), registro do coletor de lixo ligado (`-Xlog:gc`). **O Windows não foi medido, nem FPS numa janela real** —
nada aqui permite dizer que o jogo mantém 60 FPS no Windows.

Sementes 1003 e 1005 (as da 1.3), andares 2, 8, 15, 22, 25, 28 e 30. Três configurações, uma rodada cada:

- **1.4 inicial** — código da 1.4 antes da correção abaixo, `-XX:MaxGCPauseMillis=8` (opção da 1.3);
- **A** — com a correção da imagem da sala, mesma opção;
- **B** — A + `-Xms768m` (heap inicial maior), **a configuração final** da versão empacotada.

### Custo por quadro (update + desenho)

| Andar | Semente | Quadros | 1.4 inicial: média / p95 / p99 / máx. | A: média / p95 / p99 / máx. | B (final): média / p95 / p99 / máx. |
|---|---|---|---|---|---|
| 2 | 1003 | 739 | 5,03 / 6,98 / 7,54 / 13,6 | 3,99 / 4,34 / 4,98 / 11,1 | 4,09 / 4,67 / 6,94 / 10,4 |
| 8 | 1003 | 1 886 | 4,69 / 6,90 / 10,26 / **42,5** | 4,21 / 4,69 / 8,16 / **34,4** | 4,20 / 5,47 / 6,95 / 18,6 |
| 15 | 1003 | 5 806 | 5,46 / 8,32 / 9,85 / 30,8 | 4,91 / 5,96 / 8,70 / 24,7 | 4,75 / 5,56 / 6,70 / 20,2 |
| 22 | 1003 | 6 100 | 5,57 / 8,34 / 10,59 / **54,7** (5 > 33 ms) | 4,66 / 4,93 / 7,39 / 25,2 | 4,67 / 5,05 / 7,66 / 23,4 |
| 25 (Varkos) | 1003 | 4 439 | 5,72 / 8,91 / 12,33 / 30,7 | 4,70 / 5,08 / 6,24 / 23,6 | 4,72 / 5,13 / 6,53 / 28,1 |
| 28 | 1003 | 6 191 | 4,94 / 7,30 / 8,99 / 29,8 | 4,45 / 5,24 / 5,99 / 23,3 | 4,49 / 5,34 / 6,96 / 25,2 |
| 30 (Axioma) | 1003 | 9 266 | 5,53 / 8,28 / 13,13 / 25,5 | 5,04 / 6,41 / 11,83 / 25,1 | 5,04 / 6,53 / 12,19 / 25,4 |
| 2 | 1005 | 801 | 4,30 / 6,45 / 8,53 / **34,1** | 4,11 / 5,98 / 6,63 / 14,5 | 3,90 / 4,32 / 5,48 / 13,6 |
| 8 | 1005 | 2 494 | 4,52 / 6,96 / 8,78 / 20,0 | 4,16 / 6,07 / 8,31 / 20,5 | 4,03 / 4,45 / 5,23 / 18,3 |
| 15 | 1005 | 6 074 | 5,05 / 7,97 / 11,54 / 22,1 | 4,75 / 5,90 / 8,25 / **36,0** (2) | 4,63 / 5,48 / 6,75 / 17,0 |
| 22 | 1005 | 7 825 | 4,85 / 7,74 / 9,87 / 24,8 | 4,35 / 4,92 / 5,98 / **45,0** | 4,49 / 5,18 / 7,61 / 17,8 |
| 25 (Varkos) | 1005 | 6 944 | 4,85 / 6,28 / 8,47 / 26,7 | 4,54 / 5,14 / 5,89 / 26,6 | 4,74 / 5,37 / 8,15 / **47,4** |
| 28 | 1005 | 4 577 | 4,23 / 5,08 / 6,76 / 23,3 | 4,02 / 4,59 / 4,95 / 23,2 | 4,21 / 4,86 / 6,62 / 18,4 |
| 30 (Axioma) | 1005 | 6 710 | 5,20 / 7,32 / 13,51 / 25,6 | 4,92 / 6,30 / 11,99 / 24,9 | 5,08 / 6,64 / 12,74 / 31,7 |

Valores em ms. Quadros acima de 33 ms: 1.4 inicial **7**, A **4**, B **1** (em cerca de 70 mil quadros medidos por
configuração). Memória (B): pico de 368–463 MB, 284–298 MB depois da coleta no fim.

### O pico de 51,8 ms no Axioma (1.3) — investigação

1. **Não se repetiu.** Na 1.4, com a mesma semente (1005), o mesmo andar e a mesma opção, o máximo no Axioma foi
   25,6 ms (24,9 em A; 31,7 em B). O registro do coletor daquela rodada da 1.3 não foi guardado, então a causa exata
   daquele quadro não pode ser provada; o que segue explica todos os picos medidos na 1.4.
2. **Todo quadro acima de 33 ms com horário registrado coincidiu com uma pausa do coletor** (11 de 11, cruzando o
   tempo do quadro com o `-Xlog:gc`; o 12º, no começo do andar 2, saiu antes do registro de horário): uma pausa "Young" de 17–38 ms, ou uma "Young" seguida de "Remark" no mesmo quadro.
3. **Duas causas no código e na memória**, achadas com o Java Flight Recorder (alocações fora da TLAB acima de 512
   KB) e o registro do coletor:
   - a cada porta, o jogo criava uma **imagem nova da sala** (960 × 640, 2,3 MB). Para o G1 isso é um objeto
     "humongous", e com a memória antiga já alta ele dispara uma coleta "Concurrent Start (G1 Humongous
     Allocation)" — o quadro de 54,7 ms do andar 22 foi exatamente isso (pausa de 24,7 ms na troca de sala). Nas
     sementes 1003 e 1005 eram 8 e 6 coletas desse tipo durante o jogo; **depois da correção, nenhuma** (só as do
     carregamento, nos dois primeiros segundos);
   - as **folhas de animação ficam inteiras na memória** (Axioma 34 MB, Varkos 16,5 MB, telas de título em alta
     resolução 28 MB…; cerca de 190 MB de objetos grandes), o que deixa a memória ocupada acima do limiar de marcação
     do G1 numa heap de ~420–500 MB: ele emendava **dezenas de ciclos de marcação** (28–70 por partida), cada um com uma pausa "Remark" de
     4–13 ms que às vezes caía no mesmo quadro de uma "Young".
4. **Correções:** `WorldRenderer.buildRoomImage` reaproveita a imagem da sala anterior (mesmo tamanho); a versão
   empacotada passa a usar `-Xms768m` junto com `-XX:MaxGCPauseMillis=8` (`scripts/package-windows.bat`). Com a
   heap inicial maior, os ciclos de marcação caíram de 12–50 (A) para 0–1 por partida e as pausas acima de 15 ms de
   5 para 3 por rodada.
5. **O que sobrou:** um quadro de 47,4 ms em B (semente 1005, andar 25), causado por uma única pausa "Young" de
   37,9 ms que a meta de 8 ms não segurou. Com uma rodada por configuração, a diferença entre A e B (4 → 1 quadro
   acima de 33 ms) é indicativa, não prova. Reduzir as folhas de animação (recortar o vazio das células) diminuiria
   a memória ocupada de vez; fica para uma próxima versão, porque mexe nas âncoras de todos os inimigos.

### Outros números

- Andar 30 (Axioma): p99 de 12–13 ms nas três configurações — é a luta mais cheia de efeitos, não pausa do coletor.
- Síntese de música em 44,1 kHz estéreo: 1,1–2,2% do tempo real por trilha (`MusicPreview`; na 1.3, mono a 22 kHz,
  0,4–0,8%). Efeitos: sintetizados uma vez na abertura, mixados por uma única thread (12 vozes, prioridade,
  limitador).
- Threads: nenhuma por inimigo, partícula, animação, poção ou efeito; o controle é lido no laço do jogo (a cada
  quadro) e procurado de novo a cada 2 s quando desconectado.

Dados brutos: tabelas e registros do coletor gerados por `PerfCaverns` (ferramenta de medição; não faz parte da
suíte), sementes e opções acima.

---

# Desempenho — 1.3.0 (Domínio das Ressonâncias)

**Medido, não estimado.** Mesmo método da 1.2 (bot com perfil "raridade elevada", reação 90%, cada quadro desenhado
com `GamePanel.renderFrame` e cronometrado junto com a lógica; início do andar descartado). Contêiner Linux x86-64,
2 vCPUs, OpenJDK 21, renderização por software sem janela. **O Windows não foi medido, nem FPS numa janela real.**
A máquina desta medição é mais rápida que a da 1.2 (médias ~4 ms aqui contra ~7–8 ms lá): compare as linhas desta
tabela entre si, não com as da 1.2.

### O que causava os picos

Com o registro do coletor de lixo (`-Xlog:gc`) ligado durante a medição, **11 dos 12 quadros acima de 33 ms
coincidiram com pausas "Young" do G1 (17–39 ms)**. Os picos de até 86 ms da 1.2 eram, portanto, coleta de lixo,
não a lógica nem o desenho.

### O que foi feito

1. **Menos lixo por quadro** (medido com o Java Flight Recorder): painéis do HUD desenhados uma vez por tamanho e
   reaproveitados (o preenchimento translúcido alocava buffers a cada quadro), sombras das entidades em cache,
   `Biome.of` sem copiar o array de biomas, navegação e áreas sem iteradores por tile, efeitos de arma sem percorrer
   mapas vazios. Pausas "Young" na mesma partida: 66 → 60.
2. **Meta de pausa do G1** (`-XX:MaxGCPauseMillis=8`) nas opções da JVM empacotada (`scripts/package-windows.bat`;
   o instalador usa a mesma imagem). Quem roda o JAR pode usar `java -XX:MaxGCPauseMillis=8 -jar DungeonZero.jar`.
   O ZGC também foi medido e ficou pior (pico de 90 ms e heap muito maior).

### Custo por quadro (update + desenho)

Semente 1003, padrão do G1 × meta de 8 ms:

| Andar | Quadros | Média | p95 | p99 | Máximo | Quadros > 33 ms |
|---|---|---|---|---|---|---|
| 22 — padrão | 4 640 | 4,36 ms | 4,67 | 5,35 | 55,6 ms | 2 |
| 22 — meta 8 ms | 4 640 | 4,54 ms | 4,93 | 6,54 | 17,6 ms | 0 |
| 25 (Varkos) — padrão | 4 002 | 4,81 ms | 8,56 | 9,95 | 37,0 ms | 1 |
| 25 (Varkos) — meta 8 ms | 4 002 | 4,37 ms | 4,90 | 6,17 | 17,4 ms | 0 |
| 28 — padrão | 7 022 | 4,83 ms | 8,28 | 8,68 | 54,0 ms | 4 |
| 28 — meta 8 ms | 7 022 | 4,27 ms | 4,98 | 5,65 | 17,3 ms | 0 |
| 30 (Axioma) — padrão | 7 431 | 4,68 ms | 5,97 | 7,10 | 36,4 ms | 3 |
| 30 (Axioma) — meta 8 ms | 7 431 | 4,65 ms | 5,94 | 8,74 | 21,8 ms | 0 |

Semente 1005:

| Andar | Padrão: máximo / > 33 ms | Meta 8 ms: máximo / > 33 ms |
|---|---|---|
| 22 | 41,5 ms / 3 | 24,4 ms / 0 |
| 25 (Varkos) | 40,5 ms / 1 | 20,5 ms / 0 |
| 28 | 26,5 ms / 0 | 17,1 ms / 0 |
| 30 (Axioma) | 48,0 ms / 2 | 51,8 ms / 1 |

**Leitura:** com a meta de pausa, 15 de 16 medições ficaram sem nenhum quadro acima de 33 ms e com máximo entre 17 e
24 ms; **sobrou um pico de 51,8 ms no Axioma** (semente 1005). As médias ficam em 4–5 ms (a 1.3 não ficou mais
cara que a 1.2 apesar das armas, poses e sons novos). Memória: pico de 316–441 MB, 259–277 MB depois da coleta no
fim da partida.

### Outros números

- Síntese da música: 0,4–0,8% do tempo real por trilha (`MusicPreview`).
- Sons de combate: sintetizados uma vez na abertura; tocados por uma única thread de áudio, com no máximo 6 vozes e
  55 ms entre repetições do mesmo som (abrir uma linha de áudio fica fora do laço do jogo).
- Captura do salvamento automático: < 40 ms (teste CP); a gravação em disco é assíncrona.

---

# Desempenho — 1.2.0 (Fundição das Frequências)

**Medido, não estimado.** Ambiente: contêiner Linux x86-64, 2 vCPUs, OpenJDK 21, renderização por software numa
imagem fora da tela (sem janela). **O Windows não foi medido**, nem FPS numa janela real: os números dizem quanto
dos 16,7 ms de um quadro a 60 FPS o jogo usa aqui, **não garantem 60 FPS**.

**Método:** `BalanceBot` (perfil "raridade elevada", reação de 90%) joga a campanha inteira; nos andares indicados
cada quadro é desenhado (`GamePanel.renderFrame`) e cronometrado junto com a lógica (`update` + bot; o bot não
existe no jogo real). Início de cada andar descartado (aquecimento). Um processo por vez.

### Problemas que a medição encontrou (e foram corrigidos)

1. **Falta de memória** com `-Xmx512m` na luta do Axioma: o cache de luz guardava uma imagem nova a cada quadro para
   ondas de choque que crescem (raio em passos de 2 px, até 512 imagens grandes). Agora o cache tem teto de 24 MB
   e raios em passos de 8 px acima de 64 px (teste LC01).
2. **A camada de luz era ~75% do custo de desenhar a sala** (medido por etapa: 6,3–6,9 ms de 8,3–8,5 ms). Os
   "furos" de luz passavam pela composição genérica do Java2D (`DstOut`). Agora o alfa da escuridão é calculado
   direto nos pixels; o resultado é o mesmo (LC02: ≥ 95% dos pixels a ±1/255, máximo 8/255). Custo da luz na sala de
   entrada: 6,3 → 4,4 ms (andar 14) e 6,9 → 4,7 ms (andar 28).

### Custo por quadro depois das correções

Semente 1003 (o bot morreu no 30):

| Andar | Quadros | Média | p95 | p99 | Máximo | Inimigos vivos (máx.) |
|---|---|---|---|---|---|---|
| 9 (Cavernas) | 2 888 | 6,77 ms | 8,73 | 9,61 | 55,3 ms | 6 |
| 14 (Cavernas) | 3 045 | 6,71 ms | 8,71 | 9,63 | 68,1 ms | 5 |
| 22 | 3 974 | 7,66 ms | 10,51 | 11,93 | 54,8 ms | 10 |
| 25 (Varkos) | 4 549 | 7,32 ms | 9,93 | 10,90 | 52,6 ms | 11 |
| 28 | 7 958 | 7,28 ms | 10,33 | 12,08 | 64,1 ms | 14 |
| 30 (Axioma) | 10 261 | 8,03 ms | 11,18 | 15,00 | 86,2 ms | 9 |

Semente 1005 (vitória):

| Andar | Quadros | Média | p95 | p99 | Máximo | Inimigos vivos (máx.) |
|---|---|---|---|---|---|---|
| 22 | 4 002 | 7,16 ms | 10,35 | 11,64 | 65,6 ms | 10 |
| 25 (Varkos) | 5 544 | 8,72 ms | 10,90 | 12,27 | 75,8 ms | 7 |
| 28 | 17 831 | 8,15 ms | 11,17 | 12,95 | 84,4 ms | 9 |
| 30 (Axioma) | 10 286 | 8,78 ms | 12,39 | 16,12 | 85,6 ms | 11 |

Antes das correções (semente 1003, mesmo ambiente): andar 22 média 12,37 ms / p99 21,08; andar 30 média 13,72 ms /
p99 37,27 ms.

**Leitura:** a Fundição custa ~1 ms a mais por quadro que as Cavernas (mais inimigos e luzes). No Axioma, 99% dos
quadros ficam abaixo de 15–16 ms; há picos isolados de 50–86 ms (menos de 1% dos quadros: coleta de lixo, JIT ou o
contêiner; causa não isolada).

### Memória

- Imagens carregadas na abertura: ~168 MB de heap (medido; a 1.1.0 tinha 64 MB de PNGs decodificados, a 1.2.0 tem
  136 MB — as folhas de animação de Varkos e Axioma somam 51 MB).
- Durante as partidas acima (heap padrão): pico de 463–485 MB ocupados antes da coleta; 278–285 MB depois da coleta
  no fim. O jogo não define `-Xmx`; a JVM usa por padrão 1/4 da memória do computador.
- Com `-Xmx512m`, depois da correção do cache, o bot chegou ao andar 30 sem falta de memória, mas com o heap no
  limite (pico de 511 MB) e quadros mais lentos; computadores com 2 GB de RAM ou menos não foram testados.

### Outros números

- Síntese da música: 0,5–1% do tempo real (teste MU08), numa única thread de áudio.
- Teste de fumaça do JAR numa tela virtual (Xvfb, 1920×1080): `SMOKE TEST: OK`, laço a 60 FPS no menu (437 quadros).

---

# Relatório de desempenho — IA adaptativa (0.4.0), Santuário (0.6.0/0.6.1) e Cavernas (1.0.0)

Os números abaixo foram **medidos**, não estimados.

**Ambiente:**
- contêiner Linux x86-64 com 2 vCPUs e OpenJDK 21.0.13, compilação `--release 17`;
- tela virtual **Xvfb** (renderização por software, sem GPU).

O Windows **não foi medido** neste ambiente. O workflow do GitHub Actions roda o mesmo `AIBenchmark` no Windows e
publica o resultado no artefato `DungeonZero-ai-benchmark`. Essa execução ainda **não aconteceu**: depende de
enviar o projeto ao GitHub.

## 1. Quadros por segundo no jogo completo (janela real, teclado real via `java.awt.Robot`)

O `GameLoop` mira 60 FPS (limitado). O FPS foi lido do próprio laço a cada ~0,2 s, ignorando o aquecimento inicial.

| Cenário (20 s cada) | FPS médio | FPS mín. | IA: média por quadro | IA: pior quadro |
|---|---|---|---|---|
| Andar 1, sala com 3 inimigos, jogador atacando e esquivando | 60,0 | 59–60 | 0,09–0,29 ms | 13–27 ms (picos isolados, ver §3) |
| Andar 4, sala com 4 inimigos, combate contínuo | 60,0 | 60 | 0,08 ms | 9,0 ms |
| Andar 5, Dungeon Keeper (golpe em área, rajada, investida) | 60,0 | 60 | 0,04 ms | 9,0 ms |

Com o diagnóstico F3 aberto, o custo da IA aparece ao vivo (último quadro, média móvel e máximo).

## 2. Estresse da IA isolada (sem renderização)

- Mesmos sistemas do jogo (IA + combate real), 5º andar (adaptação máxima), 90 s simulados a 60 Hz.
- Os primeiros 10 s foram descartados (aquecimento da JVM).
- O jogador simulado se move, ataca a cada 0,5 s e esquiva a cada ~1,2 s.
- A medição termina quando o jogador morre, por isso alguns cenários têm menos quadros.

| Cenário | Quadros medidos | Média | p50 | p95 | p99 | Máximo | Buscas A* (total) |
|---|---|---|---|---|---|---|---|
| 3 inimigos | 4 800 | 0,015 ms | 0,006 | 0,052 | 0,125 | 3,9 ms | 1 |
| 6 inimigos | 3 058 | 0,028 ms | 0,007 | 0,053 | 0,556 | 3,4 ms | 37 |
| 10 inimigos | 1 763 | 0,032 ms | 0,015 | 0,069 | 0,277 | 1,9 ms | 8 |
| 16 inimigos | 1 317 | 0,036 ms | 0,023 | 0,077 | 0,277 | 1,0 ms | 33 |
| Dungeon Keeper | 1 639 | 0,006 ms | 0,002 | 0,006 | 0,044 | 1,2 ms | 0 |

(Uma execução anterior, no mesmo ambiente, deu valores na mesma faixa: média de 0,02–0,035 ms e máximo de até 5,6 ms.)

O orçamento de um quadro a 60 FPS é 16,7 ms. **A média fica abaixo de 0,1% desse orçamento**, mesmo com 16 inimigos
(o jogo gera no máximo 5 por sala). Poucas buscas A* acontecem porque o inimigo anda em linha reta quando tem visão
livre, e as rotas são reaproveitadas por 0,4–0,8 s (máximo de 4 buscas por quadro).

## 3. Picos isolados

Os maiores tempos de um único quadro (2–27 ms) são raros. Eles não acompanham o número de inimigos nem as buscas A*
(com 3 inimigos e 1 busca houve 3,9 ms; com 16 e 33 buscas, 1,0 ms). São compatíveis com:
- coleta de lixo da JVM;
- compilação JIT;
- disputa de CPU no contêiner de 2 vCPUs.

Mesmo com esses picos, os cenários do §1 mantiveram média de 60 FPS e mínimo de 59–60. A medição não separa
cada causa; isso fica registrado como **não verificado**.

## 4. Medidas de desempenho do projeto
- **Decisões espaçadas:** 0,2–0,5 s por inimigo, sorteado, para não sincronizar todos no mesmo quadro. Movimento e
  golpes são atualizados todo quadro, mas são baratos.
- **Rotas:**
  - linha reta quando há visão livre;
  - A* só quando necessário, reaproveitado e limitado por quadro;
  - destinos inalcançáveis não geram buscas repetidas.
- **Memórias limitadas:**
  - 24 ações na memória imediata;
  - 256 ids na deduplicação;
  - 50 tentativas por estratégia (com envelhecimento);
  - amostras do jogador a cada 0,25 s.
- **Salas inativas** não são processadas, e os cérebros da sala anterior são descartados (AI45).
- **Pausa e inventário** congelam a IA por completo (AI43, AI44).

## 5. Como reproduzir
- **No jogo:** abra o F3 em combate. A primeira linha do painel da IA mostra `ms/quadro (média, máx)`.
- **Estresse da IA (§2):** `src/test/java/dungeonzero/ai/AIBenchmark.java` (programa com `main`, fora da suíte
  JUnit). Depois de `mvn test-compile`:
  ```
  java -cp target/classes;target/test-classes dungeonzero.ai.AIBenchmark   (Windows)
  java -cp target/classes:target/test-classes dungeonzero.ai.AIBenchmark   (Linux/macOS)
  ```
- **FPS (§1):** medido com um *harness* de desenvolvimento (tela virtual + Robot), que não faz parte do projeto
  entregue. No jogo, o F3 mostra o FPS e o custo da IA ao vivo.

## 4. Santuário dos Três Mercadores (0.6.0)

Mesmo ambiente (2 vCPUs, Xvfb, sem GPU). Medido, não estimado.

**Custo por quadro (atualização + desenho 960×640), sem limite de FPS, 1.200 quadros após 200 de aquecimento:**

| Sala | Antes da otimização | Depois | Pior quadro (depois) |
|---|---|---|---|
| Santuário (44 decorações, ~16 luzes, 3 mercadores, komodo) | 22,8 ms (44 FPS possíveis) | **10,1 ms (~99 FPS possíveis)** | 18,9–41,4 ms (picos isolados) |
| Sala de combate, andar 1 | 7,0 ms | 4,2 ms | 13,8–19,5 ms |

O que mudou:
- cada gradiente de luz (raio arredondado a 2 px, intensidade e cor) é desenhado **uma vez** e guardado; depois, cada
  luz custa uma cópia de imagem (`LightingRenderer`);
- as decorações estáticas do chão e da parede são desenhadas uma única vez na imagem da sala; só as animadas são
  desenhadas a cada quadro.

**FPS real no Santuário** (GameLoop de 60 FPS em janela Swing, 10 leituras de 1 s): **média 59, mínimo 59**.

Os picos isolados de pior quadro não derrubaram o FPS medido. A causa provável (coleta de lixo ou compilação JIT) não
foi isolada. O Windows não foi medido.

### 0.6.1 — cenário derivado da imagem oficial

Mesmo ambiente e mesmo método (medido, não estimado):

| Sala | Média | Pior quadro |
|---|---|---|
| Santuário (35 decorações, incluindo o piso de 960×640, 3 mercadores, dragão) | **9,64 ms (~104 FPS possíveis)** | 15,89 ms |
| Sala de combate, andar 1 | 4,46 ms | 14,93 ms |

**FPS real no Santuário** (GameLoop de 60 FPS, 10 leituras de 1 s): **média 59, mínimo 58**.
O piso e as camadas estáticas de parede continuam sendo desenhados uma única vez na imagem da sala.

## Cavernas da Corrupção (1.0.0): custo por quadro

**O que foi medido:** o tempo de um quadro completo (lógica do bot + `GameManager.update` + `GamePanel.renderFrame`
desenhando numa imagem fora da tela), com o `BalanceBot` jogando a campanha inteira (perfil "raridade elevada",
reação de 90%, semente 1002, vitória no andar 20). Só os andares 9, 14, 19 e 20 foram desenhados e medidos. O começo
de cada andar foi descartado (aquecimento).

**O que não foi medido:** FPS numa janela real, com o `GameLoop` e o teclado; o Windows. O orçamento de um quadro
a 60 FPS é 16,7 ms; os números abaixo dizem quanto desse orçamento o jogo usa, não garantem 60 FPS.

Ambiente: o mesmo contêiner Linux (2 vCPUs, OpenJDK 21, renderização por software, Xvfb).

| Andar | Quadros medidos | Média | p95 | p99 | Máximo | Inimigos vivos (máx.) |
|---|---|---|---|---|---|---|
| 9 | 2 259 | 5,97 ms | 8,93 ms | 9,53 ms | 32,6 ms | 5 |
| 14 | 6 240 | 6,01 ms | 9,60 ms | 12,16 ms | 41,5 ms | 9 |
| 19 | 6 651 | 5,89 ms | 8,56 ms | 10,20 ms | 56,7 ms | 7 |
| 20 (Malakar) | 8 518 | 6,46 ms | 10,29 ms | 16,33 ms | 50,7 ms | 6 |

Leitura: em média o quadro usa cerca de 6 ms (36% do orçamento); 99% dos quadros ficam abaixo de 16,4 ms. Há picos
isolados de 33–57 ms (menos de 1% dos quadros; causa não isolada: coleta de lixo, compilação JIT ou o próprio
ambiente). Nesses quadros o jogo perderia 2–3 quadros. O tempo do bot está incluído e não existe no jogo real.

## Tela cheia 1920×1080 (1.0.2)

Custo de desenhar um quadro (`GamePanel.renderFrame`) e de copiá-lo para a tela, sem janela, andar 8, 600 quadros
medidos depois de 300 de aquecimento:

| Saída | Desenhar o quadro | Copiar para a tela |
|---|---|---|
| 960×640 (janela) | 5,1 ms | 0,4 ms |
| 1920×1080 | 9,1 ms | 2,2 ms |
| 2560×1440 | 11,1 ms | 3,6 ms |

Na janela real (Xvfb 1920×1080, sem placa de vídeo) o diagnóstico (F3) mostrou **60 FPS** durante o jogo. O
Windows não foi medido. Foi descartada uma versão que desenhava o mundo inteiro em 1920×1080 (17–19 ms por quadro:
a camada de luz translúcida ampliada custava 11 ms sozinha).

No menu inicial, a primeira versão redimensionava a arte em alta resolução a cada quadro e caía para 35 FPS; as
camadas passaram a ser redimensionadas uma vez e guardadas, e o teste de fumaça do JAR em 1920×1080 voltou a
60 FPS (duas execuções).
