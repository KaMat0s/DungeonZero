package dungeonzero.systems;

/**
 * Avisos na tela, em dois canais independentes:
 * <ul>
 *   <li>mensagem: centro inferior (portas trancadas, sala limpa, saída liberada...);</li>
 *   <li>faixa: destaque no alto da tela para o Santuário, eventos e marcos fora de combate (1.4.2: avisos da IA e
 *       dos chefes não usam mais a faixa — o chefe fala pela própria barra, a IA por um aviso curto);</li>
 *   <li>nota do chefe (1.4.2): fase e tática numa linha da barra do chefe;</li>
 *   <li>aviso de Ressonância (1.4): curto, junto do painel de Ressonância (canto inferior direito), com os símbolos
 *       das frequências — nada de Ressonância aparece no centro da tela.</li>
 * </ul>
 * Uma nova mensagem substitui a anterior do mesmo canal.
 */
public class MessageSystem {

    public static final double DEFAULT_SECONDS = 2.6;
    public static final double BANNER_SECONDS = 1.6;
    private static final double FADE_SECONDS = 0.4;

    /** Tom de cor da faixa (o texto e o símbolo também identificam o evento). */
    public enum Tone { RED, BLUE, GRAY, COMBO, NEUTRAL, AI, SANCTUARY }

    private String text;
    private double remaining;

    private String banner;
    private String bannerSubtitle;
    private Tone bannerTone = Tone.NEUTRAL;
    private double bannerRemaining;
    private double bannerDuration = BANNER_SECONDS;

    public void show(String message) {
        show(message, DEFAULT_SECONDS);
    }

    public void show(String message, double seconds) {
        this.text = message;
        this.remaining = seconds;
    }

    /**
     * Mostra uma faixa de destaque.
     *
     * @param subtitle linha menor abaixo do título (pode ser null)
     */
    public void showBanner(String message, String subtitle, Tone tone) {
        showBanner(message, subtitle, tone, BANNER_SECONDS);
    }

    /** Faixa com duração própria (ex.: identificação do Santuário). */
    public void showBanner(String message, String subtitle, Tone tone, double seconds) {
        this.banner = message;
        this.bannerSubtitle = subtitle;
        this.bannerTone = tone;
        this.bannerRemaining = seconds;
        this.bannerDuration = seconds;
    }

    /**
     * Encerra a faixa central com o desvanecimento curto (1.4.2): chamado quando um combate começa, para que o nome do
     * andar ou o ajuste da Fundição não fiquem sobre a arena.
     */
    public void dismissBanner() {
        if (banner != null && bannerRemaining > FADE_SECONDS) {
            bannerRemaining = FADE_SECONDS;
        }
    }

    // ---------- nota da barra do chefe (1.4.2) ----------

    /** Duração da nota de fase/tática na barra do chefe (depois a barra continua mostrando o nome da fase). */
    public static final double BOSS_NOTE_SECONDS = 4.5;
    private String bossNote;
    private double bossNoteRemaining;

    /**
     * Mudança de fase ou de tática do chefe: vai para a barra do chefe (linha curta abaixo dela), nunca para o centro
     * da arena (1.4.2 — as faixas grandes cobriam o combate).
     */
    public void showBossNote(String note) {
        this.bossNote = note;
        this.bossNoteRemaining = BOSS_NOTE_SECONDS;
    }

    public String getBossNote() {
        return bossNote;
    }

    public double getBossNoteAlpha() {
        return bossNote == null ? 0 : Math.min(1, bossNoteRemaining / FADE_SECONDS);
    }

    /** 0 quando a nota acabou de chegar, 1 quando vai sumir (realce da barra nos primeiros instantes). */
    public double getBossNoteProgress() {
        return bossNote == null ? 1 : 1 - bossNoteRemaining / BOSS_NOTE_SECONDS;
    }

    // ---------- aviso de Ressonância (1.4) ----------

    public static final double TOAST_SECONDS = 1.4;
    private String toast;
    private String toastSubtitle;
    private Tone toastTone = Tone.NEUTRAL;
    private double toastRemaining;
    private String[] toastIcons = new String[0];

    /** Aviso de Ressonância junto do painel (símbolos das frequências: forma além da cor). */
    public void showToast(String message, String subtitle, Tone tone, String... iconKeys) {
        this.toast = message;
        this.toastSubtitle = subtitle;
        this.toastTone = tone;
        this.toastRemaining = TOAST_SECONDS;
        this.toastIcons = iconKeys == null ? new String[0] : iconKeys.clone();
    }

    /** Aviso curto com duração própria (1.4.2: avisos da IA fora da barra do chefe). */
    public void showToast(double seconds, String message, String subtitle, Tone tone) {
        showToast(message, subtitle, tone);
        this.toastRemaining = seconds;
    }

    public String getToast() {
        return toast;
    }

    public String getToastSubtitle() {
        return toastSubtitle;
    }

    public Tone getToastTone() {
        return toastTone;
    }

    public String[] getToastIcons() {
        return toastIcons.clone();
    }

    public double getToastAlpha() {
        return toast == null ? 0 : Math.min(1, toastRemaining / FADE_SECONDS);
    }

    public void update(double deltaSeconds) {
        if (bossNoteRemaining > 0) {
            bossNoteRemaining -= deltaSeconds;
            if (bossNoteRemaining <= 0) {
                bossNoteRemaining = 0;
                bossNote = null;
            }
        }
        if (toastRemaining > 0) {
            toastRemaining -= deltaSeconds;
            if (toastRemaining <= 0) {
                toastRemaining = 0;
                toast = null;
                toastSubtitle = null;
            }
        }
        if (remaining > 0) {
            remaining -= deltaSeconds;
            if (remaining <= 0) {
                remaining = 0;
                text = null;
            }
        }
        if (bannerRemaining > 0) {
            bannerRemaining -= deltaSeconds;
            if (bannerRemaining <= 0) {
                bannerRemaining = 0;
                banner = null;
                bannerSubtitle = null;
            }
        }
    }

    public void clear() {
        bossNote = null;
        bossNoteRemaining = 0;
        toast = null;
        toastSubtitle = null;
        toastRemaining = 0;
        text = null;
        remaining = 0;
        banner = null;
        bannerSubtitle = null;
        bannerRemaining = 0;
    }

    /** Mensagem atual, ou null se não houver. */
    public String getText() {
        return text;
    }

    /** Opacidade da mensagem (some gradualmente no final). */
    public double getAlpha() {
        return text == null ? 0 : Math.min(1, remaining / FADE_SECONDS);
    }

    /** Faixa atual, ou null se não houver. */
    public String getBanner() {
        return banner;
    }

    public String getBannerSubtitle() {
        return bannerSubtitle;
    }

    public Tone getBannerTone() {
        return bannerTone;
    }

    public double getBannerAlpha() {
        return banner == null ? 0 : Math.min(1, bannerRemaining / FADE_SECONDS);
    }

    /** Progresso da faixa de 0 (acabou de aparecer) a 1 (vai sumir), usado na animação de entrada. */
    public double getBannerProgress() {
        return banner == null ? 1 : 1 - bannerRemaining / bannerDuration;
    }
}
