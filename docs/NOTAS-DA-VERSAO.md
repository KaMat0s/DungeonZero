## Dungeon Zero 1.4.4 — Maestria, Imersão e Qualidade de Combate (versão de teste)

**Downloads** (gerados pelo GitHub Actions no Windows; versão de teste, não é uma Release definitiva)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.
- `DungeonZero-DEV-diagnostico.jar` — **só para a equipe de teste** (pular para andares e chefes, áudio, medição de
  quadros); não faz parte do jogo.

**Novidades**
- **Herói:** a queda não aparece mais achatada nem cortada (ajoelha, tomba e fica deitado inteiro) e, ao beber poção,
  o braço leva o frasco até a boca nas quatro direções. O visual aprovado não mudou.
- **Chefes:** a investida e a conjuração do Cavaleiro Profanado e a conjuração do Mantenedor Fúngico agora são animadas
  quadro a quadro, no ritmo do aviso; na investida para cima ou para baixo o Cavaleiro avança de costas ou de frente,
  com o rastro na direção certa. O dano continua saindo só no quadro do golpe.
- **Arenas:** sarcófagos e velas frias na cripta do Keeper, estandartes e braseiros na fortaleza do Cavaleiro,
  cogumelos luminosos no jardim do Mantenedor, cristais e veios no coração de Malakar — sempre junto às paredes.
- **Ressonâncias:** uma habilidade formada depois de uma esquiva perfeita precisa ou de um bloqueio perfeito sai
  **harmonizada** — ao acertar, abre a guarda do alvo por 2,5 s ("GUARDA ABERTA").
- **Sabre:** o terceiro golpe da sequência varre em arco e pega quem está dos lados.
- **Salvamento:** o ouro é gravado em até 2 segundos; um salvo antigo abre com os números de balanceamento desta
  versão.
- **Desempenho:** abertura do jogo mais rápida e com metade do pico de memória.
- **Interface:** o número da vida não passa mais da borda do painel; a dica do tutorial não sobrepõe linhas com o
  texto grande.
- **Som:** o golpe das armas pesadas soa quando a arma desce; receber dano e os golpes pesados dos chefes têm som de
  impacto.

**Conhecido:** ver `docs/RELATORIO-1.4.4.md` (o que foi validado por testes automáticos e o que ainda depende de
pessoas jogando).

## Dungeon Zero 1.4.3 — Identidade visual, animações e refinamento de combate (versão de teste)

**Downloads** (gerados pelo GitHub Actions no Windows; versão de teste, não é uma Release definitiva)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.
- `DungeonZero-DEV-diagnostico.jar` — **só para a equipe de teste** (pular para andares e chefes, áudio, medição de
  quadros); não faz parte do jogo.

**Novidades**
- **Inimigos:** os 18 inimigos das Cavernas e da Fundição se movem por partes — preparação que avisa, golpe, recuperação,
  reação ao dano, atordoamento e morte próprios; o Golem pesa, o Esqueleto é ágil. O dano sai no quadro do golpe, e
  quem está atrás de um golpe para a frente não leva dano.
- **Acertos mais justos:** golpes no tronco de inimigos e chefes altos agora contam (antes só os pés).
- **Chefes:** entrada, troca de fase, vulnerabilidade e derrota próprias; tremor e onda no chão proporcionais ao
  tamanho; cada arena tem a sua cara (cripta, juramento, jardim, cristal, forja, motor). Nenhum chefe ganhou vida ou
  dano.
- **Herói:** esquiva, queda, poção e ressonância nas quatro direções; corrida nova; a queda aparece antes da tela de
  derrota.
- **Leitura:** obstáculos com borda, áreas de perigo contornadas, projéteis inimigos com rastro e brilho; barra do
  chefe com as marcas das fases e aviso dourado quando ele está vulnerável.
- **Ressonâncias:** com a Fúria ativa, uma esquiva perfeita **precisa** guarda a frequência defensiva — o próximo
  bloqueio forma o Véu Glacial. O resto continua igual.

**Conhecido:** ver `docs/RELATORIO-1.4.3.md` (o que foi validado por testes automáticos e o que ainda depende de
pessoas jogando).

## Dungeon Zero 1.4.2 — Polimento Final e Playtest (versão de teste)

