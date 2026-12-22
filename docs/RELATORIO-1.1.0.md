# Relatório final — Dungeon Zero 1.1.0

Atualização de estabilidade, balanceamento e refinamento, feita sobre o repositório real (1.0.6 publicada + 1.0.7
preparada e não publicada). Nada foi recriado do zero, nenhum andar novo foi criado, o Swing e a arte foram mantidos.

**Ambiente:** Linux, OpenJDK 21, sem tela (testes e capturas em modo headless; teste de fumaça do JAR numa tela
virtual Xvfb). O Maven Central está bloqueado aqui: o `mvn verify` (com JaCoCo) e todo o pacote Windows só rodam no
GitHub Actions. **Nada foi executado no Windows nesta atualização.**

## 1. Situação por etapa

Legenda: **Testado** = coberto por teste automatizado aprovado aqui · **Feito, não validado** = implementado,
sem teste ou sem o ambiente necessário · **Não feito** = fora desta entrega.

| Etapa | Testado | Feito, não validado | Não feito |
|---|---|---|---|
| 1 Salvamento | IA, chefes (vida, fase, cristais), invocações, recargas, corrupção, ressonâncias, elites/postura, adulteração → reserva, formato antigo, retomada em pausa (SV14–SV21) | Ciclo fechar/reabrir no EXE do Windows (D12 existe no CI, não rodou para a 1.1.0) | Golpe/esquiva do jogador em andamento no instante do salvamento; controladores de inimigos de outras salas (recomeçam ao entrar) |
| 2 Rebalanceamento | Identidade das armas (passo, bloqueio, afinidade), efeitos raros, teto das poções (RF01–RF03, P04); bot com 540 partidas | — | Revisão de preços, quantidade de ouro, raridade por andar e recompensas de elites/chefes (só medidos, não alterados); curva por grupos de andares sem mudanças novas além dos chefes e da IA |
| 3 Chefes | Keeper (carapaça/brechas), Cavaleiro (3 posturas, contra-ataque, Ruína), Mantenedor (território, esporângios, regeneração condicionada, invocações, limite de perigos), Malakar (cristais × ressonâncias, núcleo) (BM01–BM05, RF04) | Leitura dos avisos com tela real; áudio próprio das mecânicas novas (usam os sons existentes) | Sequências de abertura roteirizadas do Keeper |
| 4 IA adaptativa | Permanência numa região, resposta à poção com tempo de reação, protetor de unidade frágil (BM06–BM08); o restante (esquiva por direção, distância, padrões, flanqueamento, reservas de ataque) já existia e continua testado | — | Controle de corredores; resposta ao uso de ataques à distância do jogador; respostas por espécie além do Conjurador, Stalker e Cavaleiro |
| 5 Animações | 10 espécies, todos os estados, quadros com arte, sem quadros repetidos na caminhada, espelho, dano no quadro do impacto, prioridades, delta time, eventos (AN01–AN10) | Aparência em movimento numa tela real (vista só em capturas e no GIF) | Arte de costas (não existe na folha oficial); animações dos chefes (continuam com os quadros da folha) |
| 6 Ressonâncias | Afinidade das armas, cristais/núcleo do Malakar, carapaça ignorada por habilidades (RF02, BM05, RF04) | — | Interação com armaduras e com corrupção; novas modificações da Chrys |
| 7 NPCs | Teto das poções do Luke (P04); comparação na loja mostra a identidade da categoria | Linha nova no painel da Chloe (vista só em código, sem captura) | Revisão de disponibilidade por andar e preços do Luke, Chloe e Chrys |
| 8 HUD | Painel sai sobre aviso de ataque; HUD compacta gravada; minimapa recolhe em luta de chefe (RF05, RF06) | Capturas em 960×640, 1280×720, 1920×1080, 2560×1440 (headless) | Controle de volume separado por tipo de som; novos sons (nenhum som novo foi criado) |
| 9 BalanceBot | 9 perfis × 60 seeds, métricas exigidas, comparação antes/depois, reprodutibilidade | — | Testes humanos |
| 10 Qualidade | 491 testes; dependências entre pacotes sem ciclos; update e render medidos separadamente (sem tela) | JaCoCo (configurado no `pom.xml`, só roda no CI) | Desempenho no Windows |
| 11 Distribuição | JAR gerado e teste de fumaça OK (Xvfb); salvar → reabrir → continuar OK no JAR (Xvfb) | Workflow: resumo JUnit + cobertura, ações atualizadas, instalador Inno Setup com D13 — **nada disso rodou ainda** | Tag e Release (aguardam autorização) |

## 2. Animações por inimigo (andares 6–20)

Todas geradas de `enemies/caverns/cav_<nome>_0.png` (arte oficial) por `tools/art/cavern_anim.py`. Quadros por
estado: repouso 6, caminhada 8, corrida 6, preparação 5, ataque 6, recuperação 3, dano 3, desequilíbrio 6, morte 10,
habilidade 6.

