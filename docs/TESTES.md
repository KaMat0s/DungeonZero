# Relatório de testes — Dungeon Zero 1.4.4 "Maestria, Imersão e Qualidade de Combate"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, sem tela (`java.awt.headless=true`), JNA 5.14.0 no
classpath, executor compatível com JUnit 5 (o `mvn verify` roda no workflow do GitHub Actions, no Windows, depois do
envio). Capturas, GIFs e medições de quadro foram feitos com o renderizador do jogo numa tela virtual (Xvfb). **Nenhum
teste com pessoas foi feito** — roteiro em `docs/PLAYTEST-1.4.4.md`.

**Resultado: 803 testes automatizados, 803 aprovados, 0 falhas** (os 775 da 1.4.3 continuam lá; 28
novos). Verificação de dependências entre pacotes e subpacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Herói (§1) | HQ01–HQ03 | `HeroAnim144Test` | quadros da queda nas 4 direções não encostam na borda da célula e o deitado é mais largo que 1,6× a altura; ajoelhar entre 4 e 11 px mais baixo que parado (sem achatar); frasco da poção na altura da cabeça e braço sem abrir mais de 12 px para o lado. Falha no atlas da 1.4.3 |
| Chefes (§2) | BS01–BS05 | `BossSync144Test` | os seis chefes: todo golpe corpo a corpo é resolvido com o quadro do impacto na tela (lutas de 60 s, projéteis separados); investida do Cavaleiro: preparação percorre os 6 quadros em ordem e só então avança, contato só com quadro de avanço; conjurações do Cavaleiro e do Mantenedor sobem até o pico e os cristais só brotam depois dele; quadros novos com espelho e clarão; investida para baixo de frente, para cima de costas, de lado de perfil, conferido pelo movimento real |
| Impacto (§2) | AI01–AI02 | `AnimImpact144Test` | habilidade pedida no impacto espera: o impacto e o seguimento aparecem e só depois a habilidade toca; clipe nomeado (troca de fase) também espera, e um golpe novo cancela o pedido |
| Arenas (§3) | AG01 | `Arena144Test` | brilhos só nas salas de chefe dos andares 5–30, ≤ 12, perto das paredes, raio ≤ 80 px, opacidade ≤ 110; luzes fixas ≤ 12 |
| Ressonâncias (§4) | HM01–HM03 | `Harmony144Test` | esquiva precisa + sequência forma habilidade harmonizada, esquiva comum não; bloqueio perfeito com Fúria forma Colapso harmonizado; estabilidade não sobrevive à frequência que expira; no jogo, a Ruptura harmonizada abre a guarda de quem acerta, sem dano a mais |
| Persistência (§6) | PS01–PS04 | `Persistence144Test` | ida e volta (gravar, abrir numa pasta nova, gravar de novo) em momentos aleatórios de partidas reais nos andares 3, 12 e 23; fechamento à força depois de pegar, descartar e ganhar ouro; temporário largado por uma queda é ignorado; configuração da ressonância não vai ao salvo e um salvo com números antigos abre com os da versão; frequência estável sobrevive ao continuar |
| Armas (§5) | WI01–WI02 | `WeaponIdentity144Test` | o Talho do Sabre pega três inimigos à frente e dos lados e a Espada só o da frente, com dano/postura/avanço iguais aos de antes; o par de categorias mais parecido não volta abaixo de 0,48 da distância mediana |
| Desempenho (§7) | SL01–SL02 | `SheetLoad144Test` | a folha do Axioma é usada como vem do PNG (sem cópia ARGB); quadros recortados iguais aos do método antigo (opacos idênticos, semitransparentes dentro do arredondamento da cópia antiga) |
| Som (§8) | AU01–AU03 | `Audio144Test` | golpe com preparação (martelo) soa quando a arma desce, não no aperto do botão; sem preparação (espada) soa na hora; herói ferido tem som de impacto no mesmo quadro do dano; golpe pesado e golpe no chão de chefe soam no impacto, golpe comum não repete o estrondo |
| HUD (§9) | HL01–HL03 | `HudLegibility144Test`, `HudScale144Test` | número da vida dentro do painel com 195/195 e 1240/1240, texto 100%, 130% e 150%; menor texto do HUD ≥ 10 px na tela em 960×640…3840×2160 (escala do próprio jogo); linhas da dica do tutorial sem sobreposição com texto ampliado e sem ficar mais altas do que a fonte pede |

Conferido que falham sem a correção: HQ01–HQ03 (atlas da 1.4.3), PS04 (configuração sem `transient`), WI01 (Talho
antigo), BS05 (investida vertical com o quadro de perfil, observada nas capturas antes da correção), HL01 (número da
vida passando da borda, visto nas capturas).

Correção num teste novo depois da primeira execução no Windows: o HL03 exigia linha de exatamente 17 px com o texto
normal — verdade com a fonte do Linux, mas no Windows a monoespaçada negrito 13 tem 18 px de altura (a linha segue a
fonte, como deve; e as linhas fixas de 17 px da 1.4.3 encostavam uma na outra ali). O teste passou a exigir "sem
sobreposição e não mais alta do que a fonte pede". A execução que falhou está registrada no `docs/RELATORIO-1.4.4.md`.

Ajuste intencional em teste antigo (sem esconder falha):

