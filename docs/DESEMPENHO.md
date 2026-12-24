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
