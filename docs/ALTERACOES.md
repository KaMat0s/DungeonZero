# Relatório de alterações — 1.2.0 → 1.3.0 "Domínio das Ressonâncias"

Resumo por marco. Testes em `docs/TESTES.md`; números do bot em `docs/BALANCEAMENTO.md`; desempenho em
`docs/DESEMPENHO.md`; relatório de aceite em `docs/RELATORIO-1.3.0.md`. Sem história nova e sem andares além do 30.

## Marco 1 — Checkpoints em todos os andares

- **Todo andar é checkpoint** (`CheckpointManager`): ao entrar num andar, o estado é gravado (gravação assíncrona
  com `SaveWriter` próprio, soma SHA-256 e reserva, como na 1.2). Derrota marca o checkpoint como "retentar" e
  grava na hora.
- **Tela de derrota nova** (`GameOverScreen`): andar e bioma, quem derrotou, região, derrotas neste andar e na
  expedição, ouro; opções **Retentar andar**, **Estatísticas da tentativa**, **Menu principal** e **Nova campanha**
  (com confirmação). Sem checkpoint (Clássica), a ordem vira Nova campanha / Estatísticas / Menu.
- Retentar restaura o andar do zero (inimigos, chefe, arena, mercadores), sem contar a derrota duas vezes.
- **Salvamento automático** também ao entrar em sala, pegar equipamento, comprar/vender e vencer chefe
  (`requestAutosave`; captura medida < 40 ms no teste).
- **Migração:** salvos da 1.2 sem checkpoint (ou com checkpoint mais antigo que o andar salvo) ganham um checkpoint
  do andar atual, marcado como migrado, com aviso. Nada é apagado.
- Causa da derrota registrada (`Player.killedBy`, nome do inimigo ou do perigo; chefe nomeado na arena).

## Marco 2 — Arsenal

- **5 categorias novas:** rapier, alabarda, mangual, manoplas e besta (14 no total), cada uma com forma de golpe,
  velocidade, alcance, postura, perfuração, recuo e bloqueio próprios.
- **20 armas novas** (Criptas, Cavernas e Fundição; Martelo de Varkos lendário no 26+), com ícones próprios
  gerados por `tools/art/arsenal_items.py` (nenhum PNG antigo alterado).
- **Combos** (`ComboSystem`): sequência de golpes por categoria, janela de 0,45 s; o último golpe é finalizador.
- **Habilidade da arma [F]** (`WeaponAbility`, `WeaponAbilitySystem`): 14 habilidades (investida, giro, estocada
  longa, aparar, disparo carregado...), com recarga, golpes temporizados e janelas de aparar/contra-ataque.
- **Besta:** pente de virotes (5 com o Tambor), recarga automática visível, queda de dano acima de 170 px,
  virotes perfurantes.
- 17 efeitos novos de arma (`WeaponEffect` + `WeaponEffectRules`).

## Marco 3 — Profundidade das ressonâncias

- **Forma por arma** (`ResonanceForm`): 16 manifestações das combinações conforme a categoria (ex.: Ruptura vira
  estocada longa na lança e investida dupla nas adagas; Colapso vira giro no mangual).
- **Bloqueio perfeito** (janela de 0,20 s): sem dano, cinza estável na hora, abre **contra-ataque** (×1,5 dano e
  postura por 1,2 s), como a esquiva perfeita, a interrupção e o erro de inimigo pesado.
- **Cadência** (`CadenceSystem`): ações variadas enchem a barra; repetir rende pouco; cheia, dá um pulso de
  ressonância (recarga 12 s). Barra fina no HUD.
- **Interações com o cenário** (`EnvironmentalResonance`): selos das Criptas, cristais das Cavernas (refração,
  estilhaço, congelamento) e máquinas da Fundição (relé, prensa, eco, calor).

## Marco 4 — Builds, mercadores e recuperação

- **Chrys:** 6 técnicas com vantagem e desvantagem (`BuildTuning`): Eco da Cadência, Passo Exato, Guarda Exata,
  Domínio do Terreno, Quebra-Postura, Sintonia do Cenário.
- **Sinergias de equipamento** (ligadas ou desligadas, sem pilha): armadura pesada → contra-ataque +20%; média →
  abertura de 2 s (+15% de dano) depois de quebrar postura; leve + arma rápida → esquiva perfeita mais fácil;
  acessório de ressonância → pulso da Cadência mais frequente; arma aprimorada ≥3/≥5 → habilidade −15%/−25%.
- **Chloe:** fundir equipamento em **crédito da forja** (60% do valor, teto 600), encomenda da build (sempre uma
  arma da categoria em uso, sem lendária antes do 14).
- **Garantia de recompensa** (`RewardGuarantee`): depois de 2 armas inúteis seguidas, a seguinte vira arma da
  categoria em uso (sem subir a raridade).
- **Luke:** poções de resistência, impulso, estabilidade, postura e condução (esta só na Fundição).
- Martelo do Núcleo ganhou traço lendário (pulso de cristal a cada 3 acertos).

## Marco 5 — IA e chefes

- **Leitura da arma** (`WeaponStyle`, `WeaponAdaptation`): o inimigo só reconhece o estilo depois de ver 2 golpes
  com a mesma arma, entregues depois do tempo de reação. Pesada → recua e pune a recuperação; rápida → guarda e
  reposiciona; alcance → entra por dentro e flanqueia; besta → aproxima e ataca durante a recarga **vista** (só
  depois do tempo de reação). Passa pelo limite de adaptação do andar.
- Jogador defensivo: quebra de guarda limitada a uma a cada 4 s por inimigo.
- **Memória da masmorra:** a Fundição também ajusta encontros pela arma preferida (limitado e anunciado), quando o
  estilo de jogo não decide.
- **Dungeon Keeper redesenhado:** defesa direcional (frente ×0,2, lados/costas ×0,6), **3 placas** arrancadas por
  quebra de postura (cada uma abre 2,5 s de brecha e afina a frente), **réplica** contra quem golpeia a carapaça
  sem parar, **sequência** de golpes com tempos diferentes (e golpe retardado na fúria), **estacas de osso** na
  fúria, investida contra a parede deixa atordoado. Estado salvo no meio da luta.
- Chefes: execução e dano secundário das armas novas pela metade; os 6 chefes recomeçam do zero ao retentar.

## Marco 6 — Animação, iluminação, interface, som e controle

- **Herói com a arma na mão**, pose por categoria (`HeroPose`, `WeaponSprites`): preparação e golpe com peso
  próprio (martelo ergue e amassa o corpo, adaga estoca curto, alabarda varre, mangual gira, manoplas alternam as
  mãos, besta mira e recua), bloqueio, rolamento, recuo ao apanhar, queda na derrota. É animação procedural sobre o
  ícone da arma; **não é arte desenhada quadro a quadro**.
- Inimigos: o ciclo de passos acompanha a velocidade real (sem patinar); Prensador e Arpoador usam o clipe
  especial que não era tocado.
- **Iluminação:** opção de brilho (padrão 60 ≈ 35% menos escuridão que a 1.2), luz do herói maior, brilho fraco nos
  inimigos das Criptas e da Fundição.
- **Opções:** volume geral, brilho, partículas (baixas/médias/altas), tamanho da janela (960×640 a 1920×1080),
  **troca de teclas** (com troca automática de conflito; setas, ENTER, ESC e F3/F4/F11 fixos), zona morta do
  controle.
- **Controle:** camada completa (zona morta radial, histerese, mapeamento de botões, navegação de menus), testada com
  um controle virtual. **A leitura de um controle físico não está incluída**: precisaria de uma biblioteca nativa
  que não pôde ser baixada nem testada aqui.
- **Inventário:** comparação de armas (dano, golpes/s, alcance, postura, perfuração, habilidade) com cores.
- **HUD:** painel da habilidade [F] com recarga/virotes, barra da Cadência, losango de checkpoint no painel do
  andar; "Jogo salvo" não sobrepõe mais o painel da habilidade.
- **Sons de combate** (sintetizados, originais): lâmina, estocada, arma pesada, corrente, soco, besta, acerto em
  carne e em metal, bloqueio, bloqueio perfeito, esquiva perfeita. Tocados numa única thread de áudio, com limite de
  repetição e de vozes.

## Marco 7 — Validação

- BalanceBot atualizado (habilidade [F], besta, bloqueio perfeito nos perfis defensivo e de ressonâncias, fusão
  na Chloe, checkpoints por andar, novas métricas e experimento por categoria de arma). Resultados em
  `docs/BALANCEAMENTO.md`.

---

