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