- `EnemyAnim141Test` EA05 "Quadros recortados…": a referência era a folha composta numa cópia ARGB ("mesma conversão da
  carga"), porque a carga fazia essa cópia. A 1.4.4 deixou de fazer a cópia (SL01), e o recorte passou a sair com os
  pixels exatos do PNG; a referência agora é o próprio PNG — a comparação ficou mais estrita.
- Nenhum teste foi removido.

Ferramentas de desenvolvimento (ficam nos testes; fora do JAR do jogo, conferido no D14): `ResonanceArena` (mesmo andar
jogado três vezes do mesmo ponto com regras diferentes), `WeaponAudit` (distância entre as 14 categorias),
`DevDiagnostics --medir-fps` (piores picos com causa, coletas de lixo, opções da JVM).


# Relatório de testes — Dungeon Zero 1.4.3 "Identidade visual, animações e refinamento de combate"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, sem tela (`java.awt.headless=true`), JNA 5.14.0 no
classpath, executor compatível com JUnit 5 (o `mvn verify` roda no workflow do GitHub Actions, no Windows, depois do
envio). Capturas, GIFs e a conferência da ferramenta de medição foram feitos com o renderizador do jogo numa tela
virtual (Xvfb). **Nenhum teste com pessoas foi feito** — roteiro em `docs/PLAYTEST-1.4.3.md`.

**Resultado: 775 testes automatizados, 775 aprovados, 0 falhas** (os 753 da 1.4.2 continuam lá; 22 novos).
Verificação de dependências entre pacotes e subpacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Herói (§3) | HD01–HD04 | `HeroAnim143Test` | esquiva (4), queda (4), poção (3) e ressonância (3) nas 4 direções com quadros próprios, sem repetição e sem espelho; corrida de 6 quadros próprios em todas as direções e grupos de arma; o animador percorre os quadros na direção do herói; a queda chega ao quadro deitado e fica nele |
| Derrota (§3) | DF01–DF02 | `Defeat143Test` | a tela de derrota espera a queda (0,9 s) e ignora teclas até lá; o relógio da queda anda com o da partida parado e leva ao quadro deitado |
| Golpes e corpos (§2/§4) | CB01–CB05 | `Combat143Test` | golpe frontal (atinge frente e lados, não atrás; esquerda, direita e baixo); golpe circular continua em volta; área atingível do corpo desenhado (Keeper: o tronco recebe golpe, a base continua nos pés, mesma largura); os 18 inimigos com os 8 estados, morte ≥ 6 quadros e preparação ≥ 3; os 6 chefes com entrada, fase e derrota (≥ 16 quadros), núcleo exposto de Malakar, alturas desenhadas |
| Arenas, leitura e interface (§5/§6/§8) | AR01–AR04 | `Arena143Test` | composição só nas salas de chefe dos andares 5–30 (uma por chefe); escuridão com a mesma opacidade e ≤ 12 luzes fixas fracas; ≤ 8% do miolo da sala pintado pelas estruturas; vulnerabilidade só com a janela aberta; limite das luzes de projéteis e contorno discreto |
| Ressonâncias (§7) | RD01–RD04 | `ResonanceDefense143Test` | esquiva perfeita precisa com vermelho ativo guarda o azul e o bloqueio forma o Véu; esquiva perfeita comum ainda forma a Ruptura; bloqueio perfeito ainda forma o Colapso; sem vermelho nada é descartado |
| Checkpoints (§10) | CK01–CK03 | `Checkpoint143Test` | progressão real do bot até o andar 7: morrer e retomar devolve inventário, equipamento, atributos e ouro do começo do andar, sem retomar duas vezes; gravar, fechar e abrir num gerenciador novo dá o mesmo retrato; retomar o Cavaleiro com vida cheia e a folha nova |

Ajustes intencionais em testes antigos (sem esconder falha):

- `AssetManagerTest` "Esquerda tem quadros próprios…": comparava o espelho exato de `dodge_1`, quadro que deixou de
  existir porque a esquiva ganhou quadros próprios em cada direção. Agora confere que golpes, esquiva, queda, poção e
  ressonância à esquerda usam corpos da vista esquerda e nenhum é espelhado.
- `CheckpointTest` (CP06, CP08, CP12, CP14 pelo `die()`), `MenuTest` M12 e M15, `ResonanceIntegrationTest` R31,
  `VerticalSliceTest` T14, `InventoryIntegrationTest` I25/I26: escolhiam uma opção da tela de derrota no quadro
  seguinte à morte; com a queda do herói antes da tela (decisão do §3, DF01) eles esperam a tela aparecer
  (`DefeatReveal.await`, até 0,9 s de jogo) e continuam conferindo exatamente o mesmo resultado.
- Nenhum teste foi removido.

Ferramentas de desenvolvimento (fora do JAR do jogo, conferido no D14): `BalanceBot.drive()` decide as teclas de um
quadro sem avançar o jogo; `DevDiagnostics --medir-fps` mede os quadros na janela real.

# Relatório de testes — Dungeon Zero 1.4.2 "Polimento Final e Playtest"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, **sem tela** (`java.awt.headless=true`), JNA 5.14.0 no
classpath, executor compatível com JUnit 5 (o `mvn verify` roda no workflow do GitHub Actions, no Windows, depois do
envio). **Nada da 1.4.2 foi executado no Windows, numa tela real nem com um controle físico neste ambiente**; as
capturas e GIFs foram feitos com o renderizador do jogo numa tela virtual (Xvfb). **Nenhum teste com pessoas foi
feito** — o roteiro está em `docs/PLAYTEST-1.4.2.md`.

**Resultado: 753 testes automatizados, 753 aprovados, 0 falhas** (os 731 da 1.4.1 continuam lá; 22 novos).
Verificação de dependências entre pacotes e subpacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Ferramenta de diagnóstico (só dev) | DD01–DD05 | `DevDiagnostics142Test` | pasta própria (`DungeonZero-dev`), recusa a pasta do jogador; andar escolhido com a progressão do bot, jogando e com vida cheia; sala do chefe (andar 5 → arena do Keeper); argumentos (chefe só em 5/10/15/20/25/30, andar fora de 1–30 recusado); ficha de áudio com os 6 critérios e CSV com `;` |
| Interface de combate | UI01–UI05 | `CombatUi142Test` | troca de fase/tática do chefe vai para a barra do chefe, nunca para a faixa central; texto da nota sem o nome repetido; a nota some sozinha e os avisos da IA usam o aviso curto; dicas de tecla só até o andar 3 e com as dicas ligadas; entrar em sala de combate dá aviso curto embaixo |
| Barra do chefe, arenas e leitura | VS01–VS06 | `Visual142Test` | título só com nome e fase, tática/estado na linha de baixo (nada sobreposto; texto longo encurtado com "…"); a faixa central some ao começar o combate (desvanece em < 0,5 s); círculo da arena só na sala do chefe e só nos ladrilhos de chão (sala comum intacta); andares 10/20/30 mais marcados que 5/15/25; Keeper maior que o herói e menor que Malakar com a mesma caixa 28×20; contorno dos inimigos translúcido e herói nunca invisível no piscar |
| Herói (§3) | HR01–HR03 | `HeroAnim142Test` | vista esquerda sem quadro espelhado em golpes, especiais, bloqueio, aparo, contra-ataque, dano e recarga (271 quadros conferidos); corrida com quadros próprios (inclinação ≥ 1 px à frente, pés a ≤ 1,5 px do andar); tronco presente em todos os quadros do atlas (≤ 30 px transparentes fechados por quadro; o defeito da 1.4.1 deixava 35–157) |
| Ressonâncias (§8) | RS01–RS03 | `ResonanceTuning142Test` | multiplicadores em vigor (Ruptura 300%, Colapso 260%) e o resto da configuração igual à 1.4.1; dano real da Ruptura com a configuração em vigor (ataque 10 → 30) e com a de referência (15); o aumento fica no máximo no dobro da referência |

Ajustes intencionais em testes antigos (cada um muda porque o valor ou o comportamento esperado mudou por decisão
documentada, sem esconder falha):

- **Testes de mecânica das habilidades** (`ResonanceAbilitiesTest` R20, R24, R27; `WeavingTest` C05, C06, C12, C13,
  C22; `ResonanceEquipmentTest` I27, I28): falharam quando os multiplicadores da Ruptura e do Colapso dobraram
  (decisão do §8, com as simulações em `docs/BALANCEAMENTO.md`). Eles medem alvos alinhados, área, paredes,
  imunidades, repulsão e bônus percentuais (+20%, +25%, −15%…) com números redondos; passaram a usar uma
  configuração **explícita** de referência (`CombatTestSupport.REFERENCE` = Ruptura 150%, Colapso 130%, o resto igual
  ao padrão) e continuam conferindo os mesmos números. Os valores em vigor são conferidos à parte em RS01–RS03.
- `ResonanceIntegrationTest` "Ruptura Carmesim pelo teclado…": o dano esperado passou a ser calculado do
  multiplicador em vigor (ataque 10 × multiplicador = 30 na 1.4.2; era 15).
- `AssetManagerTest` "leftMirrorsRight": a 1.4.1 exigia que os golpes à esquerda fossem o espelho exato da direita; o
  §3 da 1.4.2 pede o contrário (o espelho trocava a armadura assimétrica de lado). O teste agora confere que o golpe
  à esquerda não usa quadro espelhado e que os quadros que continuam espelhados (esquiva, queda, poção,
  conjuração) são o espelho exato.

Ferramentas novas (não são testes da suíte, não vão para o jogo): `DevDiagnostics` e `AudioLab` (em `src/test`,
empacotadas só no artefato **DungeonZero-DEV-diagnostico** do workflow; o passo D14 confere que o jogo não as
contém e que a pasta de salvamento normal não muda); opção `-Dbot.res.off=…` do `BalanceBot` (desliga
comportamentos do perfil Ressonâncias, para a ablação); captura `Scene142` (pasta de ferramentas do
desenvolvimento).

---

# Relatório de testes — Dungeon Zero 1.4.1 "Identidade e Acabamento"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, **sem tela** (`java.awt.headless=true`), JNA 5.14.0 no
classpath. Maven Central bloqueado aqui: os testes rodam num executor compatível com JUnit 5 (mesmo código de
teste); o `mvn verify` roda no workflow do GitHub Actions (Windows). **Nada foi executado no Windows, numa tela real
nem com um controle físico neste ambiente.** As capturas e GIFs foram feitos com o renderizador do jogo numa tela
virtual (Xvfb).

**Resultado: 731 testes automatizados, 731 aprovados, 0 falhas** (os 684 da 1.4.0 continuam lá; 47 novos).
Verificação de dependências entre pacotes e subpacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Protagonista Modelo D | HM01–HM08 | `HeroModelD141Test` | todos os clipes presentes; cada arma com sprite na mão e empunhadura na mão; caixa 20×14 e pés na âncora (altura 56–72 px); clipe sempre válido; preparação/golpe sincronizados; mãos perto do corpo; aparo → contra-ataque; as 14 categorias distintas por vista |
| Inimigos 1.4.1 | EA01–EA05 | `EnemyAnim141Test` | 18 criaturas com quebra de postura (uma vez) e atordoamento (laço); postura quebrada toca o tranco e depois o laço, atordoamento comum vai direto; estrelas e estilhaços por cor; partes mecânicas mudam entre quadros; quadros recortados remontam a célula igual à folha (todas as folhas) e ocupam < 50% da memória |
| Chefes 1.4.1 | BD01–BD10 | `BossDepth141Test` | Keeper justo (réplica 0,5 s na fase 1, brecha no fim da sequência, avisos ≥ 0,4 s); Cavaleiro: ritmo retardado a cada 3, punição só de golpe executado no vazio (sem golpe, nada), recuo + investida anunciada na fase 2; Mantenedor: micélio cresce, seca ao quebrar o esporângio, esgotado após a Infestação; Malakar: pulsos, implosão e rachaduras no Colapso, ressonância prolonga o núcleo uma vez; Varkos: manômetro, descarga anunciada em cruz, armadura aberta, relé alivia; Axioma: varredura do lado longe, faixa livre, sem frestas, Síntese dos cinco chefes, anéis que ressoam; cartões de apresentação; vida base igual à 1.4; todo perigo novo com aviso ≥ 0,30 s |
| Salas 1.4.1 | LR01–LR05 | `RoomLayouts141Test` | 8 layouts: 30×20, portas livres, todo piso alcançável, passagens de 2+ blocos, 6+ pontos de inimigo longe das portas, surgimento no piso; assimetria (≥ 20 blocos diferentes do espelho) e diferença de todos os outros layouts; 8 sementes × 30 andares (salas conectadas, portas, baús, inimigos e escadaria alcançáveis; cada layout novo aparece e só no seu bioma); caminho de cada ponto de inimigo até cada porta (A* do jogo); corredores das portas livres |
| Mercadores 1.4.1 | MR01–MR04 | `Merchants141Test` | respiração e gesto de trabalho em 4 quadros do mesmo tamanho, ≥ 88% da arte aprovada (tolerância de 1 px); cabelo azul da Chloe preservado, frasco do Luke, três cores de Ressonância da Chrys; em 2 min cada mercador faz o gesto e toda chave existe; komodo com respiração, cauda e língua novas |
| Áudio 1.4.1 | AU01–AU06 | `Audio141Test` | todos os efeitos sem estourar e curtos; pesado mais grave que perfurante; três ressonâncias diferentes; impacto pela arma e voz pela criatura; sons do mundo (voz ao preparar, passos, prensa, cristal); temas próprios de chefe; contracanto, clímax, rufo; mixagem medida (+1,5 a +4,5 dB) |
| Esquiva x perigos do chão | HD01–HD03 | `HazardDodge141Test` | regressão do defeito achado nas mortes da besta no Malakar: esquivar no momento certo atravessa a onda de choque sem dano (parado, o anel fere uma vez); a esquiva não apaga o perigo (terminada a invulnerabilidade dentro de um cristal ativo, ele fere); golpe único fere uma vez só. HD01 e HD02 falham sem a correção (conferido) |
| Controle 1.4.1 | PD01–PD06 | `Pad141Test` | troca de botões (troca de lugar, Start/direcional recusados, arquivo repetido ou inválido volta ao padrão, gravado e relido); mapeador com botões e sensibilidade; tela do controle navegada pelo direcional, captura do botão; desconexão pausa e solta tudo; dicas com os botões escolhidos e ícone desenhado; teclado e controle juntos e dispositivo em uso — **com controle simulado** |

Ajustes intencionais em testes antigos (cada um muda porque o comportamento esperado mudou, sem esconder falha):
`AssetManagerTest` "heroSprites" e "leftMirrorsRight" (o herói passou a ser o Modelo D aprovado: 4 direções × 4
quadros de caminhada com ~64 px e pés na última linha; a esquerda tem quadros próprios da referência e os golpes à
esquerda são o espelho exato), `CombatSoundTest` CS01 (de 11 para 23 sons de combate: a 1.4.1 acrescentou impactos
pesado e perfurante, cinco vozes de criatura, passo, rolamento, prensa, vapor e cristal; as regras — curto, sem
saturar, todos diferentes — continuam as mesmas).

Ferramentas novas (não são testes da suíte): `MusicLoudness` (intensidade de cada trilha), capturas
`ShotsHero141`, `ShotsBoss141`, `ShotsRooms141`, `ShotsMerch141`, `ShotsPad141` (pasta de ferramentas do
desenvolvimento, fora do jogo).

---

# Relatório de testes — Dungeon Zero 1.4.0 "Refinamento do Abismo"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, **sem tela** (`java.awt.headless=true`), JNA 5.14.0 no
classpath. Maven Central bloqueado aqui: os testes rodam num executor compatível com JUnit 5 (mesmo código de
teste); o `mvn verify` roda no workflow do GitHub Actions (Windows). **Nada foi executado no Windows nem numa tela
real neste ambiente.**

**Resultado: 684 testes automatizados, 684 aprovados, 0 falhas** (os 647 da 1.3.0 continuam lá; 37 novos).
Verificação de dependências entre pacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Segurança do salvamento | SS01–SS08 | `SaveSafetyTest` | reserva boa sobrevive a um principal danificado; quarentena com o nome do arquivo certo (checkpoint); falha de disco guardada e regravada na nova tentativa; checkpoint do andar novo já no disco quando o andar começa; crédito da forja e item consumido pedem gravação, sem gravação extra parado; golpe derradeiro (chefe e herói no mesmo quadro); auxílio da forja na 2ª derrota, uma vez, gravado no checkpoint; nada na Clássica |
| Refinamento do combate | RF14-01–RF14-12 | `Refinement14Test` | flanco da adaga (+25%, só adaga, cone frontal); corte da Adaga de Cristal Partido só pelo flanco (3 pulsos); emboscada do Estilete de Cobre (crítico uma vez por esquiva); esquiva da adaga 15% mais rápida; coronhada (sem gastar virote, empurra, recarga própria, depois disparo à queima-roupa); besta vazia; mira no ponto de encontro; carga 4 e recarga 1,1 s; golpe na direção segurada; armas novas com ícone, andar mínimo e loja; aviso "resistido" |
| Mira travada da besta | AL01–AL02 | `AimLock14Test` | segurando o golpe com a besta e andando para trás, o herói continua virado para o alvo e dispara sozinho quando a besta fica pronta; soltar libera a mira; armas corpo a corpo não travam nem repetem o golpe |
| Hábito de esquiva | WA10–WA11 | `WeaponAdaptationTest` | 4 das últimas 6 esquivas vistas para o mesmo lado; esquivas variadas desfazem; esquiva para frente/trás não conta; evento com o lado em relação à frente do herói |
| Áudio e acessibilidade | AC01–AC08 | `Access14Test` | limitador do mixer (nada passa de ±1) e estéreo; prioridade (aviso toma lugar de golpe, golpe nunca de aviso); efeitos sintetizados em 44,1 kHz com conteúdo agudo real; legendas (só sons importantes, no máximo 3, somem, funcionam sem saída de áudio); opções novas gravam e voltam; conversão do XInput (botões, gatilhos, eixos, Y invertido); fora do Windows o jogo segue no teclado; dicas com botões do controle |
| Música | MU14-01–MU14-04 | `Music14Test` | 44,1 kHz e canais diferentes, pico < 1; cabeça do motivo; volume do ambiente separado; síntese mais rápida que o tempo real |
| Relatório de erros | ER01 | `ErrorReportTest` | `erros.log` com versão, sistema, Java e pilha |

Ajustes intencionais em testes antigos (cada um muda porque o comportamento esperado mudou, sem esconder falha):
`KeeperDesignTest` K08 (estacas já na fase 1, no máximo 3), `RefinementTest` RF04 (golpe rápido não abre a
carapaça; pesado abre), `WeaponTest` W07/W09 e `InventoryTest` I06 (valores das armas rebalanceadas pela arena),
`ArsenalTest` AR09 (carga 4; vazia, o golpe vira coronhada; queda de dano a partir de 200 px), `MusicTest` MU07
(limiar da medida de brilho acompanha a taxa de 44,1 kHz — a mesma diferença entre trilhas), `SettingsTest` ST01 e
`MenuTest` M06 (18 opções), `ForgeTest` L08 e L10 (passo da forja por raridade: comum +5 por nível e 25 no +5;
lendária 10%, comum ≥ 5, incomum ≥ 4, épica 12%), `CombatTestSupport.Recorder` deixou de ser `final` (os testes
novos estendem).

Ferramentas novas (não são testes da suíte): `WeaponLab` (laboratório estático das armas), `WeaponArena` (arena
de armas e de chefes com o bot), `BalanceBot` com `lockWeapon` e pasta própria de salvamento.

---

# Relatório de testes — Dungeon Zero 1.3.0 "Domínio das Ressonâncias"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, **sem tela** (`java.awt.headless=true`). Maven Central
bloqueado aqui: os testes rodam num executor compatível com JUnit 5 (mesmo código de teste); o `mvn verify` roda no
workflow do GitHub Actions (Windows). **Nada foi executado no Windows nem numa tela real neste ambiente.**

**Resultado: 647 testes automatizados, 647 aprovados, 0 falhas** (os 561 da 1.2.0 continuam lá).
Verificação de dependências entre pacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Checkpoints por andar | CP01–CP19 | `CheckpointTest` | checkpoint em todos os 30 andares; retentar em cada andar; tela de derrota (opções, ordem sem checkpoint, confirmação da nova campanha); persistência depois de reabrir; menu mantém o progresso; migração de salvos sem checkpoint; captura do autosave < 40 ms; registros; **os 6 chefes recomeçam do zero** (vida, fase, invocações, perigos, projéteis, placas do Keeper) |
| Arsenal | AR01–AR15 | `ArsenalTest` | 14 categorias com combo próprio; habilidade [F] por categoria; besta (pente, recarga, queda de dano, perfuração, **mira assistida** que não acerta quem está atrás); efeitos novos (giro do mangual, onda de prensa, alfinete, etc.) |
| Ressonância | RD01–RD12 | `ResonanceDepthTest` | formas por arma; bloqueio perfeito (sem dano, cinza estável); contra-ataque ×1,5; Cadência (repetição rende pouco, pulso com recarga); selos, cristais e máquinas |
| Builds | BD01–BD12 | `BuildTest` | fundição em crédito (60%, teto); garantia de recompensa (achou e corrigiu um erro de raridade); encomenda da Chloe por categoria e andar; 5 poções novas e o estoque do Luke; 6 técnicas da Chrys com vantagem e desvantagem medidas no combate; sinergias; abertura da armadura média; traço do Martelo do Núcleo |
| Salvamento | SV22–SV23 | `RunSaveTest` | crédito da forja, garantia e técnica voltam ao reabrir; Keeper no meio da luta (vida, fase, placas) |
| Leitura da arma pela IA | WA01–WA09 | `WeaponAdaptationTest` | estilo por categoria; reconhecimento só depois de 2 golpes e do tempo de reação; respostas por estilo; limite de adaptação do andar; quebra de guarda limitada contra jogador defensivo; recarga da besta vista com atraso; memória da masmorra pela arma; seis inimigos se espalham sem se amontoar |
| Keeper | K03–K09 | `KeeperDesignTest` | defesa direcional; 3 placas; réplica contra insistência (e não contra golpes espaçados ou pelas costas); réplica anunciada ≥ 0,3 s; sequência com tempos diferentes; estacas de osso só na fúria; investida contra a parede |
| Opções e controle | ST01–ST10 | `SettingsTest` | 15 linhas cabem e o mouse acerta; volume geral, brilho, partículas, janela e zona morta gravam; brilho (25 = 1.2); partículas; troca de teclas vale na hora e é relida; conflito troca de lugar, teclas reservadas recusadas, restaurar padrão; ESC cancela; zona morta radial; mapeamento do controle; **controle virtual no jogo** (anda, ataca, pausa) |
| Pose do herói | HP01–HP05 | `HeroPoseTest` | 14 trajetórias diferentes; peso (martelo × adaga); estocadas e giro; esquiva/derrota/recuo; todas as armas com cabo e ponta detectados |
| Sons de combate | CS01–CS03 | `CombatSoundTest` | 11 sons curtos, sem saturação, distintos; um som por material para cada categoria; silêncio sem saída de áudio |
| Passo dos inimigos | GA01–GA02 | `GaitTest` | ciclo de passos acompanha a velocidade; limites |

Ajustes intencionais em testes antigos (cada um muda porque o comportamento esperado mudou, sem esconder falha):
`CheckpointTest` (reescrito para checkpoint em todo andar), `MenuTest` M06/M12/M15 (opções novas e tela de
derrota), `RunSaveTest` SV02, `PostureTest` e `MemoryTest` (o combo tem recuperação: o teste espera a janela),
`EconomyTest` L03 (armas novas com andar mínimo; mais uma verificação de vazamento), `RefinementTest` RF04 (a
carapaça agora é direcional: o golpe de teste vem da frente, e as costas ganharam verificação própria),
`SoundSystemTest` (sons de combate são curtos de propósito; duração verificada no `CombatSoundTest`).

**Não testado aqui:** janela real, Windows, controle físico, som saindo de um alto-falante, aparência das animações
em movimento.

---

# Relatório de testes — Dungeon Zero 1.2.0 "A Fundição das Frequências"

Ambiente: Linux x86-64, OpenJDK 21, `javac --release 17`, **sem tela** (`java.awt.headless=true`). Maven Central
bloqueado aqui: os testes rodam num executor compatível com JUnit 5 (mesmo código de teste); o `mvn verify` roda no
workflow do GitHub Actions (Windows). **Nada foi executado no Windows nem numa tela real neste ambiente.**

**Resultado: 561 testes automatizados, 561 aprovados, 0 falhas** (491 da 1.1.0 + 70 novos).
Verificação de dependências entre pacotes (`cycles.py`): nenhum ciclo.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Checkpoints e modos | CP01–CP10 | `CheckpointTest` | checkpoints no início e em 6/11/16/21/26; transição 20→21; retomada restaura andar, ouro e itens e conta a derrota; sem duplicação (só depois de derrota, ouro não multiplica); checkpoint de outra expedição recusado; Clássica sem checkpoint; estatísticas separadas; ENTER/N no Game Over; arquivo adulterado → reserva verificada (as duas cópias adulteradas → retomada bloqueada); saves da 1.1.0 |
| Eventos de decisão | DE01–DE07 | `DecisionEventTest` | três opções com condições por extenso e viés limitado; Câmara de troca (sem ouro não consome); Relé instável só na próxima sala; Prova cumprida dá a recompensa, falhar não custa; Tesouro com risco por duas salas; estado atravessa o salvamento; partida real regenera a escolha igual |
| Legado do Zero | LG01–LG04 | `LegacyTest` | desbloqueio sim/não persistido, repetir não dá nada; itens bloqueados fora das recompensas e lojas; expedição em andamento mantém o conjunto inicial; retomar checkpoint não multiplica desbloqueios |
| Inimigos e chefes da Fundição | FE01–FE15 | `FoundryEnemyTest` | elenco progressivo; arpão sem atravessar paredes (inclui a regressão do laço infinito); correntes só lentidão; Sino sem acúmulo e interrompível; cone do Fole; Prensador; ecos (0,8 s, aviso, limite); Espelho; Tecelão e Vigia; Varkos (padrões sempre com caminho, relé defensivo trava); Axioma (anéis, exposição do núcleo por 4 caminhos, ecos, troca de frequência); elites |
| Geração da Fundição | FG01–FG06 | `FoundryGenerationTest` | layouts com portas ligadas a todos os mecanismos e relés sólidos; andares 21–30 alcançáveis e só com o elenco da Fundição; Varkos no 25 (com escada) e Axioma no 30 (sem escada); mesma seed, mesma Fundição; prensas sincronizadas no 26+; diretor de encontros limitado e anunciado |
| Circuito de ressonância | CI01–CI06 | `FoundryCircuitTest` | relé ofensivo pede a frequência certa, gasta só ela, onda no raio, metal cede ×1,30 e o resto ×1,15, recarga; esquiva: meia cadência, calor e correntes apagados; defensivo: prensas paradas e guarda aberta só perto; **sobrecarga**: efeito dobrado, consequência anunciada que chega no prazo (onda de calor; circuito instável 12 s, 6 s com Armadura de Escória, sem gastar frequência); placa de pressão; Amuleto do Relé (qualquer frequência, recarga ×0,7); Sino abafa o relé |
| Camada de luz | LC01–LC02 | `LightingCacheTest` | ondas que crescem a cada quadro não passam do teto de memória (regressão: falta de memória medida na Fundição); a luz escrita direto nos pixels fica igual à composição anterior do Java2D (≥ 95% dos pixels a ±1/255 do alfa, máximo 8/255, em 12 cenas sorteadas) |
| Equipamentos | FI01–FI05 | `FoundryItemsTest` | Lança de Cobre (+25% contra metal); Lâminas de Relé adiantam a recarga; Armadura de Escória; Ruptura Condutora e Colapso Estabilizador; lojas 21–30 da Chloe, do Luke e da Chrys |
| Ímpeto de esquiva | MO01–MO02 | `MomentumTest` | bônus só dentro da janela, escala com velocidade, teto |
| Música | MU01–MU09 | `MusicTest`, `MusicIntegrationTest` | composições longas com seções variadas; síntese determinística; sem NaN nem saturação; camadas seguem o estado (medido por RMS) e volume 0 é silêncio; crossfade sem estalos; fase do chefe; identidades distintas; custo de síntese abaixo do tempo real; integração com o jogo |
| Animações | AF01–AF04 | `FoundryAnimationTest` | todas as folhas com os estados em cima/baixo/lado (oeste espelhado = 4 direções); quadros com arte, cache e espelho; preparação pelo progresso real e ataque no quadro do dano; clipes de entrada e de exposição dos chefes |

Ajustes intencionais em testes antigos (sem esconder falhas — cada um muda porque o comportamento esperado mudou):
`FoundationTest` F05 (chefes 25 e 30), `AIIntegrationTest` AI50 (vitória agora é no 30, contra Axioma),
`EliteRollTest` (Temperado), `MenuTest` M06 (opção "Reduzir clarões" acrescenta uma linha),
`ForgeTest` L08 (forja passou a dar no mínimo +3), `EnemyAdaptationTest` (novo argumento de ecos).
Uma tentativa de mudar os multiplicadores de ressonância quebrou 10 testes de especificação: **a mudança foi
desfeita**, os testes não.

Verificações por captura sem tela (inspecionadas, não automatizadas): `docs/fundicao-21.png`, `fundicao-27.png`,
`fundicao-evento.png`, `varkos.png`, `axioma.png`, `modo-expedicao.png`, `derrota-checkpoint.png`, `vitoria-1.2.png`,
`estatisticas-1.2.png`, `opcoes-1.2.png`; animações em `docs/animacoes-fundicao.gif` e
`docs/animacoes-chefes-fundicao.gif`. A inspeção achou e corrigiu: painéis sobrepostos na derrota, nome longo de
andar encostando em "SALAS x/y", espada do Vigia invertida, braços do Axioma fora do quadro, cone do Fole
desenhado com cogumelos das Cavernas (FE06 agora confere).
A medição de desempenho achou o cache de luz sem teto de memória (ver `docs/DESEMPENHO.md`); corrigido e coberto por LC01; a camada de luz, que era a maior parte do custo do quadro, passou a ser escrita direto nos pixels (LC02).

---

# Relatório de testes — Dungeon Zero 1.1.0 (estabilidade, balanceamento e refinamento)

Ambiente: Linux x86-64, OpenJDK 21.0.13, `javac --release 17`, **sem tela** (`java.awt.headless=true`). O Maven Central
está bloqueado neste ambiente: os testes rodam com um executor compatível com JUnit 5 (mesmo código de teste); o
`mvn verify` com JaCoCo roda no workflow do GitHub Actions.

**Resultado da 1.1.0: 491 testes automatizados, 491 aprovados, 0 falhas** (467 ao fim da etapa 1 + 24 novos).
Nenhum teste foi executado no Windows nem com tela neste ambiente; desempenho e fidelidade visual no Windows não estão
validados aqui.

| Grupo | IDs | Classe | O que cobre |
|---|---|---|---|
| Salvamento (formato 3) | SV14–SV21 | `RunSaveTest` | Malakar no meio da luta (vida, fase, cristais, sem novo surgimento), memória da IA, recargas e corrupção, ressonâncias, elite e postura, adulteração → cópia de reserva, salvo antigo (formato 2), estatísticas em texto |
| Animações | AN01–AN10 | `AnimationTest` | 10 espécies com todos os estados e quantidades de quadros; quadros com arte e caminhada sem quadros repetidos; arte oficial preservada no repouso; espelho exato e cache; preparação pelo tempo real e **dano no quadro 0 do ataque** (as 10 espécies); sequência preparação → ataque → recuperação → repouso e finta sem golpe; prioridades (dano não apaga golpe, atordoamento → desequilíbrio, guarda segura o quadro); caminhada pelo movimento real e independência da taxa de quadros (60 Hz × 20 Hz, sem perder passos); variante para cima; morte como efeito; metadados inválidos recusados |
| Chefes e IA | BM01–BM08 | `BossMechanicsTest` | Baluarte (frente 35%, lados/costas 100%), troca com aviso e guarda aberta; agressividade observada → Baluarte, uma ação isolada não muda, contra-ataque com preparação ≥ 0,3 s; Ruína na fase 3; esporângios, regeneração só sem dano recente, quebra atordoa, sem esporângio não regenera; cristais (arma 60%, ressonância 250%) e núcleo; permanência numa região exige histórico; protetor de unidade frágil; Stalker reage à poção só depois do tempo de reação |
| Refinamento | RF01–RF06 | `RefinementTest` | Identidade das categorias (passo, bloqueio, afinidade) e efeito real na velocidade; duração das frequências pela afinidade; efeitos das armas raras; carapaça e brecha do Keeper; painel do HUD sai sobre aviso de ataque; HUD compacta gravada nas opções e minimapa recolhido em luta de chefe |

Ajustes intencionais em testes antigos: `KeeperTest` R26 passou a comparar com `DungeonKeeper.BASE_HP` (vida base
350 → 480); `PotionTest` P04 passou a esperar o teto das poções (Fúria + Abismo = +50%); `BalanceBotTest` BB01 usa o
perfil "espada inicial com forja" (o perfil antigo permitia forja).

Verificações por captura sem tela (não automatizadas, inspecionadas): luta do Cavaleiro em 960×640, 1280×720,
1920×1080 e 2560×1440 (`docs/hud-*.png`) com o painel de vida recolhido sobre o golpe anunciado; barras dos chefes
(`docs/cavaleiro-posturas.png`, `docs/mantenedor-esporangios.png`, `docs/keeper-carapaca.png`); animações
(`docs/animacoes-cavernas.gif`).

---

# Relatório de testes — Dungeon Zero 1.0.6 (expansão para 20 andares, tela cheia e partida salva)

Ambiente de execução: Linux x86-64, OpenJDK 21.0.13, compilação com `--release 17`, tela virtual Xvfb.

**Restrição do ambiente:** o acesso ao Maven Central está bloqueado aqui. Por isso:
- o código foi compilado com `javac --release 17`;
- os testes JUnit 5 foram executados por um executor compatível (mesmo código-fonte de teste, mesmas anotações e
  asserções; `@Test`, `@BeforeEach`, `@DisplayName`, `Assertions`);
- a execução via `mvn test` ocorre no workflow do GitHub Actions (D01/D02) e na máquina do desenvolvedor.

Legenda: **✅ A** automatizado aprovado · **✅ M** verificação manual/assistida aprovada ·
**◐** parcial · **⏳** não executado (limitação de ambiente ou marco futuro) · **❌** falha

Resultado final da 1.0.6: **459 testes automatizados, 459 aprovados, 0 falhas** (+ SV08–SV13); (442 da 1.0.0 + M17–M18, tela
cheia, + SV01–SV07, partida salva, + H03–H04, HUD) (detalhes da expansão no fim do
documento). Resultado da 0.7.0, mantido como histórico: 343 testes, 343 aprovados.
- 15 novos do M5 (M01–M15), abaixo; os 328 anteriores continuam aprovados sem ajustes.
- 245 da versão 0.5.0, todos ainda aprovados (4 ajustados ao novo catálogo, ver abaixo).
- 83 novos da expansão: S01–S10, E01–E13, W01–W09, P01–P10, C01–C22, N01–N12 e SI01–SI09.

Os testes de integração do documento (I01–I12) foram renomeados para **SI01–SI12** para não colidir com os testes
I01–I31 do inventário.

**Testes antigos ajustados (mudança intencional do catálogo, não regressão):**
- I06 e I08: "Épica" virou "Lendária"; a Espada de Ferro passou a +7 e a Lâmina do Abismo a +24; a poção grande
  passou a ter raridade Rara (não existe mais "Consumível").
- T08 e I18: o ataque com a Espada de Ferro passou de 15 para 17.
- Contagem de salas do gerador: os andares têm de 5 a 7 salas **mais** o Santuário.

## M01–M15 — Menu inicial, pausa, opções e estatísticas (M5, 0.7.0)

Todos em `MenuTest`, com teclado e mouse simulados no `InputHandler` real e os arquivos gravados num diretório
temporário.

| ID | Verificação | Status |
|---|---|---|
| M01 | O jogo abre no menu inicial com os itens da arte oficial, sem partida e sem simular o mundo | ✅ A |
| M02 | "Novo Jogo" (ENTER) inicia a partida no andar 1 | ✅ A |
| M03 | Navegação circular pula "Continuar" sem partida; mouse seleciona e clica; Estatísticas e Créditos abrem e voltam | ✅ A |
| M04 | "Sair" pede para fechar o jogo | ✅ A |
| M05 | Volumes de 0 a 100 em passos de 10, limitados; setas ◄ ► com o mouse | ✅ A |
| M06 | Desligar as dicas vale na hora e na próxima partida; "Como jogar" abre pelas Opções | ✅ A |
| M07 | Opções gravadas ao sair da tela (pasta criada) e lidas na próxima abertura | ✅ A |
| M08 | Opções e estatísticas ausentes, corrompidas ou fora do limite voltam aos padrões | ✅ A |
| M09 | Falha ao gravar não trava o jogo, mostra aviso e as opções valem em memória | ✅ A |
| M10 | Pausa: ESC abre e fecha; Opções e Como jogar voltam à pausa; o mundo fica congelado | ✅ A |
| M11 | "Menu principal" guarda a partida; "Continuar" volta à mesma; "Novo Jogo" pede confirmação (padrão: não) | ✅ A |
| M12 | Fim de partida: ENTER recomeça, ESC volta ao menu sem "Continuar"; derrotas contadas | ✅ A |
| M13 | Volume 0 não toca; 100 mantém o som; 50 reduz a amplitude a 25% (curva quadrática) | ✅ A |
| M14 | Todas as telas de menu são desenhadas; a arte do menu está na resolução da tela | ✅ A |
| M15 | Estatísticas acumulam e são gravadas; fechar no meio conta como abandono (uma vez) | ✅ A |

**Verificação visual (renderização real do `GamePanel`):** `docs/menu.png` comparada à imagem oficial
(`docs/menu-comparacao.png`), `docs/opcoes.png`, `docs/estatisticas.png`, `docs/creditos.png`, `docs/pausa.png`.
**Não verificado:** o som com volume reduzido não foi ouvido (o ambiente não tem saída de áudio); a gravação em
`%APPDATA%` só foi testada no Linux (`~/.dungeonzero`).

## S01–S10 — Santuário do Abismo

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| S01 | Um Santuário por andar, sem inimigos, seguro, beco sem saída, porta só embaixo (escadaria) | ✅ A | `SanctuaryGenerationTest` (120 seeds × 5 andares) |
| S02 | Alcançável; da porta se chega aos três balcões | ✅ A | `SanctuaryGenerationTest` (busca em largura nos tiles) |
| S03 | Chloe à esquerda, Luke no centro, Chrys à direita; placas com o texto exato; cenário em camadas | ✅ A | `SanctuaryGenerationTest` |
| S04 | No andar 5, alcançável sem passar pela arena do chefe | ✅ A | `SanctuaryGenerationTest` (120 seeds) |
| S05 | Inimigos não podem entrar | ✅ A | `SanctuaryGenerationTest` (`addEnemy` recusado) |
| S06 | Projéteis hostis não existem no Santuário | ✅ A | `SanctuaryIntegrationTest` |
| S07 | Jogador não recebe dano (20 s simulados) | ✅ A | `SanctuaryIntegrationTest` |
| S08 | NPCs não recebem dano (golpes desativados) | ✅ A | `SanctuaryIntegrationTest` |
| S09 | Nenhuma Ressonância gerada; frequência ativa fica congelada | ✅ A | `SanctuaryIntegrationTest` (teclado real) |
| S10 | Progressão preservada; mesma seed, mesmo andar | ✅ A | `SanctuaryGenerationTest`, `SanctuaryRegressionTest` (SI05) |

## E01–E13 — Economia

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| E01 | Compra válida remove ouro, reduz estoque e adiciona o produto (com pilhas) | ✅ A | `EconomyTest` |
| E02 | Ouro insuficiente impede a compra | ✅ A | `EconomyTest` |
| E03 | Estoque insuficiente impede a compra | ✅ A | `EconomyTest` |
| E04 | Inventário cheio impede a compra (considerando pilhas) | ✅ A | `EconomyTest` |
| E05 | Compra inválida não altera saldo, estoque, inventário nem estatísticas | ✅ A | `EconomyTest` |
| E06 | Venda remove exatamente uma unidade; cada mercador só compra o que aceita | ✅ A | `EconomyTest` |
| E07 | Venda paga 40% e conta como receita, não como ouro coletado | ✅ A | `EconomyTest` |
| E08 | Revenda sempre abaixo da compra (todos os itens); comprar e vender dá prejuízo | ✅ A | `EconomyTest` |
| E09 | Estoque não se regenera ao reabrir ou voltar | ✅ A | `EconomyTest` |
| E10 | Nova partida reinicia estoque; mesma seed repete; estoque progressivo | ✅ A | `EconomyTest` |
| E11 | Ouro coletado não diminui com compras | ✅ A | `EconomyTest` |
| E12 | Quantidades inválidas rejeitadas (0, negativas, acima de 5, estouro) | ✅ A | `EconomyTest` |
| E13 | Modificações e encantamentos duplicados não podem ser comprados | ✅ A | `WeavingTest` |

## W01–W09 — Armas

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| W01 | Arma equipada muda o dano (fórmula original) | ✅ A | `WeaponTest` (golpe real) |
| W02 | Áreas distintas: estocada, arco amplo, limite de alvos, lâminas alternadas | ✅ A | `WeaponTest` |
| W03 | Cada arma respeita a própria recarga | ✅ A | `WeaponTest` (as 10) |
| W04 | Nenhum golpe atravessa paredes ou pilares | ✅ A | `WeaponTest` |
| W05 | Repulsão do martelo respeita colisões | ✅ A | `WeaponTest` |
| W06 | O Dungeon Keeper real continua imune à repulsão | ✅ A | `WeaponTest` |
| W07 | Espada da Ressonância: +15% nas habilidades, sem gerar frequências, exclusiva da loja | ✅ A | `WeaponTest` |
| W08 | Golpe que acerta 3 inimigos gera um único ataque válido | ✅ A | `WeaponTest` |
| W09 | Catálogo e dados da comparação (velocidade, DPS estimado) | ✅ A | `WeaponTest`; tela conferida em captura (`docs/loja-chloe.png`) |

## P01–P10 — Poções

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| P01 | Curas de 25, 60 e 50% | ✅ A | `PotionTest` |
| P02 | Cura respeita o máximo | ✅ A | `PotionTest` |
| P03 | Com vida cheia não é consumida | ✅ A | `PotionTest` |
| P04 | Fúria, Fortaleza, Agilidade, Reflexo e Abismo alteram os atributos | ✅ A | `PotionTest` |
| P05 | Expiração e Regeneração (3/s por 10 s) | ✅ A | `PotionTest` |
| P06 | Efeito igual só renova | ✅ A | `PotionTest` |
| P07 | Atributos voltam exatamente aos originais | ✅ A | `PotionTest` |
| P08 | Temporizadores congelam no Santuário, loja, inventário e pausa | ✅ A | `SanctuaryIntegrationTest` |
| P09 | Elixir de Ressonância (+50%) e teto de 2× | ✅ A | `PotionTest` |
| P10 | Pilhas de 5 | ✅ A | `PotionTest` |

## C01–C22 — Tecelagem de Ressonâncias

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| C01 | Compra (preço, andar mínimo, saldo) | ✅ A | `WeavingTest` |
| C02 | Uma modificação por combinação | ✅ A | `WeavingTest` |
| C03 | Restaurar o original é gratuito | ✅ A | `WeavingTest` |
| C04 | Reequipar sem custo | ✅ A | `WeavingTest` |
| C05 | Ruptura Voraz | ✅ A | `WeavingTest` |
| C06 | Ruptura Espectral (inclui parede) | ✅ A | `WeavingTest` |
| C07 | Ruptura Vital: 10% e teto de 15%; nada em inimigo morto | ✅ A | `WeavingTest` |
| C08 | Véu Eterno | ✅ A | `WeavingTest` |
| C09 | Véu Expansivo | ✅ A | `WeavingTest` |
| C10 | Véu Estilhaçado: duas áreas válidas | ✅ A | `WeavingTest`; criação no fim da esquiva em `PlayerController` |
| C11 | Áreas sobrepostas não acumulam lentidão | ✅ A | `WeavingTest` |
| C12 | Colapso Brutal (chefe imune) | ✅ A | `WeavingTest` |
| C13 | Colapso Gravitacional (colisões, imunes, sem sobreposição) | ✅ A | `WeavingTest` |
| C14 | Colapso Ecoante: duas ondas, 60%/40%, mesmo local | ✅ A | `WeavingTest` |
| C15 | Segunda onda cancelada (outra sala / fim) | ✅ A | `WeavingTest` |
| C16 | Encantamentos de frequência e Harmonia | ✅ A | `WeavingTest` |
| C17 | Um encantamento por vez | ✅ A | `WeavingTest` |
| C18 | Tetos globais de 2× (duração e dano) | ✅ A | `WeavingTest` |
| C19 | Nada gera frequências automaticamente | ✅ A | `WeavingTest` |
| C20 | Sem efeito retroativo na habilidade preparada | ✅ A | `WeavingTest` |
| C21 | Nova partida zera a Tecelagem | ✅ A | `WeavingTest`, `SanctuaryIntegrationTest` (SI08) |
| C22 | Combinações originais iguais às de antes | ✅ A | `WeavingTest` |

## N01–N12 — Mercadores, interação e dragão-de-komodo

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| N01 | Interação exige proximidade | ✅ A | `SanctuaryIntegrationTest` |
| N02 | Paredes bloqueiam a interação | ✅ A | `SanctuaryIntegrationTest` |
| N03 | O alvo mais próximo é o selecionado | ✅ A | `SanctuaryIntegrationTest` |
| N04 | [E] abre a loja certa | ✅ A | `SanctuaryIntegrationTest` (teclado real) |
| N05 | ESC volta ao menu e fecha | ✅ A | `SanctuaryIntegrationTest` |
| N06 | Movimento bloqueado com a loja aberta; tempo da partida para | ✅ A | `SanctuaryIntegrationTest` |
| N07 | Tecla presa e 40 aberturas seguidas não causam erros | ✅ A | `SanctuaryIntegrationTest` (encontrou e corrigiu um bug real, ver *Erros corrigidos*) |
| N08 | Falas variam e nunca se repetem em sequência | ✅ A | `SanctuaryIntegrationTest` |
| N09 | Komodo nunca sai da área (10 min simulados) | ✅ A | `SanctuaryGenerationTest` |
| N10 | Komodo não recebe dano | ✅ A | `SanctuaryIntegrationTest` |
| N11 | Komodo não bloqueia passagens | ✅ A | `SanctuaryGenerationTest` |
| N12 | Interagir com o komodo não dá recompensas | ✅ A | `SanctuaryIntegrationTest` |

## SI01–SI12 — Integração e regressão

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| SI01 | IA não acessa informações privadas | ✅ A | `AIPrivacyTest` (varre o bytecode de todo o pacote `ai`) |
| SI02 | IA observa as consequências reais | ✅ A | `SanctuaryRegressionTest` |
| SI03 | Pausa continua funcionando | ✅ A | `SanctuaryIntegrationTest` |
| SI04 | Inventário continua funcionando (comprar e equipar) | ✅ A | `SanctuaryIntegrationTest` |
| SI05 | Geração procedural (25 seeds × 5 andares) | ✅ A | `SanctuaryRegressionTest` |
| SI06 | Dungeon Keeper e vitória | ✅ A | `SanctuaryRegressionTest` |
| SI07 | Estatísticas vêm de ações reais | ✅ A | `SanctuaryIntegrationTest` |
| SI08 | Nova partida não mantém nada | ✅ A | `SanctuaryIntegrationTest` |
| SI09 | Assets carregam (todos os quadros usados pelo jogo) | ✅ A | `SanctuaryRegressionTest`; dentro do JAR pelo teste de fumaça |
| SI10 | JAR executável | ✅ M | `java -jar DungeonZero.jar --smoke-test=4` → `SMOKE TEST: OK, fps=60` (Xvfb) |
| SI11 | Distribuição Windows | ⏳ | não é possível gerar o EXE no Linux. O app-image do `jpackage` para **Linux** foi gerado e rodou sem Java no PATH (`env -i PATH=/nonexistent`): `SMOKE TEST: OK, fps=60`. O workflow do Windows não foi executado aqui |
| SI12 | Funcionalidades anteriores operacionais | ✅ A | os 245 testes anteriores continuam aprovados |

## Verificações manuais e de ambiente (0.6.1)

Na 0.6.1 a arte do Santuário foi refeita a partir das imagens oficiais. A conferência abaixo foi feita com o jogo
rodando em janela real (Xvfb) e teclado real (`java.awt.Robot`), comparando as capturas com as quatro imagens.
Comparação lado a lado: `docs/santuario-comparacao.png`. Não houve comparação pixel a pixel automatizada.

| Item da validação visual (seção 34) | Status | Observação |
|---|---|---|
| Composição da cena (3 lojas, tapete central, braseiros, escadaria, barris, plantas, estandartes) | ✅ M | mesma composição da imagem, em camadas (`docs/santuario.png`) |
| Placas com o texto exato | ✅ M | "A Forja da Chloe", "O Caldeirão do Luke", "O Ateliê da Chrys" legíveis na captura |
| Identidade de cada loja (forja e armas; poções e caldeirão; grimórios, fios, cristais e astrolábio) | ✅ M | recortes da própria imagem |
| Rostos e cabelos | ✅ M retratos · ◐ Santuário | nos retratos, conferidos; no Santuário o rosto tem ~10 px |
| Chloe: cabelo azul, piercing, tatuagens | ✅ M cabelo e tatuagem do braço · ◐ piercing | o piercing tem 1 pixel na escala do retrato e não foi possível confirmá-lo com certeza na captura |
| Luke: barba, músculos, pulseira, proporção | ✅ M | retrato com a mão atrás da cabeça e a pulseira colorida no pulso |
| Chrys: óculos e cabelo preto cacheado | ✅ M | visíveis no retrato e no Santuário |
| Roupas e acessórios | ✅ M | iguais aos das imagens (são recortes delas) |
| Dragão-de-komodo | ✅ M | recorte da imagem, na mesma posição; língua, coleira e amuleto |
| Poses | ✅ M | Santuário: pose da imagem do Santuário; retratos: pose das imagens individuais |
| Consistência entre personagens | ✅ M | todos vêm da mesma imagem, na mesma grade de pixels |
| Escala dos sprites | ◐ M | mantida a da imagem: mercadores e dragão bem maiores que o herói (limitação documentada) |
| Iluminação | ✅ M | escuridão ambiente mais leve no Santuário (a luz já está pintada na arte) + luzes das fontes |
| Animações | ✅ M | 6 capturas seguidas (170 ms) diferem entre si em 6–9 mil pixels: fornalha, velas, lanternas, caldeirão, fios, cristais, braseiros, mercadores e dragão |
| Interfaces das lojas com retratos | ✅ M | `docs/loja-chloe.png`, `docs/loja-luke.png`, `docs/tecelagem.png` |
| Mouse nas lojas | ◐ | lógica coberta pela geometria compartilhada; cliques reais **não** foram testados com mouse físico |
| HUD de efeitos e modificação ativa | ✅ M | `docs/santuario-efeitos.png` |
| 60 FPS no Santuário | ✅ M | GameLoop real em janela (Xvfb): média 59, mínimo 58 em 10 s; ver `DESEMPENHO.md` |
| Sons novos | ⏳ | sintetizados e testados (formato e tamanho), **não ouvidos**: o ambiente não tem saída de áudio |
| Windows (EXE, instalador) | ⏳ | não gerados aqui |

## Erros encontrados e corrigidos na expansão

- **Tecla presa ao abrir a loja (N07):** `releaseAll()` limpava as teclas presas, então a repetição automática do
  sistema virava um novo "pressionar" e confirmava o primeiro item do menu. Criado `InputHandler.suppressHeld()`:
  teclas presas deixam de contar até serem soltas, e a repetição continua ignorada.
- **Placas cobertas pelo HUD:** as placas no alto da parede ficavam sob os painéis do HUD; foram baixadas para logo
  acima dos mercadores, e a lista de efeitos de poções foi para cima do painel da Ressonância.
- **Desempenho no Santuário:** 22,8 ms por quadro na primeira medição (44 FPS possíveis). Os gradientes das luzes
  passaram a ser desenhados uma vez e reutilizados, e as decorações estáticas entram na imagem da sala: 10,1 ms.
- **Comprar modificação indisponível:** o botão "Comprar" aparecia para modificações de andar futuro; agora fica oculto.

**Refação visual (0.6.1):**
- **Letras ambíguas nas placas:** a redução da imagem (~3,5×) transformava o "ê" de "Ateliê" em "ë" e o "a" de
  "Caldeirão" em "u". A linha pequena de cada placa passou a ser reescrita com uma fonte pixel art compacta.
- **Recorte da Chrys pegava a cortina:** o cabelo escuro e a cortina roxa têm cores próximas; o contorno inicial foi
  redesenhado sobre a imagem em resolução original.
- **Recorte do dragão pegava o balcão e a planta:** contorno refeito e folhas excluídas por cor; o tapete e a base do
  balcão sob o dragão passaram a ser refeitos por espelhamento (o inpainting deixava manchas quando ele anda).
- **Testes ajustados ao novo layout:** S01 exige a porta embaixo; N11 confere que o ponto de atendimento da Chrys
  (sobre o tapete do dragão) continua livre e fora da caixa do animal parado; SI09 confere retratos e que todos os
  quadros de cada mercador têm o mesmo tamanho; as posições de teste do `SanctuaryIntegrationTest` foram movidas para
  o salão (linhas 14–17).

## I01–I31 — Itens, baús e inventário (M3)

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| I01 | Inventário de 12 espaços; cheio recusa sem perder itens | ✅ A | `InventoryTest` |
| I02 | Pilhas de até 5 consumíveis iguais; tipos diferentes separados; poção cabe em pilha com inventário cheio | ✅ A | `InventoryTest` |
| I03 | Equipar troca com o equipado; desequipar exige espaço | ✅ A | `InventoryTest` |
| I04 | Bônus de arma + armadura + acessório somados (inclusive Ressonância) | ✅ A | `InventoryTest` |
| I05 | Poção rápida: menor que cura tudo; senão, a maior | ✅ A | `InventoryTest` |
| I06 | Catálogo igual à tabela 3.4; equipamento inicial | ✅ A | `InventoryTest` |
| I07 | Baú entrega conteúdo e ouro uma única vez | ✅ A | `InventoryTest` |
| I08 | Recompensas melhoram com o andar; reprodutíveis pela seed; taxa de queda dos inimigos | ✅ A | `InventoryTest` |
| T07 | Coletar item → aparece no inventário (uma vez) | ✅ A | `ItemSystemTest` |
| T08 | Equipar arma → ataque efetivo e dano real atualizados | ✅ A | `ItemSystemTest` (golpe real no Skeleton: +5 de dano) |
| T09 | Usar poção → vida recuperada sem passar do máximo | ✅ A | `ItemSystemTest` |
| I09 | Armadura reduz o dano real recebido | ✅ A | `ItemSystemTest` (golpe real do Skeleton) |
| I10 | Acessório de vida; ao desequipar, a vida respeita o novo máximo | ✅ A | `ItemSystemTest` |
| I11 | Poção com vida cheia não é consumida | ✅ A | `ItemSystemTest` |
| I12 | Recarga de 0,5 s entre poções | ✅ A | `ItemSystemTest` |
| I13 | Inventário cheio: item fica no chão, aviso uma vez por contato | ✅ A | `ItemSystemTest` |
| I14 | Descartar: cai no chão e só volta depois que o jogador se afasta | ✅ A | `ItemSystemTest` |
| I15 | Baú: abre uma vez, excedente no chão em piso livre, ouro somado, baú sólido | ✅ A | `ItemSystemTest` |
| I16 | Fonte: 50% da vida, uma vez; com vida cheia não é gasta | ✅ A | `ItemSystemTest` |
| I17 | Recompensas de inimigos (≈15%), reprodutíveis | ✅ A | `ItemSystemTest` |
| I18 | Gerador: 1 sala de tesouro por andar com baú cheio; salas especiais com fonte; combate mantido | ✅ A | `InventoryIntegrationTest` (60 seeds × 5 andares) |
| I19 | Tecla I abre/fecha; mundo, IA e Ressonância congelados (R19 com a tecla real) | ✅ A | `InventoryIntegrationTest` |
| I20 | Navegar e equipar pelo teclado; atributos atualizados na hora | ✅ A | `InventoryIntegrationTest` |
| I21 | R bebe poção; vida cheia não gasta; IA registra a ação | ✅ A | `InventoryIntegrationTest` |
| I22 | X descarta; item recolhido ao voltar | ✅ A | `InventoryIntegrationTest` |
| I23 | E abre o baú uma vez; dica "[E] Abrir baú" | ✅ A | `InventoryIntegrationTest` |
| I24 | Itens mantidos ao trocar de andar | ✅ A | `InventoryIntegrationTest` |
| I25/I26 | Morte: itens perdidos; nova partida com equipamento inicial | ✅ A | `InventoryIntegrationTest` |
| I27 | Habilidades usam o ataque efetivo | ✅ A | `ResonanceEquipmentTest` |
| I28 | Amuleto Carmesim: +20% de dano nas habilidades | ✅ A | `ResonanceEquipmentTest` |
| I29 | Bônus de duração das frequências; janelas inalteradas | ✅ A | `ResonanceEquipmentTest` |
| I30 | Talismã Glacial: Véu +1,5 s | ✅ A | `ResonanceEquipmentTest` |
| I31 | Inventário, HUD, baús, fonte e itens no chão desenhados em todos os estados | ✅ A | `InventoryRenderTest` (renderização fora da tela) |

**Verificação visual (janela real em Xvfb + teclado real via Robot):**
- E abre o baú;
- I abre o inventário, as setas navegam e Enter equipa a armadura (defesa 2 → 9, com prévia);
- a dica "[E] Beber da fonte" aparece;
- imagens: `docs/inventario.png`, `docs/sala-tesouro.png`, `docs/fonte-de-cura.png`.

Cenários extremos pedidos pelo prompt mestre e cobertos:
- inventário cheio (I01, I02, I13, I15);
- poção com vida cheia (I11, I21);
- morte com itens (I25/I26);
- reinício de partida (I25/I26);
- seeds diferentes (I08, I17, I18).

## IA adaptativa (0.4.0) — situação na 0.5.0
Os 51 testes AI01–AI50 continuam aprovados.
- AI44 testava o estado INVENTORY forçado. Agora o I19 cobre o mesmo congelamento com a tecla I real.
- O perfil "cura" da IA passou a receber dados reais: I21.
- Histórico da 0.4.0: os 9 testes de `EnemyAISystemTest` foram removidos junto com a IA antiga, e seus
  comportamentos passaram a ser cobertos por AI20–AI24. Também entraram 1 teste R26 com o Dungeon Keeper real e
  2 testes do som sintetizado.

## AI01–AI50 — Inteligência artificial adaptativa

Todos determinísticos: seed fixa, passo fixo de 1/60 s e nenhuma dependência de relógio. Os testes comportamentais
rodam o jogo de verdade (IA + `CombatSystem`), com estilos de jogador simulados só por ações e eventos que o jogo
produziria.

| ID | Teste | Status | Onde / como |
|---|---|---|---|
| AI01 | Ações reais do jogador são registradas | ✅ A | `BehaviorObservationTest`: bordas de estado do `Player` (ataque, esquiva, bloqueio e duração) + eventos de combate |
| AI02 | Eventos duplicados não são contabilizados | ✅ A | mesmo id ignorado; golpe segurado e golpe em 2 inimigos contam 1 |
| AI03 | Padrões ofensivos repetitivos | ✅ A | trigrama "ataque → ataque → esquiva" com confiança ≥ 50% e previsão do próximo passo |
| AI04 | Padrões defensivos repetitivos | ✅ A | "bloqueio → ataque" |
| AI05 | Direções recorrentes de esquiva | ✅ A | 75% para a esquerda detectado; esquivas variadas → sem tendência |
| AI06–AI08 | Perfis agressivo, defensivo, evasivo | ✅ A | 30 s simulados de cada estilo → estilo dominante correto |
| AI09 | Perfil muda com a estratégia | ✅ A | 30 s agressivo + 60 s defensivo → defensivo; agressividade cai |
| AI10 | Observações insuficientes | ✅ A | 4 ataques → estilo indefinido, confiança < 1 |
| AI11 | Memórias antigas perdem influência | ✅ A | 60 s sem ações: agressividade < metade; memória imediata vazia; totais preservados |
| AI12 | Memória individual removida na morte | ✅ A | `MemoryTest`: controlador descartado, reserva liberada, resultados vão para a memória coletiva |
| AI13 | Memória coletiva preservada entre andares | ✅ A | nada compartilhado durante o combate; consolidada ao trocar de andar; inimigo novo nasce com a predisposição |
| AI14 | Nova partida reinicia memórias | ✅ A | coletiva, rastreador, estatísticas, controladores, tempo e fila |
| AI15 | Slime adapta intervalos | ✅ A | `EnemyAdaptationTest`: contra esquivador, preparação varia > 0,2 s dentro de 0,32–0,75; sem observações, sempre o padrão |
| AI16 | Skeleton reage a ataques frontais | ✅ A | 3 seeds: ≥ 3 guardas sob pressão, 0 sem pressão |
| AI17 | Skeleton flanqueia | ✅ A | contra quem bloqueia: > 60 quadros flanqueando e mais que o dobro do cenário sem bloqueio |
| AI18 | Goblin Archer com previsão limitada | ✅ A | antecipa o movimento, máx. 64 px, menor no 1º andar; desvio para a esquiva preferida; flecha reta |
| AI19 | Goblin Archer busca linha de visão | ✅ A | atrás de muro: encontra posição com visão a 150–240 px e dispara |
| AI20 | Sem detecção através de paredes | ✅ A | `PerceptionNavigationTest`: também não vê pelas costas antes do alerta (FOV 140°) |
| AI21 | Investiga a última posição conhecida | ✅ A | vai até ela, investiga e desiste; som de golpe faz inimigo de costas investigar |
| AI22 | Contorna obstáculos | ✅ A | A* passa pela abertura do muro; inimigo alcança o jogador do outro lado |
| AI23 | Destinos inacessíveis | ✅ A | rota incompleta até o ponto mais próximo; limite de buscas por quadro; sem atravessar paredes |
| AI24 | Não fica preso indefinidamente | ✅ A | bloqueio forçado → ≥ 3 recuperações e reposicionamento; percorre a sala COMBAT_HALLS inteira |
| AI25 | Coordenação limita ataques simultâneos | ✅ A | `CoordinationTest`: 6 corpo a corpo + arqueiro por 15 s, nunca mais de 2 golpes ao mesmo tempo; papéis |
| AI26 | Reservas liberadas corretamente | ✅ A | fim do golpe, atordoamento, morte e expiração |
| AI27 | Sucesso aumenta a utilidade | ✅ A | `DecisionTest`: finta recompensada vira a escolha (decisão marcada como adaptada) |
| AI28 | Fracasso reduz a utilidade | ✅ A | e muda pouco os outros contextos |
| AI29 | Pesos respeitam limites | ✅ A | 0,60–1,60; passo único; voltam ao neutro; influência ≤ limite do andar |
| AI30 | Ações indisponíveis nunca escolhidas | ✅ A | 500 avaliações com golpe em recarga; Slime nunca tem guarda |
| AI31 | Sem alternância excessiva | ✅ A | 3 inimigos por 15 s no 5º andar: < 2,5 trocas por segundo |
| AI32 | Tempo mínimo de reação | ✅ A | alerta e primeiro golpe ≥ 0,20 s; eventos chegam à memória só após 0,20 s |
| AI33 | Cooldowns respeitados | ✅ A | intervalo entre golpes ≥ intervalo do inimigo; guarda ≥ 3 s |
| AI34 | Colisões respeitadas | ✅ A | 3 espécies por 12 s e o Guardião por 20 s (com investidas): nunca dentro de parede |
| AI35 | Reação ao Véu Glacial | ✅ A | sai da área em < 2 s (ação emergencial); rota contorna a área |
| AI36 | Evita alinhamento após a Ruptura | ✅ A | utilidade de reposicionar sobe só se alinhado; cenário: mais reposicionamentos |
| AI37 | Evita agrupamento após o Colapso | ✅ A | idem para agrupamento |
| AI38 | Sem mudança secreta de atributos | ✅ A | 20 s no 5º andar com adaptação: 9 atributos iguais; menor aviso observado ≥ 0,30 s |
| AI39 | Jogador consegue enganar a IA | ✅ A | finta aprendida contra o esquivador perde espaço quando ele passa a bloquear; peso volta ao neutro |
| AI40 | Keeper usa a memória coletiva | ✅ A | `KeeperTest`: espera um jogador agressivo antes de ver qualquer ação; sem memória, não |
| AI41 | Keeper adapta prioridades ao perfil | ✅ A | agressivo → guarda/área; cauteloso → investida/rajada |
| AI42 | Keeper muda estratégias entre fases | ✅ A | fases em 70%/35%, aviso + ouvinte de fase, repertório da fase 2, abandono após 3 falhas e retorno na fase 3, rajada de 5 |
| AI42 (compl.) | Avisos do Keeper | ✅ A | investida com direção travada e aviso ≥ 0,30 s |
| AI43 | Pausa congela a IA | ✅ A | `AIIntegrationTest` (GameManager + ESC real): posições, vida, recargas, estados, tempo e decisões idênticos após 5 s |
| AI44 | Inventário congela a IA | ✅ A | estado INVENTORY forçado (a tela de inventário ainda não existe); volta a funcionar ao retomar |
| AI45 | Salas inativas não são processadas | ✅ A | nenhum controlador e nenhuma alteração nos inimigos de outras salas |
| AI46 | Limites de armazenamento | ✅ A | `MemoryTest`: 2000 eventos → memória imediata ≤ 24; histórico ≤ 50 com envelhecimento |
| AI47 | Personalidades com variação controlada | ✅ A | ±0,2 do perfil da espécie; fator de adaptação 0,8–1,2; muda a escolha |
| AI48 | Reprodutível com a mesma seed | ✅ A | 8 s de combate: trilhas idênticas com a mesma seed, diferentes com outra |
| AI49 | Estatísticas com dados reais | ✅ A | contagens batem com o rastreador; "dados insuficientes" sem dados; combate consolidado no Game Over |
| AI50 | Não compromete funcionalidades anteriores | ✅ A | 60 s de entradas aleatórias sem exceções; andar 5, arena trancada, fase com som, vitória, nova partida limpa; os 158 testes anteriores aprovados |

### Verificações visuais (janela real em Xvfb + teclado real via Robot)

| Verificação | Resultado | Imagem |
|---|---|---|
| F3: painel da IA (custo, perfil, padrão, estado/estratégia/utilidade/papel) + F4 (FOV, LOS, rota) | ✅ M | `docs/ia-diagnostico.png` |
| Golpe em área do Guardião com círculo de aviso | ✅ M | `docs/guardiao-golpe-area.png` |
| Mudança de fase: faixa "O GUARDIÃO ESTÁ SE ADAPTANDO", onda e partículas | ✅ M | `docs/guardiao-fase.png` |
| Investida com faixa de aviso + projéteis arcanos | ✅ M | `docs/guardiao-investida.png` |
| Vitória com relatório | ✅ M | `docs/vitoria.png` |
| Game Over com "O que a masmorra aprendeu sobre você" | ✅ M | `docs/game-over.png` |
| Som da mudança de fase | ⏳ | o contêiner não tem saída de áudio. O som é sintetizado (teste automatizado do PCM) e pedido na mudança de fase (AI50), mas **não foi ouvido** |

### Desempenho
Medido, não estimado: ver [`DESEMPENHO.md`](DESEMPENHO.md). Em resumo:
- 60 FPS de média (mínimo 59–60) em combate e contra o chefe;
- IA com média de 0,004–0,036 ms por quadro em até 16 inimigos.

## R01–R36 — Ressonância

| ID | Teste | Status | Onde |
|---|---|---|---|
| R01 | Três ataques válidos geram Vermelha | ✅ A | `ResonanceSystemTest`, `ResonanceIntegrationTest` (Espaço real) |
| R02 | Ataques no vazio não geram frequência | ✅ A | `ResonanceIntegrationTest`, `CombatSystemTest` |
| R03 | Intervalo excessivo reinicia a sequência | ✅ A | `ResonanceSystemTest` |
| R04 | Dano não bloqueado reinicia a sequência | ✅ A | `ResonanceSystemTest` |
| R05 | Esquiva perfeita gera Azul | ✅ A | `ResonanceSystemTest`, `DodgeBlockTest` (golpe real) |
| R06 | Esquiva sem ameaça não gera | ✅ A | `DodgeBlockTest` |
| R07 | Dois bloqueios válidos geram Cinza | ✅ A | `ResonanceSystemTest`, `ResonanceIntegrationTest` (Q real) |
| R08 | Bloqueio sem ataque não gera | ✅ A | `ResonanceIntegrationTest` (Q segurado 6 s) |
| R09 | Ataques pelas costas não são bloqueados | ✅ A | `DodgeBlockTest` (+ limites do arco 59°/61°) |
| R10 | Vermelha + Azul → Ruptura Carmesim | ✅ A | `ResonanceSystemTest` |
| R11 | Azul + Cinza → Véu Glacial | ✅ A | `ResonanceSystemTest` |
| R12 | Vermelha + Cinza → Colapso Titânico | ✅ A | `ResonanceSystemTest`, fluxo real no `ResonanceIntegrationTest` |
| R13 | Ordem não altera a combinação | ✅ A | `ResonanceSystemTest` (todas as ordens) |
| R14 | Iguais não combinam | ✅ A | `ResonanceSystemTest` (e renovação da duração) |
| R15 | Frequências expiram | ✅ A | `ResonanceSystemTest` |
| R16 | Habilidades expiram | ✅ A | `ResonanceSystemTest` |
| R17 | Habilidades consumidas após o uso | ✅ A | `ResonanceSystemTest`, `ResonanceIntegrationTest` |
| R18 | Pausa congela temporizadores | ✅ A | `ResonanceIntegrationTest` (ESC real, 15 s pausado) |
| R19 | Inventário congela temporizadores | ✅ A | `ResonanceIntegrationTest` (estado INVENTORY) e, desde a 0.5.0, I19 com a tecla I real |
| R20 | Ruptura atinge múltiplos inimigos | ✅ A | `ResonanceAbilitiesTest` |
| R21 | Ruptura respeita paredes | ✅ A | `ResonanceAbilitiesTest` |
| R22 | Véu aplica lentidão | ✅ A | `ResonanceAbilitiesTest` (sem acúmulo) |
| R23 | Lentidão removida corretamente | ✅ A | `ResonanceAbilitiesTest` (saída da área e expiração) |
| R24 | Colapso causa dano em área | ✅ A | `ResonanceAbilitiesTest` (e repulsão) |
| R25 | Colapso respeita obstáculos | ✅ A | `ResonanceAbilitiesTest` |
| R26 | Chefe resiste à lentidão e é imune à repulsão | ✅ A | `KeeperTest` com o Dungeon Keeper real: lentidão máx. 20%, sem repulsão e sem o atordoamento do Colapso, mas recebe o dano |
| R27 | Sem dano duplicado pelo mesmo ataque | ✅ A | `ResonanceAbilitiesTest`, `CombatSystemTest` |
| R28 | Sem combinações infinitas | ✅ A | `ResonanceSystemTest`, `ResonanceIntegrationTest` |
| R29 | Troca de sala não duplica habilidades | ✅ A | `ResonanceIntegrationTest` |
| R30 | Avançar de andar reinicia frequências | ✅ A | `ResonanceIntegrationTest` |
| R31 | Nova partida reinicia tudo | ✅ A | `ResonanceIntegrationTest` |
| R32 | Estatísticas registram as ações | ✅ A | `ResonanceIntegrationTest` (fluxo completo pelo teclado) |
| R33 | Recargas impedem abuso | ✅ A | `DodgeBlockTest` |
| R34 | Esquiva não atravessa obstáculos | ✅ A | `DodgeBlockTest` (parede e pilar) |
| R35 | Efeitos temporários removidos | ✅ A | `ResonanceAbilitiesTest` |
| R36 | Projétil não gera várias esquivas perfeitas | ✅ A | `DodgeBlockTest` |

## T01–T14 — Especificação original

| ID | Teste | Status | Onde |
|---|---|---|---|
| T01 | Iniciar nova partida | ✅ A | `GameManagerTest` |
| T02 | Mover nas quatro direções | ✅ A | `GameManagerTest`, `InputHandlerTest` |
| T03 | Colidir com parede | ✅ A | `CollisionSystemTest` |
| T04 | Gerar masmorra | ✅ A | `DungeonGeneratorTest` (300 seeds × 5 andares) |
| T05 | Atacar inimigo (dano único) | ✅ A | `CombatSystemTest` |
| T06 | Derrotar inimigo | ✅ A | `CombatSystemTest`, `VerticalSliceTest` |
| T07 | Coletar item → inventário | ✅ A | `ItemSystemTest` (ver I-tabela) |
| T08 | Equipar arma | ✅ A | `ItemSystemTest` |
| T09 | Usar poção | ✅ A | `ItemSystemTest` |
| T10 | Morrer | ✅ A | `VerticalSliceTest` |
| T11 | Avançar de andar | ✅ A | `VerticalSliceTest` |
| T12 | Derrotar chefe | ✅ A | `AIIntegrationTest` (AI50): Guardião derrotado → VITÓRIA → Enter → nova partida |
| T13 | Pausar | ✅ A | `GameManagerTest`, `ResonanceIntegrationTest` |
| T14 | Nova partida sem contaminação | ✅ A | `VerticalSliceTest`, `ResonanceIntegrationTest` |

## D01–D10 — Distribuição

Refeito na 0.4.0 no Linux: `jpackage --type app-image` (runtime de 83 MB), copiado para
`.../Pasta Com Espacos/DZ 040/` e executado com `env -i PATH=/nonexistent` → `SMOKE TEST: OK fps=60`, código 0.
O EXE do Windows **continua não gerado nem testado aqui** (etapas do workflow).

| ID | Teste | Status | Evidência |
|---|---|---|---|
| D01 | Maven compila sem erros | ⏳ | Maven Central bloqueado aqui; executado pelo workflow (`mvn clean verify`). Compilação `javac --release 17`: ✅ |
| D02 | Todos os testes aprovados | ✅ A (executor compatível) / ⏳ Maven | 245/245 aqui; via Maven no workflow |
| D03 | JAR inicia corretamente | ✅ A | 0.4.0: `java -jar DungeonZero.jar --smoke-test=4` → `OK fps=60 quadros=232 icones=4/4`, código 0 |
| D04 | Assets carregados após empacotamento | ✅ A | teste de fumaça no JAR: `icones=4/4` (lidos de dentro do JAR); `WindowIconsTest` |
| D05 | Portátil contém runtime Java | ◐ Linux ✅ / Windows ⏳ | `jpackage --type app-image` no Linux, com as mesmas opções: `lib/runtime` com `java.base` e `java.desktop` (83 MB). Windows: etapa D05 do workflow |
| D06 | EXE inicia em Windows sem Java | ⏳ | não é possível gerar/rodar EXE aqui. Equivalente no Linux ✅: lançador nativo com `env -i PATH=/nonexistent` (sem Java e sem JAVA_HOME) → OK, usando o runtime empacotado. Windows: etapa D06 do workflow |
| D07 | Funciona fora da pasta do código-fonte | ◐ Linux ✅ / Windows ⏳ | cópia em pasta temporária, diretório de trabalho `/` |
| D08 | Funciona em caminho com espaços | ◐ Linux ✅ / Windows ⏳ | `.../Pasta Com Espacos/Dungeon Zero Teste/` |
| D09 | Jogo fecha normalmente | ✅ A | o teste de fumaça fecha pelo evento WINDOW_CLOSING (mesmo caminho do botão X) → código 0 |
| D10 | Sem arquivos de desenvolvimento | ◐ Linux ✅ / Windows ⏳ | busca por `.java`, `.class` soltos, `pom.xml`, `src`, `test-classes`: nada encontrado |

## Verificações com teclado real (Robot + Xvfb)

Eventos de teclado reais (AWT), na janela do jogo:

| Ação | Resultado |
|---|---|
| Q pressionado / solto | `bloqueando=true` / `bloqueando=false` |
| A + Shift | `esquivando=true`, imagens residuais visíveis |
| Espaço com Colapso preparado | habilidade consumida, 26 de dano especial, onda + rachaduras + tremor |
| Espaço com Ruptura preparada | feixe vermelho/azul, inimigo atingido |
| Shift com Véu preparado | área criada; inimigos com ícone de lentidão |
| ESC / ESC | `PAUSED` / `PLAYING` |
| Desempenho | 60 FPS com partículas, áreas e efeitos ativos |

## Falhas encontradas e corrigidas durante o marco

| Falha | Causa | Correção |
|---|---|---|
| 5 testes antigos falharam | 3 por mudança intencional (golpe anunciado; Q e 'Z' passaram a existir); 2 por posicionamento errado nos testes novos | testes ajustados; nenhuma regra de jogo alterada |
| Dica do tutorial cobria a faixa de evento | posições sobrepostas | faixa movida para y=214; dicas ocultas fora do PLAYING |
| Espada do ícone ilegível em 16 px | contraste baixo | lâmina em silhueta escura |

## Falhas encontradas e corrigidas na etapa da IA (0.4.0)

| Falha | Causa | Correção |
|---|---|---|
| Confiança baixa em rotinas óbvias (AI03) | n-gramas contados como fração do total: as rotações de um ciclo dividiam o peso | confiança = previsibilidade do próximo passo × quantidade |
| Taxa de sucesso distorcida (AI46) | sucessos e falhas limitados separadamente em 50 | limite no total, com redução pela metade ao ultrapassar (proporção preservada) |
| Skeleton flanqueava logo no 1º golpe (teste R antigo) | golpe em recarga por 0,1 s deixava ATACAR indisponível | golpe que fica pronto em até 0,4 s conta como disponível (aproxima e espera) |
| Inimigo ficava na borda do Véu (AI35) | destino de fuga no limite da área; mesma estratégia não renovava o destino | margem de 16 px + novo destino ao chegar |
| Inimigo desistia no caminho (AI24) | perda de rastro em 7 s mesmo a caminho da última posição | desiste só após investigar (ou 20 s sem rever o jogador) |
| Investigação voltava a "perseguir" em ciclo (AI21) | nova decisão a cada 0,2–0,5 s | sem visão e investigando, mantém a investigação até o tempo acabar |
| Relatório final mostrava 0 combates após a derrota | combate em andamento não era consolidado | `AISystem.endRun()` no Game Over e na Vitória |
| Ordem de mapas não determinística (AI48) | `HashMap` com chaves de enum (hash por identidade) | `LinkedHashMap` no detector de padrões |


## F01–F10, X01–X14, C01–C13 — Expansão (etapas 1 a 3)

Executados com `runtests.sh` (JUnit via shim local): **382 testes, 0 falhas**.

| Grupo | Arquivo | O que cobre |
|---|---|---|
| F01–F10 | `utils/FoundationTest` | carga e validação do balanceamento, curva de poder, Criptas preservadas, biomas, bosses por andar, atributos e limites, velocidade de ataque, rampa das Cavernas |
| X01–X07 | `systems/ProgressionTest` | curva de XP, XP por inimigo/andar/elite, níveis múltiplos, nível máximo, sorteio sem repetição, esgotamento de melhorias |
| X08–X10, X13, X14 | `core/LevelUpIntegrationTest` | XP ao matar e limpar sala, desafio sem dano, tela de nível abre só com a sala limpa, escolha aplica e cura |
| X11a–c | `combat/CriticalHitTest` | crítico só com chance, multiplicador, sorteio único por golpe |
| X12 | `combat/DodgeBlockTest` | eficiência de bloqueio do atributo |
| C01–C10 | `combat/PostureTest` | postura do balanceamento, espada inicial quebra o esqueleto em 4 golpes, vulnerabilidade, recuperação, imunidade de chefe, preparação do espadão, interrupção (martelo sim, espada não), perfuração, identidade das categorias |
| C11–C13 | `items/ArmorClassTest` | classes de armadura, linhas de efeito e penalidades, Espadão no catálogo |

Ajustes em testes antigos (valores mudaram por regra nova, não por erro): fórmula de dano proporcional
(CombatSystemTest, DodgeBlockTest), velocidade inicial 190 (T02, armadura leve), esquiva com armadura pesada (P04),
salas limpas dão XP e abrem a tela de nível (R18, P08 resolvem as escolhas antes de seguir).

Verificação visual (capturas em Xvfb/headless, não sessão de jogo real): cartas de nível, selo "Nv", barra de XP,
"QUEBRA!" com onda e estrelas, barra de postura e anel de preparação do espadão.

## Expansão — etapas 4 a 10 (0.8.0 → 1.0.0)

Executados com `runtests.sh` (JUnit via shim local): **442 testes, 0 falhas**.

| Grupo | Arquivo | O que cobre |
|---|---|---|
| EL01–EL08 | `combat/EliteTest` | Guardião, Frenético (sem preparação abaixo do mínimo), Ressonante, aura e queda do Comandante, estilhaços do Corrompido, coordenação (andar 8, Comandante, teto 4) |
| EL09–EL10 | `dungeon/EliteRollTest` | modificadores liberados por andar; um Comandante por sala |
| L01–L07 | `items/EconomyTest` | loot das Criptas idêntico ao anterior, raridades das Cavernas, andar mínimo dos itens, raridade de reserva, proteção contra azar, acessórios com atributos |
| L08–L11 | `shop/ForgeTest` | forja (+2 por nível na espada inicial, limites por andar, preço), sem ouro não cobra, ataque real aumenta, estoque das Cavernas |
| K01–K02 | `ai/KeeperTest` | combo investida + onda da fase 2 com postura exposta; investida já na fase 1 |
| V01–V12 | `ai/CavernEnemiesTest` | comportamento de cada espécie, sprites recortados, variantes mais fortes, frente do Sentinel, proteção de cristal, golpe pelas costas, bando de golems, áreas do Void Caster, investida do Crawler, recuo do Stalker, postura exposta do Knight |
| Z01–Z05 | `systems/CorruptionTest` | limite e efeito Corrompido, penalidades, acúmulo e resistência, áreas do vazio, Poção de Purificação |
| Z06–Z08 | `dungeon/CavernGenerationTest` | só inimigos das Cavernas nos andares 6+, Criptas intactas, entrada gradual das espécies |
| Z09 | `core/CavernIntegrationTest` | poça do Corrupted Slime dentro do jogo |
| B01–B09 | `ai/CavernBossTest` | chefes por andar, fases e ataques do Cavaleiro, Mantenedor e Malakar, onda de choque, recompensas, quadros recortados |
| M16 | `core/MenuTest` | escala da interface e Reduzir tremor: valem na hora e são salvos |
| H01–H02 | `systems/FeedbackTest` | hitstop e tremor reduzido |
| C23–C24 | `combat/OverlapHitTest` | inimigo sobreposto ao jogador é atingido em qualquer direção; inimigo atrás continua fora |
| BB01–BB02 | `core/BalanceBotTest` | bot com a espada inicial passa dos andares 1–5 (3 sementes); build equilibrada vence o Cavaleiro (2 de 3) |

Testes antigos ajustados por regra nova: AI42 (Keeper com 2 fases), AI50 (vitória só no Malakar, andar 20),
SI06 (Keeper abre a escada), regras de saída do `DungeonGeneratorTest` (escada na arena do chefe), E10 da economia
(Chrys vende acessórios), F01 (campanha de 20 andares), M06 (opções com 7 itens), andar inválido do gerador (21).

Os IDs dos elites eram E01–E10 durante o desenvolvimento e colidiam com os da economia (E01–E13): passaram a
EL01–EL10.

### Balanceamento por simulação

Não é teste de aprovação: é medição. Ver [`BALANCEAMENTO.md`](BALANCEAMENTO.md). Não houve sessão de jogo com
pessoas.

### Verificação visual

Capturas renderizadas sem janela (headless), **não** sessões de jogo: andares 8 e 9 das Cavernas, os três chefes
das Cavernas em todas as fases, forja e acessórios, HUD em 100% e 130%. Arquivos em `docs/` (ver
[`EXPANSAO.md`](EXPANSAO.md)).

### Não verificado

- FPS numa janela real nos andares 6–20: não medido. Foi medido o custo por quadro (lógica + desenho fora da tela)
  nos andares 9, 14, 19 e 20: média de 6 ms, p99 até 16,3 ms, picos isolados até 57 ms
  ([`DESEMPENHO.md`](DESEMPENHO.md)).
- Jogo real com teclado em janela para os andares novos.

## M17–M18 — Tela cheia (1.0.1)

| Teste | Arquivo | O que cobre |
|---|---|---|
| M17 | `core/MenuTest` | tela cheia ligada por padrão; Opções e F11 alternam, avisam a janela e gravam |
| M18 | `core/MenuTest` | 1.0.2: em 1920×1080 o mundo visível vira 1138×640 (16:9, sem distorcer), telas de 960×640 centralizadas com fundo cobrindo o monitor, arte do menu ocupando o monitor; cliques no menu inicial e nas Opções caem nos botões certos |

Verificação em janela real (Xvfb 1920×1080, teclado e mouse via `java.awt.Robot`), 1.0.2: menu inicial, Opções,
jogo, inventário e pausa cobrindo o monitor inteiro, cliques nos botões certos e 60 FPS no diagnóstico (F3). Não foi
verificado no Windows nem com escala de exibição do Windows diferente de 100%.

## SV01–SV07, H03–H04, D11 — Partida salva, HUD e atalho (1.0.3)

| Teste | Arquivo | O que cobre |
|---|---|---|
| SV01 | `core/RunSaveTest` | fechar e reabrir: "Continuar" volta ao andar 3 refeito igual (salas, inimigos e baús), com nível, melhoria, ataque, defesa, vida, ouro, poções, forja +2, efeito ativo e Tecelagem; fechar não conta como abandono |
| SV02 | `core/RunSaveTest` | morrer apaga a partida salva |
| SV03 | `core/RunSaveTest` | novo jogo por cima: a salva conta como abandonada e é substituída pelo andar 1 |
| SV04 | `core/RunSaveTest` | arquivo danificado: não carrega, volta ao menu e é apagado |
| SV05 | `core/RunSaveTest` | filtro de desserialização recusa classes inesperadas; sorteador continua do mesmo ponto |
| SV06 | `core/RunSaveTest` | sem pasta de opções o jogo não grava e segue normal |
| SV07 | `core/RunSaveTest` | cada andar novo sobrescreve o ponto de salvamento |
| H03 | `ui/HudCoverTest` | personagem no canto inferior direito: painel de Ressonância a 28%; longe: opaco |
| H04 | `ui/HudCoverTest` | posição da sala convertida para o HUD (margem da tela cheia, escala 130%) |
| D11 | workflow do Windows | o script da versão portátil cria o atalho na Área de Trabalho e o jogo abre por ele |

Verificação com o JAR numa janela real (Xvfb 1920×1080, mouse via `java.awt.Robot`): novo jogo, janela fechada pelo
botão de fechar, jogo reaberto, "Continuar" habilitado e carregando o mesmo andar (mesmo mapa); nenhuma partida
abandonada registrada. D11 só roda no GitHub Actions (Windows).

## SV08–SV10 — Salvamento automático no ponto exato (1.0.4)

| Teste | Arquivo | O que cobre |
|---|---|---|
| SV08 | `core/RunSaveTest` | andar 7: inimigo morto não volta, ferido continua com a mesma vida, mesma sala e posição, ouro, item e moedas no chão, baú aberto continua aberto |
| SV09 | `core/RunSaveTest` | sem fazer nada, o jogo grava sozinho em até 15 s de jogo, com o tempo atual |
| SV10 | `core/RunSaveTest` | fechar o jogo grava a posição e o ouro na hora |

SV01–SV07 continuam valendo (agora esperam a gravação em segundo plano com `flushSaves`). Verificação com o JAR
(Xvfb 1920×1080, Robot): novo jogo, andar com o teclado, esperar 17 s, matar o processo sem fechar a janela,
reabrir e "Continuar": mesmo andar e mesma posição do último salvamento automático.

## SV11–SV12, D12 — Salvar ao fechar (1.0.5)

| Teste | Onde | O que cobre |
|---|---|---|
| SV11 | `core/RunSaveTest` | reabrir com partida salva: menu em "Continuar" e "Partida salva: Andar 2 …" |
| SV12 | `core/RunSaveTest` | arquivo principal estragado: carrega pela cópia de reserva e registra no `save.log` |
| D12 | workflow do Windows | EXE real: `--save-check=write` (novo jogo, anda com a tecla D, fecha pela janela) e `--save-check=verify` (reabre, Continuar; código 0 só se a partida voltar com o tempo de jogo gravado) |

Verificação local com o JAR (Xvfb 1920×1080): write → fechou pela janela em 3,8 s de jogo, posição 63,313; verify →
"Continuar" disponível, menu "Partida salva: Andar 1 · 18/12 03:51", partida carregada na posição 63,313.

## SV13 — Partida jogada de verdade recarrega (1.0.6)

| Teste | Arquivo | O que cobre |
|---|---|---|
| SV13 | `core/RunSaveTest` | o bot joga 3 andares (estatísticas de combate preenchidas), fecha, e a partida recarrega igual; **falha sem a correção** do filtro (verificado revertendo a correção) |

Teste entre processos (fora da suíte, `devtools/hsv/CrossProcess`): gravar num processo Java e carregar em outro, com
partidas reais do bot: antes da correção 0 de 9 carregavam; depois, 16 de 16 (sementes 1001–1004, andares 2, 6, 11,
16). Verificação com o JAR em janela real (`--save-check`, agora golpeando): write → fechou com 3,9 s de jogo na posição
908,329; verify → "Continuar" carregou na mesma posição.

## D13 — Instalador Inno Setup (1.0.7)

Só no workflow do Windows: instala em silêncio (`/VERYSILENT /TASKS=desktopicon`) sem administrador; confere
`DungeonZero.exe`, `runtime\bin\java.dll`, `app\DungeonZero.jar`, o desinstalador e os atalhos (Área de Trabalho e
menu Iniciar); abre o jogo instalado com `--smoke-test=5`; desinstala e confere que o jogo e o atalho saíram. Não dá
para reproduzir aqui o erro do Wallpaper Engine (precisa do programa aberto no PC do jogador).
