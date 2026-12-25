# Roteiro de playtest no Windows — Dungeon Zero 1.4.3 "Identidade visual, animações e refinamento de combate"

**Situação:** roteiro e ferramentas prontos (novidades da 1.4.3 nas seções H, I, J, AR, L, U, S, R, F e K); **nenhuma sessão com pessoas foi realizada** nesta entrega. Nada aqui
está "validado por pessoas" até as planilhas abaixo serem preenchidas em sessões reais. As planilhas:

- `docs/playtest-1.4.3-roteiro.csv` — uma linha por verificação (marque Passou / Falhou / Não testado e anote).
- `docs/playtest-1.4.3-problemas.csv` — um problema por linha, com a gravidade (seção 5).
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
`--andar=20 --chefe --perfil=BALANCED --categoria=CROSSBOW --seed=1001`, `--audio` e (novo na 1.4.3)
`--andar=23 --medir-fps=30 --saida=fps.txt` — mede o tempo de cada quadro da janela real enquanto o bot luta na sala
(seção K).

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

## 3. Roteiro (cada item = uma linha de `playtest-1.4.3-roteiro.csv`)


### A. Instalação e primeira execução
- A1 Instalar pelo DungeonZero-Setup.exe sem administrador; atalho no menu Iniciar abre o jogo (a tela inicial mostra 1.4.3).
- A2 Portátil: extrair numa pasta com espaços e acentos (ex.: C:\Jogos Teste\Ação) e abrir DungeonZero.exe.
- A3 Desinstalar pelo Windows; os salvamentos e opções em %APPDATA%\DungeonZero permanecem.

### H. Herói Modelo D (direcionais novas)
- H1 Correr nas 4 direções (com bônus de velocidade): pernas, braços, tronco e capa se movem como corrida, não como caminhada acelerada; os pés não "deslizam".
- H2 Esquivar nas 4 direções: o corpo vai para o lado da esquiva, a arma fica na mão, nenhum membro some.
- H3 Beber poção nas 4 direções: o frasco aparece na mão e chega à boca (de costas: o braço sobe).
- H4 Ativar uma ressonância (Shift com combinação pronta) nas 4 direções: braços sobem com faíscas; arma na mão.
- H5 Morrer virado para cada direção: a queda (4 quadros) aparece ANTES da tela de derrota; a tela entra com um esmaecer curto; nenhuma tecla é aceita durante a queda.
- H6 Conferir em todas as poses: cabelo castanho, cachecol e capa vermelhos, armadura escura com bronze e ombreira do lado certo; sem tronco vazado, braço solto, arma flutuando ou proporção diferente. Anote o quadro se algo parecer "recortado" (as direcionais foram montadas a partir das vistas aprovadas, sem as referências 2A/2B).

### I. Inimigos (os 18 das Cavernas e da Fundição)
- I1 Andares 6–20 e 21–29 (ferramenta): cada inimigo tem parado, andar, preparação, golpe, recuperação, dano, atordoamento e morte próprios; o Golem parece pesado e o Esqueleto ágil.
- I2 O dano chega no quadro do impacto (nem antes, nem depois); ficar ATRÁS de um inimigo que golpeia para a frente não leva dano (novo: golpe frontal).
- I3 Atacar a parte de cima do corpo de inimigos altos (Golem, Vigia, Prensador) acerta.

### J. Os seis chefes (ferramenta: --andar=N --chefe)
- J1 Keeper (5): entrada, golpes, troca de fase e derrota próprias; acertar o tronco por cima conta (antes só os pés).
- J2 Cavaleiro Profanado (10): golpes desenhados; a investida e a conjuração ainda usam pose fixa (anotar se destoa).
- J3 Mantenedor Fúngico (15): entrada, fase e derrota (murcha) próprias.
- J4 Malakar (20): núcleo exposto com animação própria e marcador de vulnerabilidade; derrota estilhaçando.
- J5 Varkos (25) e J6 Axioma (30): golpes em 4 direções (Varkos), anéis (Axioma) e derrota própria.
- J7 Para todos: o chefe nunca acerta com um golpe que visualmente não chegou; impacto (tremor, onda) proporcional ao tamanho; chefes 10/20/30 com mais presença que 5/15/25.

