# Roteiro de playtest — Dungeon Zero 1.4.0 "Refinamento do Abismo"

**Situação:** roteiro pronto; **nenhuma sessão com pessoas foi realizada** nesta entrega. Os testes humanos estão
**pendentes** e são a próxima etapa de validação. A planilha de avaliação está em
`docs/playtest-1.4-avaliacao.csv` (abre no Excel, LibreOffice ou Google Planilhas).

## 1. Participantes

| Grupo | Quantos | Perfil | Como recrutar |
|---|---:|---|---|
| Iniciante | 3 a 5 | joga pouco ou nunca jogou roguelikes de ação | colegas de curso, família |
| Intermediário | 3 a 5 | já terminou pelo menos um jogo de ação 2D (Hades, Enter the Gungeon, Zelda) | colegas de curso |
| Experiente | 2 a 4 | joga roguelikes difíceis com frequência (Dead Cells, Hollow Knight, The Binding of Isaac) | comunidades de jogos |

Metade dos participantes de cada grupo joga com **teclado** e metade com **controle Xbox** (o controle também valida
a seção 13 em ambiente real).

## 2. Preparação (antes de cada sessão)

1. Windows 10/11, versão **portátil** ou **instalada** gerada pelo GitHub Actions (não rodar pelo código-fonte).
2. Apagar `%APPDATA%\DungeonZero\` para começar do zero (ou guardar uma cópia se for testar continuação).
3. Tela cheia, volume do sistema em 50%, fones de ouvido.
4. Anotar: versão (tela inicial, canto inferior), sistema, resolução, teclado ou controle (modelo).
5. Gravar a tela (OBS) se o participante permitir — ajuda a medir o tempo de cada etapa.

## 3. Sessão (60 a 75 minutos)

| Etapa | Tempo | O que o participante faz | O que o observador anota |
|---|---:|---|---|
| A. Primeiro contato | 5 min | abre o jogo, explora o menu e as opções, começa uma Expedição | encontrou o que queria? leu as dicas? |
| B. Aprender o combate | 10 min | andares 1–2 | tempo até usar esquiva, bloqueio, bloqueio perfeito, habilidade [F]/[X]; primeira frequência e primeira combinação de Ressonância |
| C. Primeiro chefe | 10 min | andares 3–5 e o Dungeon Keeper | tentativas, causa das derrotas, se percebeu a carapaça, as brechas e as estacas |
| D. Checkpoint | 5 min | perde de propósito uma vez (ou naturalmente) e retenta o andar | entendeu a tela de derrota? o que esperava recuperar? |
| E. Arsenal | 10 min | troca de arma na Chloe (sugerir besta e adaga) | percebeu diferença entre armas? usou a coronhada, a mira travada (segurar ESPAÇO com a besta) e o flanco? |
| F. Cavernas | 15 min | andares 6–10 (usar um salvamento pronto, se o tempo apertar) | leitura dos ataques, identificação dos inimigos, clareza da HUD |
| G. Fundição | 10 min | salvamento pronto no andar 21 e depois no 25 (Varkos) | sensação de evolução, qualidade do chefe |
| H. Entrevista | 10 min | responde a planilha (parte subjetiva) | comentários livres |

Salvamentos prontos: jogar até o andar com o bot ou com um jogador da equipe e copiar `run.properties` e
`checkpoint.properties` para a pasta de dados antes da etapa.

## 4. Critérios objetivos (medidos pelo observador)

- Tempo até a primeira esquiva perfeita, o primeiro bloqueio perfeito e a primeira combinação de Ressonância.
- Número de derrotas e andar de cada uma; tentativas até vencer o Keeper.
- Usou o checkpoint corretamente (sim/não); perdeu algo que não esperava perder (o quê).
- Quantas vezes pediu ajuda ao observador; em qual tela.
- Erros de controle (ação diferente da pretendida) — teclado e controle separadamente.
- Travamentos, quedas de quadro percebidas, erros (`%APPDATA%\DungeonZero\erros.log`).

## 5. Critérios subjetivos (escala de 1 a 5)

Facilidade de aprender o combate · sensação de impacto dos golpes · clareza da HUD · diversão explorando · frustração
com as derrotas (5 = nenhuma) · compreensão das ressonâncias · qualidade do som e da música · identificação dos
inimigos · leitura dos ataques inimigos · variedade entre as armas · sensação de evolução · qualidade dos chefes ·
funcionamento dos checkpoints · vontade de continuar jogando.

## 6. Depois das sessões

1. Consolidar a planilha (médias por grupo e por dispositivo).
2. Comparar com o que o bot mediu (`docs/BALANCEAMENTO.md`, seção 1.4): onde pessoas e bot discordam, as pessoas
   decidem.
3. Registrar no relatório da próxima versão: o que foi validado em ambiente real, o que mudou por causa do playtest.
