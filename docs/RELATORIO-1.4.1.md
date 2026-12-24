# Relatório de aceite — Dungeon Zero 1.4.1 "Identidade e Acabamento"

Data: 24/12/2026. Ambiente de trabalho: contêiner Linux x86-64, OpenJDK 21 (`javac --release 17`), 2 vCPUs, sem
placa de vídeo, sem saída de som, sem Windows e sem controle físico. Capturas e GIFs feitos com o renderizador do
próprio jogo numa tela virtual (Xvfb).

**Como ler este relatório:** cada item diz o que foi feito, como foi verificado e o que **não** foi verificado.
Funcionalidades parciais são descritas pelo que têm e pelo que falta — sem selo genérico de "concluído".

Escopo respeitado: 30 andares, 3 biomas, 6 chefes, 14 categorias de armas; sem história, sem NPC novo, sem
diálogo novo, sem andar 31; checkpoints, Ressonâncias, Cadência e salvamentos anteriores preservados (testes antigos
passando); Java 17 + Swing + Maven; nada recriado do zero. Nenhum serviço externo, API de modelo de linguagem ou
conexão com a internet é usado pelo jogo ou pela geração dos assets.

---

## 1. Resumo

| Área | Situação real |
|---|---|
| Protagonista | **Modelo D — Assimétrico** a partir das duas referências aprovadas, ~64 px, 47 quadros, arma na mão nas 14 categorias. Tronco corrigido em 24/12 (ver 3.1). Limites na seção 6.1 |
| Inimigos das Cavernas e da Fundição (18) | **Parcial:** clipes novos (quebra de postura, atordoamento com estrelas, mortes por anatomia) e camada de efeitos desenhada por quadro; a arte base continua a das imagens oficiais movida por partes, **não redesenhada** |
| Seis chefes | Mecânicas novas em todos, sem aumento de vida, todo perigo novo anunciado (≥ 0,30 s); apresentação em faixas de cinema. Sprites do Cavaleiro, Mantenedor e Malakar **iguais aos da 1.1** |
| Salas | 8 layouts novos (2 Criptas, 4 Cavernas, 2 Fundição), testados em 8 sementes × 30 andares |
| Mercadores | respiração em 4 tempos e gesto de trabalho próprio de cada um; komodo com respiração, cauda e língua; arte aprovada preservada |
| Guia de arte | `docs/GUIA-DE-ARTE.md` reescrito como guia definitivo |
| Balanceamento | sem rebalanceamento geral; **1 defeito de jogo achado e corrigido** (esquiva contra golpes do chão) e estratégia do bot revista; tabelas na seção 7 |
| Áudio | contracanto, variações de ritmo, rufo de combate, 2 temas novos de chefe, mixagem medida, 19 efeitos novos e 3 revistos — **não ouvido** |
| Controle | troca de botões, ícones, sensibilidade, dispositivo em uso, desconexão — **testado só com controle simulado** |
| Desempenho | pico do andar 30 achado e corrigido; heap inicial 768 → 256 MB; folhas 111 → 39 MB — **medido só no Linux** |
| Testes | **731 testes, 731 aprovados, 0 falhas** (684 da 1.4.0 + 47 novos) |
| Pacotes | JAR gerado e teste de fumaça aqui; **Setup.exe e Portable.zip dependem do envio ao GitHub (autorização pendente)** |

---

## 2. Alterações efetuadas

Detalhe por marco em `docs/ALTERACOES.md`. Resumo:

- **Marco 1 — Direção de arte e protagonista.** Herói Modelo D: quadros pixelizados das referências aprovadas
  (`tools/art/reference/heroi-modelo-d.png` e `heroi-animacoes-d.png`) com média por área, paleta de 48 cores tirada
  das próprias referências e contorno de 1 px; atlas `assets/hero/hero_frames.png` (47 quadros, células 128 × 80,
  âncora nos pés) e 496 clipes; 45 armas desenhadas na mão em 32 ângulos a partir do ícone de cada uma
  (`held_weapons.py`, RotSprite). Caixa de colisão (20 × 14) e alcance dos golpes **inalterados**. Guia de arte
  definitivo. Código antigo do herói removido (`HeroFrames`, scripts e 39 PNGs).
- **Marco 2 — Inimigos.** Camada de efeitos por quadro (`anim_fx.py`) nas 18 criaturas; clipe novo de quebra de
  postura e atordoamento em laço; Criptas e Keeper com estrelas e estilhaços.
