package dungeonzero.systems;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Efeitos visuais de curta duração com estado próprio: números flutuantes, imagens residuais da esquiva,
 * ondas de choque, feixe da Ruptura, rachaduras, clarões e tremor de tela.
 * Apenas guarda e envelhece os efeitos; o desenho fica no WorldRenderer. Todos expiram sozinhos.
 */
public class EffectSystem {

    public enum Kind { ENEMY_DAMAGE, PLAYER_DAMAGE, GOLD, BLOCK, PERFECT, HEAL, ITEM, CRITICAL, XP }

    public enum VisualKind { AFTERIMAGE, SHOCKWAVE, RUPTURE_BEAM, CRACKS, PERFECT_FLASH, BLOCK_FLASH, CORPSE }

    /** Texto flutuante que sobe e desaparece. */
    public static final class FloatingText {
        public static final double LIFETIME = 0.8;
        private static final double RISE_SPEED = 36;

        private final String text;
        private final double x;
        private final double startY;
        private final Kind kind;
        private double age;

        FloatingText(String text, double x, double y, Kind kind) {
            this.text = text;
            this.x = x;
            this.startY = y;
            this.kind = kind;
        }

        public String getText() {
            return text;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return startY - age * RISE_SPEED;
        }

        public Kind getKind() {
            return kind;
        }

        /** Opacidade de 1 a 0 ao longo da vida do texto. */
        public double getAlpha() {
            return Math.max(0, 1 - age / LIFETIME);
        }
    }

    /**
     * Efeito com forma. Campos usados conforme o tipo: (x, y) posição/origem; (x2, y2) fim do feixe;
     * radius raio final; spriteKey sprite da imagem residual; seed variação visual.
     */
    public static final class VisualEffect {
        private final VisualKind kind;
        private final double x;
        private final double y;
        private final double x2;
        private final double y2;
        private final double radius;
        private final double lifetime;
        private final String spriteKey;
        private final long seed;
        private double age;

        VisualEffect(VisualKind kind, double x, double y, double x2, double y2, double radius,
                     double lifetime, String spriteKey, long seed) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.x2 = x2;
            this.y2 = y2;
            this.radius = radius;
            this.lifetime = lifetime;
            this.spriteKey = spriteKey;
            this.seed = seed;
        }

        public VisualKind getKind() {
            return kind;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getX2() {
            return x2;
        }

        public double getY2() {
            return y2;
        }

        public double getRadius() {
            return radius;
        }

        public String getSpriteKey() {
            return spriteKey;
        }

        public long getSeed() {
            return seed;
        }

        /** Fração da vida já decorrida (0 a 1). */
        public double getProgress() {
            return Math.min(1, age / lifetime);
        }
    }

    private final List<FloatingText> texts = new ArrayList<>();
    private final List<VisualEffect> visuals = new ArrayList<>();
    private double shakeRemaining;
    private double shakeDuration;
    private double shakeAmplitude;
    private double shakeTime;
    private long seedCounter;

    public void spawn(String text, double x, double y, Kind kind) {
        texts.add(new FloatingText(text, x, y, kind));
    }

    public void spawnAfterimage(String spriteKey, double x, double y) {
        visuals.add(new VisualEffect(VisualKind.AFTERIMAGE, x, y, 0, 0, 0, 0.22, spriteKey, 0));
    }

    /**
     * Animação de morte de um inimigo já removido da sala: toca o clipe "death" da folha {@code animationSet} uma vez,
     * com os pés em (footX, footY). {@code facingLeft} vai em x2 (1 = espelhado).
     */
    public void spawnCorpse(String animationSet, boolean facingLeft, double footX, double footY, double seconds) {
        visuals.add(new VisualEffect(VisualKind.CORPSE, footX, footY, facingLeft ? 1 : 0, 0, 0, seconds,
                animationSet, 0));
    }

