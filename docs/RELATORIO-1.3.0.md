# Relatório 1.3.0 — "Domínio das Ressonâncias"

Legenda usada em todo o relatório:
**[I]** implementado · **[A]** validado automaticamente (teste ou medição executada aqui) ·
**[H]** depende de teste humano (tela real, Windows, controle físico, ouvir, sentir o jogo).

Ambiente: Linux, OpenJDK 21, sem tela. **Nada foi jogado com teclado numa tela real nem executado no Windows
neste ambiente.** O EXE, o instalador e a versão portátil são gerados e testados pelo GitHub Actions (Windows)
quando o código é enviado.

## 1. Alterações realizadas

Resumo por marco em `docs/ALTERACOES.md`. Em uma linha cada:
1. Checkpoint em todos os 30 andares, tela de derrota nova, autosave em mais momentos, migração de salvos. [I][A]
2. 5 categorias novas, 20 armas, combos, habilidade da arma [F], besta com pente e mira assistida. [I][A]
3. Bloqueio perfeito, contra-ataques, Cadência, forma das ressonâncias por arma, reações com o cenário. [I][A]
4. Técnicas da Chrys, sinergias, fundição/crédito da forja, garantia de recompensa, 5 poções, encomenda da Chloe. [I][A]
5. IA que lê a arma (com tempo de reação e limite), memória da masmorra pela arma, Keeper redesenhado, chefes
   recomeçando do zero. [I][A]
6. Herói com a arma na mão e pose por categoria, passo dos inimigos, brilho, opções, troca de teclas, camada de
   controle, comparação de armas, HUD, sons de combate. [I][A] — aparência e som [H]
7. BalanceBot atualizado, 1 080 + 280 partidas simuladas, desempenho medido e picos tratados, documentação. [A]

## 2. Arquivos criados e modificados

**Novos (código):** `ai/behavior/WeaponStyle`, `ai/decision/WeaponAdaptation`, `combat/BuildTuning`,
`combat/CadenceSystem`, `combat/EnvironmentalResonance`, `combat/ResonanceForm`, `combat/WeaponAbilitySystem`,
`combat/WeaponEffectRules`, `dungeon/CryptSeal`, `items/ComboSystem`, `items/RewardGuarantee`,
`items/WeaponAbility`, `items/WeaponComparison`, `systems/KeyBindings`, `systems/gamepad/` (`PadState`,
`Deadzone`, `PadMapper`, `GamepadBackend`), `ui/HeroPose`, `ui/WeaponSprites`; `tools/art/arsenal_items.py`.

**Novos (testes):** `ArsenalTest`, `ResonanceDepthTest`, `BuildTest`, `WeaponAdaptationTest`, `KeeperDesignTest`,
`SettingsTest`, `HeroPoseTest`, `CombatSoundTest`, `GaitTest`.

**Novos (arte):** 31 PNGs (20 armas, 5 poções, 6 técnicas da Chrys), gerados por script; **nenhum PNG existente
foi alterado** (verificado por soma MD5).

**Modificados (principais):** `GameManager`, `CheckpointManager`, `RunSave`, `GameOverScreen`, `Player`, `Enemy`,
`CombatSystem`, `Attack`, `ResonanceAbilities`, `ResonanceSystem`, `ResonanceEnchantment`, `PlayerController`,
`CombatEventHandler`, `ItemCatalog`, `WeaponCategory`, `WeaponEffect`, `BuffType`, `Wallet`, `ForgeSystem`,
`ShopConfig`, `ShopSystem`, `StockGenerator`, `MerchantController`, `ShopPanel`, `ItemSystem`, `AISystem`,
`AIController`, `AIContext`, `UtilityEvaluator`, `DungeonKeeper`, `DungeonKeeperAI`, `EncounterDirector`,
`AnimationController`, `AnimationInput`, `IronPresser`, `CopperHarpooner`, `WorldRenderer`, `HUD`,
`InventoryScreen`, `MenuController`, `MenuScreen`, `MenuLayout`, `MenuView`, `GameOptions`, `OptionsStore`,
`InputHandler`, `ParticleSystem`, `SoundSystem`, `VisualComfort`, `Game`, `AreaEffectSystem`, `NavigationSystem`,
`Biome`, `MusicPreview`; scripts de empacotamento (versão 1.3.0 e meta de pausa do coletor); `pom.xml` (1.3.0);
documentação.