- **Marco 3 — Chefes.** Guardião, Cavaleiro, Mantenedor, Malakar, Varkos e Axioma com padrões novos (seção 6.3);
  cartões de apresentação; "GUARDA ABERTA" na barra do chefe.
- **Marco 4 — Salas e mercadores.** 8 layouts novos assimétricos sorteados por bioma; surgimento no piso mais perto do
  centro em salas sem ponto de entrada; gestos dos mercadores e do komodo.
- **Marco 5 — Áudio e controle.** Ver seções 10 e 11.
- **Marco 6 — Estabilidade, desempenho, testes, documentação e pacote.** Quadros de animação recortados; luz dos
  perigos limitada (fim do pico do andar 30); `-Xms256m`; **correção da esquiva contra golpes do chão**; testes novos;
  documentação; versão 1.4.1 em `pom.xml`, scripts, instalador e manifesto.
- **Pedido de 24/12 — "o personagem está sem o tronco":** corrigido no pipeline do herói (seção 3.1).

---

## 3. Pendências herdadas da 1.4.0 e o que aconteceu com cada uma

Fonte: seções 13, 14, 15 e 17 de `docs/RELATORIO-1.4.0.md`.

| # | Pendência da 1.4.0 | Situação na 1.4.1 | Evidência |
|---|---|---|---|
| H1 | Herói "simplificado demais" em relação aos conceitos | **Resolvida no visual, com limites de animação** — Modelo D das referências aprovadas, ~64 px; o tronco que faltava em parte dos quadros foi corrigido em 24/12 | `heroi-referencia-x-jogo-1.4.1.png`, `heroi-movimento-1.4.1.gif`, `heroi-armas-1.4.1.gif`; HM01–HM08 |
| H2 | Animações das Cavernas e da Fundição eram as folhas da 1.1/1.2 | **Parcial** — clipes novos (postura, atordoamento, mortes) e efeitos por quadro; o corpo continua o recorte oficial movido por partes (não redesenhado quadro a quadro) | `inimigos-1.4.1.gif`, `inimigos-antes-depois-1.4.1.png`; EA01–EA05 |
| H3 | Chefes das Cavernas com os recortes animados da 1.1 | **Parcial** — mecânicas, avisos e apresentação novos; os sprites do Cavaleiro, do Mantenedor e do Malakar são os mesmos | `chefes-1.4.1.png`; BD01–BD10 |
| H4 | Mercadores com os gestos da 0.6 | **Resolvida, com limite** — respiração em 4 tempos e gesto de trabalho em 4 quadros por mercador; os objetos (frasco, adaga, frequências) são pixels novos pequenos sobre a arte aprovada; o gesto da Chloe não usa a forja da cena | `mercadores-1.4.1.gif`, `mercadores-quadros-1.4.1.png`; MR01–MR04 |
| H5 | Geometria das salas igual à da 1.3 | **Resolvida em parte** — 8 layouts novos entram no sorteio de cada bioma; os antigos continuam | `salas-1.4.1.png`; LR01–LR05 |
| H6 | Sem troca de botões do controle; dicas só com o nome do botão | **Implementada e testada com controle simulado** — troca das 8 ações, ícones desenhados, sensibilidade, dispositivo em uso, desconexão | `controle-1.4.1.png`; PD01–PD06 |
| H7 | Controle físico no Windows nunca testado | **Continua pendente** — não há Windows nem controle aqui | — |
| H8 | Som não ouvido | **Continua pendente** — mudanças verificadas por medição | AU01–AU06; `MusicLoudness`; prévias em MP3/WAV |
| H9 | Animações e desempenho não vistos numa tela real / no Windows | **Continua pendente** | — |
| H10 | P22: memória acima do limiar de marcação do G1 (folhas inteiras, ~190 MB de objetos grandes) | **Resolvida com medição** — quadros recortados (folhas 111 → 39 MB); memória viva depois da coleta ~175 MB; ciclos de marcação 0–3 por partida | `DESEMPENHO.md` 1.4.1; EA05 |
| H11 | Quadro residual de 47,4 ms (pausa Young de 37,9 ms) | **Investigado; não se repetiu** em 4 rodadas (nenhuma pausa > 15 ms durante o jogo) — com uma rodada por configuração não dá para provar que não volta | `DESEMPENHO.md` 1.4.1 |
| H12 | Heap inicial de 768 MB | **Revisto: 256 MB**, com medição das duas configurações | `DESEMPENHO.md` 1.4.1 |
| H13 | Besta com a maior taxa de mortes | **Causa achada e corrigida** (defeito da esquiva + estratégia do bot): 50% → 75%, mortes no Malakar 9 → 3; continua a que mais apanha da onda | `BALANCEAMENTO.md` 1.4.1; HD01–HD03 |
| H14 | Manoplas acima da faixa na arena | **Acompanhada** — 65% no experimento por categoria; arena não rodada de novo (nenhum valor de arma mudou) | `BALANCEAMENTO.md` 1.4.1 |
| H15 | Raridade elevada vence quase sempre (98%) | **Analisada** — o número alto vem do bot em geral (evolução equilibrada 85–95%) e não da raridade (atributos quase iguais aos de quem forja o que acha); nada enfraquecido | `BALANCEAMENTO.md` 1.4.1 |
| H16 | Playtest com pessoas | **Não feito** | roteiro `docs/PLAYTEST-1.4.md` continua válido |
| H17 | Links dos artefatos do GitHub Actions | **Pendente de autorização** — nada foi enviado ao GitHub; as versões 1.3, 1.4 e 1.4.1 estão só neste ambiente | seção 12 |
| H18 | Tutoriais e menu inicial mantidos | Mantidos (menu aprovado não alterado); as dicas agora mostram os botões escolhidos com ícone | PD05 |

