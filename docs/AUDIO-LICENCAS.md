# Áudio do Dungeon Zero — autoria e licenças (1.4.1)

Todo o áudio do jogo é **original e gerado pelo próprio código do jogo** (síntese em tempo de execução). Não há
arquivos de áudio de terceiros, amostras (samples), bancos de sons, trilhas licenciadas nem conteúdo gerado por
serviços externos ou modelos de IA. Por isso o áudio pode ser distribuído comercialmente junto com o jogo, sob a
mesma autoria do código.

| Item | Onde é gerado | Autor | Licença |
|---|---|---|---|
| Música adaptativa (Tema, Criptas, Cavernas, Fundição, Santuário, Guardião das Criptas, Cavaleiro Profanado — o Duelo, Mantenedor Fúngico — a Infestação, Coração das Cavernas, Varkos, Axioma, Vitória, Derrota) | `dungeonzero.audio.MusicTrack` + `BiomeMusicProfile` (composição) e `AudioMixer` (mixagem) | Kaique Matos Costa (Dungeon Zero) | a mesma do jogo |
| Efeitos sonoros (40) | `dungeonzero.systems.SoundSystem.synthesize` | Kaique Matos Costa (Dungeon Zero) | a mesma do jogo |
| Reverberação, panorama, limitador | `MusicTrack.reverb`, `SfxMixer` | Kaique Matos Costa (Dungeon Zero) | a mesma do jogo |

## O que mudou na 1.4.1

- **Dois temas novos de chefe** (Cavaleiro Profanado — o Duelo; Mantenedor Fúngico — a Infestação), compostos pelo
  mesmo sequenciador; voz nova de contracanto (palheta) e caixa; tudo sintetizado no código.
- **19 efeitos novos e 3 revistos** em `SoundSystem.synthesize` (impactos, criaturas, passo, rolamento, ressonâncias,
  máquinas da Fundição, cristais, sons exclusivos do Axioma). Nenhum arquivo externo.
- Prévias (`MusicPreview`) e medição de intensidade (`MusicLoudness`) são ferramentas do próprio projeto.
- O pacote de prévias da 1.4.1 (`DungeonZero-1.4.1-previas-audio.zip`) traz um `LEIA-ME.txt` com esta autoria.

## O que mudou na 1.4

- **44,1 kHz estéreo.** A música e os efeitos passaram a ser **sintetizados** em 44 100 Hz (antes 22 050 Hz, mono).
  Não é reamostragem: os osciladores, os ruídos e os filtros rodam na taxa nova. Os coeficientes dos filtros de um
  polo foram convertidos para manter o mesmo corte em Hz (`MusicTrack.coef`) e as serras usam **PolyBLEP** (menos
  serrilhado nas notas agudas).
- **Estéreo de verdade:** cada voz tem posição no panorama (baixo e bumbo no centro, cordas abertas, pulso à
  esquerda, tema à direita, chimbal e metais espalhados), a textura do bioma usa um ruído por canal e cada trilha
  tem uma reverberação estéreo (4 pentes por canal, comprimentos diferentes em cada lado).
- **Motivo do Dungeon Zero:** a cabeça de quatro notas do tema (graus 4-3-4-6, ritmo longa-curta-curta-longa) abre o
  tema de todas as trilhas; a escala de cada bioma muda o caráter (menor nas Criptas, modal nas Cavernas, mais duro
  na Fundição) e a resposta de quatro notas é própria de cada trilha.
- **Mixagem:** volumes separados de **geral, música, efeitos e ambiente** (vento, vapor); limitador suave por canal
  na música e nos efeitos (nada passa de ±1); efeitos normalizados na síntese; um único mixer de efeitos
  (`SfxMixer`, 12 vozes) com **prioridade para avisos** (fase de chefe, aprendizado da masmorra, quebra de postura,
  subida de nível): um aviso toma o lugar do golpe mais antigo, um golpe nunca toma o lugar de um aviso.
- **Variação:** golpes e acertos variam ±4% de afinação e ±8% de volume a cada toque.

## Prévias

As prévias são gravadas pelo próprio jogo (`java -cp DungeonZero.jar dungeonzero.audio.MusicPreview <pasta> 120` e
`... MusicPreview --sfx <pasta>`): 120 s de cada trilha em 44,1 kHz estéreo e os 21 efeitos. A entrega da 1.4
acompanha as prévias convertidas para OGG Vorbis (qualidade 5) só para reduzir o tamanho do arquivo.

## Limites honestos

- O som **não foi ouvido** neste ambiente (sem saída de áudio). As propriedades verificáveis por teste foram
  verificadas (taxa, canais, diferença entre canais, pico abaixo de 1, conteúdo agudo real, ambiente separado,
  prioridade e limitador do mixer, síntese mais rápida que o tempo real) — a qualidade percebida depende de escuta
  humana (ver `docs/PLAYTEST-1.4.md`).
