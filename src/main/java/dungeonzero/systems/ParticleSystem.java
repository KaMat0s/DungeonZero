package dungeonzero.systems;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Partículas simples (brasas, faíscas, névoa, impacto) com limite de quantidade para preservar o desempenho.
 * Apenas simula; o desenho fica no WorldRenderer.
 */
public class ParticleSystem {

    public static final int MAX_PARTICLES = 700;

    /** Uma partícula: posição, velocidade, cor ARGB, tamanho em pixels e tempo de vida. */
    public static final class Particle {
        private double x;
        private double y;
        private double vx;
        private double vy;
        private final double gravity;
        private final double maxLife;
        private double life;
        private final int size;
        private final int argb;

        Particle(double x, double y, double vx, double vy, double gravity, double life, int size, int argb) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.gravity = gravity;
            this.maxLife = life;
            this.life = life;
            this.size = size;
            this.argb = argb;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public int getSize() {
            return size;
        }

        public int getArgb() {
            return argb;
        }

        /** Opacidade restante (1 a 0). */
        public double getAlpha() {
            return Math.max(0, life / maxLife);
        }
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random(20261216L);
    private double density = 1.0;
    private double budget;

    /** Fração das partículas mantida (0,1 a 1). */
    public void setDensity(double value) {
        density = Math.max(0.1, Math.min(1.0, value));
        budget = 0;
    }

    public double getDensity() {
        return density;
    }

    /** Emite uma partícula. Ignorada se o limite foi atingido. */
    public void emit(double x, double y, double vx, double vy, double gravity, double life, int size, int argb) {
        if (particles.size() >= MAX_PARTICLES || life <= 0) {
            return;
        }
        if (density < 1) { // opção "Partículas": descarta uma parte, sempre na mesma proporção
            budget += density;
            if (budget < 1) {
                return;
            }
            budget -= 1;
        }
        particles.add(new Particle(x, y, vx, vy, gravity, life, size, argb));
    }

    /** Explosão radial de partículas. */
    public void burst(double x, double y, int count, double minSpeed, double maxSpeed,
                      double life, int size, int argb, double gravity) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = minSpeed + random.nextDouble() * (maxSpeed - minSpeed);
            emit(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed, gravity,
                    life * (0.6 + random.nextDouble() * 0.4), size, argb);
        }
    }

    /** Partícula que sobe lentamente a partir de um ponto aleatório no círculo (brasas, névoa). */
    public void rise(double x, double y, double spread, double riseSpeed, double life, int size, int argb) {
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = random.nextDouble() * spread;
        emit(x + Math.cos(angle) * distance, y + Math.sin(angle) * distance,
                (random.nextDouble() - 0.5) * 12, -riseSpeed * (0.5 + random.nextDouble()), 0, life, size, argb);
    }

    public void update(double deltaSeconds) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= deltaSeconds;
            if (p.life <= 0) {
                int last = particles.size() - 1;
                particles.set(i, particles.get(last));
                particles.remove(last);
                continue;
            }
            p.vy += p.gravity * deltaSeconds;
            p.x += p.vx * deltaSeconds;
            p.y += p.vy * deltaSeconds;
        }
    }

    public void clear() {
        particles.clear();
    }

    public int size() {
        return particles.size();
    }

    public List<Particle> getParticles() {
        return Collections.unmodifiableList(particles);
    }

    /** Número aleatório em [0, 1) do gerador interno (variação visual determinística). */
    public double nextRandom() {
        return random.nextDouble();
    }
}