### 3.1 Pedido de 24/12: herói sem tronco

O peitoral do Modelo D é quase preto na referência, **mais escuro que o fundo**. A máscara de recorte descartava
esses pixels; a parte cinza do peito ficava solta e saía como "resto pequeno". Nos quadros de andar, golpe, esquiva,
bloqueio e dano o cachecol encostava no cinto, e as vistas de costas e de lado do parado perdiam braços e ombreiras.
Correção em `tools/art/hero_ref.py`: a silhueta é fechada (fechamento morfológico + preenchimento de buracos), entra
só o interior de verdade (corpo em 3 das 4 direções e sempre com corpo embaixo), a espada desenhada na referência
continua fora (guarda, cabo e ponta) e nada passa da sola de antes. Paleta, enquadramento, âncora dos pés, mãos e
ângulos das armas ficaram idênticos (`hero_clips.properties` byte a byte igual). Os 47 quadros foram conferidos um a
um; HM01–HM08 passam. Antes x agora em `docs/heroi-referencia-x-jogo-1.4.1.png`.

---

## 4. Pendências resolvidas nesta versão (com evidência)

H1 (visual), H4, H6 (com controle simulado), H10, H12, H13 (causa), e o pedido do tronco. Também resolvido um
**defeito que não estava listado**: a invulnerabilidade da esquiva não valia contra golpes únicos do chão (seção 7).
As pendências H2, H3 e H5 tiveram avanço **parcial**, descrito acima; H7, H8, H9, H16 e H17 continuam abertas.

---

## 5. Comparações visuais

| Arquivo (em `docs/`) | O que mostra |
|---|---|
| `heroi-referencia-x-jogo-1.4.1.png` | referência aprovada x quadros do jogo; andar e corte **antes x depois** da correção do tronco |
| `heroi-movimento-1.4.1.gif` / `-lento.gif` | herói no jogo: andar nas 4 direções, parado, bloqueio, esquiva (velocidade real e reduzida) |
| `heroi-armas-1.4.1.gif` / `-lento.gif` | as 14 categorias golpeando para a direita e para baixo, no renderizador do jogo |
| `inimigos-1.4.1.gif` / `-lento.gif` | as 18 criaturas: parado, andar, preparo, ataque, recuperação, dano, quebra de postura, atordoado, morte |
| `inimigos-antes-depois-1.4.1.png` | 1.4.0 (do JAR da 1.4) x 1.4.1, mesmo quadro, por criatura |
| `chefes-1.4.1.png` | os seis chefes com os padrões novos e o cartão de apresentação |
| `chefe-axioma-recalibracao-1.4.1.gif`, `chefe-axioma-sintese-1.4.1.gif` | Recalibração (faixa livre) e Síntese do Axioma em movimento |
| `salas-1.4.1.png` | os 8 layouts novos |
| `mercadores-1.4.1.gif`, `mercadores-quadros-1.4.1.png` | gestos de trabalho, respiração e komodo; quadros lado a lado com a arte aprovada |
| `controle-1.4.1.png` | tela do controle e dicas com ícones (controle simulado) |

