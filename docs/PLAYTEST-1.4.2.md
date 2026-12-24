# Roteiro de playtest no Windows — Dungeon Zero 1.4.2 "Polimento Final e Playtest"

**Situação:** roteiro e ferramentas prontos; **nenhuma sessão com pessoas foi realizada** nesta entrega. Nada aqui
está "validado por pessoas" até as planilhas abaixo serem preenchidas em sessões reais. As planilhas:

- `docs/playtest-1.4.2-roteiro.csv` — uma linha por verificação (marque Passou / Falhou / Não testado e anote).
- `docs/playtest-1.4.2-problemas.csv` — um problema por linha, com a gravidade (seção 5).
- A avaliação de áudio grava o próprio CSV (seção 4).

Abrem no Excel, LibreOffice ou Google Planilhas (separador `;`, UTF-8).

## 1. O que instalar

| Peça | De onde | Para quê |
|---|---|---|
| `DungeonZero-Setup.exe` | artefato **DungeonZero-Setup** do GitHub Actions | instalação normal (sem administrador) |
| `DungeonZero-Windows-x64-Portable.zip` | artefato **DungeonZero-Windows-x64-Portable** | versão portátil (traz o Java) |
| `DungeonZero-DEV-diagnostico.jar` | artefato **DungeonZero-DEV-diagnostico** | **só para a equipe de teste**: pular para andares e chefes, avaliação de áudio |

O JAR de diagnóstico **não faz parte do jogo**: não está no instalador, nem no portátil, nem no `DungeonZero.jar`
(o workflow confere isso no passo D14 e falha se encontrar a ferramenta dentro deles). Para abrir, use o Java que vem
no portátil:

```
"<pasta do portátil>\DungeonZero\runtime\bin\java.exe" -jar DungeonZero-DEV-diagnostico.jar
```

Sem argumentos, abre uma janela com duas opções: **Jogo num andar ou chefe** (escolha andar 1–30, ir direto à sala do
chefe, perfil de equipamento, categoria de arma, semente) e **Avaliação de áudio**. Também aceita linha de comando:
`--andar=20 --chefe --perfil=BALANCED --categoria=CROSSBOW --seed=1001` e `--audio`.

**Salvamentos normais intocados:** a ferramenta grava tudo em `%APPDATA%\DungeonZero-dev` e só *lê* as opções
(teclas, volume, vídeo) da pasta normal `%APPDATA%\DungeonZero`. Ela se recusa a rodar se as duas pastas forem a
mesma. O workflow verifica que a pasta normal não muda depois de usá-la (passo D14). O progresso até o andar é feito
pelo bot de balanceamento (equipamento e nível típicos daquele andar), não é uma partida real do participante.

## 2. Preparação de cada sessão

1. Windows 10 ou 11, 64 bits. Anotar: versão do Windows, resolução e escala da tela, placa de vídeo, teclado ou
   controle (modelo exato).
