# Roteiro de playtest no Windows — Dungeon Zero 1.4.4 "Maestria, Imersão e Qualidade de Combate"

**Situação:** roteiro e ferramentas prontos; **nenhuma sessão com pessoas foi realizada** nesta entrega. Nada aqui
está "validado por pessoas" até as planilhas abaixo serem preenchidas em sessões reais. Cada sessão é feita **duas
vezes**: uma inteira no teclado (seção T) e outra inteira no controle (seção C); as outras seções valem para as duas
(coluna "Entrada"). As planilhas:

- `docs/playtest-1.4.4-roteiro.csv` — uma linha por verificação (marque Passou / Falhou / Não testado; se falhou,
  gravidade e como reproduzir).
- `docs/playtest-1.4.4-problemas.csv` — um problema por linha: gravidade (seção 5), passo a passo de reprodução,
  frequência, versão, máquina, entrada (teclado ou modelo do controle), vídeo/print e `erros.log`.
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
(seção K). Na 1.4.4 o arquivo traz também média, P95, P99, memória (início e pico), coletas de lixo e a lista dos
quadros acima de 25 ms com a causa provável (troca de sala, coleta de lixo ou outra).

**Salvamentos normais intocados:** a ferramenta grava tudo em `%APPDATA%\DungeonZero-dev` e só *lê* as opções
(teclas, volume, vídeo) da pasta normal `%APPDATA%\DungeonZero`. Ela se recusa a rodar se as duas pastas forem a
mesma. O workflow verifica que a pasta normal não muda depois de usá-la (passo D14). O progresso até o andar é feito
pelo bot de balanceamento (equipamento e nível típicos daquele andar), não é uma partida real do participante.

## 2. Preparação de cada sessão

1. Windows 10 ou 11, 64 bits. Anotar: versão do Windows, resolução e escala da tela, placa de vídeo, teclado ou
   controle (modelo exato).