## 3. Catálogo de armas (novas na 1.3)

| Arma | Categoria | Raridade | Ataque | Intervalo | Alcance | Andar mínimo | Efeito |
|---|---|---|---|---|---|---|---|
| Espada do Sentinela | Espada | Incomum | 9 | 0.45 s | 44 px | 1 | Até 1,2 s depois de bloquear um golpe: +30% de dano e +50% de postura |
| Adagas do Silêncio | Adaga | Incomum | 6 | 0.26 s | 30 px | 2 | +40% de dano em inimigos que ainda não te viram ou estão atordoados |
| Machado Sepulcral | Machado | Incomum | 14 | 0.86 s | 48 px | 2 | Cada inimigo derrotado nos últimos 4 s: +10% de dano (até +30%) |
| Rapier do Juramento | Rapier | Incomum | 9 | 0.32 s | 54 px | 1 | Esquiva perfeita: o próximo golpe é crítico garantido |
| Mangual das Criptas | Mangual | Rara | 20 | 1.05 s | 50 px | 3 | sem efeito especial (só a forma da categoria) |
| Lança do Vigia | Lança | Comum | 7 | 0.66 s | 82 px | 1 | +20% de dano em inimigos a mais de 60 px (golpe com a ponta) |
| Lâmina do Cristal Partilhado | Espada | Rara | 20 | 0.45 s | 46 px | 6 | O último golpe da sequência lança um estilhaço noutro inimigo próximo (50% do dano) |
| Garras da Corrupção | Manoplas | Rara | 17 | 0.22 s | 26 px | 7 | Golpes corroem: o alvo recebe +15% de dano de todas as fontes por 3 s |
| Foice do Abismo Cristalino | Foice | Épica | 27 | 0.80 s | 74 px | 10 | Cada inimigo além do primeiro no mesmo golpe: +12% de dano (até +36%) |
| Martelo de Obsidiana | Martelo | Épica | 34 | 1.08 s | 44 px | 11 | Interrompe qualquer preparação de inimigos comuns (ignora a resistência; chefes não) |
| Alabarda Profanada | Alabarda | Rara | 22 | 0.70 s | 66 px | 8 | Inimigo empurrado contra parede ou pilar fica atordoado por 0,6 s |
| Besta do Vazio | Besta | Rara | 22 | 0.55 s | 240 px | 9 | Virotes atravessam o primeiro inimigo e atingem o seguinte (60% do dano) |
| Espadão das Esporas | Espadão | Épica | 30 | 0.76 s | 56 px | 12 | Quebrar a postura solta esporos: inimigos a até 70 px ficam atordoados 0,5 s |
| Espada Condutora | Espada | Épica | 36 | 0.45 s | 48 px | 21 | A cada 4 acertos, o próximo golpe solta um arco em até 3 inimigos próximos (50%) |
| Manoplas de Pressão | Manoplas | Épica | 32 | 0.22 s | 26 px | 21 | Golpes em guarda erguida passam 70% do dano (em vez de 40%) e dobram a postura |
| Mangual de Escória | Mangual | Épica | 40 | 1.05 s | 54 px | 22 | Golpes queimam: 3 pulsos de 15% do ataque em 3 s (não acumula) |
| Rapier de Mercúrio | Rapier | Épica | 31 | 0.32 s | 56 px | 22 | Esquiva perfeita recarrega 2 s da habilidade da arma |
| Alabarda de Sobrecarga | Alabarda | Épica | 38 | 0.70 s | 70 px | 23 | Com uma frequência ativa: +35% de dano; sem nenhuma: -10% |
| Besta de Bronze | Besta | Épica | 30 | 0.55 s | 250 px | 23 | Carga de 5 virotes; a recarga completa leva 20% a mais |
| Martelo de Varkos | Martelo | Lendária | 50 | 1.08 s | 48 px | 26 | O golpe final da sequência e a habilidade soltam uma onda de prensa: 60% do dano em 80 px |

Ícones: `src/main/resources/assets/items/weapons/` (16×16, gerados por `tools/art/arsenal_items.py`). [I][A]