**Downloads** (gerados pelo GitHub Actions no Windows, depois do envio autorizado; versão para playtest, não é uma
Release definitiva)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.
- `DungeonZero-DEV-diagnostico.jar` — **só para a equipe de teste** (pular para andares e chefes, avaliação de áudio);
  não faz parte do jogo.

**Novidades**
- **Herói:** os golpes para a esquerda deixaram de ser o espelho da direita — a armadura assimétrica e a capa ficam do
  lado certo em todas as 14 armas; corrida com quadros próprios; ao levar dano o herói pisca translúcido com a arma
  (antes a arma ficava sozinha no ar).
- **Combate mais limpo:** a troca de fase e de tática dos chefes aparece na própria barra do chefe; nada de faixas
  grandes no meio da luta; mensagens pequenas embaixo; dicas só nos primeiros andares.
- **Chefes:** o Dungeon Keeper agora é maior que o herói; arenas com círculo gravado no chão e bordas escuras; os
  chefes dos andares 10, 20 e 30 ganham uma aura sob os pés. Nenhum chefe ganhou vida ou dano.
- **Leitura:** contorno leve nos inimigos para não se perderem no chão escuro.
- **Ressonâncias:** Ruptura Carmesim e Colapso Titânico causam o dobro do dano; a melhoria Harmonia passou de 8% para
  15%.

**Conhecido:** nenhuma sessão de playtest com pessoas foi feita (roteiro em `docs/PLAYTEST-1.4.2.md`); esquiva,
queda, poção e conjuração ainda usam o espelho à esquerda; o controle físico, o som e o desempenho no Windows ainda
não foram validados por pessoas.

**Testes:** 753 testes automatizados aprovados no Linux (sem tela). A execução no Windows é a do GitHub Actions desta
versão.

---

## Dungeon Zero 1.4.1 — Identidade e Acabamento

**Downloads** (gerados pelo GitHub Actions no Windows, depois do envio autorizado)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.

**Novidades**
- **Novo visual do herói:** o "Modelo D — Assimétrico" (armadura assimétrica, capa vermelha), com ~64 px de altura, desenhado a partir das referências aprovadas; a arma equipada aparece na mão em todas as 14 categorias.
- **Inimigos das Cavernas e da Fundição:** cristais que brilham, engrenagens girando, vapor, correntes e runas em movimento; quebra de postura e atordoamento próprios; mortes de acordo com o corpo de cada criatura.
- **Chefes mais profundos, sem mais vida:** réplica justa do Guardião; o Cavaleiro Profanado vira um duelista com ritmo e punição de golpes no vazio; o micélio do Mantenedor; os pulsos e o Colapso do Malakar; o manômetro de pressão do Varkos; a Recalibração e a Síntese do Axioma. Apresentação de cada chefe em faixas de cinema.
- **8 salas novas** (duas nas Criptas, quatro nas Cavernas, duas na Fundição).
- **Mercadores vivos:** Luke mexe nas poções, Chloe afia uma adaga, Chrys gira as frequências; o dragão-de-komodo respira, mexe a cauda e mostra a língua.
- **Som:** contracanto e variações de ritmo nas trilhas, rufo na entrada do combate, temas próprios do Cavaleiro e do Mantenedor, chefes menos estourados na mixagem; 19 efeitos novos (impactos pesados, perfuração, vozes de criaturas, passos, máquinas, cristais, ressonâncias).
- **Controle:** troca de botões, sensibilidade do analógico, ícones dos botões nas dicas, aviso de controle conectado, pausa automática se o controle desconectar.
- **Correção — esquiva:** esquivar no momento certo agora atravessa de verdade a onda de choque, os cristais, as explosões, as prensas e os ecos (antes só os golpes diretos respeitavam a esquiva).
- **Menos memória e menos travadinhas:** quadros de animação guardados só com o que é desenhado (111 MB → 39 MB), luz dos perigos mais barata (fim dos picos na luta contra o Axioma) e a versão empacotada reserva menos memória ao abrir (256 MB em vez de 768 MB).

**Conhecido:** o controle não foi testado com um controle físico; som e animações não foram vistos nem ouvidos numa tela real; o desempenho foi medido só no Linux sem tela. Nenhuma sessão de playtest com pessoas foi feita.