2. Para "primeira execução": apagar `%APPDATA%\DungeonZero\` (guarde uma cópia se quiser).
3. Fones de ouvido, volume do sistema em 50%.
4. Gravar a tela (OBS) se o participante permitir.
5. Ao fim, copiar `%APPDATA%\DungeonZero\erros.log` (se existir) para a pasta da sessão.

## 3. Roteiro (cada item = uma linha de `playtest-1.4.2-roteiro.csv`)

### A. Instalação e primeira execução
- A1 Instalar pelo `DungeonZero-Setup.exe` sem administrador; atalho no menu Iniciar abre o jogo.
- A2 Portátil: extrair numa pasta com espaços e acentos (ex.: `C:\Jogos Teste\Ação`) e abrir `DungeonZero.exe`.
- A3 Primeira execução: tempo até o menu; o Windows SmartScreen apareceu? (o executável não é assinado).
- A4 Desinstalar pelo Windows; os salvamentos e opções em `%APPDATA%\DungeonZero` permanecem (comportamento
  esperado: o desinstalador não toca nessa pasta).

### B. Menus
- B1 Menu principal, opções (vídeo, áudio, acessibilidade), instruções e estatísticas: todos abrem e voltam.
- B2 Trocar resolução/tela cheia e voltar; o texto continua legível em 1280x720, 1920x1080 e 2560x1440.

### C. Teclado
- C1 Mover, atacar, esquivar, bloquear, habilidade da arma, poção, inventário, pausa — todas as ações respondem.
- C2 Combinação de teclas: atacar andando, esquivar durante o bloqueio, poção durante o combate.

### D. Controle físico
- D1 Controle Xbox (ou compatível XInput) conectado antes de abrir o jogo: todas as ações funcionam.
- D2 Desconectar o controle com o jogo aberto: o jogo pausa e avisa ("Controle desconectado…"); reconectar e
  continuar sem travar.
- D3 Os ícones de botão mudam para os do controle. **Só marque "Passou" com um controle real nas mãos.**

### E. Remapeamento
- E1 Trocar duas teclas nas opções, sair e voltar: a troca ficou salva.
- E2 Atribuir a uma ação uma tecla que já é de outra: as duas trocam de lugar (nenhuma ação fica sem tecla).

### F. Checkpoints na derrota
- F1 Perder de propósito num andar comum: a tela de derrota explica o que se recupera; "Tentar de novo" volta ao
  início do andar com o equipamento do checkpoint.
- F2 Perder num chefe (use a ferramenta: andar 10, chefe): volta à entrada do andar do chefe.

### G. Fechamento inesperado e recuperação do salvamento
- G1 No meio de um andar, fechar pelo Gerenciador de Tarefas (Finalizar tarefa). Reabrir: "Continuar" retoma do
  último ponto salvo; nada corrompido.
- G2 Fechar durante a troca de sala (logo depois de passar uma porta) e reabrir.
- G3 Arquivo ilegível: o jogo usa a cópia de reserva ou põe o arquivo de lado (quarentena, ao lado do original) e
  registra em `%APPDATA%\DungeonZero\save.log`; nunca apaga em silêncio. Anote o que a tela mostrou e copie o
  `save.log`.

### H. Animações e caixas de colisão
- H1 Herói nas quatro direções: andar, correr, golpes à esquerda e para cima (armadura assimétrica: ombreira e
  cachecol no lado certo), esquiva, bloqueio, contra-ataque, poção, ressonância, dano e queda.
- H2 Nenhum quadro com o tronco faltando, braço solto, arma fora da mão ou capa "descolada".
- H3 Ao levar dano, o herói pisca **translúcido com a arma junto** (não some, a arma não fica sozinha no ar).
- H4 Golpes que visualmente acertam, acertam; golpes que visualmente erram, erram (anotar arma e direção se não).

### I. Inimigos comuns
- I1 Cavernas (andares 6–20) e Fundição (21–29): cada inimigo é identificável e se destaca do chão (contorno claro
  leve, novo na 1.4.2).
- I2 Os avisos de ataque (exclamação, áreas no chão) são lidos a tempo.

### J. Os seis chefes (ferramenta: `--andar=N --chefe`)
- J1 Keeper (5) — agora maior que o herói (~88 px x ~66 px); a carapaça e a "BRECHA!" aparecem na linha de baixo
  da barra do chefe.
- J2 Cavaleiro Profanado (10), J3 Mantenedor Fúngico (15), J4 Malakar (20), J5 Varkos (25), J6 Axioma (30).
- Para cada um: a troca de fase/tática aparece **na barra do chefe** (linha violeta), sem faixa grande no centro;
  a arena tem o círculo gravado no chão e (10/20/30) a aura sob o chefe; nada da interface cobre o chefe, os
  projéteis ou as áreas de ataque.

### K. Desempenho
- K1 Pressionar **F3** (sobreposição de depuração: FPS, estado, seed) e anotar o FPS em cada bioma e em cada chefe.
  **No Windows não há medição automática de FPS nesta entrega**: registre o valor da tela e a máquina. Não conclua
  "60 FPS" sem esse número.
- K2 Arenas cheias (Malakar com cristais, Axioma com anéis) e salas com muitos inimigos: travadas perceptíveis?

### L. Visibilidade
- L1 Brilho padrão e brilho alto/baixo nas opções: os perigos continuam legíveis; o jogo não fica "lavado".
- L2 Mensagens: discretas, embaixo; dicas de tutorial só até o andar 3 (e somem se desligadas nas opções).

### M. Som (com a avaliação de áudio — seção 4)
- M1 As 13 músicas e os 39 efeitos tocam; nenhum estalo ou corte.
- M2 Avisos sonoros dos chefes audíveis por cima da música no volume padrão.

### N. Compreensão das ressonâncias
- N1 Sem explicação do observador: o participante entende como gerar frequências e combiná-las? (anotar o tempo até
  a primeira combinação e a frase com que ele explica o sistema).
- N2 Depois de usar Ruptura e Colapso: sentiu que valeram a pena? (1–5)

## 4. Avaliação de áudio no jogo

Na ferramenta, escolha **Avaliação de áudio** (ou `--audio`). A janela permite:

- escolher o tema (cada bioma e cada chefe) e o **estado** — Exploração, Combate, Intenso, Chefe menor, Chefe, Troca
  de fase, Santuário, Menu — e ouvir as transições;
- "Tour de transições": passa automaticamente pelos estados para ouvir as trocas;
- tocar cada um dos 39 efeitos com a descrição;
- preencher a ficha com nota 1–5 e comentário para: **repetição musical**, **transições entre estados**, **mixagem
  durante os combates**, **clareza dos avisos sonoros**, **impacto das armas** e **identidade sonora dos chefes e
  dos biomas**.

"Salvar avaliação" grava `%APPDATA%\DungeonZero-dev\avaliacao-audio-AAAAMMDD-HHMMSS.csv`. Faça também a escuta **no
jogo** (andares 8, 20, 23 e 30 pela ferramenta), porque a janela de áudio não reproduz a mixagem real de um combate.

**Regra desta versão:** o som só será alterado com base nessas fichas. Nenhum som foi declarado validado sem escuta
real.

## 5. Gravidade dos problemas

| Gravidade | Definição | Exemplos | Prazo |
|---|---|---|---|
| **Crítico** | impede jogar ou perde progresso | não abre, trava, salvamento corrompido sem backup, controle não funciona | corrigir antes de qualquer outra coisa |
| **Grave** | atrapalha muito ou parece quebrado | golpe que atravessa sem acertar, chefe impossível de ler, interface cobrindo ataques | corrigir em seguida |
| **Moderado** | incomoda mas tem contorno | texto cortado numa resolução, som alto demais, animação estranha num caso | próxima versão |
| **Cosmético** | detalhe visual/sonoro | pixel fora do lugar, sombra deslocada | quando houver tempo |

Ordem de correção: todos os críticos, depois todos os graves, e só então o resto. Cada linha de
`playtest-1.4.2-problemas.csv` leva a gravidade, como reproduzir, a versão, a máquina e o arquivo de vídeo/print.

## 6. Depois das sessões

1. Consolidar os CSVs (por grupo e por dispositivo).
2. Abrir os problemas críticos e graves como tarefas, com o passo a passo de reprodução.
3. Comparar com `docs/RELATORIO-1.4.2.md` §"Validado por pessoas" e atualizar só o que foi realmente testado.
