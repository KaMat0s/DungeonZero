package dungeonzero.core;

import dungeonzero.audio.MusicManager;
import dungeonzero.audio.MusicState;
import dungeonzero.systems.SoundCaptions;
import dungeonzero.systems.SoundSystem;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Avaliação de áudio — <b>só builds de desenvolvimento</b> (1.4.2, item 9).
 *
 * <p>Toca as trilhas do jogo (as mesmas, sintetizadas pelo mesmo código) em cada estado — exploração, combate,
 * intenso, chefe — com as transições de verdade (rufo de entrada no combate, troca de fase), toca cada efeito sonoro
 * com a legenda que o jogo mostra e grava uma ficha de avaliação (nota 1–5 e comentário por critério) em CSV na pasta
 * de desenvolvimento. <b>Quem avalia é uma pessoa ouvindo</b>; a ferramenta só organiza a escuta e o registro.</p>
 *
 * <p>Abre pelo {@code DungeonZero-DEV-diagnostico.jar} com {@code --audio}, ou pela janela de escolha.</p>
 */
public final class AudioLab {

    /** Critérios do item 9 do pedido da 1.4.2. */
    static final String[] CRITERIA = {"Repetição musical (cansa depois de alguns minutos?)",
            "Transições entre estados (exploração ↔ combate ↔ chefe)", "Mixagem durante os combates",
            "Clareza dos avisos sonoros (golpes anunciados, perigos)", "Impacto das armas",
            "Identidade sonora dos chefes e dos biomas"};

    /** Estados que dá para ouvir, com o nome usado na ficha. */
    static final MusicState[] STATES = {MusicState.EXPLORATION, MusicState.COMBAT, MusicState.INTENSE,
            MusicState.MINIBOSS, MusicState.BOSS, MusicState.BOSS_PHASE, MusicState.SAFE, MusicState.MENU};
    static final String[] STATE_LABELS = {"Exploração", "Combate", "Intenso", "Chefe menor", "Chefe", "Troca de fase",
            "Santuário", "Menu"};

    private final MusicManager music = new MusicManager(true);
    private final SoundSystem sound = new SoundSystem(true);
    private MusicState state = MusicState.EXPLORATION;
    private MusicManager.Theme theme = MusicManager.Theme.CRYPTS;
    private double listened;
    private final List<String> log = new ArrayList<>();

