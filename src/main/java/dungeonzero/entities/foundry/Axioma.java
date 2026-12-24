package dungeonzero.entities.foundry;

import dungeonzero.entities.caverns.CavernBoss;

import java.util.Random;

/**
 * Axioma, o Motor de Mil Ecos — chefe principal do 30º andar e fim desta versão. Estrutura metálica monumental com
 * o núcleo protegido por anéis rotativos.
 * <ul>
 *   <li>Calibração (100–66%): braços em ataques direcionais, ondas circulares, anéis que alternam entre fechados
 *       (pouco dano no núcleo) e abertos, registro das ações do jogador e relés da arena.</li>
 *   <li>Reprodução (66–33%): ecos das ações registradas, sequências sinalizadas, prensas combinadas, relés que mudam
 *       de frequência e núcleo exposto depois de ações específicas.</li>
 *   <li>Colapso das frequências (abaixo de 33%): arena muda em padrões controlados, anéis danificados (protegem
 *       menos), alternância entre modo ofensivo e defensivo, ondas de ressonância, sobrecarga e, no fim, núcleo
 *       exposto de vez.</li>
 * </ul>
 * Caminhos para abrir o núcleo sem depender de uma combinação de ressonâncias: placa de pressão da arena, quebra de
 * postura, recuperação depois de cada reprodução de ecos e qualquer relé usado (o relé aceita a frequência ativa).
 */
public class Axioma extends CavernBoss {

    public static final int BASE_HP = 5400; // 1.4: era 4600 (o chefe final deve ser a luta mais longa e completa)
    public static final int BASE_ATTACK = 42;
    public static final int DEFENSE = 10;
    /** Dano recebido com os anéis fechados (intactos e danificados) e com o núcleo exposto. */
    public static final double RINGS_CLOSED = 0.35;
    public static final double RINGS_DAMAGED = 0.65;
    public static final double CORE_EXPOSED = 1.7;
    /** Vida abaixo da qual o núcleo fica exposto de vez. */
    public static final double FINAL_EXPOSURE = 0.12;

    private boolean ringsClosed;
    private double coreExposed;
    private boolean offensiveMode = true;
    private int exposures;

    public Axioma(double x, double y) {
        super(x, y, 60, 30, BASE_HP, BASE_ATTACK, 18, 1.5, 0.7, 70, 0.66, 0.33);
        useAnimation("fdy_axioma");
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        coreExposed = Math.max(0, coreExposed - deltaSeconds);
    }

    public void setRingsClosed(boolean closed) {
        ringsClosed = closed;
    }

    public boolean areRingsClosed() {
        return ringsClosed && !isCoreExposed();
    }

    public void exposeCore(double seconds) {
        if (coreExposed <= 0) {
            exposures++;
            playClipAnimation("exposed");
        }
        coreExposed = Math.max(coreExposed, seconds);
    }

    public boolean isCoreExposed() {
        return coreExposed > 0 || (getPhase() >= 3 && getHpRatio() <= FINAL_EXPOSURE);
    }

    public int getExposures() {
        return exposures;
    }

    public void setOffensiveMode(boolean offensive) {
        offensiveMode = offensive;
    }

    public boolean isOffensiveMode() {
        return offensiveMode;
    }

    private double protection() {
        if (isCoreExposed()) {
            return CORE_EXPOSED;
        }
        if (ringsClosed) {
            return getPhase() >= 3 ? RINGS_DAMAGED : RINGS_CLOSED;
        }
        return 1.0;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        return super.incomingDamageFactor(sourceX, sourceY) * protection();
    }

    private boolean ringsResonated;
    private int synthesisSignals;

    /** A Síntese começou (1.4.1): o som exclusivo é tocado pelo leitor de sons do mundo. */
    public void signalSynthesis() {
        synthesisSignals++;
    }

    public int getSynthesisSignals() {
        return synthesisSignals;
    }

    /**
     * Fator de dano das habilidades de Ressonância (chamado só quando uma vai ferir Axioma). 1.4.1: uma frequência que
     * atinge os anéis fechados os faz ressoar — a IA os abre por alguns segundos.
     */
    @Override
    public double abilityDamageFactor() {
        double f = super.abilityDamageFactor() * protection();
        if (ringsClosed && !isCoreExposed()) {
            ringsResonated = true;
        }
        return f;
    }

    /** Consome o aviso de anéis ressonando (1.4.1). */
    public boolean consumeRingsResonated() {
        boolean r = ringsResonated;
        ringsResonated = false;
        return r;
    }

    @Override
    public String getPhaseName(int phase) {
        return switch (phase) {
            case 1 -> "Calibração";
            case 2 -> "Reprodução";
            default -> "Colapso das frequências";
        };
    }

    @Override
    public String getStatusLabel() {
        if (isCoreExposed()) {
            return "NÚCLEO EXPOSTO";
        }
        return ringsClosed ? "ANÉIS FECHADOS" : null;
    }

    @Override
    public boolean isMainBoss() {
        return true;
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Axioma";
    }

    @Override
    public String getSpriteKey() {
        return "boss_axioma_front";
    }

    @Override
    public int rollGold(Random random) {
        return 500;
    }
}
