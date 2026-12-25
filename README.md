# Dungeon Zero

RPG roguelike 2D de fantasia sombria, top-down, em **Java 17+, Java Swing e pixel art**.
Desça pelos **30 andares** de uma masmorra gerada a cada partida: as Criptas (1–5), as **Cavernas da Corrupção**
(6–20) e a **Fundição das Frequências** (21–30), com chefes nos andares 5, 10, 15, 20, 25 e 30, até silenciar
**Axioma, o Motor de Mil Ecos**.
A identidade do jogo é o **Sistema de Ressonância de Combate**: lutar bem (golpes em sequência,
esquivas perfeitas e bloqueios) gera energia que se combina em habilidades especiais.
E a masmorra **aprende**: os inimigos observam como você luta e se adaptam, de forma limitada e justa. O
**Dungeon Keeper**, no 5º andar, usa tudo o que a masmorra aprendeu.

> **1.4.4 — Maestria, Imersão e Qualidade de Combate:** herói sem quedas achatadas ou cortadas e com o braço levando
> a poção à boca nas 4 direções; **investida e conjuração do Cavaleiro Profanado** e conjuração do Mantenedor quadro a
> quadro, investida vertical de frente/de costas com rastro na direção real e especial que não "come" o quadro do
> impacto; arenas das Cavernas e da cripta com sarcófagos, estandartes, cogumelos luminosos, cristais e luz própria;
> **habilidade harmonizada** (perfeita precisa ou bloqueio perfeito → "GUARDA ABERTA"); experimento controlado mostra
> que jogar com maestria encurta as lutas de chefe ~5% e reduz o dano recebido 4–7% sem multiplicador novo; **Sabre**
> com golpe final em arco (deixa de ser cópia da Espada); ouro gravado em até 2 s e salvo que não traz mais números de
> balanceamento antigos; abertura com metade do pico de memória; HUD sem texto vazando; roteiro de playtest com
> teclado e controle. Nenhuma vida, dano ou multiplicador mudou.
> ![chefes](docs/1.4.4/chefes-investida-conjuracao-1.4.4.gif) ![herói](docs/1.4.4/heroi-queda-pocao-1.4.4.gif)
> Detalhes em `docs/ALTERACOES.md`, `docs/RELATORIO-1.4.4.md` e `docs/PLAYTEST-1.4.4.md`.
>
> **1.4.3 — Identidade visual, animações e refinamento de combate:** os **18 inimigos** das Cavernas e da Fundição
> com animações articuladas (preparação, golpe, recuperação, dano, atordoamento e morte) e **golpe frontal** (quem está
> atrás não leva dano); golpes do herói acertam o **corpo desenhado** dos inimigos altos; **seis chefes** com entrada,
> troca de fase, vulnerabilidade e derrota próprias, impacto proporcional ao tamanho e **arenas com composição
> própria**; herói com **esquiva, queda, poção e ressonância nas 4 direções** e corrida de 6 quadros (a queda agora
> aparece antes da tela de derrota); leitura de obstáculos, perigos e projéteis; esquiva perfeita precisa abre o
> caminho do **Véu Glacial**; **medição de quadros numa janela real do Windows** no workflow. Nenhuma vida, dano ou
> multiplicador mudou. ![inimigos](docs/1.4.3/inimigos-cavernas-1.4.3.gif) ![herói](docs/1.4.3/heroi-direcionais-1.4.3.gif)
> Detalhes em `docs/ALTERACOES.md`, `docs/RELATORIO-1.4.3.md` e `docs/PLAYTEST-1.4.3.md`.
>
> **1.4.2 — Polimento Final e Playtest:** golpes do herói à esquerda **sem espelho** (a armadura assimétrica do
> Modelo D fica do lado certo) e corrida com quadros próprios; o herói pisca translúcido com a arma ao levar dano;
> troca de fase dos chefes **na barra do chefe** (sem faixas grandes no meio da luta) e barra sem textos sobrepostos;
> **Keeper do tamanho de um chefe** (~88 px; mesma caixa de colisão); arenas com círculo gravado e chefes 10/20/30
> com aura; contorno leve de leitura nos inimigos; ressonâncias investigadas e ajustadas (Ruptura 300%, Colapso
> 260%, Harmonia 15%); **roteiro de playtest no Windows** e ferramenta de diagnóstico só para a equipe (pular para
> andares e chefes, avaliação de áudio) fora do jogo.
> ![arenas](docs/comparacao-1.4.2-arenas.png) ![herói](docs/heroi-esquerda-antes-depois-1.4.2.gif)
> Detalhes em `docs/ALTERACOES.md`, `docs/RELATORIO-1.4.2.md` e `docs/PLAYTEST-1.4.2.md`.
>
> **1.4.1 — Identidade e Acabamento:** protagonista **"Modelo D — Assimétrico"** reconstruído das referências
> aprovadas, com a arma na mão em todas as 14 categorias; quebra de postura e atordoamento animados e efeitos por
> quadro nas 18 criaturas; **seis chefes revistos sem aumento de vida** (Cavaleiro duelista, micélio do Mantenedor,
> Colapso de Malakar, manômetro de Varkos, Recalibração e Síntese do Axioma) e apresentação dos chefes;
> **8 salas novas** assimétricas; gestos de trabalho dos mercadores; contracanto, temas do Cavaleiro e do Mantenedor,
> 19 efeitos sonoros novos e mixagem medida; **troca de botões do controle**, sensibilidade e ícones dos botões;
> quadros de animação recortados (menos memória), luz dos perigos mais barata (fim dos picos no Axioma) e heap inicial
> de 256 MB; **correção:** a esquiva agora atravessa de verdade a onda de choque e os demais golpes do chão.
> ![herói](docs/heroi-movimento-1.4.1.gif) ![chefes](docs/chefes-1.4.1.png) ![inimigos](docs/inimigos-1.4.1.gif)
> Detalhes em `docs/ALTERACOES.md` e `docs/RELATORIO-1.4.1.md`.
>
> **1.4.0 — Refinamento do Abismo:** salvamentos duráveis (reserva protegida, nova tentativa com aviso no HUD,
> checkpoint gravado antes do andar começar, gravação na hora depois de compras, forja, equipamento e poções) e
> **auxílio da forja** para quem trava num andar; **arena de armas** (mesma seed, mesmo ponto, só a arma muda) usada
> para rebalancear as 14 categorias — **besta** com coronhada, mira no ponto de encontro e carga 4, **adagas** com
> flanco e duas armas novas; **chefes** revisados (Keeper mais longo e com estacas desde a fase 1; Mantenedor,
> Varkos e Axioma mais resistentes); **herói quadro a quadro** (preparação, impacto no momento do dano,
> recuperação, esquiva, bloqueio, dano, poção, ressonância, morte), inimigos das Criptas e Keeper animados por estado,
> **cenário novo** nos três biomas; **música e efeitos em 44,1 kHz estéreo** com motivo do Dungeon Zero, volume do
> ambiente e mixagem com prioridade; **controle XInput** (Xbox) no Windows; tamanho do texto e legendas de sons.
> ![herói](docs/animacoes-heroi-1.4.gif) ![armas](docs/animacoes-armas-1.4.gif)
> Detalhes em `docs/ALTERACOES.md` e `docs/RELATORIO-1.4.0.md`.
>
> **1.3.0 — Domínio das Ressonâncias:** checkpoint em **todos os 30 andares** e tela de derrota nova (retentar
> andar, estatísticas da tentativa, menu, nova campanha); **5 categorias novas** (rapier, alabarda, mangual,
> manoplas, besta) e **20 armas novas**; **combos** e **habilidade da arma [F]**; **bloqueio perfeito**,
> contra-ataques e **Cadência**; ressonâncias com forma própria por arma e reações com o cenário; 6 técnicas da Chrys
> com vantagem e desvantagem, sinergias de equipamento, fundição em crédito da forja, 5 poções novas; inimigos que
> reconhecem a arma do jogador; **Dungeon Keeper redesenhado**; herói com a arma na mão e pose por categoria; brilho
> configurável; opções novas (volume geral, partículas, tamanho da janela, **troca de teclas**); sons de combate.
> Detalhes em `docs/ALTERACOES.md` e `docs/RELATORIO-1.3.0.md`.
>
> **1.2.0 — A Fundição das Frequências:** 10 andares novos (21–30) com circuitos de relés que gastam a frequência
> ativa, sobrecarga com consequência anunciada, prensas e metal fundido; 8 inimigos novos (Vigia de Bronze,
> Rastejante de Rebites, Arpoador de Cobre, Fole de Escória, Sino Rachado, Prensador de Ferro, Tecelão de Correntes,
> Espelho de Mercúrio); **Varkos, Mestre das Prensas** (25) e **Axioma, o Motor de Mil Ecos** (30); ecos de combate;
> eventos de decisão; diretor de encontros; **modos Expedição (checkpoints nos andares 6, 11, 16, 21 e 26) e
> Expedição Clássica** (morte permanente), com estatísticas separadas; **Legado do Zero**; 6 equipamentos da Fundição;
> música original sintetizada pelo próprio jogo, adaptativa, com temas de Varkos e Axioma; opção "Reduzir clarões".
> ![Fundição](docs/fundicao-27.png)
> Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md`, `docs/MUSICA.md` e
> `docs/RELATORIO-1.2.0.md`.
>
> **1.1.0:** salvamento completo (IA, chefes, cristais, invocações, recargas, ressonâncias; soma de verificação e
> retomada em pausa); os 10 inimigos das Cavernas ganharam animações de repouso, caminhada, preparação, ataque,
> recuperação, dano, desequilíbrio, morte e habilidade, geradas a partir da arte oficial
> (![animações](docs/animacoes-cavernas.gif)); Keeper com carapaça e brechas, Cavaleiro com posturas,
> Mantenedor com território, esporângios e regeneração condicionada, cristais de Malakar ligados às ressonâncias;
> IA que nota quando o jogador se fixa numa região, aproveita a poção e protege atiradores e conjuradores;
> identidade das armas (passo, bloqueio, afinidade de ressonância) e efeitos das armas raras; HUD que nunca esconde
> um golpe anunciado e **HUD compacta** (tecla **H**); BalanceBot com 9 perfis e 60 partidas por perfil.
> Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md` e `docs/RELATORIO-1.1.0.md`.
>
> **1.0.7:** o instalador passou a ser feito com Inno Setup (o instalador MSI anterior podia parar em arquivos
> travados de outros programas, como o Wallpaper Engine). Instala na pasta do usuário, sem pedir administrador.
>
> **1.0.6:** corrigido o defeito que impedia carregar a partida salva depois de jogar de verdade (o filtro de
> segurança recusava as estatísticas de combate, e a 1.0.4/1.0.5 apagava o arquivo). Um salvo que não carregar agora
> é guardado de lado (`run.falhou-*.properties`), nunca apagado.
>
> **1.0.5:** ao reabrir o jogo, o menu já vem em **Continuar** e mostra o andar e a hora da partida salva; o jogo
> grava também quando o Windows o encerra (desligar, sair da conta), guarda uma cópia de reserva do salvo e um
> registro `save.log`; o workflow testa no Windows o ciclo jogar → fechar a janela → reabrir → Continuar (D12).
>
> **1.0.4:** **salvamento automático** a cada 15 s de jogo, ao limpar uma sala, ao pausar, ao descer de andar e ao
> fechar o jogo, no **ponto exato** (sala, posição, inimigos derrotados e feridos, baús, itens no chão, lojas).
> "Continuar" volta para lá, mesmo depois de o jogo ser fechado à força.
>
> **1.0.3:** a partida passou a ser salva (no começo de cada andar). Os painéis do HUD ficam quase transparentes quando o personagem passa por baixo
> deles. A versão portátil traz "Criar atalho na Area de Trabalho.bat" (copiar só o `.exe` não funciona).
>
> **1.0.2:** em tela cheia o jogo **cobre o monitor inteiro** (ex.: 1920×1080) sem distorcer: a sala ocupa a altura
> toda e a rocha da masmorra continua dos lados; o HUD vai para os cantos do monitor. Interface, textos e menus são
> desenhados na resolução real do monitor (nítidos) e o menu inicial usa a arte oficial em alta resolução.
> **F11** ou Opções → Tela cheia volta à janela de 960×640 (desde a 1.0.1).
>
> **Versão 1.0.0 — Expansão para a game jam:** 20 andares; bioma **Cavernas da Corrupção** (6–20) com os 10 inimigos
> da folha oficial, elites e corrupção cristalina; chefes **Cavaleiro Profanado** (10), **Mantenedor Fúngico** (15) e
> **Malakar** (20) recortados das folhas oficiais; XP e níveis com melhorias à escolha; postura e quebra; classes de
> armadura; raridade Épica; forja da Chloe; acessórios da Chrys; HUD novo com minimapa, escala da interface e
> "Reduzir tremor". Referência completa: [`docs/EXPANSAO.md`](docs/EXPANSAO.md). Balanceamento medido por simulação:
> [`docs/BALANCEAMENTO.md`](docs/BALANCEAMENTO.md).
>
> | Cavernas | Cavaleiro Profanado | Mantenedor Fúngico | Malakar |
> |---|---|---|---|
> | ![](docs/cavernas.png) | ![](docs/cavaleiro-profanado.png) | ![](docs/mantenedor-fungico.png) | ![](docs/malakar-corrupcao.png) |
>
> **Versão 0.7.0 — Menu e opções (M5):** o menu inicial reproduz a arte oficial (`tools/art/reference/menu.png`):
> Novo Jogo, Continuar, Opções, Estatísticas, Créditos e Sair, com chamas e runas animadas. Opções de volume
> (música e efeitos) e de dicas do tutorial, salvas entre as sessões; estatísticas acumuladas de todas as partidas;
> a pausa virou um menu (Continuar, Opções, Como jogar, Menu principal).
>
> **Santuário dos Três Mercadores (0.6):** uma sala segura em todo andar com **Chloe** (10 armas com
> golpes próprios), **Luke** (10 poções, efeitos temporários) e **Chrys** (Tecelagem de Ressonâncias: 9 modificações
> e 4 encantamentos), economia com compra e venda, e o dragão-de-komodo da Chrys. Na 0.6.1 o cenário, os mercadores,
> o dragão e os retratos passaram a ser derivados das imagens oficiais (comparação em
> [`docs/santuario-comparacao.png`](docs/santuario-comparacao.png)). Detalhes em
> [`docs/MERCHANTS_DESIGN.md`](docs/MERCHANTS_DESIGN.md).