## 4. Categorias (14) e habilidades da arma [F]

Cada categoria tem forma de golpe, sequência (combo), velocidade de movimento, eficiência de bloqueio, postura,
perfuração e recuo próprios (`WeaponCategory`, `ComboSystem`). As 5 novas: **rapier** (estocadas rápidas em linha,
aparo), **alabarda** (alcance longo, varredura + estocada), **mangual** (arco de 300°, lento, giro), **manoplas**
(socos muito rápidos alternando as mãos, curto alcance), **besta** (à distância, pente de 3 virotes, recarga
1,5 s, queda de dano acima de 170 px, mira assistida num cone de 46°, sem golpe de perto).

| Categoria | Forma | Habilidade [F] | O que faz |
|---|---|---|---|
| Adaga | frente | Investida entre inimigos | Atravessa os inimigos à frente, ferindo cada um, sem receber dano no caminho. |
| Espada | frente | Corte de abertura | Avança e corta abrindo a guarda: muita postura no alvo. |
| Sabre | frente | Corte em retirada | Recua um passo cortando em arco: abre distância e pune quem avança. |
| Machado | arco | Golpe de execução | Machadada pesada; contra inimigos com pouca vida ou postura quebrada, dano muito maior. |
| Lança | linha | Estocada penetrante | Estocada longa que atravessa a fila inteira e ignora a guarda frontal. |
| Martelo | frente | Impacto sísmico | Martelo no chão: onda em volta que interrompe e derruba a postura de todos por perto. |
| Foice | arco | Corte circular | Giro completo da foice: atinge tudo em volta. |
| Lâminas duplas | frente | Sequência de lâminas | Cinco cortes seguidos à frente em meio segundo. |
| Espadão | arco | Golpe devastador | Preparação longa e um arco enorme que derruba a postura de todos à frente. |
| Rapier | linha | Contra-ataque preciso | Guarda de aparo por 0,6 s: o primeiro golpe frontal é aparado e respondido com uma estocada. |
| Alabarda | arco | Varredura e estocada | Varre em arco empurrando e, em seguida, estoca longe quem ficou na linha. |
| Mangual | arco | Giro crescente | A corrente se solta a cada volta: três giros com alcance cada vez maior. |
| Manoplas | frente | Sequência de impactos | Quatro socos rápidos e um gancho que quebra a postura. |
| Besta | linha | Disparo carregado | Carrega 0,6 s e dispara um virote que atravessa todos os inimigos da linha. |

Validação: AR01–AR15 e HP01–HP05 [A]; sensação de peso de cada arma [H].

## 5. Checkpoints

- Ao entrar em cada andar (1 a 30) o estado completo é gravado em `checkpoint.properties` (assíncrono, SHA-256,
  reserva). Na derrota, o checkpoint é marcado "retentar" e gravado na hora; a tela de derrota oferece **Retentar
  andar**, **Estatísticas da tentativa**, **Menu principal**, **Nova campanha** (com confirmação). [I][A] CP01–CP19
- Retentar volta ao início do andar com tudo como estava ao entrar (vida, itens, ouro, mercadores, chefe do zero);
  o que foi ganho na tentativa se perde (sem duplicação). Fechar o jogo e reabrir: "Continuar" retoma a tentativa
  pendente. [I][A]
- Expedição Clássica continua sem checkpoint (morte permanente). [I][A]
- Salvos antigos: checkpoint migrado do andar atual, com aviso. [I][A] CP (migração)

## 6. Cadência

Ações variadas (acerto, esquiva, bloqueio, contra-ataque, habilidade, uso do cenário...) enchem a barra; repetir a
mesma ação rende 20% (60% se estiver entre as três últimas); armas lentas rendem ×1,5. Cheia, dá um **pulso**: uma
frequência de ressonância estável (recarga 12 s; 9 s com o Eco da Cadência; −3 s com acessório de ressonância).
Parada fora de combate, cai. Barra fina no painel de ressonância. [I][A] RD, BD09 — ritmo e clareza [H]

## 7. Interações das ressonâncias

- **Forma por arma** (16 formas): ex. Ruptura vira estocada longa na lança, investida dupla nas adagas, impacto de
  avanço no martelo; Colapso vira giro no mangual, onda de impacto no martelo; Véu muda de tamanho e duração com a
  categoria. [I][A]
