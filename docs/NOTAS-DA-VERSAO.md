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