# Relatório de alterações — 1.1.0 → 1.2.0 "A Fundição das Frequências"

Resumo por marco. Testes em `docs/TESTES.md`; números do bot em `docs/BALANCEAMENTO.md`; música em
`docs/MUSICA.md`; guia visual em `docs/GUIA-DE-ARTE.md`; relatório de aceite em `docs/RELATORIO-1.2.0.md`.

## Marco 1 — Fundação

- **30 andares:** Criptas 1–5, Cavernas 6–20, **Fundição das Frequências 21–30**. `Biome` (andares, prefixo de
  tiles, índice) e `BiomeRoster` (elenco, cenário e companheiros por bioma) deixam um bioma novo de 10 andares
  entrar sem mexer no gerador. Malakar (20) não encerra mais a campanha: abre a escada para o 21.
- **Chefes:** Keeper 5, Cavaleiro 10, Mantenedor 15, Malakar 20, **Varkos 25** (miniboss), **Axioma 30** (vitória final).
- **Checkpoints** (`CheckpointManager`): gravados automaticamente no começo e nos andares 6, 11, 16, 21 e 26, na
  sala de entrada, antes de qualquer luta, compra ou coleta do andar (depois das recompensas do chefe anterior).
  Arquivo próprio (`checkpoint.properties`), escrita atômica com soma SHA-256 e cópia de reserva; checkpoint de outra
  expedição é recusado (id de expedição); arquivo adulterado nunca é carregado (vale a reserva verificada).
- **Modos:** *Expedição* (com checkpoints) e *Expedição Clássica* (morte permanente). Os dois salvam ao fechar;
  estatísticas separadas por modo (vitórias limpas, vitórias com retomada e retomadas contadas à parte).
- **Derrota:** retomar o checkpoint (ENTER), nova expedição (N), estatísticas (S) ou menu (ESC). A retomada restaura
  exatamente o estado do checkpoint (vida, atributos, nível, XP, inventário, ouro, equipamentos e aprimoramentos,
  consumíveis, ressonâncias e modificações, mercadores, seed e memória da masmorra); o que foi ganho depois se perde.
- **Compatibilidade:** salvos da 1.1.0 carregam como Expedição (id `legado-<seed>`).

## Marco 2 — Cenário

- Tileset da Fundição a partir da arte oficial (piso, placas, faixas, grade, runas), parede e topo na paleta da
  referência, metal fundido contínuo animado; props: fornalhas (2 quadros), engrenagens (4), canos, estandartes,
  bigorna, carrinho de minério, relés.
- Salas: fornalhas, prensas, relés, corredor industrial, salão de engrenagens, sala de evento, arena das prensas
  (Varkos) e arena do núcleo (Axioma). Conectividade verificada com relés e metal fundido sólidos (FG01).
- **Circuito de Ressonância** (`ResonanceCircuit`, `ResonanceRelay`, `FoundrySystem`): relés com símbolo e cor
  (triângulo ofensivo, círculo de esquiva, quadrado defensivo) que gastam a frequência ativa:
  ofensivo → onda e metal enfraquecido; esquiva → máquinas lentas e calor/correntes apagados; defensivo → prensas
  paradas e guarda dos inimigos próximos aberta. Alternativa sem frequência: **placa de pressão** (1,5 s em cima).
- **Sobrecarga:** com uma habilidade preparada, o relé dá o dobro do efeito e agenda uma consequência anunciada
  (calor, máquinas aceleradas ou relés sem resposta).
- Prensas com aviso de 0,9 s (também esmagam inimigos), dutos de calor, cadência por andar (sincronizadas a partir
  do 26).

## Marco 3 — Oito inimigos

| Espécie | Função | Mecânica |
|---|---|---|
| Vigia de Bronze | defensor | escudo frontal (60% do dano passa), guarda e contra-ataque, protetor preferido de aliados frágeis, aberto depois do golpe pesado |
| Rastejante de Rebites | perseguidor | trios, investida curta anunciada, recuo e flanco; a reserva de ataques limita quantos golpeiam juntos |
| Arpoador de Cobre | posicionamento | mira longa (0,8 s); arpão puxa até 72 px **sem atravessar paredes**; errar expõe a postura |
| Fole de Escória | território | cone anunciado durante toda a preparação, poças de calor que somem em 3,5 s; lados vulneráveis |
| Sino Rachado | suporte | badalada interrompível (dano extra durante a emissão), reforço que **não acumula**, onda, interferência curta no relé |
| Prensador de Ferro | pesado | impacto em área que fura metade do bloqueio, janela depois do esmagamento, proteção temporária com recarga longa |
| Tecelão de Correntes | controle | correntes anunciadas (fecha passagens perto do jogador); só lentidão, solta sozinho em 1,2 s e dá imunidade |
| Espelho de Mercúrio | adaptativo | observa, reproduz ecos das ações passadas do jogador e fica exposto |

Introdução progressiva (21: Vigia, Rastejantes, Arpoador e Fole; Espelho só depois do 25), combinações por função
a partir do 26 (Vigia protegendo Sino, Arpoador + Fole, Rastejantes + Prensador). **Elite Temperado** (21+) e
combinações recusadas (Sino não comanda nem ressoa, Rastejante não comanda, Espelho não fica Frenético).
Animações das 8 espécies em 3 direções; os 7 clipes especiais das Cavernas que faltavam foram ligados (alerta ao
avistar, agachar antes da investida, pisão do golem, recuo do goblin, postura de caça do perseguidor).

## Marco 4 — Chefes

- **Varkos, Mestre das Prensas (25):** *Pressão mecânica* (pistão, investida, ondas curtas com janela de
  recuperação, prensas alternadas) e *Sobrecarga* (sequências, prensas em padrões que nunca cobrem todas, calor,
  falhas temporárias na armadura). Com o relé defensivo ativo, os padrões não disparam.
- **Axioma, o Motor de Mil Ecos (30):** *Calibração* (braços em linhas direcionais, ondas, anéis alternando,
  registro das ações), *Reprodução* (ecos, sequências sinalizadas, prensas combinadas, relés trocando de frequência)
  e *Colapso das frequências* (anéis danificados, modo ofensivo/defensivo, quadrante aquecido, ondas duplas,
  exposição final do núcleo). Núcleo exposto por relé usado, placa de pressão, quebra de postura e depois de cada
  eco — não depende de uma combinação de ressonâncias.
- Animações de entrada, fase e vulnerabilidade; faixa de apresentação; tela de vitória nova (modo e vitória limpa ou
  com retomadas).

## Marco 5 — Sistemas exclusivos

- **Ecos de Combate** (`CombatEchoSystem`, compartilhado pelo Espelho e por Axioma): só ações concluídas há ≥ 0,8 s,
  aviso ≥ 0,7 s, um eco a cada 2,5 s na sala, até 5 áreas, dano de quem reproduz.
- **Memória da masmorra:** registra uso de relés, sobrecargas e preferência de arma; alimenta o **diretor de
  encontros** (`EncounterDirector`: uma contrajogada ×1,3 e uma espécie favorável ×1,25, anunciados, gravados com o
  andar) e o peso dos eventos (0,75–1,5).
- **Eventos de decisão** (Relé instável, Câmara de troca, Prova de domínio, Tesouro de sobrecarga): um pedestal por
  opção, condições por extenso, uma escolha por sala, gravados no salvamento.
- **Legado do Zero:** Malho de Prensa (derrotar Varkos), Amuleto do Relé (derrotar Axioma) e Lâminas de Relé (15
  relés numa expedição) passam a existir nas recompensas e lojas **das expedições seguintes**; sim/não, sem
  repetição, à prova de checkpoint.
- **Equipamentos:** Malho de Prensa (impacto ao quebrar postura), Lâminas de Relé (recarregam relés), Lança de Cobre
  (+25% contra metal), Armadura de Escória (calor e correntes reduzidos, instabilidade menor), Amuleto do Relé (relé
  aceita qualquer frequência, recarga −30%), Grevas de Pistão (velocidade e esquiva). Modificações da Chrys:
  Ruptura Condutora e Colapso Estabilizador.
- **Mercadores 21–30:** estoque próprio da Chloe, do Luke e da Chrys (faixas 21–25 e 26–30); o dragão-de-komodo
  continua igual.

## Marco 6 — Audiovisual

- **Música original sintetizada** (`audio/`): trilhas por região (4–6 min, seções variadas), Santuário, menu, chefes
  (Varkos e Axioma próprios), vitória e derrota; estados adaptativos por camadas e transições suaves. Ver
  `docs/MUSICA.md`.
