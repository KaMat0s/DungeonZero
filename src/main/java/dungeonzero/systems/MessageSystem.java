package dungeonzero.systems;

/**
 * Avisos na tela, em dois canais independentes:
 * <ul>
 *   <li>mensagem: centro inferior (portas trancadas, sala limpa, saída liberada...);</li>
 *   <li>faixa: destaque central curto para eventos de Ressonância (FÚRIA DESPERTADA...).</li>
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

    public void update(double deltaSeconds) {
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