**Testes:** 731 testes automatizados aprovados no Linux (sem tela). A execução no Windows é a do GitHub Actions desta versão.
Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md`, `docs/DESEMPENHO.md` e `docs/RELATORIO-1.4.1.md`.

---

## Dungeon Zero 1.4.0 — Refinamento do Abismo

**Downloads** (gerados pelo GitHub Actions no Windows)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.

**Novidades**
- **Salvamentos mais seguros:** gravação durável, reserva que não é apagada por um arquivo danificado, nova tentativa quando o disco falha (com aviso no HUD), checkpoint gravado antes do andar começar, gravação na hora depois de compras, forja, equipamento e poções.
- **Auxílio da forja:** travou num andar? A partir da 2ª derrota no mesmo andar, a Chloe manda crédito da forja (uma vez por andar).
- **Armas rebalanceadas com uma arena de testes:** a besta ganhou coronhada, mira que acompanha o alvo, **mira travada** (segure ESPAÇO para recuar atirando), carga 4 e recarga mais curta; as adagas ganharam bônus pelo flanco e duas armas novas (rara e épica); manoplas e sabres ficaram menos dominantes; machados, manguais e lanças, mais rápidos.
- **Chefes:** Dungeon Keeper mais resistente, com brechas só depois de golpes pesados e estacas desde a primeira fase; Mantenedor Fúngico, Varkos e Axioma mais longos.
- **Animação:** herói com quadros de preparação, impacto (no momento exato do dano), recuperação, esquiva, bloqueio, dano, poção, ressonância e morte; inimigos das Criptas e o Keeper animados por estado; cenário novo nos três biomas.
- **Som:** música e efeitos em 44,1 kHz estéreo, motivo do Dungeon Zero em todas as trilhas, volume do ambiente separado, avisos com prioridade na mixagem.
- **Controle Xbox (XInput)** no Windows, com conexão a quente e dicas com os botões do controle.
- **Acessibilidade:** tamanho do texto, legendas dos sons importantes; avisos de Ressonância fora do centro da tela.
- **Menos travadinhas na troca de sala:** a imagem da sala é reaproveitada e a versão empacotada reserva mais memória de início (menos pausas do coletor de lixo).

**Conhecido:** o controle não foi testado com um controle físico antes do lançamento; som e animações não foram vistos nem ouvidos numa tela real; o desempenho foi medido só no Linux sem tela. Nenhuma sessão de playtest com pessoas foi feita ainda (roteiro em `docs/PLAYTEST-1.4.md`).

**Testes:** 684 testes automatizados aprovados no Linux (sem tela). A execução no Windows é a do GitHub Actions desta versão.
Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md`, `docs/DESEMPENHO.md` e `docs/RELATORIO-1.4.0.md`.

---

## Dungeon Zero 1.3.0 — Domínio das Ressonâncias

**Downloads** (gerados pelo GitHub Actions no Windows)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.

**Novidades**
- **Checkpoint em todos os 30 andares.** Morreu? A tela de derrota mostra quem venceu você e oferece Retentar andar, Estatísticas da tentativa, Menu principal ou Nova campanha. Salvos da 1.2 ganham um checkpoint do andar atual.
- **Arsenal:** 5 categorias novas (rapier, alabarda, mangual, manoplas, besta) e 20 armas novas; **combos** por categoria e **habilidade da arma [F]**.
- **Combate mais fundo:** bloqueio perfeito, contra-ataques, Cadência (variar as ações rende um pulso de ressonância), ressonâncias com forma própria para cada arma e reações com o cenário.
- **Builds:** 6 técnicas da Chrys com vantagem e desvantagem, sinergias de equipamento, fundição na Chloe (crédito da forja), garantia contra recompensas inúteis, 5 poções novas do Luke.
- **IA:** os inimigos reconhecem a arma que você usa (com tempo de reação) e respondem a ela. **Dungeon Keeper redesenhado** (carapaça direcional, placas, réplica, sequências, estacas).
- **Visual e som:** herói com a arma na mão e pose por categoria; ambiente mais claro com opção de brilho; sons de combate por material.
- **Opções:** volume geral, brilho, partículas, tamanho da janela, troca de teclas, zona morta do controle.

**Conhecido:** o suporte a controle físico ainda não está no pacote (a camada de entrada está pronta e testada com um controle virtual). Animações e sons novos não foram vistos nem ouvidos numa tela real antes do lançamento.