- HUD: estado do circuito, prova/risco de evento e checkpoint só quando há algo; avisos por forma e cor.
- Opção **Reduzir clarões** (sem clarão branco de dano, piscadas lentas); tela de estatísticas com os dois modos e o
  Legado do Zero; derrota com painel do checkpoint.

## Marco 7 — Validação

- 561 testes (ver `docs/TESTES.md`), bot em 30 andares com e sem checkpoints, medições de desempenho, versão 1.2.0.
- **Correções achadas pela validação:** laço infinito no puxão do arpão quando o jogador não avançava (o bot travou;
  agora há limite de passos), cache de luz sem teto de memória (ondas de choque crescendo criavam uma imagem grande
  por quadro: falta de memória com 512 MB na luta do Axioma; agora o cache tem teto de 24 MB e raios em passos de
  8 px acima de 64), Sino que não badalava a mais de 300 px, painéis sobrepostos na tela de derrota, nome longo do
  andar encostando em "SALAS x/y", cone do Fole de Escória desenhado com os cogumelos das Cavernas (agora escória).
- **Desempenho:** a camada de luz era ~75% do custo de desenhar a sala; agora é escrita direto nos pixels em vez da
  composição genérica do Java2D (mesmo resultado visual, LC02) — cerca de 2 ms a menos por quadro (medido; ver
  `docs/DESEMPENHO.md`).

---

# Relatório de alterações — 1.0.7 → 1.1.0 (estabilidade, balanceamento e refinamento)

Resumo por etapa do documento. Detalhes de testes em `docs/TESTES.md`; números do bot em `docs/BALANCEAMENTO.md`;
relatório final (o que foi testado, o que foi feito sem validação e o que ficou de fora) em `docs/RELATORIO-1.1.0.md`.

## Etapa 1 — Salvamento completo (formato 3)

| Antes (1.0.7) | Agora |
|---|---|
| Salvava sala, posição, vida e feridos; IA, chefes e invocações recomeçavam | Grava também: memória da IA (masmorra, histórico de estratégias, observação do jogador, estatísticas), estado de cada inimigo e do seu controlador, fase/vida/recargas dos chefes, cristais e invocações (recriados pelo tipo), recargas do jogador e da poção, frequências e habilidade preparada, corrupção e efeitos temporários |
| Estatísticas como objeto Java serializado | Estatísticas como texto (`cs.`/`ts.`), lidas também no formato antigo |
| Sem verificação de integridade | Soma SHA-256 de todas as chaves; o arquivo temporário é relido e conferido antes de substituir o salvo; salvo adulterado ou incompleto → cópia de reserva; nada é apagado em silêncio (`run.falhou-*`) |
| Continuar no meio de uma luta voltava direto à ação | Volta **em pausa** (o jogador decide quando retomar) |

Não é gravado (documentado): o golpe ou esquiva do jogador em andamento no instante do salvamento e os controladores
de inimigos de outras salas (recomeçam ao entrar, como no jogo normal). Novo: `utils/FieldState` (estado lógico por
campos, sem serialização Java).

## Etapa 3 — Chefes

- **Dungeon Keeper (5):** *Carapaça do Guardião* — fora das brechas os golpes de arma causam 30% do dano; brechas de
  1,1 s depois de cada golpe dele, durante a rajada, com a postura quebrada/exposta ou atordoado (125%). Habilidades
  de Ressonância ignoram a carapaça. Texto "carapaça"/"BRECHA!" no acerto e na barra. Vida base 350 → 480 (com a
  carapaça, a luta passou de ~12 s para ~25 s no bot; ver balanceamento).
- **Cavaleiro Profanado (10):** posturas **Vanguarda** (golpes rápidos, investidas), **Baluarte** (escudo frontal:
  35% do dano passa; contra-ataque anunciado de 0,35 s a quem insiste de frente; lento; lados e costas abertos) e
  **Ruína** (fase 3, golpes pesados). Troca com aviso de 0,7 s e guarda aberta; muda pelo histórico do jogador
  (agressivo → Baluarte; distante → Vanguarda), nunca por uma ação isolada (mínimo de 3,5 s na postura). Preparações
  diferentes por postura. Texto "ESCUDO" no golpe aparado; postura na barra do chefe.
- **Mantenedor Fúngico (15):** território em volta de onde nasce; **esporângios** (alvos secundários, 70 HP) brotam
  na borda; com algum vivo, o chefe regenera 1,2%/s dentro do território depois de 2,5 s sem levar dano. Quebrar um
  esporângio atordoa o chefe por 1 s. Invoca até 2 slimes com aviso de 0,9 s. Cogumelos simultâneos limitados a 9.
- **Malakar (20):** cristais de corrupção resistem à arma (60%) e cedem às ressonâncias (250%); com o núcleo exposto,
  as habilidades de Ressonância causam 50% a mais além do bônus do núcleo.
- Avisos de mecânica na faixa da IA ("O CHEFE MUDA DE TÁTICA").

## Etapa 4 — IA adaptativa

- **Permanência numa região:** a observação do jogador mede o tempo por região de 96 px (com esquecimento); só conclui
  depois de 4 s de histórico e 60% do tempo numa região. Conjurador do Vazio responde recarregando a área 40% mais
  rápido e lançando-a sobre a região inteira.
- **Consumíveis:** o Stalker aproveita a pausa depois de **ver** uma poção, com 0,35 s de reação (nunca antes).
- **Proteção de unidades frágeis:** quando o jogador pressiona um atirador ou conjurador (a menos de 130 px), o corpo a
  corpo mais próximo vira **protetor** e se coloca entre os dois (o atacante principal mais perto do jogador nunca é
  retirado).
- Fair play mantido: só o que cada inimigo viu, tempos de reação, sem leitura de comandos.

## Etapa 5 — Animações dos 10 inimigos das Cavernas (andares 6–20)

- `tools/art/cavern_anim.py` gera, **a partir dos recortes oficiais** (`cav_<nome>_0.png`), folhas com repouso (6),
  caminhada (8), corrida (6), preparação (5), ataque (6, impacto no quadro 0), variantes para cima/baixo (esqueleto,
  cavaleiro, stalker, goblin, conjurador), recuperação (3), dano (3), desequilíbrio (6), morte própria da espécie (10)
  e habilidade (6). As partes (pernas, braços, arma, escudo, cabeça, capa, cristais) são separadas por polígonos e
  movidas quadro a quadro; o giro usa Scale2x + vizinho mais próximo (só cores da arte original). Lado esquerdo por
  espelhamento.
- Novo pacote `dungeonzero.animation`: `AnimationClip`, `AnimationSet`, `AnimationLibrary` (metadados em cache),
  `AnimationController` (máquina de estados por delta time, sem threads/timers), `AnimationEvent`,
  `AnimationInput`, `AnimationState`. A preparação segue o progresso real do golpe e o quadro 0 do ataque é o
  quadro em que o combate resolve o dano.
- Morte: o clipe da espécie toca como efeito depois que o inimigo sai da sala.
- Habilidade: tocada pelo Cavaleiro Corrompido (guarda), Conjurador (área do Vazio) e Sentinela (proteção); nas
  outras 7 espécies o clipe existe mas ainda não é disparado.
- Limitação: a folha oficial não tem arte de costas; "para cima" e "para baixo" são variantes do golpe com a mesma
  vista lateral.

## Etapas 2, 6 e 7 — Equipamento, ressonâncias e mercadores

- Identidade das categorias de arma além do golpe: velocidade de caminhada (lâminas duplas +10% … martelo −8%),
  eficiência do bloqueio (espadão +20% … lâminas duplas −20%) e **afinidade de ressonância** (leves → azul,
  cortes pesados → vermelho, impacto/haste → cinza: +25% de duração; espada → +10% em todas). Mostrado na loja.
- Raridade com efeitos próprios: Martelo Titânico (+35% contra postura quebrada/atordoados), Foice Espectral (quebrar
  postura cura 8%), Lâmina do Abismo (+50% de pressão de postura). Armas comuns continuam sem desvantagem.
- Luke: poções de tipos diferentes somam com teto (ataque +50%, defesa +40%, velocidade +30%).
- Estatística nova: quebras de postura.

## Etapa 8 — HUD

- Painel que cobriria um aviso de ataque (preparação, alcance do golpe, área anunciada, chefe) **deixa de ser
  desenhado** enquanto o aviso durar (antes só ficava transparente sobre o personagem).
- **HUD compacta** (tecla H, gravada nas opções): recolhe minimapa e efeitos temporários; o painel de ressonância some
  quando não há frequência ativa. Em luta de chefe o minimapa se recolhe sozinho.