| Inimigo | Partes animadas | Ataque | Morte | Habilidade (tocada no jogo?) |
|---|---|---|---|---|
| Corrupted Slime | corpo inteiro (achatar/esticar) | bote com esticada | derrete no chão | pulso (gerada, ainda não ligada a uma ação) |
| Crystal Bug | patas, cristais | investida rente ao chão (+ variantes) | fragmenta | agacha antes de investir (gerada, não ligada) |
| Corrupted Skeleton | pernas, espada, crânio, capa | golpe por cima; variantes para cima/baixo | desmonta: crânio rola, ossos caem | recua com a espada (gerada, não ligada) |
| Corrupted Goblin | pernas, arco, cabeça | puxa a corda e dispara; variantes | tomba | salto para trás (gerada, não ligada) |
| Corrupted Golem | braços, pernas, núcleo | braço da frente desce | fragmenta | pisão com os dois braços (gerada, não ligada) |
| Crystal Crawler | três grupos de patas, cristais | bote | fragmenta | agacha (gerada, não ligada) |
| Corrupted Knight | pernas, escudo, espada, capa, elmo | espada erguida e golpe descendente; variantes | ajoelha e tomba, armas caem | escudo à frente — **sim**, enquanto está em guarda |
| Void Caster | cajado, orbe, mão, capuz, manto | ergue o cajado; variantes | energia sobe e se dissipa | conjuração — **sim**, ao lançar a área do Vazio |
| Corrupted Stalker | garras, pernas, cabeça | garra da frente; variantes | tomba | agacha antes de investir (gerada, não ligada) |
| Crystal Sentinel | cristais laterais, coroa, núcleo, pernas | cristais e corpo à frente | fragmenta | pulso protetor — **sim**, ao proteger aliados |

## 3. Métricas principais (detalhes em `docs/BALANCEAMENTO.md`)

| Perfil (60 partidas) | Vitórias | Andar médio |
|---|---|---|
| Espada inicial sem forja | 0% | 12,9 |
| Espada inicial com forja | 3% | 15,0 |
| Evolução equilibrada | 70% | 18,8 |
| Build ofensiva | 63% | 17,6 |
| Build defensiva | 77% | 18,7 |
| Build de mobilidade | 45% | 17,2 |
| Ressonâncias intencionais | 48% | 16,3 |
| Recompensas desfavoráveis | 3% | 15,8 |
| Raridade elevada | 98% | 20,0 |

Keeper: 12 s → 23 s em média; dano recebido 26 → 44. Pontos fracos encontrados e **não** corrigidos: o perfil de
ressonâncias intencionais rende menos que a build equilibrada, e partidas sem sorte ainda raramente vencem.

Desempenho, sem tela (Linux, luta do Cavaleiro, média de 600 quadros): render 8,2 ms (960×640), 9,1 ms (1280×720),
11,7 ms (1920×1080), 15,0 ms (2560×1440); update abaixo de 0,2 ms. Não é medição no Windows nem com placa de vídeo;
não afirma 60 FPS.

## 4. Capturas

`docs/animacoes-cavernas.gif`, `docs/hud-960x640.png`, `docs/hud-1280x720.png`, `docs/hud-1920x1080.png`,
`docs/hud-2560x1440.png` (painel de vida recolhido sobre o golpe anunciado), `docs/cavaleiro-posturas.png`,
`docs/mantenedor-esporangios.png`, `docs/keeper-carapaca.png`. Todas sem tela real.

## 5. Arte e som

- Animações: só pixels da arte oficial (partes deslocadas/giradas; Scale2x e vizinho mais próximo, sem cores novas,
  exceto o clarão de dano e o brilho violeta dos cristais, que clareiam as cores existentes).
- Esporângio do Mantenedor: sprite original novo (grade de pixels em `SpriteData`, paleta do jogo).
- Nenhum som novo; as mecânicas novas usam os sons já existentes (gerados no próprio jogo).

## 6. Limitações conhecidas

- Sem tela real e sem Windows: aparência em movimento, desempenho e o pacote Windows não foram validados aqui.
- A folha oficial não tem vista de costas: inimigos andando para cima usam a vista lateral.
- Os chefes continuam com as animações recortadas da folha deles.
- A habilidade só toca no Cavaleiro Corrompido (guarda), no Conjurador e no Sentinela; nas outras 7 espécies o clipe
  existe na folha, mas nenhuma ação o dispara ainda (os ataques especiais delas usam preparação e ataque).
- Balanceamento por simulação; precisa de partidas humanas.
- Etapa 2 (preços, ouro, raridade por andar) e etapa 7 (estoque dos mercadores) foram medidas, não revisadas.

## 7. Como executar

- Jogo: `java -jar DungeonZero.jar` (Java 17+), ou pelo pacote Windows gerado no GitHub Actions.
- Testes: `mvn verify` (relatório JaCoCo em `target/site/jacoco/index.html`).
- Bot: `java -cp target/classes:target/test-classes:<junit> dungeonzero.core.BalanceBot saida.md 60 20 ALL`
  (um processo por grupo de perfis e `--merge` para juntar).
- Animações: `cd tools/art && python3 cavern_anim.py` (precisa de Pillow e NumPy).
