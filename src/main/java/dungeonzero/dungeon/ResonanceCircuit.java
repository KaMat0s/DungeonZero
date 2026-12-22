package dungeonzero.dungeon;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/**
 * Circuito de ressonância de uma sala da Fundição: relés, prensas, respiradouros de calor e placas de pressão, com o
 * estado dos efeitos em andamento. O tempo e as reações ficam em {@code systems.FoundrySystem}; aqui só o estado
 * (para salvar, desenhar e testar).
 */
public final class ResonanceCircuit {

    /** Prensa fixa no cenário: ciclo espera → aviso → impacto → subida. */
    public static final class Press {
        private final int col;
        private final int row;
        private final double period;
        private double timer;
        private boolean warned;

        public Press(int col, int row, double period, double phase) {
            this.col = col;
            this.row = row;
            this.period = period;
            this.timer = phase;
        }

        public int getCol() {
            return col;
        }

        public int getRow() {
            return row;
        }

        public double getPeriod() {
            return period;
        }

        public double getTimer() {
            return timer;
        }

        public void setTimer(double timer) {
            this.timer = timer;
        }

        public boolean isWarned() {
            return warned;
        }

        public void setWarned(boolean warned) {
            this.warned = warned;
        }

        public double centerX() {
            return col * 32 + 16;
        }

        public double centerY() {
            return row * 32 + 16;
        }
    }

    /** Efeitos de sobrecarga: consequência anunciada que vem depois do benefício. */
    public enum Overload { NONE, HEAT_BURST, FAST_MACHINES, INSTABILITY }

    private final List<ResonanceRelay> relays = new ArrayList<>();
    private final List<Press> presses = new ArrayList<>();
    private final List<Point> vents = new ArrayList<>();
    private final List<Point> plates = new ArrayList<>();

    /** Relé ofensivo: inimigos enfraquecidos (proteções metálicas cedem). */
    private double offensiveTimer;
    /** Relé de esquiva: máquinas em cadência lenta, calor redirecionado. */
    private double cadenceTimer;
    /** Relé defensivo (ou placa): prensas e respiradouros desligados, área estabilizada. */
    private double stabilizedTimer;
    /** Máquinas aceleradas (consequência da sobrecarga de esquiva). */
    private double fastTimer;
    /** Circuito travado (consequência da sobrecarga defensiva): relés sem resposta. */
    private double lockTimer;
    private Overload pendingOverload = Overload.NONE;
    private double overloadDelay;
    private double ventTimer;
    private double plateHold;
    private double plateCooldown;
    private int activations;
    private int overloads;

    public List<ResonanceRelay> getRelays() {
        return relays;
    }

    public List<Press> getPresses() {
        return presses;
    }

    public List<Point> getVents() {
        return vents;
    }

    public List<Point> getPlates() {
        return plates;
    }

    private boolean stableOverload;

    /** A sobrecarga instável agendada dura metade (Armadura de Escória de quem a provocou). */
    public void setStableOverload(boolean stable) {
        stableOverload = stable;
    }

    public boolean isStableOverload() {
        return stableOverload;
    }

    /** Relé no tile (relés são sólidos: o jogador não atravessa a caixa). */
    public boolean hasRelayAt(int col, int row) {
        for (ResonanceRelay r : relays) {
            if (r.getCol() == col && r.getRow() == row) {
                return true;
            }
        }
        return false;
    }

    public boolean isEmpty() {
        return relays.isEmpty() && presses.isEmpty() && vents.isEmpty();
    }

    /** Multiplicador da cadência das máquinas agora (0 = paradas). */
    public double cadence() {
        if (stabilizedTimer > 0) {
            return 0;
        }
        if (cadenceTimer > 0) {
            return 0.5;
        }
        return fastTimer > 0 ? 1.6 : 1;
    }

    public double getOffensiveTimer() {
        return offensiveTimer;
    }

    public void setOffensiveTimer(double t) {
        offensiveTimer = Math.max(0, t);
    }

    public double getCadenceTimer() {
        return cadenceTimer;
    }

    public void setCadenceTimer(double t) {
        cadenceTimer = Math.max(0, t);
    }

    public double getStabilizedTimer() {
        return stabilizedTimer;
    }

    public void setStabilizedTimer(double t) {
        stabilizedTimer = Math.max(0, t);
    }

    public double getFastTimer() {
        return fastTimer;
    }

    public void setFastTimer(double t) {
        fastTimer = Math.max(0, t);
    }

    public double getLockTimer() {
        return lockTimer;
    }

    public void setLockTimer(double t) {
        lockTimer = Math.max(0, t);
    }

    public boolean isLocked() {
        return lockTimer > 0;
    }

    public Overload getPendingOverload() {
        return pendingOverload;
    }

    public double getOverloadDelay() {
        return overloadDelay;
    }

    /** Agenda a consequência de uma sobrecarga (aviso na tela desde já). */
    public void scheduleOverload(Overload overload, double delay) {
        pendingOverload = overload;
        overloadDelay = delay;
        overloads++;
    }

    public void setOverloadDelay(double d) {
        overloadDelay = d;
    }

    public void clearOverload() {
        pendingOverload = Overload.NONE;
        overloadDelay = 0;
    }

    public double getVentTimer() {
        return ventTimer;
    }

    public void setVentTimer(double t) {
        ventTimer = t;
    }

    public double getPlateHold() {
        return plateHold;
    }

    public void setPlateHold(double t) {
        plateHold = Math.max(0, t);
    }

    public double getPlateCooldown() {
        return plateCooldown;
    }

    public void setPlateCooldown(double t) {
        plateCooldown = Math.max(0, t);
    }

    public int getActivations() {
        return activations;
    }

    public void countActivation() {
        activations++;
    }

    public int getOverloads() {
        return overloads;
    }

    /** Há algum efeito do circuito valendo (o HUD só mostra o circuito quando relevante). */
    public boolean isRelevant() {
        return offensiveTimer > 0 || cadenceTimer > 0 || stabilizedTimer > 0 || fastTimer > 0 || lockTimer > 0
                || pendingOverload != Overload.NONE;
    }
}