- **Bloqueio perfeito** gera o cinza estável na hora; esquiva perfeita, bloqueio perfeito, interrupção e erro de
  inimigo pesado abrem **contra-ataque** (×1,5 dano e postura por 1,2 s). [I][A]
- **Cenário:** selos das Criptas (lanças de osso, eco, prisão), cristais das Cavernas (refração, estilhaço,
  congelamento), máquinas da Fundição (relé, prensa, eco, calor). [I][A] RD01–RD12
- Técnicas da Chrys ajustam Cadência, janela de esquiva/bloqueio perfeitos, véu, postura e cenário (sempre com
  desvantagem). [I][A] BD06–BD09

## 8. Balanceamento (comparativo)

Detalhes, tabelas completas e critérios em `docs/BALANCEAMENTO.md` (dados em CSV). Resumo, Clássica, 30 andares:

| Perfil | 1.2.0 (20 seeds) | 1.3.0 (60 seeds) | 1.3.0 com checkpoints: limpas / após retomada |
|---|---|---|---|
| Espada inicial sem forja | 0% | 0% | 0% / 0% |
| Espada inicial com forja | 0% | 2% | 2% / 3% |
| Evolução equilibrada | 55% | 72% | 77% / 17% |
| Build ofensiva | 55% | 52% | 52% / 40% |
| Build defensiva | 50% | 75% | 73% / 18% |
| Build de mobilidade | 25% | 53% | 50% / 38% |
| Ressonâncias intencionais | 10% | 53% | 55% / 30% |
| Recompensas desfavoráveis | 0% | 0% | 0% / 5% |
| Raridade elevada | 25% | 98% | 98% / 2% |

Pontos fracos que continuam: **besta (0% no experimento por categoria) e adaga (10%)**; **recompensas
desfavoráveis** não concluem na Clássica; **o Keeper causa quase o dobro de dano, mas não derrota o bot**. [A] —
equilíbrio para pessoas [H]

## 9. Demonstrações das animações

- `docs/poses-armas-1.3.png`: 12 categorias, 6 quadros de cada golpe (preparação e acerto) com a arma na mão.
- `docs/arsenal-1.3.png`: habilidades do espadão e do mangual, virotes da besta, varredura da alabarda em jogo.
- São capturas renderizadas sem janela, quadro a quadro. **Não foram vistas em movimento numa tela real.** [H]

## 10. Capturas

`docs/derrota-1.3.png` (tela de derrota), `docs/opcoes-1.3.png` e `docs/teclas-1.3.png` (opções e troca de
teclas), `docs/inventario-comparacao-1.3.png` (comparação de armas), `docs/brilho-andar2-25-60-90.png`,
`docs/brilho-andar8-25-60-90.png`, `docs/brilho-andar23-25-60-90.png` (brilho 25 ≈ 1.2, 60 padrão, 90).

## 11. Prévia das trilhas

Prévias WAV (11 trilhas, 60 s cada, e os 21 efeitos sonoros, incluindo os 11 de combate novos) geradas por
`java -cp DungeonZero.jar dungeonzero.audio.MusicPreview <pasta>` e `... MusicPreview --sfx <pasta>`. A trilha
adaptativa da 1.2 foi preservada (não reinicia ao trocar de sala; testes MU). **Nenhuma trilha nem efeito foi
ouvido neste ambiente** — qualidade, timbre e volume [H].

## 12. Desempenho

`docs/DESEMPENHO.md`. Os picos de 50–86 ms da 1.2 eram pausas do coletor de lixo (11 de 12 picos coincidiram com
pausas medidas). Com menos alocação por quadro e meta de pausa de 8 ms no pacote: médias de 4–5 ms por quadro,
máximos de 17–24 ms em 15 de 16 medições; **resta um pico de 51,8 ms no Axioma** (uma semente). [A] — **60 FPS no
Windows não foi medido** [H].

## 13. Testes