    public void spawnShockwave(double x, double y, double radius) {
        visuals.add(new VisualEffect(VisualKind.SHOCKWAVE, x, y, 0, 0, radius, 0.45, null, 0));
    }

    public void spawnRuptureBeam(double x, double y, double x2, double y2, double width) {
        visuals.add(new VisualEffect(VisualKind.RUPTURE_BEAM, x, y, x2, y2, width, 0.3, null, 0));
    }

    /** Rachaduras puramente visuais no chão. */
    public void spawnCracks(double x, double y, double radius) {
        visuals.add(new VisualEffect(VisualKind.CRACKS, x, y, 0, 0, radius, 1.4, null, ++seedCounter));
    }

    public void spawnPerfectFlash(double x, double y) {
        visuals.add(new VisualEffect(VisualKind.PERFECT_FLASH, x, y, 0, 0, 34, 0.35, null, 0));
    }

    public void spawnBlockFlash(double x, double y) {
        visuals.add(new VisualEffect(VisualKind.BLOCK_FLASH, x, y, 0, 0, 22, 0.2, null, 0));
    }

    private double shakeScale = 1.0;
    private double hitstop;

    /** Fração do tempo do mundo durante o hitstop (quase parado, mas os comandos continuam sendo lidos). */
    public static final double HITSTOP_TIME_SCALE = 0.08;

    /** Congela o mundo por um instante para dar peso ao impacto (o maior pedido vence). */
    public void hitstop(double seconds) {
        hitstop = Math.max(hitstop, seconds);
    }

    /** Tempo do mundo neste quadro: reduzido durante o hitstop. Consome o hitstop em tempo real. */
    public double worldDelta(double dt) {
        if (hitstop <= 0) {
            return dt;
        }
        hitstop = Math.max(0, hitstop - dt);
        return dt * HITSTOP_TIME_SCALE;
    }

    public boolean isHitstop() {
        return hitstop > 0;
    }

    /** Opção "Reduzir tremor": multiplica a força de todos os tremores (1 = normal). */
    public void setShakeScale(double scale) {
        shakeScale = Math.max(0, Math.min(1, scale));
    }

    /** Tremor de tela curto. Um novo tremor substitui o atual se for mais forte. */
    public void shake(double amplitude, double duration) {
        amplitude *= shakeScale;
        if (amplitude >= currentShakeAmplitude()) {
            shakeAmplitude = amplitude;
            shakeDuration = duration;
            shakeRemaining = duration;
        }
    }

    public void update(double deltaSeconds) {
        Iterator<FloatingText> it = texts.iterator();
        while (it.hasNext()) {
            FloatingText t = it.next();
            t.age += deltaSeconds;
            if (t.age >= FloatingText.LIFETIME) {
                it.remove();
            }
        }
        Iterator<VisualEffect> vit = visuals.iterator();
        while (vit.hasNext()) {
            VisualEffect v = vit.next();
            v.age += deltaSeconds;
            if (v.age >= v.lifetime) {
                vit.remove();
            }
        }
        shakeTime += deltaSeconds;
        shakeRemaining = Math.max(0, shakeRemaining - deltaSeconds);
    }

    public void clear() {
        hitstop = 0;
        texts.clear();
        visuals.clear();
        shakeRemaining = 0;
    }

    public List<FloatingText> getTexts() {
        return Collections.unmodifiableList(texts);
    }

    public List<VisualEffect> getVisuals() {
        return Collections.unmodifiableList(visuals);
    }

    private double currentShakeAmplitude() {
        return shakeDuration <= 0 ? 0 : shakeAmplitude * (shakeRemaining / shakeDuration);
    }

    /** Deslocamento horizontal do tremor (somente visual). */
    public int getShakeOffsetX() {
        return (int) Math.round(Math.sin(shakeTime * 71) * currentShakeAmplitude());
    }

    /** Deslocamento vertical do tremor (somente visual). */
    public int getShakeOffsetY() {
        return (int) Math.round(Math.cos(shakeTime * 53) * currentShakeAmplitude());
    }
}