2. Para "primeira execução": renomear `%APPDATA%\DungeonZero\` para `DungeonZero-guardado` (não apague; o item A3
   usa um salvamento da 1.4.3).
3. Controle: anotar marca, modelo e conexão (cabo, Bluetooth, adaptador). Só controles XInput (padrão Xbox) são
   suportados; outros entram como "não testado".
4. Fones de ouvido, volume do sistema em 50%.
5. Gravar a tela (OBS) se o participante permitir.
6. Ao fim, copiar `%APPDATA%\DungeonZero\erros.log` (se existir) para a pasta da sessão.

## 3. Roteiro (cada item = uma linha de `playtest-1.4.4-roteiro.csv`)

### A. Instalação e primeira execução
- A1 Instalar pelo DungeonZero-Setup.exe sem administrador; atalho no menu Iniciar abre o jogo (a tela inicial mostra 1.4.4).
- A2 Portátil: extrair numa pasta com espaços e acentos (ex.: C:\Jogos Teste\Ação) e abrir DungeonZero.exe.
- A3 Salvamento da 1.4.3 (copie %APPDATA%\DungeonZero antes de instalar): "Continuar" abre a partida na 1.4.4 com o mesmo andar, inventário, ouro e equipamento.
- A4 Desinstalar pelo Windows; os salvamentos e opções em %APPDATA%\DungeonZero permanecem.

### T. Teclado (sessão inteira só no teclado)
- T1 Menus, opções, inventário, lojas (Chloe, Luke, Chrys) e pausa navegáveis só com o teclado; Esc sempre volta um nível.
- T2 Remapear Atacar, Esquivar, Bloquear e Poção nas opções; as dicas do tutorial e da interface passam a mostrar a tecla nova; voltar ao padrão funciona.
- T3 Combate: atacar, esquivar, bloquear, habilidade da arma (F), poção (R) e interagir (E) respondem na hora, sem tecla "presa" depois de Alt+Tab.
- T4 Esquiva perfeita PRECISA e bloqueio perfeito: o aviso "GUARDA ABERTA" aparece quando a habilidade harmonizada acerta (seção R).
- T5 F11 alterna tela cheia/janela sem perder a partida; H esconde e mostra o HUD.

### C. Controle (sessão inteira só no controle — anotar o modelo exato)
- C1 Ligar o controle com o jogo aberto e desligar no meio de um combate: o jogo pausa ou continua sem travar; ao religar, volta a responder sem reiniciar.
- C2 Menus, opções, inventário, lojas e pausa navegáveis só com o controle (direcional e analógico); B volta um nível.
- C3 Dicas na tela trocam para os botões do controle (A, B, X, Y, LB, RB) ao usar o controle e voltam para as teclas ao usar o teclado.
- C4 Remapear botões nas opções; trocar dois botões entre si; voltar ao padrão.
- C5 Combate completo no controle: atacar (A), esquivar (B), bloquear (LB), habilidade (X), poção (Y), interagir (RB); a zona morta do analógico não faz o herói andar sozinho.
- C6 Esquiva e bloqueio perfeitos são tão possíveis no controle quanto no teclado (anote se a janela parece menor).

### H. Herói — quedas e poção (correções da 1.4.4)
- H1 Morrer virado para cada uma das 4 direções: a queda tem ajoelhar, tombar e ficar deitado; o corpo NÃO aparece achatado nem cortado na borda.
- H2 Beber poção nas 4 direções: o braço sobe pelo ombro e leva o frasco até a boca sem o braço "esticar" para o lado; de lado, o frasco fica na mão de trás.
- H3 Conferir em todas as poses: armadura assimétrica, capa vermelha, proporções do Modelo D aprovado (anote qualquer quadro que destoe).

### J. Chefes — animação, dano, efeito e área (ferramenta: --andar=N --chefe)
- J1 Cavaleiro Profanado (10), 2ª fase: a investida tem preparação (a espada recua, a energia acende) e avanço; para cima/para baixo ele avança de costas/de frente com rastro na direção real; o dano só vem no avanço.
- J2 Cavaleiro: a conjuração dos cristais sobe quadro a quadro até o pico; os cristais só brotam depois do pico.
- J3 Mantenedor Fúngico (15): a conjuração ergue o orbe e acende antes da invocação.
- J4 Os seis chefes: o golpe só fere quando o quadro do impacto está na tela; o especial seguinte não começa "em cima" do impacto anterior (Varkos).
- J5 Investida vertical: a preparação ainda é de perfil (limitação conhecida) — anote se confunde a direção apesar da linha de aviso.

### AR. Arenas
- AR1 Keeper (sarcófagos), Cavaleiro (estandartes, pilares partidos, braseiros), Mantenedor (cogumelos luminosos), Malakar (cristais e veios): cada arena tem identidade própria.
- AR2 Nenhum elemento novo esconde aviso de ataque, projétil, área no chão ou o próprio herói; a luz nova não deixa a arena "lavada".

### R. Ressonâncias — maestria
- R1 Habilidade harmonizada: faça uma esquiva perfeita precisa ou um bloqueio perfeito, forme a habilidade e acerte o chefe: aparece "GUARDA ABERTA" e a postura dele enche mais rápido por ~2,5 s.
- R2 O participante entende sozinho que a perfeita "carrega" a habilidade seguinte? (anote a frase dele)
- R3 Cronometre 2 chefes jogando com maestria (perfeitas, guardar a habilidade) e 2 jogando normal; anote tempo e vida perdida. (A simulação não mostrou mais vitórias; ver BALANCEAMENTO 1.4.4.)

### W. Armas
- W1 Sabre: o terceiro golpe da sequência (Talho) varre em arco e pega inimigos dos lados; a Espada continua estocando em linha. As duas parecem armas diferentes?
- W2 Escolha 4 categorias diferentes numa sessão e anote se alguma parece "igual a outra".

### F. Checkpoints, inventário, economia e salvamento
- F1 Perder num andar comum e num chefe: volta ao início do andar com inventário, equipamento, atributos e ouro iguais aos do começo do andar; nada duplicado.
- F2 Pegar ouro e itens e fechar pelo Gerenciador de Tarefas 3 s depois: ao reabrir, o ouro e os itens estão lá (gravação em até 2 s) e nada aparece duas vezes.
- F3 Comprar e vender nas lojas e fechar o jogo à força logo depois: o ouro e o item batem com a compra/venda.
- F4 Fechar à força no meio de uma ressonância preparada e continuar: a partida abre normalmente.

### K. Desempenho (Windows)
- K1 Rodar a ferramenta com --andar=8, --andar=10 --chefe, --andar=23 e --andar=30 --chefe, todos com --medir-fps=30 --saida=fps.txt; anexar o arquivo (média, P95, P99, pior quadro, memória e coletas de lixo). Anotar máquina, placa de vídeo e resolução. Não concluir "60 FPS" sem esse número.
- K2 No jogo, F3 na Fundição (andares 21–29): travadas perceptíveis ao entrar numa sala? Anote o andar e a sala.

### U. HUD, acessibilidade e legibilidade
- U1 Em 1280x720, 1600x900, 1920x1080 e na maior resolução disponível: o número da vida fica dentro do painel; nenhum texto cortado.
- U2 Opções: texto 150% — a dica do tutorial não sobrepõe linhas; HUD continua legível.
- U3 Reduzir tremor, reduzir flashes e brilho: os efeitos novos (rastro da investida, "GUARDA ABERTA") respeitam as opções.
- U4 Tutorial: um participante novo entende movimento, ataque, esquiva, bloqueio e poção sem ajuda (anote onde travou).

### M. Som (só escuta humana valida)
- M1 O som do golpe sai no impacto (não no começo da preparação) nas armas pesadas (Martelo, Espadão, Mangual).
- M2 Receber dano tem som de impacto; os golpes pesados dos chefes têm som pesado.
- M3 Avaliação de áudio da ferramenta (seção 4): preencher a ficha.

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
`playtest-1.4.4-problemas.csv` leva a gravidade, como reproduzir, a versão, a máquina e o arquivo de vídeo/print.

## 6. Depois das sessões

1. Consolidar os CSVs (por grupo e por dispositivo).
2. Abrir os problemas críticos e graves como tarefas, com o passo a passo de reprodução.
3. Comparar com `docs/RELATORIO-1.4.4.md` §"Validado por pessoas" e atualizar só o que foi realmente testado.