- Barra do chefe mostra o estado da mecânica (postura, esporângios, carapaça/brecha).
- Capturas sem tela em 960×640, 1280×720, 1920×1080 e 2560×1440 (`docs/hud-*.png`).

## Etapa 9 — BalanceBot

- 9 perfis (espada inicial **sem** e **com** forja separados), mesma habilidade de reação (0,70) em todos, recursos
  de cada perfil documentados; perfil de ressonâncias gera frequências e guarda habilidades de propósito; perfil de
  recompensas desfavoráveis pode comprar na Chloe e forjar (caminho de recuperação).
- Métricas novas: causa das derrotas, duração e dano por chefe, evolução de atributos nos andares 5/10/15/20,
  economia, uso de ressonâncias, quebras de postura e desempenho por categoria de arma; CSV por partida; execução em
  processos separados (`--merge`) para usar mais núcleos sem perder a reprodutibilidade.

## Etapas 10 e 11 — Qualidade e distribuição

- JaCoCo no Maven (relatório em `target/site/jacoco`); o workflow publica o resumo dos testes (JUnit) e a cobertura
  na página da execução e os relatórios como artefato; ações atualizadas (checkout v6, setup-java v5,
  upload-artifact v6).
- Versão 1.1.0 (pom, scripts e instalador). O instalador Inno Setup da 1.0.7 (não publicada) entra nesta versão.

---

# Relatório de alterações — 1.0.6 → 1.0.7 (instalador com Inno Setup)

**Problema:** o `DungeonZero-Setup.exe` (jpackage + WiX, um pacote MSI do Windows Installer) parou com "Another
application has exclusive access to the file 'D:\SteamLibrary\...\wallpaper_engine\...\journal.baj'". O arquivo
é do Wallpaper Engine, travado por ele; o Dungeon Zero não usa nada ali. Pacotes MSI resolvem pastas a partir do
disco com mais espaço livre quando não há um disco fixo, e o Windows Installer tropeça em arquivos travados de outros
programas.

| Antes (1.0.6) | Agora |
|---|---|
| Instalador MSI (jpackage `--type exe` + WiX), em Arquivos de Programas, pedindo administrador | Instalador Inno Setup (`packaging/installer/DungeonZero.iss`): copia a versão portátil para `%LOCALAPPDATA%\Programs\Dungeon Zero`, sem administrador e sem Windows Installer; só fecha o próprio jogo ao atualizar |
| — | Atalhos no menu Iniciar e na Área de Trabalho (opção marcada), "Jogar agora" no fim, desinstalador do Windows |
| — | Se encontrar a versão MSI antiga (DisplayName "DungeonZero", editor "Kaique Matos Costa"), oferece removê-la |
| Instalador opcional no workflow (falha não parava) | Obrigatório, com D13: instalação silenciosa sem administrador, confere arquivos e atalhos, abre o jogo instalado (`--smoke-test`) e desinstala |

Partidas salvas e opções continuam em `%APPDATA%\DungeonZero` (não são apagadas ao desinstalar).

---

# Relatório de alterações — 1.0.5 → 1.0.6 (correção: partida salva não carregava)

**Defeito:** depois de jogar de verdade, "Continuar" falhava. As estatísticas de combate guardam um `HashMap`
(golpes por arma); ao recriá-lo, o Java consulta o filtro de desserialização para o tipo interno
`java.util.Map$Entry[]`, que não estava na lista permitida. O carregamento era recusado e a 1.0.4/1.0.5 apagava o
arquivo como "danificado": a partida sumia. Nos testes as estatísticas estavam quase vazias, então o mapa não era
recriado e o defeito não aparecia.

**Como foi achado:** a pasta `%APPDATA%\DungeonZero` do Kaique não tinha `run.properties`; um teste gravando num
processo e carregando em outro, depois de partidas reais do bot, falhou em 16 de 16 casos com "filter status:
REJECTED" para `[Ljava.util.Map$Entry;`.

| Antes (1.0.5) | Agora |
|---|---|
| Filtro recusava `Map$Entry` | `java.util.Map$Entry` permitido; 16 de 16 casos (sementes 1001–1004, andares 2, 6, 11 e 16) carregam em outro processo |
| Salvo que não carregava era apagado | Guardado de lado como `run.falhou-<data>.properties` (e a reserva), com o motivo no `save.log` |
| SV01 testava estatísticas quase vazias | SV13: o bot joga 3 andares de verdade e a partida recarrega com nível, ataque, defesa, vida, ouro, inimigos derrotados e o mesmo andar (falha sem a correção) |
| `--save-check` só andava | Também golpeia (estatísticas preenchidas), no passo D12 do Windows |

---

# Relatório de alterações — 1.0.4 → 1.0.5 (salvar ao fechar, com verificação no Windows)

| Antes (1.0.4) | Agora | Motivo |
|---|---|---|
| Ao abrir o jogo, "Novo Jogo" vinha selecionado mesmo com partida salva (Enter levava a recomeçar) | Com partida salva, "Continuar" vem selecionado e o menu mostra "Partida salva: Andar N · dd/MM hh:mm" | relato do Kaique: "quando fecho o jogo eu perco todo o progresso" |
| Só o botão de fechar e "Sair" gravavam ao sair | Também um gancho de desligamento da JVM: se o Windows encerrar o jogo (desligar, sair da conta), a partida é gravada antes | idem |
| Um arquivo só | Cópia de reserva do salvo anterior (`run.properties.bak`), usada se o principal estiver ilegível; troca de arquivo com três tentativas (atômica, comum, cópia) | disco/antivírus no Windows |
| Sem registro | `save.log` na pasta do jogo: cada gravação, carregamento e exclusão, com versão, andar, tempo e posição | diagnosticar o que acontece no PC do jogador |
| Salvamento verificado só no Linux | Modo `--save-check=write/verify` e passo D12 no workflow do Windows: o EXE real começa uma partida, anda, fecha pela janela, reabre e continua; falha se a partida não voltar | prova no Windows |

---

# Relatório de alterações — 1.0.3 → 1.0.4 (salvamento automático no ponto exato)

| Antes (1.0.3) | Agora | Motivo |
|---|---|---|
| Salvava só no começo do andar; fechar no meio do andar voltava ao começo dele | Salva a cada 15 s de jogo, ao limpar sala, ao pausar (inclusive quando a janela perde o foco), ao descer e ao fechar | relato do Kaique: "o save ainda não funciona" |
| Carregava o começo do andar | Carrega o ponto exato: sala e posição do jogador, salas visitadas/limpas, inimigos gerados vivos com vida e posição, baús abertos, fonte usada, itens e moedas no chão, estoque das lojas do andar, sorteadores no ponto atual | idem |
| Gravação na thread do jogo | Montada na thread do jogo e escrita no disco numa thread única de gravação (`SaveWriter`); ao fechar, grava na hora e espera terminar | sem travadas a cada salvamento |
| — | Aviso discreto "✓ Jogo salvo" acima do painel de poções | o jogador vê que salvou |

O formato 2 do arquivo lê os salvos do formato 1 (1.0.3) como antes (começo do andar). Verificado com o JAR numa
janela real: novo jogo, andar, esperar o salvamento automático, matar o processo (`Runtime.halt`, como queda de
energia), reabrir e "Continuar": personagem no mesmo lugar.

---

# Relatório de alterações — 1.0.2 → 1.0.3 (partida salva, atalho, HUD)

| Antes (1.0.2) | Agora | Motivo |
|---|---|---|
| Fechar o jogo perdia a partida (contava como abandonada) | Ponto de salvamento no começo de cada andar (`core/RunSave`, arquivo `run.properties` na pasta das opções): andar refeito igual (estado do sorteador de antes da geração), vida, nível, XP, melhorias, itens e forja, ouro, efeitos, corrupção, Tecelagem e estatísticas. "Continuar" carrega depois de reabrir; fechar o jogo não conta como abandono; morrer, vencer ou novo jogo apaga | relato do Kaique |
| Copiar o `DungeonZero.exe` para a Área de Trabalho não abria o jogo | A versão portátil traz `Criar atalho na Area de Trabalho.bat` (cria um atalho para o `.exe` da pasta); o instalador cria o atalho na Área de Trabalho sem perguntar; LEIA-ME explica; o workflow testa o atalho (D11) | relato do Kaique |
| Painéis do HUD cobriam o personagem nos cantos | Cada painel (vida, poções, efeitos, andar e minimapa, chefe, Ressonância) fica quase transparente (28%) quando o personagem passa por baixo | relato do Kaique |
| Dica de interação ("[E] …") fora do lugar em tela cheia | Posição convertida da sala para o HUD (margem da tela cheia e escala da interface) | achado ao corrigir o HUD |

