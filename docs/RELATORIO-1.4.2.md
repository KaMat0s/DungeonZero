# Relatório de aceite — Dungeon Zero 1.4.2 "Polimento Final e Playtest"

Data: 24/12/2026. Base: 1.4.1 (`f520b8d`, enviada com autorização). **A 1.4.2 ainda não foi enviada ao GitHub**: os
executáveis da 1.4.2 (instalador, portátil e JAR do workflow) só existirão depois do envio autorizado — até lá, os
links de instalação válidos são os da 1.4.1 (seção 2).

Três níveis, separados em todo o relatório:

- **Implementado** — está no código/assets.
- **Verificado automaticamente** — teste da suíte, simulação do bot, captura renderizada (Xvfb) ou pipeline do
  Windows no GitHub Actions.
- **Validado por pessoas** — **nada nesta versão.** Nenhuma sessão de playtest foi feita; nenhum teste humano é
  citado como realizado.

## 1. Resumo por seção do pedido

| § | Pedido | Implementado | Verificado automaticamente | Validado por pessoas |
|---|---|---|---|---|
| 2 | Enviar 1.4.1, rodar o pipeline, entregar links e relatório | sim (autorizado) | **sim — pipeline real no Windows**, execução 51619014582 toda verde | — |
| 3 | Animações do herói (Modelo D) | **parcial**: golpes/especiais/bloqueio/aparo/contra-ataque/dano/recarga à esquerda sem espelho; corrida própria; piscar com a arma | HR01–HR03, `AssetManagerTest`; GIFs | não |
| 4 | Demo de 4 inimigos articulados para aprovação | demo pronta; **jogo não alterado** | GIF antes × depois | **aguarda sua aprovação** |
| 5 | Presença dos chefes, escala do Keeper | escala do Keeper; arenas gravadas; aura 10/20/30 | VS03–VS05; capturas antes × depois | não |
| 6 | Interface de combate | sim | UI01–UI05, VS01–VS02; capturas | não |
| 7 | Ambiente | **parcial**: contorno de leitura dos inimigos, bordas das arenas | VS06; capturas antes × depois | não |
| 8 | Ressonâncias 55% × 95% | investigação + ajuste com evidência | ablação, diagnóstico, 9 perfis + 14 categorias + checkpoints (20 seeds) | não |
| 9 | Avaliação de áudio no jogo | ferramenta pronta; **nenhum som alterado** | DD05 (ficha/CSV) | **não — sem escuta real** |
| 10 | Roteiro de playtest + ferramenta de diagnóstico (só dev) | sim | DD01–DD04; passo D14 no workflow (roda no próximo envio) | não |
| 11 | Testes, relatório, comparações, GIFs, entregáveis | sim (exceto executáveis 1.4.2, dependem do envio) | 753/753; cycles: nenhum | não |

## 2. Pipeline real do Windows (§2) — 1.4.1

Execução **51619014582** (`windows-latest`, JDK 21 Temurin), commit `f520b8d`. Resultado de cada passo, copiado do
registro da execução:

| Passo | Resultado no Windows |
|---|---|
| D01/D02 `mvn clean verify` | **Tests run: 731, Failures: 0, Errors: 0, Skipped: 0** |
| D03/D04 JAR inicia, carrega e fecha | `DUNGEON ZERO SMOKE TEST: OK \| loop=true fps=60 quadros=283 icones=4/4 estado=MENU java=21.0.13.1` |
| AIBenchmark (IA sem renderização) | executado; artefato DungeonZero-ai-benchmark |
| D05 runtime Java próprio | presente; **tamanho total 98,2 MB** |
| D06–D09 EXE sem Java no PATH, fora do código-fonte, caminho com espaços | código de saída 0 |
| D10 sem arquivos de desenvolvimento | "Nenhum arquivo de desenvolvimento encontrado." |
| D11 atalho na Área de Trabalho | atalho criado e o jogo abriu por ele |
| D12 fechar pela janela salva e Continuar volta (EXE real) | `salvo: andar 1 … carregado: andar 1 …` (registro `save.log`) |
| D13 instalador sem administrador, atalhos, abre, desinstala | "Instalado em C:\Users\runneradmin\AppData\Local\Programs\Dungeon Zero, aberto e desinstalado sem administrador." |

Artefatos dessa execução (expiram em 24/03/2027; baixar exige estar logado no GitHub):

- Instalador: https://github.com/KaMat0s/DungeonZero/actions/runs/51619014582/artifacts/17782222068
- Portátil: https://github.com/KaMat0s/DungeonZero/actions/runs/51619014582/artifacts/17781482823
- JAR: https://github.com/KaMat0s/DungeonZero/actions/runs/51619014582/artifacts/17782086699
- Relatórios dos testes: https://github.com/KaMat0s/DungeonZero/actions/runs/51619014582/artifacts/17782635703