Os GIFs dos inimigos são montados das folhas do jogo (mesmos quadros e durações dos clipes), não de uma partida;
os do herói, chefes e mercadores são do renderizador do jogo. **Nenhum foi visto numa tela real.**

---

## 6. Lista individual das animações revisadas

### 6.1 Protagonista (Modelo D)

| Estado | Quadros | Situação |
|---|---|---|
| Parado (4 vistas) | figura do turnaround + respiração | feito |
| Andar (4 direções) | 4 quadros próprios da referência por direção | feito (tronco corrigido) |
| Correr | quadros do andar acelerados | **limite:** sem quadros próprios de corrida |
| Esquiva | lado: 4 quadros da referência; frente/costas: andar agachado | **limite** em frente/costas |
| Bloqueio, bloqueio perfeito (aparo), contra-ataque | 4 quadros de bloqueio + clipes de aparo e contra-ataque | feito |
| Dano, morte | 2 + 2 quadros (pose de lado) | feito; morte só na pose lateral |
| Poção, ativação de Ressonância | pose própria (de lado) | feito; sem variação por vista |
| Ataques (preparo, pesado, golpe A/B, recuperação) e especiais das 14 categorias | direita: 4 quadros de corte + estocada; esquerda: espelho; cima/baixo: corpo do andar + arma no ângulo da coreografia | **limite:** golpes para cima/baixo usam o corpo do andar; esquerda é espelho |
| Arma na mão | 45 armas × 32 ângulos, mão e ângulo por quadro | feito (HM02, HM06) |

### 6.2 Inimigos das Cavernas e da Fundição

Em todas: corpo = recorte oficial movido por partes (como na 1.1/1.2); **novo na 1.4.1** = efeitos desenhados por
quadro, clipe de quebra de postura (uma vez), atordoamento em laço com estrelas e morte pela anatomia.

| Criatura | Clipes | Quadros | Novo na 1.4.1 |
|---|---|---|---|
| Corrupted Slime | parado, andar, correr, preparo, ataque, recuperação, dano, atordoado, postura, morte, especial | 62 | bolhas; morte em respingo |
| Crystal Bug | idem | 64 | brilho nos cristais; morte em estilhaços |
| Corrupted Skeleton | idem + preparo/ataque para cima e para baixo | 86 | brasas violeta |
| Corrupted Goblin | idem (8 direções de golpe) | 86 | brilho dos cristais |
| Corrupted Golem | parado … especial | 64 | brilho, poeira; morte desmoronando |
| Crystal Crawler | parado … especial | 64 | brilho; morte em estilhaços |
| Corrupted Knight | com golpes para cima/baixo | 86 | brilho e brasas |
| Void Caster | com golpes para cima/baixo | 86 | partículas do vazio; morte em partículas |
| Corrupted Stalker | com golpes para cima/baixo | 86 | fiapos escuros, brilho; morte em partículas |
| Crystal Sentinel | parado … especial | 64 | brilho, poeira; morte desmoronando com lascas |
| Vigia de Bronze | com golpes para cima/baixo | 86 | calor, runas; morte em faíscas |
| Rastejante de Rebites | com golpes para cima/baixo | 86 | calor, engrenagem girando; faíscas |
| Arpoador de Cobre | com golpes para cima/baixo | 86 | calor, corrente; faíscas |
| Fole de Escória | com golpes para cima/baixo | 88 | calor, engrenagem, gotas de escória; desmoronar |
| Sino Rachado | com golpes para cima/baixo | 88 | runas, ondas do sino; estilhaços |
| Prensador de Ferro | com golpes para cima/baixo | 88 | calor, duas engrenagens, vapor; desmoronar |
| Tecelão de Correntes | com golpes para cima/baixo | 86 | calor, corrente, runas; partículas |
| Espelho de Mercúrio | com golpes para cima/baixo | 88 | onda de mercúrio, runas; estilhaços |

Criptas (Slime, Skeleton, Goblin e Keeper, redesenhados na 1.4): ganharam estrelas e estilhaços na postura.

### 6.3 Chefes