**Testes:** 647 testes automatizados aprovados no Linux (sem tela). A execução no Windows é a do GitHub Actions desta versão.
Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md`, `docs/DESEMPENHO.md` e `docs/RELATORIO-1.3.0.md`.

---

## Dungeon Zero 1.2.0 — A Fundição das Frequências

**Downloads** (gerados pelo GitHub Actions no Windows)
- `DungeonZero-Setup.exe` — instalador para Windows (sem administrador).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.

**Novidades**
- **30 andares:** depois de Malakar (20), a **Fundição das Frequências** (21–30): circuitos de relés que gastam a frequência ativa (ofensiva, esquiva ou defensiva), placas de pressão como alternativa, sobrecarga com consequência anunciada, prensas e metal fundido.
- **8 inimigos novos:** Vigia de Bronze, Rastejante de Rebites, Arpoador de Cobre, Fole de Escória, Sino Rachado, Prensador de Ferro, Tecelão de Correntes e Espelho de Mercúrio; elite Temperado.
- **Chefes:** Varkos, Mestre das Prensas (25) e Axioma, o Motor de Mil Ecos (30, vitória final).
- **Modos:** Expedição, com checkpoints no começo e nos andares 6, 11, 16, 21 e 26, e Expedição Clássica (morte permanente). Estatísticas separadas; vitórias limpas e com retomada contadas à parte.
- **Ecos de combate, eventos de decisão e diretor de encontros:** a masmorra reproduz suas ações, oferece escolhas com risco e ajusta (de forma anunciada) o próximo andar.
- **Legado do Zero:** três equipamentos da Fundição passam a aparecer nas expedições seguintes depois de Varkos, Axioma ou 15 relés usados.
- **Equipamentos da Fundição** e estoques próprios da Chloe, do Luke e da Chrys para 21–30.
- **Música original**, sintetizada pelo próprio jogo e adaptativa (exploração, combate, perigo, chefe), com temas de Varkos e Axioma.
- **Opção "Reduzir clarões"**; HUD mostra circuito, evento e checkpoint só quando importam.
- Balanceamento: ímpeto depois da esquiva (+15% a +45%), Harmonia também nas habilidades, forja com mínimo +3, Keeper mais forte.
- Salvos da 1.1.0 continuam funcionando (entram como Expedição).

**Testes:** 561 testes automatizados aprovados no Linux (sem tela). A execução no Windows é a do GitHub Actions desta versão.
Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md`, `docs/MUSICA.md` e `docs/RELATORIO-1.2.0.md`.

---

## Dungeon Zero 1.1.0 — estabilidade, balanceamento e refinamento

**Downloads**
- `DungeonZero-Setup.exe` — instalador para Windows (não pede administrador; cria atalhos no Menu Iniciar e, se quiser, na Área de Trabalho).
- `DungeonZero-Windows-x64-Portable.zip` — versão portátil: extraia e abra `DungeonZero.exe` (já traz o Java).
- `DungeonZero.jar` — para quem tem Java 17 ou mais novo: `java -jar DungeonZero.jar`.

**Novidades**
- Salvamento completo: IA, chefes (vida, fase, cristais), invocações, recargas, ressonâncias e corrupção; soma de verificação com cópia de reserva; ao continuar no meio de uma luta, o jogo abre em pausa.
- Os 10 inimigos das Cavernas ganharam animações (repouso, caminhada, preparação, ataque, recuperação, dano, desequilíbrio, morte e habilidade) feitas a partir da arte oficial; o dano sai no quadro do impacto.
- Chefes: carapaça e brechas no Dungeon Keeper; posturas Vanguarda, Baluarte e Ruína no Cavaleiro Profanado; território, esporângios e regeneração condicionada no Mantenedor Fúngico; cristais de Malakar que cedem às ressonâncias.
- IA: percebe quando o jogador se fixa numa região, aproveita a poção depois de vê-la e protege atiradores e conjuradores.
- Armas: passo, bloqueio e afinidade de ressonância por categoria; efeitos próprios nas armas raras; poções do Luke com teto ao somar.
- HUD: painéis saem da frente de golpes anunciados; HUD compacta na tecla **H**.

**Testes:** 491 testes automatizados aprovados no Windows (GitHub Actions), com teste do EXE, do salvamento ao fechar a janela e do instalador.
Detalhes em `docs/ALTERACOES.md`, `docs/TESTES.md`, `docs/BALANCEAMENTO.md` e `docs/RELATORIO-1.1.0.md`.