Observação: "fps=60" no teste de fumaça é o alvo configurado do laço, não uma medição de FPS. Nada disto é uma sessão
de jogo por uma pessoa.

**1.4.2:** o workflow ganhou o passo **D14** (o jogo não contém a ferramenta de diagnóstico; o JAR de diagnóstico é
montado à parte, roda `--andar=10 --chefe --verificar` e a pasta `%APPDATA%\DungeonZero` não muda). Ele só roda no
próximo envio, que aguarda sua autorização. **Nenhum executável 1.4.2 foi criado ou testado ainda.** Aqui foi gerado e
testado só o JAR 1.4.2 no Linux (seção 9).

## 3. Herói Modelo D (§3)

**Implementado e verificado:**

- Vista esquerda **sem espelho** em: golpes das 14 categorias (preparação, golpes A/B, pesado, recuperação),
  especiais, bloqueio, aparo, contra-ataque, dano e recarga — 271 quadros de clipe conferidos (HR01). Os corpos vêm da
  própria vista esquerda da referência aprovada; a ombreira e o cachecol ficam do lado certo.
- **Corrida** com 16 quadros próprios (`run_<vista>_<k>`): inclinação à frente acima do joelho (até 3 px) e balanço de
  1 px, pés no lugar do andar (HR02). Derivada da caminhada aprovada, não desenhada à mão.
- Golpes para cima e para baixo: já existiam na 1.4.1 com corpos próprios; incluídos no GIF para conferência.
- **Tronco presente em todos os 63 quadros** (HR03: ≤ 30 px transparentes fechados; a falha corrigida na 1.4.1
  deixava 35–157).
- **Piscar da invulnerabilidade:** herói translúcido (35%) com a arma; antes a arma ficava sozinha no ar (visto na
  captura do andar 8, `docs/comparacao-1.4.2-combate.png`).
- Caixas de colisão e mecânica: não mudaram (nenhum valor de golpe, alcance ou janela tocado).

**Pendente:** esquiva, queda, poção e conjuração continuam espelhadas à esquerda e não ganharam quadros direcionais
novos. Pedi a folha de referência "Animações D — parte 2" para fazê-los sem alterar o design aprovado; não foram
inventados por conta própria.

Evidências: `docs/heroi-esquerda-antes-depois-1.4.2.gif` (+ `-lento.gif`, `.png`: antes = espelho da direita, como
a 1.4.1 desenhava; depois = quadros da esquerda), `docs/heroi-ataques-esquerda-cima-1.4.2.gif` (14 armas × esquerda
e cima), `docs/heroi-corrida-1.4.2.gif` (andar × correr nas 4 direções).

## 4. Inimigos — demonstração (§4)

`docs/inimigos-demo-1.4.2.gif`, `-lento.gif` e `-quadros.png`: Esqueleto Corrompido, Golem Corrompido, Vigia de Bronze
e Prensador de Ferro, antes × depois, com preparação, golpe, recuperação e morte articulados (partes giradas com
RotSprite, rastro do golpe, poeira, estilhaços). **Os assets do jogo não foram trocados**: aguarda sua aprovação
artística antes de aplicar aos demais, como o pedido exige.

## 5. Chefes (§5)

- **Escala do Keeper.** Medição (quadro de repouso): herói 50×66 px; Keeper **44×44** (menor que o herói — na
  captura do andar 5 ele ficava escondido atrás do herói); esqueleto comum 44×40; Cavaleiro 69×82; Malakar 96×121.
  A folha foi ampliada com Scale2x (`tools/art/keeper_scale142.py`) para **~88 px**: maior que o herói, abaixo dos
  chefes das Cavernas. Mesma arte, quadros, tempos e eventos; caixa de colisão **28×20 igual** (VS05).
- **Arenas:** círculo gravado no chão, runas, rachaduras (Criptas/Cavernas) ou condutos com rebites (Fundição),
  recortados aos ladrilhos de chão (não passam por cima de pilares — VS03), e bordas escurecidas. Gravuras escuras e
  de baixo contraste, abaixo dos avisos de perigo.
- **Andares 10, 20 e 30:** círculo maior e mais marcado (VS04), selo no centro e aura pulsante sob o chefe.
- Vida e dano: iguais (nenhum aumento como substituto).
- **Pendente:** animações mais elaboradas para os chefes 10/20/30 e refino de sprite do Cavaleiro, Mantenedor, Malakar
  e Axioma — dependem da aprovação do método de articulação da demo (§4).

Evidência: `docs/comparacao-1.4.2-arenas.png` (andares 5, 10, 20 e 30, antes × depois, capturas do renderizador do
jogo em tela virtual).