| Chefe | Mecânica nova (sem aumento de vida) | Animação |
|---|---|---|
| Dungeon Keeper (5) | réplica anunciada 0,5 s na fase 1; brecha de 0,9 s no fim da sequência | quadros da 1.4 + estrelas/estilhaços |
| Cavaleiro Profanado (10) | duelista: golpe retardado a cada três; punição do golpe no vazio (investida anunciada 0,45 s); recuo + investida na fase 2 | **sprite igual ao da 1.1** |
| Mantenedor Fúngico (15) | micélio que cresce dos esporângios e seca ao quebrá-los; esgotado após a Infestação | **sprite igual ao da 1.1** |
| Malakar (20) | pulsos dos cristais em rodízio; Colapso com implosão e rachaduras; Ressonância prolonga o núcleo exposto | **sprite igual ao da 1.1**; implosão com desenho de cristal |
| Varkos (25) | manômetro de pressão; descarga anunciada em cruz/diagonal; relé alivia | engrenagens, vapor na folha |
| Axioma (30) | Recalibração (parede com faixa livre, sem frestas); Síntese dos cinco chefes; anéis que ressoam | runas, engrenagens, ondas na folha; som próprio |

Duração mediana com o bot (evolução equilibrada): 26, 40, 46, 55, 37 e 69 s.

### 6.4 Mercadores

| Personagem | Respiração | Gesto de trabalho | Preservado |
|---|---|---|---|
| Luke | 4 tempos | ergue e gira um frasco (4 quadros) | arte aprovada (≥ 88% igual, MR01) |
| Chloe | 4 tempos | afia uma adaga no balcão, brilho e faíscas (4) | cabelo com pintura azul e piercing (MR02) |
| Chrys | 4 tempos | gira as três frequências nas cores das Ressonâncias (4) | cabelo preto, aparência original |
| Dragão-de-komodo | 4 tempos | cauda em 4 quadros, língua em 3, "sente o ar" no descanso | aparência original |

---

## 7. Balanceamento

Tabelas completas e análise em `docs/BALANCEAMENTO.md` (seção 1.4.1); dados em
`docs/balanceamento-1.4.1-categorias.csv` e `docs/balanceamento-1.4.1-classica.csv`. Resumo:

- **Nenhum valor de arma ou armadura mudou; nenhuma vida de chefe mudou.**
- **Defeito corrigido:** a esquiva não protegia de golpes únicos do chão (onda de choque, cristais, explosões,
  prensas, ecos). Achado ao separar o dano do Malakar por mecanismo: a besta levava 2 948 de dano da onda contra 760
  da espada. Teste HD01–HD03 (falham sem a correção — conferido).
- **Bot revisto (ferramenta):** não começa golpe novo com um anel de onda a menos de 110 px e esquiva para dentro.
- Experimento por categoria (20 seeds): de 60% (rapier) a 95% (espadão, espada); **besta 50% → 75%** e mortes dela
  no Malakar **9 → 3**. Martelo e foice 90%; manoplas 65%; sabre 75%; lança 70%.
- Perfis: evolução equilibrada 95%; raridade elevada 95%; recompensas desfavoráveis 0% (andar médio 19,8) — a
  campanha continua exigindo evolução. A raridade elevada **não** é o que faz vencer (ATK/DEF quase iguais aos de
  quem forja o que acha), então nada raro foi enfraquecido.
- Com 20 seeds, diferenças de até ~15 pontos são ruído (seção de limites do `BALANCEAMENTO.md`).
- **Nenhum teste com pessoas.**

---

## 8. Testes

Executados no Linux, sem tela, com o executor compatível com JUnit 5 (`devtools/runtests.sh`):
**731 testes, 731 aprovados, 0 falhas.** Os 684 da 1.4.0 continuam na suíte; 47 novos:

| Grupo | IDs | Classe |
|---|---|---|
| Protagonista Modelo D | HM01–HM08 | `HeroModelD141Test` |
| Inimigos | EA01–EA05 | `EnemyAnim141Test` |
| Chefes | BD01–BD10 | `BossDepth141Test` |
| Salas | LR01–LR05 | `RoomLayouts141Test` |
| Mercadores | MR01–MR04 | `Merchants141Test` |
| Áudio | AU01–AU06 | `Audio141Test` |
| Controle | PD01–PD06 | `Pad141Test` |
| Esquiva x golpes do chão | HD01–HD03 | `HazardDodge141Test` |