### AR. Arenas próprias
- AR1 Cada arena de chefe tem composição própria (cripta, juramento, jardim, coração de cristal, forja, motor) sem atrapalhar o movimento.
- AR2 Nenhuma estrutura da arena esconde aviso de ataque, projétil ou área no chão.

### L. Legibilidade
- L1 Nos 3 biomas: obstáculos sólidos têm borda visível; armadilhas e áreas de perigo se separam do chão; projéteis inimigos aparecem (rastro e brilho); decoração não parece ameaça.
- L2 O jogo não ficou mais claro nem "lavado" (a escuridão das arenas tem a mesma opacidade da 1.4.2); partículas e contornos não poluem a tela.

### U. Interface de combate
- U1 Barra do chefe: marcas das trocas de fase; borda dourada pulsando quando o chefe está vulnerável.
- U2 Nenhuma mensagem cobre a visão no combate; textos legíveis em 1280x720, 1920x1080 e 2560x1440.

### S. Sensação de combate
- S1 Crítico tem uma pausa curta a mais (hitstop); a derrota de chefe pesa (pausa e tremor maiores em 10/20/30).
- S2 Opções "Reduzir tremor", flashes e partículas continuam funcionando e reduzem os efeitos novos.
- S3 Nenhum atraso de controle perceptível depois dos efeitos novos.

### R. Ressonâncias (ajuste da 1.4.3)
- R1 Com a Fúria (vermelho) ativa, uma esquiva perfeita PRECISA guarda o azul (o vermelho some) e o bloqueio seguinte forma o Véu Glacial.
- R2 A esquiva perfeita comum ainda forma a Ruptura e o bloqueio perfeito ainda forma o Colapso.
- R3 O participante entende a regra sem explicação? (anote a frase dele)
- R4 Jogando com maestria (perfeitas, guardar habilidade para o chefe) as lutas ficam mais curtas que jogando "normal"? Cronometre 2 chefes de cada jeito.

### F. Checkpoints e salvamento
- F1 Perder num andar comum e num chefe: volta ao início do andar com inventário, equipamento, atributos e ouro iguais aos do começo do andar; nada duplicado.
- F2 Fechar pelo Gerenciador de Tarefas no meio de um andar e reabrir: "Continuar" retoma; nada corrompido.
- F3 Salvamento da 1.4.2 (copie a pasta %APPDATA%\DungeonZero antes de instalar): continua abrindo na 1.4.3.

### K. Desempenho (Windows)
- K1 Rodar a ferramenta com --andar=8 --medir-fps=30, --andar=10 --chefe --medir-fps=30, --andar=23 --medir-fps=30 e --andar=30 --chefe --medir-fps=30 (todas com --saida=fps.txt) e anexar o arquivo; anotar máquina, placa de vídeo e resolução. Não conclua "60 FPS" sem esse número.
- K2 No jogo, F3 em cada bioma e chefe: travadas perceptíveis?

### M. Som
- M1 Trocas de música entre exploração, combate, chefe e troca de fase sem corte ou estalo (avaliação de áudio, seção 4).
- M2 Os sons não mudaram na 1.4.3: anotar só se algo destoar das animações novas (impacto do golpe fora do quadro).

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
`playtest-1.4.3-problemas.csv` leva a gravidade, como reproduzir, a versão, a máquina e o arquivo de vídeo/print.

## 6. Depois das sessões

1. Consolidar os CSVs (por grupo e por dispositivo).
2. Abrir os problemas críticos e graves como tarefas, com o passo a passo de reprodução.
3. Comparar com `docs/RELATORIO-1.4.3.md` §"Validado por pessoas" e atualizar só o que foi realmente testado.