Segurança do arquivo salvo: os sorteadores e as estatísticas são lidos com um filtro de desserialização que só aceita
as classes esperadas (SV05). Arquivo danificado: aviso no menu e o arquivo é descartado (SV04).

Limite conhecido: o que acontece no meio do andar não é gravado (voltar ao começo do andar evita repetir salas para
ganhar ouro e experiência); a memória da IA sobre o estilo do jogador recomeça ao carregar.

---

# Relatório de alterações — 1.0.1 → 1.0.2 (tela cheia cobrindo o monitor, imagem em alta resolução)

| Antes (1.0.1) | Agora | Motivo |
|---|---|---|
| Em 16:9 ficavam faixas pretas dos lados (o jogo é 3:2) | O mundo cobre o monitor todo: a sala ocupa a altura e a rocha da masmorra continua nas laterais, escurecendo para a borda (`WorldRenderer.renderSurroundings`); nada é esticado nem cortado | pedido do Kaique |
| HUD dentro da área de 960×640 | HUD preso aos cantos do monitor (a área lógica do HUD é a largura visível, 1138 em 16:9) | mais espaço livre na sala |
| Quadro inteiro desenhado em 960×640 e ampliado | Quadro final na resolução real do monitor: o mundo (pixel art e luz) é desenhado na resolução do jogo e ampliado sem filtro; HUD, menus, lojas, inventário e textos são desenhados direto em 1920×1080 | texto e interface nítidos |
| Telas de 960×640 (menus, lojas, inventário, nível) só na área central | Centralizadas, com o escurecimento de fundo cobrindo o monitor todo (`ScreenBounds`) | consistência |
| Menu inicial com a arte reduzida para 960 px | Arte 16:9 ocupando o monitor; com a tela ampliada usa versões em alta resolução recortadas da imagem oficial sem redução (`ui/screen/title_hd`, gerada por `tools/art/title_ref.py`) | imagem melhor |

As camadas do menu em alta resolução são redimensionadas uma vez para o tamanho do monitor e guardadas.

Desempenho medido (Linux, sem placa de vídeo): desenhar um quadro em 1920×1080 custa ~9 ms (antes, ~5 ms em
960×640); na janela real a 1920×1080 o jogo ficou em 60 FPS. A primeira tentativa (mundo todo desenhado em
1920×1080) custava 17–19 ms por causa da luz translúcida e foi descartada. Teste M18 reescrito para a nova
geometria.

---

# Relatório de alterações — 1.0.0 → 1.0.1 (tela cheia)

| Antes (1.0.0) | Agora | Motivo |
|---|---|---|
| Janela fixa de 960×640 | Abre em **tela cheia sem bordas** no monitor atual (sem trocar a resolução); F11 ou Opções → Tela cheia alterna com a janela; a escolha é salva (`display.fullscreen`) | pedido do Kaique |
| Imagem esticada ao tamanho do painel | Ampliada mantendo a proporção 3:2, com faixas pretas; escala inteira sem filtro; escala fracionária (ex.: 1,69× em 1080p) amplia por inteiro e reduz suavemente, para os pixels ficarem do mesmo tamanho | pixel art nítida |
| Mouse convertido pelo tamanho do painel | Convertido pela área desenhada (cliques nas faixas pretas ficam fora) | menus e lojas com mouse em tela cheia |

Opções passaram a ter 8 linhas (Tela cheia entre "Reduzir tremor" e "Como jogar"). Testes: M17–M18; M06 ajustado
(uma linha a mais até "Como jogar").

---

# Relatório de alterações — 0.8.0 → 1.0.0 (expansão: etapas 4 a 11)

A campanha passa a ter **20 andares** (`campaign.floors=20`): Criptas 1–5 sem mudança de inimigos, **Cavernas da
Corrupção** 6–20 com os 10 inimigos novos da folha oficial, e chefes nos andares 5, 10, 15 e 20. Referência
completa de conteúdo: [`EXPANSAO.md`](EXPANSAO.md). Medições: [`BALANCEAMENTO.md`](BALANCEAMENTO.md).

| Antes (0.8.0) | Agora | Motivo |
|---|---|---|
| Campanha de 5 andares, vitória no Keeper | 20 andares; vitória ao derrotar Malakar no 20º | expansão |
| Inimigos só variavam por andar | **Elites** a partir do 6º: Guardião, Frenético, Corrompido, Comandante, Ressonante (contorno e título; até 2 por sala) | inimigos com identidade |
| Ataque em grupo limitado a 2–3 inimigos | No andar 8+ com 4 ou mais inimigos, +1 atacante; Comandante, +1 (máximo 4) | coordenação |
| 4 raridades | Nova raridade **Épica**; tabela de loot para 20 andares (Criptas iguais a antes) e proteção contra azar | economia |
| Chloe só vendia armas | **Forja**: aprimora a arma equipada até +5 (limite por andar) | progressão sem trocar de arma |
| Chrys só fazia Tecelagem | Também vende **acessórios** em todos os andares | economia |
| Keeper: 3 fases | 2 fases (50%), com investida já na fase 1; fase 2 com combos, rajada dupla e fintas | documento, etapa 6 |
| Golpe não acertava inimigo exatamente sobreposto ao jogador | Inimigo sobreposto ao corpo é sempre atingido | bug achado pelo bot (etapa 10) |
| HUD antigo | HUD no formato do documento, minimapa, barra de corrupção e barra de chefe; escala da interface 90–130% | etapa 9 |
| Tremor fixo, sem pausa de impacto | Opção **Reduzir tremor**; **hitstop** em acertos (0,03 s), críticos (0,06 s), quebras (0,09 s) e chefes (0,25 s) | sensação de impacto |
| Versão 0.8.0 | **1.0.0** | entrega da jam |

## Adicionado
- **entities:** `EliteModifier`, `PlayerCorruption`; `entities.caverns`: Corrupted Slime, Crystal Bug,
  Corrupted Skeleton, Corrupted Goblin, Corrupted Golem, Crystal Crawler, Corrupted Knight, Void Caster,
  Corrupted Stalker, Crystal Sentinel, `CavernBoss`, Cavaleiro Profanado (`DesecratedKnight`), Mantenedor Fúngico
  (`FungalKeeper`), Malakar, Cristal de Corrupção.
- **ai:** `KnightAI`, `CrawlerAI`, `VoidCasterAI`, `SentinelAI`, `StalkerAI`, `GolemAI`, `BossBehavior`,
  `DesecratedKnightAI`, `FungalKeeperAI`, `MalakarAI`; estratégia `VOID_ZONE`.
- **combat:** `EliteSystem` (auras, morte do Corrompido e do Comandante).
- **dungeon:** `Hazard` (região contaminada, poça, zona do vazio, cristais, explosão, onda de choque),
  `CavernRoster`, arena de chefe com escada (`RoomLayouts.createBossRoomWithStairs`).
- **systems:** `CorruptionSystem`; opções de escala e tremor (`GameOptions`, `OptionsStore`).
- **items:** `Rarity.EPIC`; 6 armas, 3 armaduras, 2 acessórios e a Poção de Purificação das Cavernas;
  `LootLuck`; `LootTable.bossReward`.
- **shop:** `ForgeSystem`; faixas de estoque das Cavernas (6–8, 9–12, 13–16, 17–20).
- **ui:** `HudFrame`, `Minimap`, barra de chefe, barra de corrupção, perigos, cristais, contornos de elite.
- **arte:** `tools/art/cavern_enemies.py`, `cavern_bosses.py`, `cavern_decor.py`, `cavern_items.py` (recortes das
  folhas oficiais e ícones novos).
- **testes:** `BalanceBot` (simulação dos 8 perfis) e as suítes listadas em [`TESTES.md`](TESTES.md).

## Balanceamento (etapa 10)
- Cavaleiro Profanado: vida 1500 → 1800, ataque 24 → 30.
- Mantenedor Fúngico: vida 1150 → 1000, ataque 22 → 28; recua menos; poças menos frequentes e mais curtas.
- Malakar: vida 2600 → 3400, ataque 30 → 42.

## Sem alteração
- Andares 1–5: mesmos inimigos, quantidades, loot e estoque das lojas.

---

# Relatório de alterações — 0.7.0 → 0.8.0 (expansão: etapas 1 a 3)

Documento: "Expansão para 10 andares, progressão profunda e reformulação da gameplay" + escopo do Kaique
(Criptas 1–5 inalteradas; Cavernas da Corrupção 6–20; bosses 5/10/15/20). Floors 6–20 ainda **não** estão
liberados na campanha (`campaign.floors=5`): entram na etapa 7, com o bioma e os inimigos novos.