## 6. Interface de combate (§6)

- Troca de fase/tática dos chefes na **barra do chefe** (linha violeta, realce curto na borda); nenhuma faixa central
  durante a luta (UI01–UI03).
- Barra reorganizada: o título do Keeper ("… · BRECHA!") sobrepunha "GUARDA ABERTA", e o do Cavaleiro ("… · Postura:
  Vanguarda") passava da barra. Agora: título = nome e fase; linha própria com a tática à esquerda e a janela de
  vulnerabilidade à direita; textos longos encurtados (VS01).
- A faixa "A FUNDIÇÃO SE AJUSTA" (e o nome do andar) ainda aparecia sobre a sala de combate quando se entrava logo;
  agora desvanece quando as portas se fecham (VS02; captura do andar 23).
- Mensagens pequenas embaixo; dicas e lembretes de tecla só até o andar 3 e só com as dicas ligadas (UI04).
- Avisos de perigo: mesmo tamanho e cor. A HUD continua esmaecendo quando um aviso de ataque passa por baixo dela
  (comportamento da 1.4.1).

Evidências: `docs/comparacao-1.4.2-combate.png`, `docs/comparacao-1.4.2-arenas.png`.

## 7. Ambiente (§7)

- **Contorno de leitura** nos inimigos comuns: medido nas capturas, o corpo dos inimigos das Cavernas tem luminância
  média 25–37 e o chão 36–44 — praticamente o mesmo tom. 1 px claro a 30% de opacidade em volta da silhueta (frio nas
  Cavernas, quente na Fundição); os elites continuam com o único contorno opaco (VS06).
- Bordas escurecidas nas arenas (profundidade).
- Os 8 layouts novos ficaram iguais; o tom escuro foi mantido (nada clareado).
- **Não feito nesta versão:** iluminação ambiente, leitura dos obstáculos sólidos, variedade de decoração e leitura
  dos perigos do chão. Ficam para depois do playtest, com base no que as pessoas apontarem (§L do roteiro).

## 8. Ressonâncias (§8)

Detalhes e tabelas em `docs/BALANCEAMENTO.md` (seção 1.4.2). Resumo:

- **Estratégia do bot:** desligar só as escolhas de nível do perfil Ressonâncias (Harmonia antes de Vitalidade) levou
  de **55% a 95%**; o perfil chegava ao meio da campanha com ~38 de vida a menos. Os comportamentos de combate ficaram
  dentro do ruído.
- **Custo/disponibilidade:** vermelha ~14,7 por andar, azul ~1,1, cinza ~0,5; Véu Glacial preparado 8 vezes em 20
  partidas. Quase nenhuma habilidade expira sem uso.
- **Eficiência:** habilidades = 3,4% do dano total; dominar as ressonâncias não trazia benefício (95% = 95%, mesma
  duração de chefe).
- **Ajuste:** Ruptura 150% → 300%, Colapso 130% → 260%, Harmonia 8% → 15%. Nada enfraquecido.
- **Resultado (20 seeds):** Ressonâncias 55% → **75%**, lutas de chefe mais curtas (Mantenedor −13 s, Malakar −8 s,
  Varkos −9 s); equilibrado 95% → 95%; categorias todas dentro do ruído. Com checkpoints: recompensas desfavoráveis
  12/20 e espada inicial com forja 15/20 terminam a campanha; Ressonâncias 20/20 (15 limpas + 5 com retomada).

## 9. Testes, JAR e desempenho

- **753 testes, 753 aprovados, 0 falhas** (731 da 1.4.1 + 22 novos); `cycles.py`: nenhum ciclo. Ajustes intencionais
  em testes antigos (multiplicadores de referência explícitos, golpe à esquerda sem espelho) explicados em
  `docs/TESTES.md` — nenhum teste removido.
- **JAR 1.4.2 (Linux, Xvfb):** `DUNGEON ZERO SMOKE TEST: OK | loop=true fps=60 quadros=263 icones=4/4 estado=MENU
  java=21.0.13.1`; o JAR não contém `DevDiagnostics`, `AudioLab` nem `BalanceBot` (conferido: 0 entradas).
- **Desempenho:** medição completa não refeita; conferência rápida em Linux/Xvfb (1920×1080, desenho por quadro:
  mediana 8,8–10,8 ms, p99 12,3–16,3 ms) em `docs/DESEMPENHO.md`. **Windows não medido.**

## 10. Áudio (§9)

Ferramenta **Avaliação de áudio** (temas, 8 estados, tour de transições, 39 efeitos, ficha 1–5 dos 6 critérios,
CSV). **Nenhuma música ou efeito foi alterado** e **nada foi declarado validado**: não houve escuta real neste
ambiente. As 13 trilhas e os 39 efeitos são os mesmos da 1.4.1.

## 11. Playtest (§10)

- `docs/PLAYTEST-1.4.2.md`: instalação e primeira execução, menus, teclado, controle físico, remapeamento,
  checkpoints na derrota, fechamento inesperado e recuperação, animações e colisão, inimigos, seis chefes, desempenho
  (F3), visibilidade, som e ressonâncias; gravidades crítico/grave/moderado/cosmético e ordem de correção.
- Planilhas: `docs/playtest-1.4.2-roteiro.csv` (38 verificações) e `docs/playtest-1.4.2-problemas.csv`.
- **Ferramenta de diagnóstico** (`DungeonZero-DEV-diagnostico.jar`, artefato separado): pula para qualquer andar ou
  chefe com a progressão do bot, grava só em `%APPDATA%\DungeonZero-dev`, recusa a pasta normal (DD01) e não vai no
  jogo (D14).
- **Problemas encontrados por pessoas:** nenhum registrado — não houve sessão. Os defeitos corrigidos nesta versão
  foram achados nas capturas automáticas (texto sobreposto na barra do Keeper, título do Cavaleiro passando da barra,
  faixa central na sala de combate, arma flutuando no piscar, Keeper menor que o herói).

## 12. Entregáveis

| Item | Situação |
|---|---|
| Instalador, portátil, JAR 1.4.1 | links reais da execução 51619014582 (seção 2) |
| Instalador, portátil, JAR, JAR de diagnóstico 1.4.2 | **gerados pelo workflow depois do envio autorizado** — não existem ainda |
| Roteiro de playtest | `docs/PLAYTEST-1.4.2.md` + 2 planilhas |
| GIFs das animações revisadas | herói: `heroi-esquerda-antes-depois-1.4.2`, `heroi-ataques-esquerda-cima-1.4.2`, `heroi-corrida-1.4.2` (rápido e lento); inimigos (demo): `inimigos-demo-1.4.2` |
| Comparações antes × depois | `comparacao-1.4.2-arenas.png`, `comparacao-1.4.2-combate.png`, `heroi-esquerda-antes-depois-1.4.2.png`, `inimigos-demo-1.4.2-quadros.png` |
| Simulações | `balanceamento-1.4.2-categorias.csv`, `-classica.csv`, `-checkpoints.csv` |

## 13. Limitações reais

1. **Nenhum teste com pessoas** (instalação, controle físico, som, legibilidade, diversão): tudo pendente do roteiro.
2. Herói: esquiva, queda, poção e conjuração espelhadas à esquerda; corrida derivada da caminhada (não desenhada).
3. Inimigos: só a demonstração; o jogo usa as animações da 1.4.1 até a aprovação.
4. Chefes: sem animações novas para 10/20/30; presença reforçada só por arena, aura e escala do Keeper.
5. Ambiente: iluminação, obstáculos, decoração e perigos do chão sem mudança.
6. Som: inalterado e não validado.
7. Desempenho no Windows e FPS numa janela real: não medidos.
8. Ressonâncias: os 20 pontos que separam o perfil Ressonâncias do equilibrado vêm da estratégia de nível do bot;
   com 20 seeds, o resultado tem margem de ~15 pontos.
9. Executáveis 1.4.2: dependem do envio; nenhuma Release definitiva será publicada sem autorização.

## 14. Checklist de aceite (situação específica)

- [x] 1.4.1 enviada com autorização; pipeline Windows verde com links reais (§2).
- [x] Herói: golpes à esquerda sem espelho; corrida própria; tronco em todos os quadros; colisão intacta.
- [ ] Herói: esquiva/queda/poção/conjuração direcionais — **aguarda referência**.
- [x] Demo de 4 inimigos entregue — [ ] **aguarda aprovação**.
- [x] Keeper revisto em escala; arenas diferenciadas; ênfase 10/20/30 (arena + aura) — [ ] animações novas de chefe.
- [x] Interface de combate sem faixas centrais na luta, fase na barra do chefe, dicas ocultáveis e só no início.
- [~] Ambiente: contraste dos inimigos e profundidade das arenas; demais itens pendentes.
- [x] Ressonâncias investigadas com ablação e diagnóstico; ajuste com evidência; simulações com checkpoints.
- [x] Avaliação de áudio pronta; nenhum som mudado sem evidência.
- [x] Roteiro de playtest Windows, planilhas, gravidades e ferramenta de diagnóstico só dev.
- [x] 753/753 testes, sem remover nenhum; relatórios e comparações.
- [ ] Executáveis 1.4.2 — **dependem da sua autorização de envio**.
- [ ] Validação por pessoas — **pendente** (nenhuma feita).