| Santuário do Abismo | Forja da Chloe | Caldeirão do Luke | Tecelagem (Chrys) |
|---|---|---|---|
| ![](docs/santuario.png) | ![](docs/loja-chloe.png) | ![](docs/loja-luke.png) | ![](docs/tecelagem.png) |

| Efeitos no HUD | Inventário | Sala de tesouro | Fonte de cura |
|---|---|---|---|
| ![](docs/santuario-efeitos.png) | ![](docs/inventario.png) | ![](docs/sala-tesouro.png) | ![](docs/fonte-de-cura.png) |

| Guardião: investida | Guardião: mudança de fase | Diagnóstico da IA (F3 + F4) | Vitória com relatório |
|---|---|---|---|
| ![](docs/guardiao-investida.png) | ![](docs/guardiao-fase.png) | ![](docs/ia-diagnostico.png) | ![](docs/vitoria.png) |

| Habilidade preparada | Colapso Titânico | Véu Glacial | Ruptura Carmesim |
|---|---|---|---|
| ![](docs/ressonancia-preparada.png) | ![](docs/colapso-titanico.png) | ![](docs/veu-glacial.png) | ![](docs/ruptura-carmesim.png) |

| Menu inicial | Opções | Menu de pausa | Game Over com estatísticas |
|---|---|---|---|
| ![](docs/menu.png) | ![](docs/opcoes.png) | ![](docs/pausa.png) | ![](docs/game-over.png) |

| Instruções (antiga tela de pausa) | Arqueiro | Combate |
|---|---|---|
| ![](docs/pausa-instrucoes.png) | ![](docs/arqueiro.png) | ![](docs/combate.png) |

---