| Antes (0.7.0) | Agora | Motivo |
|---|---|---|
| Multiplicadores de andar espalhados no código | `balance.properties` central: curva de poder, vida, dano, postura, tier, elites e quantidade de inimigos para os andares 1–20 | balanceamento centralizado |
| Atributos fixos (vida, ataque, defesa, velocidade) | 11 atributos calculados em `PlayerAttributes` (base + nível + equipamento) × efeitos, com limites | sistema de atributos |
| Sem XP nem nível | XP por inimigo, sala limpa, desafio "sala sem dano" e chefe; curva 40 × nível^1,45; nível máximo 30 | progressão |
| — | Subida de nível: 3 melhorias sorteadas por peso e raridade (13 no total) + 25% de cura | escolhas a cada nível |
| Dano = ataque − defesa | Dano = ataque × 20 / (20 + defesa), mínimo 1 | defesa útil sem zerar dano |
| Golpes nunca críticos | Chance e dano crítico vêm dos atributos ("CRÍTICO!") | atributos novos |
| Bloqueio fixo em 70% | Eficiência de bloqueio é atributo (armadura pesada melhora) | profundidade |
| Inimigos só tinham vida | **Postura**: golpes enchem a barra dourada; cheia = "QUEBRA!", atordoado e +35% de dano recebido; recupera sozinha; chefes quebram menos tempo e ficam imunes 6 s | combate mais profundo |
| Armas diferiam em alcance, formato e dano | Cada categoria tem pressão de postura, preparação (machado, lança, martelo, foice, espadão), força de interrupção e perfuração de defesa | armas com identidade |
| — | **Espadão de ferro** (nova categoria): arco de 120°, até 4 alvos, prepara 0,16 s, postura alta | arma nova do documento |
| Armaduras só davam defesa | Classes: **leve** (+10 velocidade, −0,12 s de esquiva), **média** (+5% resistência), **pesada** (+8% bloqueio, −12 velocidade, +0,15 s de esquiva) | estilos de jogo |
| Roupa de aventureiro sem efeito | É armadura leve: velocidade inicial 190 px/s | consistência das classes |
| Itens listavam só ataque, defesa e vida | Listam atributos e traços da arma; penalidades em vermelho | clareza |
| Colapso Titânico só atordoava | Também pressiona a postura | ressonância integrada |

## Adicionado
- **utils:** `Balance` (lê e valida `balance.properties`).
- **dungeon:** `Biome`, `BossSchedule` (Dungeon Keeper 5, Cavaleiro Profanado 10, Mantenedor Fúngico 15, Malakar 20).
- **systems:** `DifficultyScaler`, `ExperienceSystem`, `LevelUpSystem`, `Upgrade`.
- **entities:** `PlayerAttributes`, `PlayerProgress`; postura, quebra, imunidade e interrupção em `Enemy`.
- **items:** `Attribute`, `ArmorClass`; `WeaponCategory.GREATSWORD`; `Equipment.getAttributeBonus`, `isDrawbackLine`.
- **combat:** `PostureRules`; `CombatListener.onCriticalHit`, `onPostureBreak`, `onEnemyInterrupted`.
- **core/ui:** `LevelUpController`, `LevelUpScreen`, `LevelUpLayout`; barra de XP e "Nv" no HUD; barra de postura
  dos inimigos; anel de preparação das armas pesadas.
- **sons:** `LEVEL_UP`, `POSTURE_BREAK` (sintetizados).
- **arte:** ícone do Espadão de ferro (`tools/art/items.py`).

---

# Relatório de alterações — 0.6.1 → 0.7.0 (M5: menu e opções)

| Antes (0.6.1) | Agora (0.7.0) | Motivo |
|---|---|---|
| O jogo abria direto numa partida | Abre no menu inicial da arte oficial: Novo Jogo, Continuar, Opções, Estatísticas, Créditos, Sair | M5 + imagem enviada |
| ESC mostrava as instruções e continuava | ESC abre o menu de pausa (Continuar, Opções, Como jogar, Menu principal) | M5 |
| Sem estatísticas entre partidas | Partidas, vitórias, derrotas, abandonos, andar mais profundo, inimigos, ouro, tempo e vitória mais rápida, gravados | M5 |
| Sem volume | Volume de música e de efeitos (0–100%, passos de 10) | M5 |
| Dicas sempre ligadas | Podem ser desligadas em Opções | M5 |
| Fim de partida: só ENTER | ENTER recomeça, ESC volta ao menu | M5 |
| Smoke test exigia PLAYING/PAUSED | Aceita também MENU (estado inicial) | o jogo abre no menu |

## Adicionado
- **core:** `MenuController`; `GameManager.returnToMenu`, `setExitHandler`, construtor com `OptionsStore`.
- **systems:** `GameOptions`, `OptionsStore` (arquivo do usuário); `SoundSystem.setVolumes`, `scale`, `volumeFor`.
- **systems:** `RunRecords` (estatísticas acumuladas), gravadas pelo `OptionsStore` em `records.properties`.
- **ui:** `MenuView`, `MenuLayout`, `MenuScreen`, `TitleScreen`, `TitleLayout`; `PauseScreen` virou
  `HowToPlayScreen` (com "Objetivo"); `GameView.getMenu`.
- **utils:** `AssetManager` carrega a pasta `assets/ui/screen/` sem ampliar (arte já na resolução da tela).
- **tools/art:** `title_ref.py` (menu inicial a partir de `reference/menu.png`).
- **utils:** `GameConfig.VERSION` (lida do manifesto do JAR).
- **Testes:** M01–M15 (`MenuTest`).
- **docs:** `menu.png`, `menu-comparacao.png`, `opcoes.png`, `estatisticas.png`, `creditos.png`, `pausa.png`.

---

# Relatório de alterações — 0.6.0 → 0.6.1 (fidelidade visual do Santuário)

Pedido: refazer a arte com fidelidade às imagens oficiais.

| Antes (0.6.0) | Agora (0.6.1) | Motivo |
|---|---|---|
| Cenário, mercadores e dragão desenhados à mão em pixel art (bustos de ~28 px) | Derivados das imagens oficiais: o Santuário é a imagem reduzida para a grade do jogo e recortada em 35 camadas; mercadores e dragão são recortes dela; retratos vêm das imagens individuais | fidelidade visual |
| Layout com lojas no alto e salão nas linhas 7–18; portas embaixo ou nas laterais | Layout da imagem: lojas e balcões nas linhas 0–13, salão nas linhas 14–17, **porta só embaixo** (escadaria) | composição da imagem |
| Santuário à esquerda/direita quando não havia espaço acima | Sempre acima; sem espaço, o andar é sorteado de novo (determinístico) | entrada única pela escadaria |
| Gestos: cruzar braços, examinar, afiar; inclinar, apresentar, mexer; virar páginas, tecer, óculos | Piscar, inclinar a cabeça, acenar (Chloe); piscar, inclinar, erguer a sobrancelha (Luke); piscar, inclinar, reflexo nos óculos (Chrys) | só o que dá para animar a partir da pose oficial sem redesenhar os personagens |
| Retrato = sprite do Santuário ampliado 5× | Retrato das imagens individuais ampliado 2×, com piscada e fala | detalhe dos rostos |
| Escuridão ambiente igual à das masmorras | Mais leve no Santuário (`Palette.SANCTUARY_DARKNESS`) | a luz já está pintada na arte |

## Adicionado
- `tools/art/reference/` (as 4 imagens oficiais), `refscene.py`, `pixelize.py`, `sanctuary_ref.py`,
  `merchants_ref.py`.
- `LightingRenderer.render(..., darkness)`; `ShopPanel.portraitKey`.
- `docs/santuario-comparacao.png` (imagem oficial × captura do jogo).

## Removido
- `tools/art/sanctuary.py`, `npcs.py`, `komodo.py`, `pixelfont.py` e os PNGs desenhados à mão do Santuário
  (pastas `shops/`, antigas `environment/`, `npcs/`, `pets/`).

## Compatibilidade
- Mesma seed: os andares com o Santuário podem mudar em relação à 0.6.0 quando antes ele ficava na lateral.
- Saves: o jogo não tem saves; nada a migrar.

---

# Relatório de alterações — 0.5.0 → 0.6.0 (Santuário dos Três Mercadores)