Testes antigos ajustados (comportamento esperado mudou, justificado em `docs/TESTES.md`): `AssetManagerTest`
(herói novo) e `CombatSoundTest` CS01 (23 sons de combate). Nenhum teste removido; nenhum resultado alterado para
esconder falha. Dependências entre pacotes: sem ciclos (`cycles.py`).

**Testes visuais** (seção 5): todos os inimigos (folhas), os seis chefes, as 14 categorias, os três biomas (salas),
os três mercadores, HUD e cartões de chefe, tela do controle — numa tela virtual. **Menus e checkpoints** foram
verificados pelos testes automáticos existentes (menu, opções, checkpoints CP01–CP19, SS01–SS08), não por captura
nova. **Não testável aqui:** tela real, Windows, controle físico, som audível, gravação de partida com pessoa.

**JAR:** `DungeonZero.jar` (24,7 MB, versão 1.4.1 no manifesto) montado aqui com as classes compiladas, os recursos e
a JNA. Teste de fumaça (`java -jar DungeonZero.jar --smoke-test=5`, abre, roda 5 s e fecha) numa tela virtual:
**OK** com `-Xms768m` e com `-Xms256m` (laço ativo, 4/4 ícones, estado MENU). Abrir + rodar 5 s + fechar: 8,4–8,6 s
contra 7,8–8,0 s do JAR da 1.4.0 no mesmo ambiente — cerca de 0,5 s a mais, provavelmente o recorte dos quadros ao
carregar (não isolado). O contador de quadros do teste de fumaça numa tela virtual **não** é medida de FPS no Windows.

---

## 9. Desempenho

Detalhes em `docs/DESEMPENHO.md` (seção 1.4.1). Linux, 2 vCPUs, Xvfb, renderização por software.

- **Pico novo achado e corrigido:** no Axioma, a onda de choque acendia um disco de luz de até ~300 px e a varredura
  somava ~190 luzes → 16 quadros acima de 33 ms (máx. 77,6) no andar 30. Depois: 0.
- **Duas sementes × 7 andares × 2 configurações (~83 mil quadros cada):** acima de 33 ms — `-Xms768m`: 0;
  `-Xms256m`: 1 (33,2 ms). Médias 6–9 ms neste ambiente (o JAR da 1.4 mede igual aqui hoje).
- **Memória:** folhas de animação 111 → 39 MB; memória viva depois da coleta ~175 MB; heap comprometido 409–524 MB
  com `-Xms256m` contra 770 MB fixos com `-Xms768m`. **A versão empacotada passa a usar `-Xms256m`.**
- **47,4 ms da 1.4:** não se repetiu (nenhuma pausa do coletor > 15 ms durante o jogo nas 4 rodadas).
- **Não medido:** Windows, FPS numa janela real, computador modesto real. Nada aqui permite afirmar 60 FPS no Windows.

---

## 10. Áudio

**Ninguém ouviu** o resultado (sem saída de som aqui). Verificado por medição (AU01–AU06, `MusicLoudness`).

- Trilhas: contracanto (palheta) em cânone nas seções de desenvolvimento; percussão diferente por seção; clímax sobe
  um tom; rufo curto ao entrar em combate; temas novos do **Cavaleiro (Duelo)** e do **Mantenedor (Infestação)**.
- Mixagem: chefes de +3,8–6,6 dB para +2,6–3,6 dB acima do combate da região (ainda mais intensos que a exploração).
- Efeitos: 19 novos (impacto pesado, perfuração, cinco vozes de criatura, passo, rolamento, três Ressonâncias e a
  liberação, prensa, vapor, cristal, varredura e Síntese do Axioma) e 3 revistos (lâmina leve, bloqueio, quebra de
  postura); voz da criatura ao começar o preparo do golpe; legendas novas.
- **Autoria:** todo o áudio é sintetizado pelo código do jogo (`docs/AUDIO-LICENCAS.md`); nenhum arquivo de terceiros.
- **Prévias:** `DungeonZero-1.4.1-previas-audio.zip` — 13 trilhas de 90 s em MP3, 39 efeitos em WAV, mostruário dos
  efeitos e `LEIA-ME.txt` com a autoria.

---

## 11. Controle