## Sumário
1. [Requisitos técnicos](#requisitos-técnicos)
2. [Como executar](#como-executar) — EXE, JAR, IntelliJ, Maven
3. [Controles](#controles)
4. [Ressonância](#ressonância) — frequências, combinações, regras
5. [Combate](#combate) — ataque, esquiva, bloqueio, inimigos
6. [Itens e inventário](#itens-e-inventário) — equipamentos, poções, baús, acessórios e Ressonância
7. [Santuário e mercadores](#santuário-e-mercadores) — Chloe, Luke, Chrys, economia, Tecelagem, komodo
   · [Expansão 1.0.0](docs/EXPANSAO.md) — Cavernas, inimigos, elites, corrupção, chefes, equipamento, forja
8. [Inteligência artificial adaptativa](#inteligência-artificial-adaptativa) — como a masmorra aprende, Dungeon Keeper
9. [Parâmetros de balanceamento](#parâmetros-de-balanceamento)
10. [Arquitetura](#arquitetura)
11. [Testes](#testes) · [Desempenho](docs/DESEMPENHO.md)
12. [Distribuição Windows](#distribuição-windows) — scripts, portátil, instalador, GitHub Actions
13. [Roteiro](#roteiro) · [Limitações conhecidas](#limitações-conhecidas) · [Créditos e licenças](#créditos-e-licenças)

---

## Requisitos técnicos

| Item | Versão |
|---|---|
| JDK (desenvolvimento) | **17 ou superior** (testado com 21) |
| Maven | 3.8+ (o IntelliJ já traz um embutido) |
| Dependências de execução | **nenhuma** (só o JDK: módulos `java.base` e `java.desktop`) |
| Dependências de teste | JUnit 5.10.2 |
| Jogador final (versão portátil) | Windows 10/11 64 bits — **não precisa instalar Java** |

## Como executar

### Jogador: versão portátil (EXE)
1. Descompacte `DungeonZero-Windows-x64-Portable.zip`.
2. Abra a pasta `DungeonZero` e dê dois cliques em **`DungeonZero.exe`**.

A pasta traz o próprio Java (`runtime/`). Instruções para o jogador: [`packaging/LEIA-ME.txt`](packaging/LEIA-ME.txt).

### JAR (com Java 17+ instalado)
```bash
java -jar DungeonZero.jar
# opcional, as mesmas opções da versão empacotada (menos pausas do coletor de lixo):
java -XX:MaxGCPauseMillis=8 -Xms256m -jar DungeonZero.jar
```

### IntelliJ IDEA
1. `File > Open...` → pasta `DungeonZero` (ou `pom.xml`) → **Open as Project**.
2. `File > Project Structure > Project` → **SDK 17+**, *Language level* 17.
3. Abra `src/main/java/dungeonzero/Main.java` → ▶ **Run 'Main.main()'**.
4. Testes: botão direito em `src/test/java` → **Run 'All Tests'**.

### Maven
```bash
mvn clean test                      # compila e roda os testes
mvn clean package                   # gera target/DungeonZero.jar
java -jar target/DungeonZero.jar    # executa
mvn exec:java                       # executa direto pelo Maven
java -jar target/DungeonZero.jar --smoke-test   # abre, verifica e fecha sozinho (código 0 = ok)
```

## Controles

| Tecla | Controle (XInput, 1.4) | Ação |
|---|---|---|
| W A S D / setas | analógico esquerdo / direcional | Mover |
| Espaço | A | Atacar (ou usar Ruptura Carmesim / Colapso Titânico preparados); com a besta e um inimigo colado (ou vazia), **coronhada**; **segurar com a besta** trava a mira: o herói anda de costas e dispara sozinho quando a besta fica pronta |
| Shift | B | Esquivar (ou usar Véu Glacial preparado) |
| Q (segurar) | LB ou gatilho esquerdo | Bloquear — protege só a frente. Começar o bloqueio até 0,20 s antes do golpe = **bloqueio perfeito** (sem dano, abre contra-ataque) |
| F | X | **Habilidade da arma** (1.3): uma por categoria, com recarga; com a besta, o painel mostra os virotes |
| E | RB | Usar a escadaria, abrir baú, beber da fonte, **conversar com um mercador** ou interagir com o dragão-de-komodo (a dica aparece sobre o herói) |
| I | BACK | Abrir/fechar o inventário (o mundo fica congelado) |
| R | Y | Beber a poção mais adequada (a menor que recupera toda a vida que falta) |
| No inventário | Setas/WASD mover · Enter/Espaço/E equipar, beber ou desequipar · X descartar · R poção · I/ESC fechar |
| Nas lojas | Setas/WASD navegar · ←/→ quantidade (Luke) ou combinação (Chrys) · Enter/E/Espaço confirmar · X restaurar/remover (Chrys) · ESC voltar/fechar · **mouse**: passar seleciona, clicar confirma |
| Menus | Setas/WASD escolher · Enter/Espaço confirmar · ←/→ ajustar opções · ESC voltar · **mouse**: passar seleciona, clicar confirma (◄ ► nas opções) |
| ESC | Menu de pausa (Continuar, Opções, Como jogar, Menu principal); ESC de novo continua. "Menu principal" guarda a partida e "Continuar" no menu inicial volta a ela |
| I (fim de partida) | Alterna o relatório da IA e o relatório de comércio |
| Enter / ESC (fim de partida) | Nova partida / voltar ao menu inicial (telas de Game Over e de Vitória) |
| H | **HUD compacta**: recolhe minimapa e efeitos temporários (o painel de ressonância aparece só com frequência ativa); a escolha fica salva |
| F11 | Alterna **tela cheia** (padrão) e janela de 960×640; a escolha fica salva (também em Opções → Tela cheia) |
| Opções → Teclas… | **Troca de teclas** (1.3) das ações de jogo; setas, ENTER, ESC, F3/F4/F11, X e N ficam fixos |
| F3 | Diagnóstico (desligado por padrão): FPS, seed, colisões e o painel da IA (custo por quadro, perfil, padrão, estado/estratégia/utilidade/papel de cada inimigo) |
| F4 | Com o F3 aberto: liga/desliga campo de visão, linha de visão, rotas e última posição conhecida dos inimigos |

Conflitos com controles anteriores: nenhum. Shift, Q e ESC eram livres. Implementação por `InputMap/ActionMap`
(`WHEN_IN_FOCUSED_WINDOW`), com: repetição automática ignorada, teclas soltas ao perder o foco ou minimizar, e
**pausa automática** quando a janela perde o foco.

## Ressonância

### Frequências

| Símbolo | Frequência | Como gerar |
|---|---|---|
| chama (vermelha) | **Fúria** | 3 golpes **válidos** consecutivos, com no máximo 2 s entre eles |
| chevrons (azul) | **Reflexo** | **Esquiva perfeita**: esquivar de um ataque que realmente atingiria, nos primeiros 150 ms da esquiva |
| escudo (cinza) | **Fortaleza** | **Bloquear** 2 ataques diferentes em até 5 s |

Cada frequência tem símbolo próprio (não depende só da cor). Ela dura **8 s**, e gerá-la de novo renova a duração.

**Regras anti-abuso (verificadas por testes):**
- Golpe válido é o que **causa dano**. Ele conta uma vez, mesmo atingindo vários inimigos. Golpe no vazio não
  conta e não zera a sequência. Só zeram a sequência o intervalo maior que 2 s e o dano não bloqueado.
- Esquiva sem ameaça real não gera Reflexo. Cada esquiva gera no máximo 1 Reflexo, e uma flecha só gera
  um evento. A esquiva tem recarga de 1,2 s.
- Segurar Q sem ser atacado não gera nada. Cada ataque bloqueado tem um id e conta uma única vez.

### Combinações
Assim que existem **duas frequências diferentes**, elas são consumidas e formam uma habilidade, em qualquer ordem.
Frequências iguais não combinam. A habilidade fica preparada por **10 s** e é ativada pela próxima ação correspondente.

| Combinação | Habilidade | Ativação | Efeito |
|---|---|---|---|
| Fúria + Reflexo | **Ruptura Carmesim** | próximo ataque (Espaço) | corte perfurante de 120 px que atinge todos os inimigos alinhados até a primeira parede; 150% do ataque − defesa |
| Reflexo + Fortaleza | **Véu Glacial** | próxima esquiva (Shift) | área de 64 px de raio no ponto de partida da esquiva, por 4 s; inimigos dentro ficam 45% mais lentos (sem acumular; some ao sair) |
| Fúria + Fortaleza | **Colapso Titânico** | próximo ataque (Espaço) | onda de 96 px de raio, 130% do ataque − defesa e repulsão de 40 px; não atinge atrás de paredes/pilares |

- Só existe **uma** habilidade preparada por vez. Enquanto ela existir, **nenhuma frequência nova é gerada** e o
  progresso fica parado.
- A habilidade é consumida ao ser usada, **mesmo errando**. A ação especial nunca gera frequência.
- Cada inimigo é atingido no máximo uma vez por habilidade. Inimigos mortos não recebem dano.
- **Resistências do chefe** (para o M4): o inimigo pode declarar lentidão máxima (Dungeon Keeper: 20%) e imunidade a repulsão.

### Tempo e progressão
- Os temporizadores só avançam no estado **PLAYING**. Pausa e inventário os congelam.
- Ao **trocar de sala**, as frequências e a habilidade são mantidas, sem duplicar. As áreas do Véu ficam na sala anterior.
- Ao **descer de andar, morrer ou iniciar nova partida**, tudo é reiniciado. As estatísticas reiniciam a cada nova partida.

### Interface
- **Painel de Ressonância** (canto inferior direito desde a 1.0.0), com 3 espaços com símbolo:
  - aceso, com barra de tempo e segundos restantes, quando a frequência está ativa;
  - quando inativa: pontos de progresso da Fúria (golpes) e da Fortaleza (bloqueios, com tempo da janela), e recarga da esquiva no Reflexo.
- Linha da habilidade preparada: símbolos da combinação, nome, barra de tempo e tecla de ativação (`[ESPAÇO]`/`[SHIFT]`).
- **Faixas de evento**: FÚRIA DESPERTADA · REFLEXO PERFEITO · FORTALEZA ATIVADA · RESSONÂNCIA COMBINADA ·
  RUPTURA CARMESIM / VÉU GLACIAL / COLAPSO TITÂNICO PREPARADO(A) · RESSONÂNCIA DISSIPADA.
- **Efeitos visuais:**
  - auras de partículas (brasas, faíscas azuis, faíscas prateadas) e anel bicolor da habilidade preparada;
  - rastro azul da esquiva, clarão de "PERFEITO" e arco prateado do bloqueio com faíscas;
  - feixe vermelho/azul da Ruptura;
  - onda de choque, tremor de tela e rachaduras temporárias do Colapso;
  - círculo de runas giratórias do Véu, com ícone de gelo nos inimigos lentos;
  - "!" sobre o inimigo que vai golpear.
- **Tutorial:**
  - dicas contextuais no 1º andar, uma vez por sessão, sem pausar o jogo: controles, golpe anunciado e esquiva
    perfeita, Fúria, Fortaleza, combinar e usar habilidade;
  - instruções completas em "Como jogar" (menu inicial e menu de pausa);
  - dicas podem ser desligadas em Opções.
- **Estatísticas no Game Over:**
  - ataques válidos, esquivas perfeitas e bloqueios;
  - cada frequência gerada, combinações e usos de cada habilidade;
  - inimigos derrotados e dano por habilidades, e a combinação mais utilizada. Em empate, vale a primeira na ordem
    Ruptura → Véu → Colapso.

## Combate

| Ação | Regras |
|---|---|
| Ataque | área frontal de 30×40 px, dura 0,15 s, recarga 0,4 s; dano único por inimigo; não atravessa paredes; empurra 12 px |
| Esquiva | 220 ms a 2,5× a velocidade (~99 px); invulnerável nos primeiros 150 ms; recarga 1,2 s; respeita colisões; não esquiva bloqueando ou golpeando |
| Bloqueio | Q segurado: direção travada, 40% mais lento, sem atacar/esquivar; arco frontal de 120°; reduz 70% do dano; recuo de 6 px |
| Dano | desde a 0.8.0: `max(1, ataque × 20 / (20 + defesa))`; após dano não bloqueado, 0,6 s de invulnerabilidade |
| Postura | golpes enchem a barra dourada do inimigo; cheia = **QUEBRA!** (atordoado, +35% de dano recebido). Cada categoria de arma pressiona, prepara, interrompe e perfura defesa de um jeito |
| Armadura | leve (mais rápida), média (resiste a efeitos) ou pesada (bloqueia mais, mais lenta) |

**Inimigos** (atributos da especificação, multiplicados pelo andar):

| Inimigo | HP | Ataque | Comportamento |
|---|---|---|---|
| Slime | 25 | 5 | instintivo: persegue devagar; salto anunciado (0,45 s, variável 0,32–0,75 s com adaptação) |
| Skeleton | 50 | 10 | tático: golpe anunciado (0,35 s); guarda frontal com recarga, contra-ataque, golpe pesado, finta, flanco |
| Goblin Archer | 35 | 8 | espacial: mantém 150–240 px, busca linha de visão e cobertura; disparo normal ou antecipado (máx. 64 px) |
| Dungeon Keeper | 350 | 15 | chefe do 5º andar (defesa 2): 2 fases desde a 0.8.0 (combos, rajada dupla e fintas abaixo de 50%); resistente a lentidão (máx. 20%) e imune a repulsão |

Andares 6–20: 10 inimigos das Cavernas, 5 tipos de elite e 3 chefes novos. Tabelas em
[`docs/EXPANSAO.md`](docs/EXPANSAO.md).

## Itens e inventário

**Inventário:** 12 espaços. Poções iguais formam pilhas de até 5. Há um espaço para arma, um para armadura e um para
acessório.
- Equipar troca com o item equipado, e o antigo volta para o mesmo espaço.
- Desequipar exige um espaço livre. Descartar larga o item no chão.
- Os atributos mudam **na hora**: o **ataque efetivo** é base + arma + acessório e entra no dano dos golpes e das
  habilidades; a **defesa efetiva** é base + armadura + acessório e reduz o dano recebido.
- A tela mostra a prévia da troca (ex.: `Defesa 2 → 9`) e a descrição do item selecionado.

| Categoria | Item | Bônus | Raridade |
|---|---|---|---|
| Arma | Espada enferrujada (inicial) · Espada amaldiçoada (só em baús) · as 10 armas da Chloe (seção *Santuário*) | +0 · +12 · +4 a +24 | Comum a Lendária |
| Armadura | Roupa de aventureiro · Armadura de couro · Armadura de ferro · Armadura do abismo | +0 · +3 · +7 · +12 de defesa | Comum · Incomum · Rara · Lendária |
| Poção de cura | Cura Menor · Cura Média (baús) · Cura Grande (baús) · Cura Maior e Elixir Vital (Luke) | 25 · 50 · 75 · 60 · 50% | Comum a Rara |
| Poção de efeito | as 7 do Luke (seção *Santuário*) | +25% ataque, +30% defesa… | Comum a Rara |
| Acessório | Amuleto de osso | +1 de defesa | Comum |
| Acessório | Anel da Vigília | +15 de vida máxima; frequências +1,5 s | Incomum |
| Acessório | Amuleto Carmesim | +2 de ataque; Ruptura e Colapso +20% de dano | Rara |
| Acessório | Talismã Glacial | +2 de defesa; Véu Glacial +1,5 s | Rara |
| Acessório | Coração do Abismo | +20 de vida máxima, +2 de ataque; frequências +3 s; habilidades +10% | Lendária |

Raridades: **Comum ◆ · Incomum ◆◆ · Rara ◆◆◆ · Lendária ◆◆◆◆** — sempre cor **e** símbolo. Todo item tem preço base
(venda aos mercadores por 40%).

A 0.6.0 trocou o catálogo de armas e de poções pelo da expansão do Santuário (a Espada de Ferro passou de +5 para +7
e a Lâmina do Abismo de +20 para +24; "Épica" virou "Lendária"). Os acessórios foram definidos no M3, porque a
especificação prevê o espaço mas não lista itens. Eles nunca alteram as janelas de esquiva
perfeita, bloqueio ou sequência de golpes.

**Regras:**
- **Início de partida:** espada enferrujada, roupa de aventureiro e uma Poção de Cura Menor.
- **Troca de andar:** equipamentos e itens são mantidos.
- **Morte:** tudo é perdido; a nova partida recomeça com o equipamento inicial.
- **Poções:** só são consumidas se curarem algo. Com a vida cheia, ficam no inventário. A vida nunca passa do
  máximo, e há 0,5 s de intervalo entre duas poções.
- **Itens no chão:** são coletados ao encostar, uma única vez.
  - Com o inventário cheio, o item fica no chão e aparece um aviso.
  - Um item descartado só volta quando o jogador se afasta e encosta nele de novo.
- **Baú (sala de tesouro):**
  - tem um equipamento, 1 ou 2 poções e ouro (10–20 + 5 por andar);
  - abre uma única vez com E;
  - o que não couber no inventário cai no chão, ao lado do baú.
- **Fonte de cura (sala especial):** recupera 50% da vida máxima uma vez. Com a vida cheia, não é gasta.
- **Recompensas:**
  - **inimigos comuns:** 12% de chance de poção e 3% de equipamento;
  - **raridade:** melhora com o andar (1º andar sem épicos; 5º sem comuns);
  - tudo sorteado pela seed da partida.
- **Masmorra:**
  - todo andar tem 1 sala de tesouro, de preferência em um beco sem saída;
  - a sala especial aparece em andares com 6–7 salas e sempre no 5º, antes do chefe;
  - a IA observa quando o jogador bebe poção (perfil "cura"), mas nunca conhece o inventário.

## Santuário e mercadores

Resumo; o design completo (todas as regras e parâmetros) está em [`docs/MERCHANTS_DESIGN.md`](docs/MERCHANTS_DESIGN.md).

**Santuário do Abismo** — uma sala extra em todos os andares, sempre alcançável (no 5º andar, antes do chefe), fora
do caminho obrigatório. Ao entrar: *"SANTUÁRIO DO ABISMO / Você está em segurança."*
- sem inimigos, projéteis, dano, golpes, Ressonância nem aprendizado da IA;
- frequências, habilidade preparada e efeitos de poções **congelados**;
- o tempo da partida corre enquanto você anda e para com a loja aberta;
- cenário reproduzindo a imagem oficial, em camadas (35 PNGs independentes recortados dela: piso, lojas, placas,
  balcões, tapetes, objetos) com animações leves: fornalha, fumaça do caldeirão, velas, cristais, fios de
  Ressonância, lanternas, braseiros, respiração e gestos dos mercadores e o dragão;
- entrada única pela escadaria de baixo, como na imagem; os balcões são atendidos pela frente.

| Loja | O que oferece |
|---|---|
| **A Forja da Chloe** | compra e venda de armas: Adaga de Ferro, Espada de Ferro, Sabre Carmesim, Machado de Guerra, Lança do Guardião, Martelo Titânico, Presas Gêmeas, Foice Espectral, Lâmina do Abismo, Espada da Ressonância. Cada categoria tem área, alvos e repulsão próprios; comparação com a arma equipada (dano, alcance, recarga, velocidade, DPS estimado) |
| **O Caldeirão do Luke** | 10 poções com escolha de quantidade: 3 curas e 7 efeitos (Fúria, Fortaleza, Agilidade, Reflexo, Regeneração, Elixir de Ressonância, Elixir do Abismo). Compra consumíveis |
| **O Ateliê da Chrys** | **Tecelagem de Ressonâncias**: 3 modificações por combinação (benefício + penalidade), 4 encantamentos de frequência, comparação original × modificada, restaurar o original de graça. Não compra nada |

**Economia:** ouro disponível × coletado × vendas × gasto; compras atômicas; revenda a 40%; estoque progressivo por
andar (gerado pela seed, mantido até a nova partida). **Limite global:** nenhuma combinação passa de 2× a duração
original de frequências, habilidades e áreas, nem de 2× o dano das habilidades.

**Dragão-de-komodo:** descansa, dorme, observa, passeia, olha para a Chrys e volta ao tapete; nunca sai do tapete do
Ateliê, não é sólido, não ataca nem é atacado. `[E]` faz ele reagir e a Chrys comentar — sem recompensas.

**Estatísticas no fim da partida** (tecla I): ouro coletado/gasto/restante/vendas, compras e vendas, poções
compradas e usadas, armas compradas, arma mais usada, modificações compradas e a mais usada, encantamento,
Santuários visitados e mercador mais visitado.

## Inteligência artificial adaptativa

Resumo; o projeto completo está em [`docs/AI_DESIGN.md`](docs/AI_DESIGN.md).

- **Observa só o que é real:**
  - ações do jogador (ataque, esquiva, bloqueio, habilidades, dano), sem ler o teclado e sem duplicidade;
  - cada inimigo aprende apenas o que **viu**, depois de 0,2 s de tempo de reação.
- **Memórias:**
  - imediata: 10 s de ações, para padrões;
  - individual: some quando o inimigo morre;
  - coletiva: atualizada só no fim de cada combate e preservada entre andares; zera em nova partida e nada é
    salvo em disco.
- **Perfil:**
  - pontuações independentes (agressivo, defensivo, evasivo, cauteloso), com decaimento e mínimo de 12
    observações;
  - padrões de 2–3 ações com confiança.
- **Decisão:**
  - Utility AI a cada 0,2–0,5 s, com permanência mínima e penalidade de troca, sobre uma máquina de estados
    (patrulha, alerta, investigação, perseguição, preparação, recuperação, flanco, guarda…);
  - aprende com o resultado de cada golpe: pesos limitados (0,60–1,60) que voltam ao neutro.
  - **Influência máxima por andar:** 10 / 25 / 40 / 55 / 70%.
- **Coordenação, percepção e navegação:**
  - no máximo 2 golpes corpo a corpo ao mesmo tempo (até 4 a partir do andar 8 com salas cheias ou Comandante),
    com papéis (atacante, flanqueadores, suporte, aguardando);
  - campo de visão, linha de visão, última posição conhecida e som de combate;
  - A* com limite de buscas.
- **Reações à Ressonância** (depois de vê-la): Ruptura → evitar alinhamento; Colapso → evitar agrupamento;
  Véu → sair da área e evitá-la.
- **Justiça:**
  - avisos de pelo menos 0,30 s, recargas e janelas de vulnerabilidade;
  - projéteis e investida não perseguem;
  - **nenhum atributo muda em segredo**;
  - é possível enganar a IA mudando de estratégia.
- **Dungeon Keeper:**
  - desde a 0.8.0: O Guardião (100–50%) e A Fúria do Guardião (abaixo de 50%);
  - usa a memória coletiva, muda de prioridade conforme o perfil e abandona o que falha.
  - Aviso visual e **som original sintetizado** a cada fase.
- **Retorno ao jogador:**
  - ícones ("?" investigando, olho = tática adaptada, arco de guarda) e avisos no chão;
  - mensagens ocasionais ("A MASMORRA ESTÁ APRENDENDO"…);
  - relatório **"O que a masmorra aprendeu sobre você"** no Game Over e na Vitória.
- **Desempenho medido** ([`docs/DESEMPENHO.md`](docs/DESEMPENHO.md)):
  - 60 FPS em combate e contra o chefe nas Criptas (Linux, Xvfb, janela real);
  - Cavernas (1.0.0): custo por quadro de ~6 ms em média e p99 até 16,3 ms (sem janela; FPS não medido);
  - tela cheia 1920×1080 (1.0.2): ~9 ms para desenhar um quadro e 60 FPS na janela real (Linux, Xvfb, sem placa de
    vídeo); o Windows não foi medido;
  - IA com média de 0,004–0,036 ms por quadro até 16 inimigos.

## Parâmetros de balanceamento

Todos os parâmetros ficam centralizados:
- `src/main/resources/balance.properties` (desde a 0.8.0): curva dos 20 andares, atributos, XP e melhorias,
  postura, elites e corrupção, lido por `utils/Balance`;
- `combat/ResonanceConfig` (Ressonância e habilidades; record imutável, com valor `DEFAULT`, ajustável em testes);
- `utils/GameConfig` (jogador, ataque, esquiva e bloqueio);
- `items/ItemCatalog` (preços e atributos de todos os itens), `items/WeaponCategory` (áreas, alvos, repulsão) e
  `items/BuffType` (efeitos das poções);
- `shop/ShopConfig` (revenda 40%, quantidade máxima 5, estoque por andar);
- `combat/ResonanceModifier`, `combat/ResonanceEnchantment` e `combat/WeavingLimits` (Tecelagem e teto global de 2×).

| Parâmetro | Valor | Origem |
|---|---|---|
| Golpes para Fúria / intervalo máx. | 3 / 2,0 s | documento |
| Janela de esquiva perfeita | 0,15 s | documento |
| Bloqueios para Fortaleza / janela | 2 / 5,0 s | documento |
| Duração da frequência / habilidade | 8 s / 10 s | documento |
| Ruptura: dano / alcance / largura | 150% / 120 px / 28 px | documento (alcance e largura definidos aqui) |
| Véu: raio / duração / lentidão / chefe | 64 px / 4 s / 45% / 20% | documento |
| Colapso: raio / dano / repulsão | 96 px / 130% / 40 px | documento (repulsão definida aqui) |
| Esquiva: duração / invulnerabilidade / recarga / velocidade | 220 ms / 150 ms / 1,2 s / 2,5× | documento |
| Bloqueio: redução / lentidão / arco | 70% / 40% / 120° | documento |
| **Novos:** preparação do golpe Slime / Skeleton | 0,45 s / 0,35 s | definidos aqui (permitir reação) |
| **Novos:** alcance do golpe Slime / Skeleton | 10 px / 16 px | definidos aqui |
| **Novos:** recuo do bloqueio; bloqueio sem invulnerabilidade | 6 px | definidos aqui (bloqueio não é invencível) |

Nenhum valor do documento foi alterado. Mudança de comportamento em relação ao M2: o **dano por contato contínuo**
foi substituído pelo **golpe anunciado**, necessário para existir um "ataque" que possa ser esquivado ou bloqueado.

## Arquitetura

```
src/main/java/dungeonzero/
├── Main.java                 entrada (+ modo --smoke-test)
├── core/      Game, GameLoop, GamePanel, GameState, GameManager (orquestra), MerchantController (lojas),
│              PlayerController (entrada → ações), CombatEventHandler (eventos → efeitos/estatísticas), WindowIcons
├── entities/  Entity, Player (Inventory, Wallet, PlayerBuffs), Enemy, Slime, Skeleton, GoblinArcher, DungeonKeeper,
│              Projectile, GoldCoin, ItemDrop, Direction, Difficulty, EliteModifier, PlayerAttributes,
│              PlayerProgress, PlayerCorruption
│   ├── caverns/ os 10 inimigos das Cavernas, CavernBoss, DesecratedKnight, FungalKeeper, Malakar,
│   │            CorruptionCrystal, CavernSprites
│   ├── foundry/ os 8 inimigos da Fundição, Varkos, Axioma, FoundrySprites (1.2.0)
│   ├── npc/   Merchant, MerchantProfile (Chloe, Luke, Chrys)
│   └── pets/  KomodoDragon, PetState, PetInteraction
├── items/     Item, Equipment, Weapon, WeaponCategory, HitboxShape, WeaponEffect, Armor, Accessory, Consumable,
│              Potion, BuffPotion, BuffType, ItemStack, Inventory, Wallet, Chest, ItemCatalog, LootTable, Rarity…
├── shop/      ShopSystem, ShopInventory, ShopItem, ShopTransaction, StockGenerator, StockRule, FloorStock,
│              PriceCalculator, ShopConfig, MerchantId, TradeStatistics, ForgeSystem
├── dungeon/   Dungeon, Floor, Room, Door, Tile, RoomType, RoomLayouts, DungeonGenerator, Fountain,
│              SafeZoneGenerator, SanctuaryLayout, Decoration, Biome, BossSchedule, CavernRoster, Hazard,
│              BiomeRoster, FoundryRoster, ResonanceCircuit, ResonanceRelay, DecisionEvent, EncounterDirector (1.2.0)
├── combat/    CombatSystem, Attack (hitbox), DamageCalculator, IncomingAttack, AttackOutcome,
│              DodgeSystem, BlockSystem, CombatAction, CombatActionTracker,
│              ResonanceType, ResonanceCombination, ResonanceConfig, ResonanceState, ResonanceSystem,
│              ResonanceListener, ResonanceAbilities (efeitos das habilidades), CombatStatistics, CombatListener,
│              ResonanceModifier, ResonanceEnchantment, ResonanceLoadout, ResonanceWeavingSystem, WeavingLimits,
│              PostureRules, EliteSystem
├── systems/   InputHandler, GameAction, CollisionSystem, LineOfSight, LevelSystem, PickupSystem, ParticleSystem,
│              AreaEffectSystem, StatusEffectSystem, EffectSystem, MessageSystem, TutorialSystem, SoundSystem,
│              ItemSystem (coleta, baús, fonte, poções, equipar/descartar), InteractionSystem, DialogueSystem,
│              DifficultyScaler, ExperienceSystem, LevelUpSystem, CorruptionSystem, GameOptions, OptionsStore
├── ai/        AISystem (fachada), AINotices, AIReport
│   ├── core/          AIConfig, AIState, Strategy, Personality, CombatRole, AIStatistics
│   ├── behavior/      PlayerBehaviorTracker, PlayerBehaviorProfile, PatternDetector, BehaviorEvent, ActionToken…
│   ├── memory/        EnemyMemory (individual), DungeonMemory (coletiva), StrategyHistory
│   ├── decision/      UtilityEvaluator, AdaptiveWeightSystem, AIContext, AIDecision
│   ├── perception/    PerceptionSystem          navigation/  NavigationSystem (A*), NavigationPath
│   ├── coordination/  AttackReservationSystem, EnemyCoordinator
│   ├── control/       AIController (estados), EnemyBehavior, AIWorld, AIEvents
│   └── enemies/       SlimeAI, SkeletonAI, GoblinArcherAI, DungeonKeeperAI, BaseBehavior, KnightAI, CrawlerAI,
│                      VoidCasterAI, SentinelAI, StalkerAI, GolemAI, BossBehavior, DesecratedKnightAI,
│                      FungalKeeperAI, MalakarAI
├── ui/        GameView, WorldRenderer, EffectRenderer, LightingRenderer, LightSource, HUD, ResonanceHUD,
│              TutorialOverlay, PauseScreen, GameOverScreen, VictoryScreen, DebugOverlay, AIDebugOverlay,
│              AIIndicatorRenderer, AIReportPanel, HUDColors, ShopPanel, ShopLayout, ShopScreen,
│              MerchantSessionView, CommerceReportPanel, HudFrame, Minimap, LevelUpScreen
├── audio/     MusicManager, MusicTrack (síntese), BiomeMusicProfile, AudioMixer, MusicState, SoundEffectManager (1.2.0)
└── utils/     GameConfig, Palette, PixelArt, SpriteData, TileTextures, AssetManager, Balance
src/main/resources/balance.properties   balanceamento central (30 andares)
src/main/resources/icons/     ícone da janela (16, 32, 64, 256 px)
src/main/resources/assets/    PNGs da expansão (npcs, pets, items, environment) + index.txt
tools/art/                    gerador Python (Pillow, NumPy, OpenCV) dos PNGs: build_assets.py (inclui os recortes
                              das Cavernas: cavern_enemies.py, cavern_bosses.py, cavern_decor.py, cavern_items.py)
tools/art/reference/          imagens oficiais do Santuário e dos mercadores (fonte da arte)
packaging/icon/               dungeonzero.ico (16–256) e dungeonzero.png
packaging/LEIA-ME.txt         instruções para o jogador final
scripts/                      build.bat, run.bat, package-windows.bat, package-installer.bat
.github/workflows/            windows-release.yml
```

**Dependências entre pacotes (sem ciclos, verificado automaticamente):**
```
core → ai, combat, dungeon, entities, items, shop, systems, ui, utils
ui → ai, combat, dungeon, entities, items, shop, systems, utils
ai → combat, dungeon, entities, systems, utils      (nunca shop, carteira, inventário, Tecelagem ou Santuário)
combat → dungeon, entities, items, systems, utils
systems → dungeon, entities, items, shop, utils
dungeon → entities, items, shop, utils
entities → items, shop, utils
shop → items
items → (nenhum: modelo puro)
```

- **Estado × regras × visual:**
  - `ResonanceState` guarda dados, `ResonanceSystem` aplica as regras e `ResonanceConfig` reúne os parâmetros;
  - os renderizadores em `ui` só leem o estado, pela interface `GameView`.
- **Resolução de ataques inimigos** em um único ponto, `CombatSystem.resolveIncoming`, nesta ordem: esquiva →
  bloqueio → invulnerabilidade → dano. Golpes e flechas seguem o mesmo caminho.
- **Tudo roda no GameLoop**, sem Timer nem Thread por entidade, efeito ou frequência. O único `javax.swing.Timer`
  é o do modo `--smoke-test`.
- **Efeitos temporários** expiram sozinhos e são limpos ao trocar de sala ou andar. As partículas têm limite de 700.
- **Sprites:** os do jogo base são gerados por código (`SpriteData` + `PixelArt`); os da expansão são PNGs empacotados
  em `assets/` (lidos do classpath, funcionam no JAR) e podem ser substituídos sem mudar o código. O `AssetManager`
  centraliza tudo por nome e carrega cada imagem uma única vez.

## Testes

**459 testes automatizados, todos aprovados** (1.0.6). Da expansão: F01–F10, X01–X14, C01–C13 e C23–C24 (postura,
armaduras, acerto colado), EL01–EL10 (elites), L01–L11 (loot e forja), K01–K02, V01–V12 (inimigos das Cavernas),
Z01–Z09 (corrupção e geração), B01–B09 (chefes), M16, H01–H04 e BB01–BB02 (balanceamento com bot); M17–M18 (tela cheia); SV01–SV13 (partida salva). O relatório
completo — M01–M18, S01–S10, E01–E13, W01–W09, P01–P10, C01–C22,
N01–N12, SI01–SI12 (integração do Santuário; renomeados de I01–I12 para não colidir com os testes do inventário),
I01–I31, AI01–AI50, R01–R36, T01–T14 e D01–D10 — está em [`docs/TESTES.md`](docs/TESTES.md).

| Suíte | Cobre |
|---|---|
| `ResonanceSystemTest` | R01, R03, R04, R05, R07, R10–R17, R28, janela e config |
| `DodgeBlockTest` | R05, R06, R09, R33, R34, R36, arco de 120°, restrições do bloqueio |
| `ResonanceAbilitiesTest` | R20–R27, R35, limite de partículas |
| `ResonanceIntegrationTest` | pelo teclado real: R01, R02, R08, R12+R17+R28+R32, Véu (Shift), Ruptura, R18, R19, R29, R30, R31, tutorial |
| `CombatSystemTest` | T05, T06, golpe anunciado, golpe no vazio, flechas, morte |
| `VerticalSliceTest`, `DungeonGeneratorTest`, `GameManagerTest`… | T01, T02, T04, T10, T11, T14 e demais do M1/M2 |
| `WindowIconsTest`, `MainTest` | D04 (ícones no classpath), argumento `--smoke-test` |
| `BehaviorObservationTest`, `MemoryTest` | AI01–AI14, AI46 (observação, perfis, padrões, memórias) |
| `DecisionTest` | AI27–AI33, AI47, AI48 (utilidade, pesos, reação, recargas, personalidade, seed) |
| `EnemyAdaptationTest` | AI15–AI19, AI35–AI39 (espécies, Ressonância, atributos intactos, enganar a IA) |
| `PerceptionNavigationTest`, `CoordinationTest` | AI20–AI26, AI34 |
| `KeeperTest` | AI40–AI42, R26 com o chefe real |
| `AIIntegrationTest` | AI43–AI45, AI49, AI50 (jogo completo, chefe e vitória) |
| `InventoryTest` | I01–I08 (inventário, pilhas, troca, bônus, catálogo, baú, sorteios) |
| `ItemSystemTest` | T07, T08, T09, I09–I17 (coleta, armas, armaduras, poções, inventário cheio, descarte, baú, fonte, recompensas) |
| `InventoryIntegrationTest`, `InventoryRenderTest` | I18–I26, I31 (gerador, tecla I congela o mundo, teclado, R, X, E, andares, morte, desenho) |
| `ResonanceEquipmentTest` | I27–I30 (ataque efetivo nas habilidades, acessórios e Ressonância) |
| `SanctuaryGenerationTest` | S01–S05, S10, N09, N11 (geração, acesso, mercadores, chefe, área do komodo) |
| `SanctuaryIntegrationTest` | S06–S09, P08, N01–N08, N10, N12, SI03, SI04, SI07, SI08 (regras e lojas no jogo real) |
| `EconomyTest` | E01–E12 (compra, venda, estoque, atomicidade) |
| `WeaponTest` | W01–W09 (armas, áreas, recargas, paredes, repulsão, chefe, Espada da Ressonância) |
| `PotionTest` | P01–P07, P09, P10 (curas, efeitos, expiração, sem acúmulo, Elixir, pilhas) |
| `WeavingTest` | C01–C22, E13 (Tecelagem, encantamentos, limites, sem efeito retroativo) |
| `AIPrivacyTest`, `SanctuaryRegressionTest` | SI01 (bytecode da IA), SI02, SI05, SI06, SI09 |

`src/test/java/dungeonzero/ai/AIBenchmark.java` mede o custo da IA e `src/test/java/dungeonzero/core/BalanceBot.java`
simula os 8 perfis de jogador do documento (programas com `main`, fora da suíte).

## Distribuição Windows

### Scripts (funcionam a partir de qualquer pasta)

| Script | O que faz |
|---|---|
| `scripts\build.bat` | verifica Java 17+ e Maven → `mvn clean package` (testes) → `target\DungeonZero.jar`; para em qualquer erro |
| `scripts\run.bat` | executa o JAR; avisa se o JAR ou o Java não existirem |
| `scripts\package-windows.bat` | verifica `jpackage` e Windows 64 bits → build → `jpackage --type app-image` com runtime → `target\dist\DungeonZero\` + `target\DungeonZero-Windows-x64-Portable.zip` |
| `scripts\package-installer.bat` | (1.0.7) verifica o Inno Setup 6.3+ → usa a versão portátil → `target\installer\DungeonZero-Setup.exe`: instala em `%LOCALAPPDATA%\Programs\Dungeon Zero` sem pedir administrador e **sem Windows Installer (MSI)**, atalhos no menu Iniciar e na Área de Trabalho, desinstalação pelo Windows; oferece remover a versão MSI antiga |

Estrutura da versão portátil gerada pelo `jpackage`:
```
DungeonZero/
├── DungeonZero.exe
├── app/          DungeonZero.jar + configuração
├── runtime/      Java próprio (apenas java.base + java.desktop, via jlink)
└── LEIA-ME.txt
```

### GitHub Actions
Envie o projeto para um repositório no GitHub (branch `main`). O workflow `.github/workflows/windows-release.yml`
roda em `windows-latest` a cada push, PR, tag `v*` ou manualmente (*Actions → Windows release → Run workflow*):
1. `mvn clean verify` (D01, D02);
2. teste de fumaça do JAR (D03, D04, D09) e medição da IA no Windows (`AIBenchmark`, artefato `DungeonZero-ai-benchmark`);
3. `scripts\package-windows.bat` (versão portátil);
4. verificações D05 (runtime), D06/D07/D08 (EXE **sem Java no PATH**, copiado para fora do projeto, em pasta com espaços) e D10;
5. D11/D12 (atalho e salvar → fechar → continuar com o EXE real), instalador com Inno Setup e D13 (instala sem administrador, cria atalhos, abre e desinstala);
6. artefatos para download: `DungeonZero-jar`, `DungeonZero-Windows-x64-Portable` e `DungeonZero-Setup`.

## Roteiro

| Marco | Entrega | Status |
|---|---|---|
| M1 | Fundação: janela, loop, movimento, colisão | ✅ |
| M2 | Gerador, portas, combate, 3 inimigos, ouro, escadaria, Game Over | ✅ |
| **M2b** | **Esquiva, bloqueio, Ressonância (3 frequências, 3 combinações), HUD, tutorial, pausa, estatísticas, distribuição** | ✅ |
| **M3** | **Itens, baús, inventário (I), equipar/consumir/descartar, acessórios ligados à Ressonância, sala de tesouro e fonte de cura** | ✅ |
| **IA** | **IA adaptativa (observação, memórias, Utility AI, aprendizado, coordenação, diagnóstico F3/F4)** | ✅ |
| M4 | Dungeon Keeper (3 fases, resistências), arena do andar 5, Vitória com estatísticas — entregue junto com a IA | ✅ |
| **Santuário** | **Santuário dos Três Mercadores: Chloe, Luke, Chrys, economia, Tecelagem, komodo (0.6.0; arte fiel às imagens oficiais na 0.6.1)** | ✅ |
| **M5** | **Menu inicial da arte oficial (Novo Jogo, Continuar, Opções, Estatísticas, Créditos, Sair), menu de pausa, opções salvas, estatísticas acumuladas, "Como jogar" (0.7.0)** | ✅ |
| **Expansão** | **20 andares, Cavernas da Corrupção, 10 inimigos, elites, corrupção, 3 chefes novos, XP e níveis, postura, forja, raridade Épica, HUD novo, balanceamento por simulação (1.0.0)** | ✅ |
| **1.2.0** | **Fundição das Frequências (21–30), 8 inimigos, Varkos e Axioma, circuitos, ecos, eventos, checkpoints e modos, Legado do Zero, música adaptativa** | ✅ (validação sem tela; ver `docs/RELATORIO-1.2.0.md`) |
| **1.3.0** | **Checkpoint em todo andar, arsenal (14 categorias, 20 armas), combos, habilidade [F], bloqueio perfeito, Cadência, builds e sinergias, IA que lê a arma, Keeper redesenhado, opções e troca de teclas, sons de combate** | ✅ (validação sem tela; ver `docs/RELATORIO-1.3.0.md`) |
| **1.4.4** | **Maestria, imersão e qualidade de combate: quedas e poção do herói, investida/conjuração dos chefes, arenas, habilidade harmonizada e experimento controlado, Sabre distinto, persistência, carga das folhas, HUD e roteiro de playtest com controle** | ✅ implementado e verificado por testes automáticos; **validação com pessoas pendente** (ver `docs/RELATORIO-1.4.4.md`) |
| **1.4.3** | **Identidade visual: 18 inimigos articulados e golpe frontal, seis chefes e arenas próprias, direcionais do herói, legibilidade, Véu Glacial alcançável, medição de quadros no Windows** | ✅ implementado e verificado por testes automáticos; **validação com pessoas pendente** (ver `docs/RELATORIO-1.4.3.md`) |
| **1.4.2** | **Polimento: herói à esquerda sem espelho e corrida, interface de combate discreta, escala do Keeper, arenas, ressonâncias investigadas, roteiro de playtest e ferramenta de diagnóstico (só dev)** | ✅ implementado e verificado por testes automáticos; **testes com pessoas pendentes** (ver `docs/RELATORIO-1.4.2.md`) |
| **1.4.1** | **Herói Modelo D, chefes sem aumento de vida, 8 salas, mercadores, áudio e controle refinados, quadros recortados** | ✅ (validação sem tela e sem controle físico; ver `docs/RELATORIO-1.4.1.md`) |
| **1.4.0** | **Salvamentos duráveis e auxílio da forja, arena de armas e rebalanceamento das 14 categorias, besta e adagas, chefes revisados, herói quadro a quadro, Criptas animadas, cenário dos 3 biomas, áudio 44,1 kHz estéreo, controle XInput, acessibilidade** | ✅ (validação sem tela; ver `docs/RELATORIO-1.4.0.md`) |
| M6 | Validação final em jogo real, desempenho no Windows, playtest com pessoas | pendente (ver limitações) |

## Limitações conhecidas
- **1.4.4:**
  - **nenhum teste com pessoas**; roteiro (teclado e controle) em `docs/PLAYTEST-1.4.4.md`;
  - herói: as poses continuam vindo do esqueleto de partes das vistas aprovadas (sem as referências 2A/2B);
  - chefes: na investida vertical a preparação ainda é de perfil (o avanço já é de frente/de costas);
  - ressonâncias: a vantagem da maestria foi medida com o bot (arena controlada), não com pessoas; a habilidade harmonizada
    sozinha acrescenta pouco aos números;
  - som: só sincronia revista; qualidade sonora sem escuta real; desempenho no Windows medido só na máquina virtual do
    GitHub Actions; controle físico sem validação.
- **1.4.3:**
  - **nenhum teste com pessoas**; roteiro em `docs/PLAYTEST-1.4.3.md`;
  - herói: as direcionais (esquiva, queda, poção, ressonância) e a corrida foram montadas a partir das vistas aprovadas
    do Modelo D por um esqueleto de partes, sem as referências "Animações D — Parte 2A/2B"; trocar pelas referências
    quando chegarem;
  - chefes: a investida e a conjuração do Cavaleiro e a conjuração do Mantenedor ainda usam poses fixas;
  - ressonâncias: a maestria quase dobra o acerto das habilidades em chefes, mas no bot ainda não encurta as lutas nem
    aumenta as vitórias (`docs/BALANCEAMENTO.md`, 1.4.3);
  - desempenho no Windows medido só na máquina virtual do GitHub Actions; som sem mudança e sem escuta real.
- **1.4.2:**
  - **nenhum teste com pessoas** foi feito; o roteiro e as planilhas estão em `docs/PLAYTEST-1.4.2.md`;
  - herói: esquiva, queda, poção e conjuração ainda espelhados à esquerda (aguardam a referência "Animações D —
    parte 2"); a corrida é derivada da caminhada aprovada, não desenhada à mão;
  - inimigos articulados: só a demonstração de 4 criaturas, aguardando aprovação; o jogo usa as animações da 1.4.1;
  - ambiente: só o contorno de leitura dos inimigos e as arenas mudaram; iluminação, obstáculos e decoração iguais;
  - som: nenhuma alteração (sem escuta real); controle físico e desempenho no Windows ainda não validados por pessoas.
- **1.4.0:**
  - **controle:** leitura XInput implementada e testada sem hardware (conversão, conexão a quente, dicas); **não foi
    testada com um controle físico** — pendente de validação real; sem troca de botões do controle (só de teclas);
  - som e animações novas conferidos por testes, medições e capturas renderizadas, **não ouvidos nem vistos em
    movimento numa tela real**; desempenho medido só no Linux sem tela;
  - balanceamento medido pelo bot e pela arena de armas, **sem playtest com pessoas** (roteiro e planilha em
    `docs/PLAYTEST-1.4.md`); a besta continua a categoria mais fraca nas mãos do bot (índice 74) e as manoplas, a
    mais forte (130) — ver `docs/BALANCEAMENTO.md`;
  - cenário: arte nova dos obstáculos e decoração por bioma; a geometria dos layouts (os moldes das salas) não mudou.
- **1.3.0:**
  - **controle (gamepad):** a camada de entrada, a zona morta e o mapeamento estão prontos e testados com um controle
    virtual, mas **a leitura de um controle físico não está no pacote** (precisa de biblioteca nativa que não pôde
    ser baixada nem testada aqui);
  - as poses do herói com a arma são animação procedural sobre o ícone da arma, não arte quadro a quadro; animações,
    iluminação nova e sons de combate foram conferidos por capturas e testes, **não vistos em movimento nem ouvidos**;
  - cenários (layouts e decoração) não foram revisados nesta versão;
  - balanceamento medido só com o bot (ver `docs/BALANCEAMENTO.md`): a besta é a categoria mais fraca nas mãos do
    bot e o Keeper ainda não derrota o bot, apesar de causar bem mais dano.
- **1.2.0:**
  - a música foi composta e sintetizada pelo jogo e medida por testes (níveis, camadas, transições), mas **não foi
    ouvida** neste ambiente;
  - a Fundição, os chefes e as telas novas foram conferidos por capturas renderizadas sem janela e pelo bot, não numa
    sessão jogada com teclado; desempenho medido só no Linux sem tela;
  - balanceamento: ressonâncias intencionais e partidas com pouca sorte continuam fracas no bot, e o Keeper continua
    vencido em todas as lutas simuladas (ver `docs/BALANCEAMENTO.md`).
- **Expansão 1.0.0:**
  - o balanceamento foi medido com um bot (40 partidas simuladas), **não com pessoas jogando**; ver
    [`docs/BALANCEAMENTO.md`](docs/BALANCEAMENTO.md);
  - os andares 6–20 foram conferidos por capturas renderizadas sem janela e pelo bot, não numa sessão jogada com
    teclado;
  - inimigos e chefes das Cavernas são recortes das folhas oficiais; nas folhas há poucos quadros por inimigo
    (2 por inimigo comum: pose e respiração), então a animação alterna esses dois quadros, com flash ao levar dano;
  - sem tela de seleção de andar: para chegar ao 20 é preciso jogar a campanha.
- **Itens:** os acessórios foram criados para este projeto, porque a especificação não os lista.
- **Santuário:**
  - arte derivada das imagens oficiais na escala da sala: no Santuário o rosto de cada mercador tem ~10 px, então
    óculos, piercing e tatuagens aparecem com 1–2 pixels (o detalhe completo está nos retratos das lojas); a
    conferência visual foi por capturas de tela (Xvfb) comparadas com as imagens, não pixel a pixel;
  - os gestos são os possíveis a partir da pose oficial (piscar, inclinar a cabeça, acenar, erguer a sobrancelha,
    reflexo nos óculos); cruzar os braços, afiar lâminas ou mexer no caldeirão exigiriam poses que as referências
    não têm;
  - mantida a escala da imagem, os mercadores (74–90 px) e o dragão (128 px) ficam bem maiores que o herói (32 px);
  - a renda de ouro por andar não foi medida em partidas jogadas; os preços seguem o documento da expansão;
  - a mesma seed gera andares diferentes dos da 0.5.0 (o Santuário entra na sequência de sorteios).
- **Opções e estatísticas:** gravadas em `%APPDATA%\DungeonZero\` (Windows) ou `~/.dungeonzero/`
  (`options.properties` e `records.properties`). Se não der para gravar, o jogo avisa e as opções valem até fechar.
  Não há troca de teclas.
- **Partida salva (1.0.4):** gravada em `run.properties` (mesma pasta das opções) a cada 15 s de jogo, ao limpar
  uma sala, ao pausar, ao descer de andar e ao fechar o jogo; a gravação no disco roda numa thread própria para não
  travar a tela. "Continuar" volta ao ponto exato: mesma sala e posição, inimigos derrotados não voltam e os feridos
  continuam feridos, baús abertos, itens e moedas no chão, estoque das lojas. Não voltam: inimigos invocados durante
  uma luta (cristais, bandos chamados) e a memória da IA sobre o seu estilo. Se o jogo for fechado à força, perde-se
  no máximo o que aconteceu desde a última gravação (até 15 s). Morrer, vencer ou começar um novo jogo apaga a
  partida salva. Arquivos (Windows): `%APPDATA%\DungeonZero\run.properties`, a reserva `run.properties.bak` e o
  registro `save.log` (cada gravação e carregamento, para diagnóstico).
- **Menu inicial:** a imagem oficial é 16:9 e a tela do jogo é 3:2; a imagem ocupa a largura toda e as faixas de
  50 px em cima e embaixo continuam as bordas dela, escurecendo.
- **Sons:** originais e sintetizados no próprio jogo: mudança de fase do Guardião, aviso da IA, tema curto do
  Santuário (~6 s, não é música contínua), forja, caldeirão, cristais, moedas e o komodo.
  - Volume separado para música (tema do Santuário) e efeitos, de 0 a 100% em passos de 10%.
  - O som **não foi ouvido** neste ambiente, que não tem saída de áudio. Sem dispositivo, o jogo segue em silêncio.
- **IA:**
  - a medição de desempenho foi feita no Linux, com Xvfb; o Windows não foi medido;
  - picos isolados de 2–27 ms em um quadro foram observados, sem queda de FPS e com causa não isolada (ver
    `docs/DESEMPENHO.md`).
- **Tutorial:** as dicas não se repetem na mesma sessão e podem ser desligadas em Opções.
- **Windows:** o `.exe` e o instalador são gerados pelo GitHub Actions (`windows-release.yml`). Na 0.6.1 o
  workflow passou: instalador gerado e EXE aberto sem Java no PATH, fora da pasta do código e em caminho com espaços.
  O `.zip` portátil não foi publicado nessa execução: o passo do instalador roda `mvn clean`, que apagava o `.zip`
  antes da publicação. Na 1.0.0 o JAR e o `.zip` são publicados antes do instalador (ainda não executado no GitHub).
- **SmartScreen:** o EXE não tem assinatura digital, então o Windows pode exibir um aviso na primeira execução.

## Créditos e licenças
- Código, sprites, texturas, ícone e sons: **originais**, criados para este projeto. Os sons são sintetizados em
  tempo de execução (`SoundSystem`); não há arquivos de áudio.
- Inimigos e chefes das Cavernas da Corrupção: **recortados das folhas oficiais fornecidas pelo autor do projeto**
  (`tools/art/cavern_enemies.py`, `tools/art/cavern_bosses.py`); cenário das Cavernas e ícones novos desenhados em
  código.
- Santuário, mercadores, dragão-de-komodo e retratos: **derivados das imagens oficiais fornecidas pelo autor do
  projeto** junto com o documento da expansão (`tools/art/reference/`), processadas localmente por
  `tools/art/build_assets.py` (redução para a grade do jogo, recortes em camadas, paleta controlada). Ícones de
  armas, poções e Ressonância continuam sendo pixel art original desenhada em código.
- IA: algoritmos clássicos implementados no projeto (Utility AI, máquinas de estados, A*, n-gramas), sem serviços
  externos, internet, modelos de linguagem ou redes neurais. A pixel art é gerada por código em
  `SpriteData`/`TileTextures`, e o ícone foi desenhado em pixel art 32×32.
- Fontes: fontes lógicas do Java (Serif/Monospaced), do sistema. Nenhuma fonte é distribuída.
- Nenhum asset de terceiros. Dependência de execução (1.4): **JNA 5.14.0** (Apache License 2.0), só para ler
  controles XInput no Windows; vai dentro do JAR e está listada em `packaging/LICENCAS-TERCEIROS.txt`. Dependência de
  teste: JUnit 5 (Eclipse Public License 2.0). Áudio: ver `docs/AUDIO-LICENCAS.md`.
- Autor: Kaique Matos Costa — [github.com/KaMat0s](https://github.com/KaMat0s).