## Comportamento alterado
| Antes (0.5.0) | Agora | Motivo |
|---|---|---|
| 5–7 salas por andar | 5–7 salas **+ o Santuário** em todos os andares; a mesma seed gera andares diferentes dos da 0.5.0 | expansão (Safe Zone em todos os andares) |
| Armas só davam bônus de ataque | Cada arma tem categoria, recarga, alcance, área, alvos e repulsão; a espada inicial mantém o golpe antigo | catálogo da Chloe |
| Espada de Ferro +5, Lâmina do Abismo +20 | +7 e +24 (catálogo da Chloe) | documento da expansão |
| Raridade "Épica" e "Consumível" | "Lendária"; poções têm raridade real; cada raridade tem símbolo (losangos) | documento da expansão |
| Poção pequena "Poção pequena" | "Poção de Cura Menor" (25); Média e Grande seguem só em baús | catálogo do Luke |
| Ouro era só pontuação | Ouro disponível, coletado, vendas e gasto separados; compras e vendas | economia |
| Duração das frequências = base + segundos | (base + segundos) × (1 + poção + encantamento), teto de 2× | limites globais |
| Fechar telas soltava todas as teclas | Teclas presas ficam suprimidas até serem soltas (`suppressHeld`) | bug encontrado pelo N07 |
| Luzes como gradientes a cada quadro | Gradientes em cache | desempenho do Santuário |
| Tela de fim só com a IA | [I] alterna IA e comércio | estatísticas da expansão |

## Adicionado
- **shop** (novo pacote): `ShopSystem`, `ShopInventory`, `ShopItem`, `ShopTransaction`, `StockGenerator`,
  `StockRule`, `FloorStock`, `PriceCalculator`, `ShopConfig`, `MerchantId`, `TradeStatistics`.
- **items:** `Wallet`, `Consumable`, `BuffPotion`, `BuffType`, `WeaponCategory`, `HitboxShape`, `WeaponEffect`;
  preço base em todo `Item`; 10 armas e 10 poções novas no catálogo.
- **entities:** `PlayerBuffs`; `npc/Merchant`, `npc/MerchantProfile`; `pets/KomodoDragon`, `PetState`,
  `PetInteraction`.
- **dungeon:** `RoomType.SAFE_ZONE`, `Tile.BLOCKED`, `Decoration` (camadas), `SanctuaryLayout`, `SafeZoneGenerator`.
- **combat:** `ResonanceModifier` (9), `ResonanceEnchantment` (4), `ResonanceLoadout`, `ResonanceWeavingSystem`,
  `WeavingLimits`; `Attack` com áreas por categoria; `ResonanceAbilities` com modificações, ondas do Colapso
  Ecoante e atração do Gravitacional; habilidade preparada guarda a modificação.
- **systems:** `InteractionSystem`, `DialogueSystem` (todas as falas do documento + algumas de venda), mouse no
  `InputHandler`, 6 sons sintetizados novos.
- **core:** `MerchantController`; estados `SHOP` e `DIALOGUE`.
- **ui:** `ShopPanel`, `ShopLayout`, `ShopScreen`, `MerchantSessionView`, `CommerceReportPanel`; HUD de efeitos;
  modificação ativa no painel da Ressonância.
- **assets:** 122 PNGs em `src/main/resources/assets/` + `index.txt`; gerador em `tools/art/`.
- **docs:** `MERCHANTS_DESIGN.md`; capturas `santuario.png`, `loja-chloe.png`, `loja-luke.png`, `tecelagem.png`,
  `komodo.png`, `santuario-efeitos.png`.
- **Testes:** 83 novos (S, E, W, P, C, N, SI).

## Removido
- Nada do jogo base. A tabela de armas antiga foi substituída pelo catálogo da Chloe (a Espada amaldiçoada continua
  existindo, só em baús).

---

# Relatório de alterações — 0.4.0 → 0.5.0 (M3: itens e inventário)

## Comportamento alterado
| Antes (0.4.0) | Agora | Motivo |
|---|---|---|
| Ataque, defesa e vida máxima fixos | Valores efetivos = base + equipamentos (golpes, habilidades e dano recebido) | RF12/RF13, T08 |
| Salas intermediárias só de combate | 1 sala de tesouro por andar (baú); sala especial com fonte de cura em andares com 6–7 salas e no 5º | seção 2.4/2.5 da especificação |
| Inimigos deixavam só ouro | Também 12% de poção e 3% de equipamento | "coletar ouro, poções e equipamentos" |
| E só usava a escadaria | E também abre baús e bebe da fonte; dica "[E] …" sobre o herói | RF10 |
| I reservado | I abre o inventário (mundo congelado); R bebe poção; X descarta | seções 6.2 e 6.3 |
| Dicas do tutorial em y = 62 | y = 88, abaixo do novo painel de poções | evitar sobreposição |
| Barra das frequências com duração fixa | Considera o bônus de duração dos equipamentos | acessórios |

## Adicionado
- **items** (novo pacote, sem dependências):
  - modelo: `Item`, `Equipment`, `Weapon`, `Armor`, `Accessory`, `Potion`;
  - inventário: `ItemStack`, `Inventory` (12 espaços, pilhas de 5, 3 espaços de equipamento);
  - mundo: `Chest`, `ItemCatalog` (tabela 3.4 + acessórios), `LootTable` (raridade por andar);
  - tipos: `Rarity`, `ItemCategory`, `EquipmentSlot`, `ResonanceBonus`.
- **entities:** `ItemDrop` (item no chão); `Player` com `Inventory`, `heal`, atributos base e efetivos.
- **dungeon:** `Fountain`; símbolos de layout `C` (baú) e `F` (fonte), sólidos; layouts `TREASURE_VAULT` e
  `SPECIAL_SHRINE`; o gerador cria as salas de tesouro e especiais e enche os baús.
- **systems:**
  - `ItemSystem`: coleta, baús, fonte, poções (recarga de 0,5 s; só consome se curar), equipar, desequipar e
    descartar;
  - ações `INVENTORY` (I), `USE_POTION` (R) e `DISCARD` (X);
  - textos flutuantes de cura e de item;
  - dica de tutorial sobre itens.
- **combat:**
  - habilidades com o ataque efetivo e o bônus de dano dos acessórios (`ResonanceAbilities.abilityPower`);
  - bônus de duração das frequências (`ResonanceSystem.setFrequencyBonus`);
  - Véu Glacial com duração extra;
  - estatísticas de itens coletados, poções usadas e baús abertos.
- **ai:** `AISystem.onPotionUsed()` (observação visível, para o perfil "cura").
- **core:**
  - `InventoryController` (navegação e ações da tela) e `ItemEventHandler` (retorno visual, estatísticas e IA);
  - o `GameManager` passa a ter o estado INVENTORY funcional e o equipamento inicial.
- **ui:**
  - `InventoryScreen` (grade, equipados, atributos com prévia, descrição e ações);
  - painel de poções no HUD e dica de interação;
  - baús, fonte e itens no chão com brilho da raridade;
  - cores de raridade.
- **sprites:** 16 itens, baú aberto/fechado, fonte cheia/seca (`ItemSpriteData`).
- **testes:** I01–I31, incluindo T07, T08 e T09 da especificação.

## Sem alteração
- Valores das tabelas 3.2–3.5 da especificação e do documento da Ressonância.
- Janelas de esquiva perfeita, bloqueio e sequência de golpes.
- Toda a IA da 0.4.0: os 51 testes continuam aprovados.

---

# Relatório de alterações — 0.3.0 → 0.4.0 (IA adaptativa)

## Comportamento alterado
| Antes (0.3.0) | Agora | Motivo |
|---|---|---|
| `systems/EnemyAISystem` + `Pathfinder` (BFS): perseguir, golpear e mirar | Pacote `ai` (observação, memórias, Utility AI, estados, A*, coordenação, aprendizado) | documento da IA adaptativa |
| Inimigo via o jogador em qualquer direção dentro do alcance | Campo de visão de 140° antes do alerta, giro com velocidade limitada, reação de 0,20 s | percepção e justiça |
| Todos atacavam ao mesmo tempo | No máx. 2 golpes corpo a corpo simultâneos (3 a partir do 4º andar com 5+ inimigos) | coordenação |
| Golpe sempre com o mesmo aviso | Aviso variável, nunca abaixo de 0,30 s; golpe pesado e finta (Skeleton) | adaptação sem trapaça |
| Flecha mirava a posição atual | Mira normal ou antecipada (máx. 64 px), sempre reta | previsão limitada |
| 5º andar sem chefe | Arena do Dungeon Keeper (sala mais distante), 3 fases, vitória | requisito do documento |
| Colapso Titânico só repelia | Também atordoa por 0,3 s os inimigos não imunes (interrompe preparação e guarda) | reação de combate |
| Game Over só com estatísticas | + "O que a masmorra aprendeu sobre você" (dados reais); nova tela de **Vitória** | relatório |
| F3 com FPS/colisões | + painel da IA; **F4** (com F3) mostra visão, rotas e última posição | diagnóstico |
| HUD aparecia sob as telas finais | HUD oculto em Game Over e Vitória | legibilidade |