**647 testes executados, 647 aprovados, 0 reprovados** (os 561 da 1.2 continuam no conjunto; alguns foram
ajustados porque o comportamento esperado mudou — lista em `docs/TESTES.md`). Sem ciclos entre pacotes.
Teste de fumaça do JAR numa tela virtual (Xvfb, 1920×1080): `SMOKE TEST: OK`, 60 FPS no menu. [A]
Windows (compilação, testes, cobertura, EXE, instalador, portátil): **só depois do envio**, no GitHub Actions.

## 14. Limitações conhecidas

- **Controle físico não funciona nesta versão:** a camada de entrada, zona morta configurável, mapeamento e
  navegação estão prontos e testados com um controle virtual, mas a leitura de um controle real exige uma
  biblioteca nativa que não pôde ser baixada nem testada aqui (a identificação do dispositivo fica para quando ela
  for incluída).
- Poses do herói são procedurais sobre o ícone da arma (não arte quadro a quadro); animações dos inimigos: só o passo
  sincronizado com a velocidade e dois clipes especiais passaram a tocar — o resto da revisão de inimigos não foi
  feita.
- Cenários (layouts, decoração, geometria das salas) **não foram revisados**.
- Mortes de inimigos continuam com as animações da 1.2.
- Balanceamento só por bot: besta e adaga fracas; partidas com recompensas ruins não terminam na Clássica; Keeper não
  derrota o bot.
- Tudo o que é visual ou sonoro foi conferido por capturas e testes, não numa sessão jogada.

## 15. Instalação

- **Windows (recomendado):** `DungeonZero-Setup.exe` (instala sem administrador, cria atalhos) ou
  `DungeonZero-Windows-x64-Portable.zip` (extrair e abrir `DungeonZero.exe`). Os dois trazem o Java; não é preciso
  instalar Java, Maven nem IDE.
- **JAR:** com Java 17+, `java -jar DungeonZero.jar` (opcional: `java -XX:MaxGCPauseMillis=8 -jar DungeonZero.jar`).
- Os arquivos são gerados pelo GitHub Actions a partir do código enviado. Nenhuma Release definitiva é publicada sem
  autorização.

## Critérios de aceite

| Critério | Situação |
|---|---|
| Checkpoints disponíveis em todos os 30 andares | ✅ [A] |
| Jogador retorna ao começo do andar após morrer | ✅ [A] |
| Salvamento normal preservado | ✅ [A] |
| Nenhuma duplicação de recursos | ✅ [A] (retomada restaura o estado do checkpoint; testes de ouro e itens) |
| Campanhas antigas migradas de maneira segura | ✅ [A] |
| Aproximadamente 20 novas armas integradas | ✅ 20 [A] |
| Novas categorias mecanicamente distintas | ✅ [A] |
| Ataques especiais por categoria | ✅ 14 [A] |
| Combos funcionalmente diferentes | ✅ [A] |
| Cadência de combate integrada | ✅ [A] |
| Ressonâncias aprofundadas | ✅ [A] |
| Builds rebalanceadas | ⚠️ parcial [A] — besta e adaga fracas no bot |
| Recuperação de partidas desfavoráveis | ⚠️ parcial [A] — melhora com checkpoints, não conclui na Clássica |
| Mercadores atualizados | ✅ [A] |
| IA adaptada às novas armas | ✅ [A] |
| Bosses revisados | ⚠️ parcial [A] — Keeper redesenhado e mais perigoso, ainda vencido pelo bot |
| Animações do protagonista melhoradas | ✅ procedural [A] / aparência [H] |
| Animações dos inimigos refinadas | ⚠️ parcial — passo e dois clipes; revisão completa não feita |
| Iluminação melhorada | ✅ [A] por capturas / sensação [H] |
| HUD sem obstrução | ✅ por capturas [A] / [H] |
| Trilha adaptativa preservada | ✅ [A] |
| Efeitos sonoros diferenciados | ✅ 11 sons de combate [A] / ouvir [H] |
| Suporte a controle validado | ❌ camada pronta e testada com controle virtual; controle físico não incluído |
| Desempenho revisado | ✅ medido e corrigido [A] / Windows [H] |
| Testes automatizados aprovados | ✅ 647/647 [A] |
| Executável Windows gerado | ⏳ depende do envio ao GitHub (Actions) |
| Nenhum novo andar implementado | ✅ |
| Nenhum sistema narrativo desenvolvido | ✅ |