Implementado (XInput no Windows, via JNA): troca dos botões das 8 ações (Start e direcional fixos; trocar para um
botão ocupado troca os dois de lugar), sensibilidade do analógico (baixa/média/alta) e zona morta, tela própria com
captura do botão, ícones desenhados dos botões nas dicas do HUD e do tutorial, linha do dispositivo em uso, aviso ao
conectar, desconexão pausa o jogo e solta todas as ações, teclado e controle ao mesmo tempo, navegação dos menus pelo
direcional. Opções de acessibilidade anteriores preservadas.

**Verificação:** PD01–PD06 com um controle **simulado** (estados XInput injetados). **O suporte físico não foi
validado** — não há controle nem Windows neste ambiente.

---

## 12. Links de instalação

**Pendente.** Nada foi enviado ao GitHub: as versões 1.3, 1.4 e 1.4.1 existem só neste ambiente. Com autorização,
o envio dispara o workflow `windows-release.yml`, que compila e testa no Windows (`mvn verify`), gera
`DungeonZero-Setup.exe`, `DungeonZero-Windows-x64-Portable.zip` (ambos com o Java incluído via `jpackage`) e
`DungeonZero.jar`, e publica os três como artefatos da execução. **Nenhum executável foi criado ou testado aqui.**
Nenhuma Release definitiva será publicada sem autorização.

---

## 13. Limitações reais

- Nada foi visto numa tela real, ouvido, jogado com controle físico ou medido no Windows.
- Herói: corrida sem quadros próprios; esquiva de frente/costas é o andar agachado; golpes para cima/baixo usam o
  corpo do andar com a arma; golpes à esquerda são espelho dos da direita; poção, Ressonância e morte só de lado.
- Inimigos das Cavernas e da Fundição: corpo não redesenhado (recortes oficiais movidos por partes); o que é novo é a
  camada de efeitos e os clipes de postura, atordoamento e morte.
- Chefes das Cavernas (Cavaleiro, Mantenedor, Malakar): sprites da 1.1.
- Mercadores: objetos dos gestos são pixels pequenos sobre a arte aprovada.
- Balanceamento só por bot (20 seeds); a besta ainda é a que mais apanha da onda do Malakar; sem playtest.
- Arena de armas não foi rodada de novo (nenhum valor de arma mudou).
- Executáveis dependem do envio ao GitHub.

---

## 14. Checklist de aceite (situação específica, sem selo genérico)

| Critério | Situação |
|---|---|
| 30 andares, 3 biomas, 6 chefes, 14 categorias | mantidos; testes de geração e checkpoints passam |
| Sem história, NPC, diálogo ou andar novo | respeitado |
| Checkpoints, Ressonâncias, Cadência, saves anteriores | testes antigos passando (CP01–CP19, SS01–SS08 e os demais da 1.4) |
| Protagonista refinado | Modelo D das referências; tronco corrigido; limites de animação na seção 6.1 |
| 14 categorias distintas, arma na mão | HM08 (sequência de corpo e ângulo diferentes por vista), HM02/HM06 |
| GIFs em velocidade real e reduzida com todas as categorias | `heroi-armas-1.4.1.gif` e `-lento.gif` |
| Inimigos do andar 6 em diante revistos individualmente | 18 criaturas com clipes novos e efeitos; **corpo não redesenhado** |
| Chefes mais profundos sem aumento de vida | BD01–BD10 (vidas iguais às da 1.4 conferidas) |
| Ataques perigosos anunciados, sem leitura de entrada | todo perigo novo com aviso ≥ 0,30 s (testado); as reações usam só o que já aconteceu (golpe no vazio executado, golpes sofridos) |
| Layouts novos com testes multi-seed | 8 layouts; LR03 (8 sementes × 30 andares) |
| Mercadores refinados preservando identidade | MR01–MR04 |
| Guia de arte definitivo | `docs/GUIA-DE-ARTE.md` |
| Balanceamento controlado e reproduzível | sem valores mudados; 1 defeito corrigido; CSVs no `docs/` |
| Áudio com melhorias comprováveis | por medição; **não ouvido** |
| Controle | implementado; **físico não validado** |
| Desempenho medido, 768 MB revisto | Linux/Xvfb; `-Xms256m`; **Windows não medido** |
| 684 testes preservados + regressões | 731/731 |
| Setup.exe, Portable.zip, JAR com runtime | JAR aqui; instalador e portátil **pendentes do envio autorizado** |
| Relatório sem selo genérico para o parcial | este documento |