## Adicionado
- **ai** (novo pacote):
  - `core` — `AIConfig`, `AIState`, `Strategy`, `Personality`, `CombatRole`, `AIStatistics`;
  - `behavior` — `PlayerBehaviorTracker`, `PlayerBehaviorProfile`, `PatternDetector`, `BehaviorEvent`,
    `ActionToken`, `BehaviorPattern`, `PlayerSample`, `PlayStyle`;
  - `memory` — `EnemyMemory`, `DungeonMemory`, `StrategyHistory`;
  - `decision` — `UtilityEvaluator`, `AdaptiveWeightSystem`, `AIContext`, `AIDecision`;
  - `perception` — `PerceptionSystem`;
  - `navigation` — `NavigationSystem` (A*), `NavigationPath`;
  - `coordination` — `AttackReservationSystem`, `EnemyCoordinator`;
  - `control` — `AIController`, `EnemyBehavior`, `AIWorld`, `AIEvents`;
  - `enemies` — `SlimeAI`, `SkeletonAI`, `GoblinArcherAI`, `DungeonKeeperAI`, `BaseBehavior`;
  - raiz — `AISystem` (fachada), `AINotices`, `AIReport`.
- **entities:**
  - `DungeonKeeper` (HP 350, ataque 15, defesa 2, lentidão máx. 20%, imune a repulsão);
  - `Enemy` ganhou tipos de golpe (normal, pesado, finta, área), guarda frontal, atordoamento, ataque por
    contato (investida) e orientação;
  - `Projectile` ganhou dono.
- **dungeon:** `RoomLayouts.BOSS_ARENA`, `RoomType.isHostile()`, `Floor.getBossRoom()`; o gerador cria a arena no 5º andar.
- **combat:**
  - `AttackOutcome.MISSED`;
  - `CombatListener.onEnemyAttackResolved` / `onEnemyGuarded` (resultado de cada ataque inimigo, para o
    aprendizado);
  - guarda inimiga no `CombatSystem`;
  - `DodgeSystem.wouldHit(Shape)`.
- **systems:** `SoundSystem` (sons **originais sintetizados**: mudança de fase do Guardião e aviso da IA; silencioso
  sem saída de áudio); `MessageSystem.Tone.AI`; ação `TOGGLE_AI_OVERLAY` (F4).
- **ui:** `AIIndicatorRenderer` (avisos e ícones), `AIDebugOverlay`, `AIReportPanel`, `VictoryScreen`; o
  `WorldRenderer` usa o tamanho real do sprite (Guardião de 48 px).
- **sprites:** Guardião (2 quadros + conjuração) e ícones "?", olho e guarda.
- **docs:** `AI_DESIGN.md`, `DESEMPENHO.md` e capturas do Guardião, diagnóstico, vitória e Game Over.
- **testes:** AI01–AI50 (+ complemento), R26 com o chefe real, som; `AIBenchmark` (medição, fora da suíte).

## Removido
- `systems/EnemyAISystem`, `systems/Pathfinder` e `EnemyAISystemTest`: substituídos pelo pacote `ai`. Os
  comportamentos testados (parede bloqueia a visão, contornar obstáculos, arqueiro mantém distância e mira) agora
  estão em AI19–AI24.

## Sem alteração
- Todos os valores do documento da Ressonância, as janelas de esquiva perfeita e bloqueio, o dano das habilidades
  e os atributos dos inimigos.
- A adaptação **nunca** altera vida, dano, velocidade, defesa, alcance ou intervalos (AI38).

---

# Relatório de alterações — 0.2.0 (M2) → 0.3.0 (M2b)

## Comportamento alterado
| Antes (M2) | Agora | Motivo |
|---|---|---|
| Slime e Skeleton causavam dano por contato contínuo | Golpe anunciado ("!" + preparação de 0,45 s / 0,35 s), com id único | permitir esquiva perfeita e bloqueio verificáveis (seções 4.2 e 4.3) |
| Projéteis sem identidade | Cada flecha tem id; ao ser esquivada, segue voando "resolvida" | R36 (uma flecha gera no máximo um evento) |
| `GameManager` tratava entrada e eventos | `PlayerController` (entrada) + `CombatEventHandler` (eventos) | não concentrar responsabilidades |
| Contagem de inimigos no `GameManager` | `CombatStatistics` (por partida) | estatísticas de Ressonância |
| JAR `dungeon-zero.jar` | `DungeonZero.jar` | requisito 10.2 |
| ESC sem função | Pausa com instruções; perder o foco da janela também pausa | R18 e controles |
| Avisos e depuração no canto inferior esquerdo | Avisos acima do painel de Ressonância; depuração no canto inferior direito | o painel de Ressonância ocupa o canto inferior esquerdo |

## Adicionado
- **combat:** `DodgeSystem`, `BlockSystem`, `IncomingAttack`, `AttackOutcome`, `CombatAction`,
  `CombatActionTracker`, `ResonanceType`, `ResonanceCombination`, `ResonanceConfig`, `ResonanceState`,
  `ResonanceSystem`, `ResonanceListener`, `ResonanceAbilities`, `CombatStatistics`.
- **systems:** `ParticleSystem`, `AreaEffectSystem`, `StatusEffectSystem`, `TutorialSystem`. `EffectSystem`
  passou a ter efeitos com forma e tremor de tela; `MessageSystem` ganhou um canal de faixa.
- **entities:**
  - `Player`: estados de esquiva e de bloqueio, dano bloqueado e golpe especial;
  - `Enemy`: golpe anunciado, lentidão sem acúmulo, defesa, resistência a lentidão e imunidade a repulsão,
    gerador de ids de ataque.
- **ui:** `ResonanceHUD`, `TutorialOverlay`, `PauseScreen`, `EffectRenderer`, `HUDColors`; `GameOverScreen` com
  estatísticas; `WorldRenderer` com arco de bloqueio, aura da habilidade, "!" e ícone de lentidão.
- **core:** `PlayerController`, `CombatEventHandler`, `WindowIcons`; modo `--smoke-test` em `Main`/`Game`.
- **Assets:** símbolos das 3 frequências (chama, chevrons, escudo), "!", gelo, runa, silhuetas da esquiva; ícone
  original em PNG (16/32/64/256) e ICO (16–256).
- **Distribuição:** `scripts/*.bat` (CRLF), `.github/workflows/windows-release.yml`, `packaging/LEIA-ME.txt`,
  `.gitattributes`.
- **Testes:** `ResonanceSystemTest`, `DodgeBlockTest`, `ResonanceAbilitiesTest`, `ResonanceIntegrationTest`,
  `CombatTestSupport`, `WindowIconsTest`, `MainTest`; `CombatSystemTest` reescrito (102 → 167 testes).

## Parâmetros
Nenhum valor numérico do documento foi alterado. Valores novos, definidos para a implementação:

| Parâmetro | Valor |
|---|---|
| Preparação do golpe do Slime / Skeleton | 0,45 s / 0,35 s |
| Alcance do golpe do Slime / Skeleton | 10 px / 16 px |
| Alcance / largura da Ruptura | 120 px / 28 px |
| Repulsão do Colapso | 40 px |
| Recuo do bloqueio | 6 px |
| Limite de partículas | 700 |

## Decisões de regra (ambiguidades do documento)
1. **Golpe no vazio** não gera progresso e não zera a sequência da Fúria. Só zeram o intervalo de 2 s e o dano
   não bloqueado (texto da seção 3.2).
2. **Com habilidade preparada**, nenhuma frequência é gerada e o progresso de golpes e bloqueios é zerado.
3. **"Teria atingido"** (esquiva perfeita) considera a posição de onde a esquiva começou, durante a
   invulnerabilidade. Sem isso, a esquiva tira o jogador do alcance antes do golpe e a perfeição seria quase
   impossível.
4. **Bloqueio** reduz 70% do dano, mas não concede invulnerabilidade pós-dano. Vários inimigos ainda desgastam a
   defesa, o que impede que o bloqueio seja invencível.
5. **Áreas do Véu** pertencem à sala: somem ao trocar de sala. Frequências e habilidade continuam com o jogador.
6. **Tutorial:** dicas uma vez por sessão, apenas no 1º andar.
7. **"Combinação mais utilizada":** conta os usos. Em empate, vale a ordem Ruptura → Véu → Colapso.