    private AudioLab() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AudioLab().show());
    }

    /** Ficha em CSV (separador ;, abre no Excel em português): critério, nota, comentário. */
    static String toCsv(String evaluator, List<String[]> rows, List<String> log) {
        StringBuilder sb = new StringBuilder("\uFEFFavaliador;critério;nota (1-5);comentário\n");
        for (String[] r : rows) {
            sb.append(clean(evaluator)).append(';').append(clean(r[0])).append(';').append(clean(r[1])).append(';')
                    .append(clean(r[2])).append('\n');
        }
        sb.append('\n').append("registro da escuta\n");
        for (String l : log) {
            sb.append(clean(l)).append('\n');
        }
        return sb.toString();
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace(';', ',').replace('\n', ' ').trim();
    }

    private void show() {
        JFrame frame = new JFrame("Dungeon Zero — avaliação de áudio (desenvolvimento)");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                music.stop();
                System.exit(0);
            }
        });
        JLabel status = new JLabel(" ");
        JComboBox<MusicManager.Theme> themes = new JComboBox<>(MusicManager.Theme.values());
        themes.setSelectedItem(theme);
        themes.addActionListener(e -> {
            theme = (MusicManager.Theme) themes.getSelectedItem();
            listened = 0;
            log.add(stamp() + " trilha " + theme);
        });
        JPanel states = new JPanel(new GridLayout(2, 4, 4, 4));
        for (int i = 0; i < STATES.length; i++) {
            MusicState s = STATES[i];
            String label = STATE_LABELS[i];
            JButton b = new JButton(label);
            b.addActionListener(e -> {
                state = s;
                log.add(stamp() + " estado " + label + " (" + theme + ")");
            });
            states.add(b);
        }
        JButton tour = new JButton("Sequência de transições: exploração → combate → intenso → exploração (15 s cada)");
        tour.addActionListener(e -> {
            log.add(stamp() + " sequência de transições (" + theme + ")");
            MusicState[] seq = {MusicState.EXPLORATION, MusicState.COMBAT, MusicState.INTENSE, MusicState.EXPLORATION};
            for (int i = 0; i < seq.length; i++) {
                MusicState s = seq[i];
                Timer t = new Timer(i * 15000 + 1, ev -> state = s);
                t.setRepeats(false);
                t.start();
            }
        });
        JPanel musicPanel = new JPanel(new BorderLayout(6, 6));
        musicPanel.setBorder(BorderFactory.createTitledBorder("Música (13 trilhas: tema de cada bioma e chefe, menu, Santuário)"));
        JPanel top = new JPanel(new BorderLayout(6, 6));
        top.add(new JLabel("Trilha"), BorderLayout.WEST);
        top.add(themes, BorderLayout.CENTER);
        musicPanel.add(top, BorderLayout.NORTH);
        musicPanel.add(states, BorderLayout.CENTER);
        musicPanel.add(tour, BorderLayout.SOUTH);

        DefaultListModel<String> model = new DefaultListModel<>();
        for (SoundSystem.Sound s : SoundSystem.Sound.values()) {
            String cap = SoundCaptions.textFor(s);
            model.addElement(s.name() + (cap == null ? "" : "  —  " + cap));
        }
        JList<String> sfx = new JList<>(model);
        sfx.setVisibleRowCount(10);
        JButton play = new JButton("Tocar o efeito (com a música tocando, para ouvir a mixagem)");
        play.addActionListener(e -> {
            int i = sfx.getSelectedIndex();
            if (i >= 0) {
                SoundSystem.Sound s = SoundSystem.Sound.values()[i];
                sound.play(s);
                log.add(stamp() + " efeito " + s.name());
            }
        });
        JPanel sfxPanel = new JPanel(new BorderLayout(6, 6));
        sfxPanel.setBorder(BorderFactory.createTitledBorder("Efeitos sonoros (" + model.size() + ")"));
        sfxPanel.add(new JScrollPane(sfx), BorderLayout.CENTER);
        sfxPanel.add(play, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridLayout(0, 3, 6, 4));
        form.setBorder(BorderFactory.createTitledBorder("Ficha (uma pessoa ouvindo, com fones)"));
        List<JComboBox<String>> scores = new ArrayList<>();
        List<JTextField> notes = new ArrayList<>();
        for (String c : CRITERIA) {
            form.add(new JLabel(c));
            JComboBox<String> sc = new JComboBox<>(new String[]{"—", "1", "2", "3", "4", "5"});
            scores.add(sc);
            form.add(sc);
            JTextField tf = new JTextField();
            notes.add(tf);
            form.add(tf);
        }
        JTextField who = new JTextField(12);
        JButton save = new JButton("Salvar a ficha");
        save.addActionListener(e -> {
            List<String[]> rows = new ArrayList<>();
            for (int i = 0; i < CRITERIA.length; i++) {
                rows.add(new String[]{CRITERIA[i], (String) scores.get(i).getSelectedItem(), notes.get(i).getText()});
            }
            Path dir = DevDiagnostics.devDir();
            try {
                Files.createDirectories(dir);
                Path out = dir.resolve("avaliacao-audio-" + LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)) + ".csv");
                Files.writeString(out, toCsv(who.getText(), rows, log), StandardCharsets.UTF_8);
                JOptionPane.showMessageDialog(frame, "Ficha salva em\n" + out);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(frame, "Não foi possível salvar: " + ex.getMessage());
            }
        });
        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(form);
        JPanel saveRow = new JPanel();
        saveRow.add(new JLabel("Quem avaliou"));
        saveRow.add(who);
        saveRow.add(save);
        bottom.add(saveRow);
        bottom.add(status);

        JPanel center = new JPanel(new GridLayout(1, 2, 8, 8));
        center.add(musicPanel);
        center.add(sfxPanel);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(center, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        music.setVolume(70);
        sound.setVolumes(70, 80);
        Timer tick = new Timer(50, e -> {
            music.update(0.05, state, theme);
            listened += 0.05;
            status.setText(String.format(Locale.ROOT, "Tocando: %s · %s · %d:%02d nesta trilha%s", theme,
                    STATE_LABELS[indexOf(state)], (int) listened / 60, (int) listened % 60,
                    music.isPlaying() ? "" : " · sem saída de som neste computador"));
        });
        tick.start();
    }

    private static int indexOf(MusicState s) {
        for (int i = 0; i < STATES.length; i++) {
            if (STATES[i] == s) {
                return i;
            }
        }
        return 0;
    }

    private String stamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT));
    }
}
