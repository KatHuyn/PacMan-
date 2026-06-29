import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/**
 * He thong particle: spawn, update, draw.
 * Tach khoi PacMan.java cho gon. Khong giu state - tat ca particles luu o caller.
 */
public final class ParticleSystem {

    private ParticleSystem() {}

    /** Update tat ca particle: tru life, ap dung velocity, xoa khi het life. */
    public static void update(ArrayList<Particle> particles) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= 0.92;
            p.vy *= 0.92;
            p.life--;
            if (p.life <= 0) it.remove();
        }
    }

    /** Ve tat ca particle voi alpha theo life ratio. */
    public static void draw(Graphics2D g2, ArrayList<Particle> particles) {
        Composite oldComp = g2.getComposite();
        for (Particle p : particles) {
            float alpha = Math.max(0f, Math.min(1f, p.life / (float) p.maxLife));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(p.color);
            g2.fillOval((int) p.x - p.size / 2, (int) p.y - p.size / 2, p.size, p.size);
        }
        g2.setComposite(oldComp);
    }

    /** No bom: 4 lop hat (yellow core, red smoke, white sparks, shockwave ring). */
    public static void spawnExplosion(ArrayList<Particle> particles, Random random,
                                       int cx, int cy) {
        // Loi vang sang
        for (int i = 0; i < 18; i++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double sp = 2.0 + random.nextDouble() * 3.5;
            particles.add(new Particle(cx, cy,
                    Math.cos(ang) * sp, Math.sin(ang) * sp,
                    8 + random.nextInt(6),
                    new Color(255, 240, 120), 5 + random.nextInt(3)));
        }
        // Dom do-cam (smoke effect)
        for (int i = 0; i < 24; i++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double sp = 0.8 + random.nextDouble() * 2.5;
            Color c = (i % 2 == 0)
                    ? new Color(255, 140, 30)
                    : new Color(220, 60, 20);
            particles.add(new Particle(cx, cy,
                    Math.cos(ang) * sp, Math.sin(ang) * sp,
                    18 + random.nextInt(10), c, 4 + random.nextInt(3)));
        }
        // Tia lua trang nho (sparks)
        for (int i = 0; i < 12; i++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double sp = 4.0 + random.nextDouble() * 3.0;
            particles.add(new Particle(cx, cy,
                    Math.cos(ang) * sp, Math.sin(ang) * sp,
                    6 + random.nextInt(4),
                    new Color(255, 255, 200), 2));
        }
        // Shockwave ring
        for (int i = 0; i < 16; i++) {
            double ang = (Math.PI * 2 * i) / 16;
            double sp = 5.5;
            particles.add(new Particle(cx, cy,
                    Math.cos(ang) * sp, Math.sin(ang) * sp,
                    8, new Color(255, 200, 80), 6));
        }
    }

    /** Vet sang duoi (trail) khi dash hoac teleport-frag. */
    public static void spawnTrail(ArrayList<Particle> particles, Random random,
                                   int x1, int y1, int x2, int y2, Color baseColor) {
        int steps = 10;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) (x1 + (x2 - x1) * t);
            int y = (int) (y1 + (y2 - y1) * t);
            particles.add(new Particle(x, y, 0, 0,
                    6 + i, baseColor, 4 + (i / 3)));
            for (int s = 0; s < 2; s++) {
                double dx = (random.nextDouble() - 0.5) * 3;
                double dy = (random.nextDouble() - 0.5) * 3;
                particles.add(new Particle(x, y, dx, dy,
                        4 + random.nextInt(5),
                        new Color(255, 255, 200), 2));
            }
        }
    }

    /** Hieu ung Teleport: vong xoay diem di + tia + vong hat diem den. */
    public static void spawnTeleport(ArrayList<Particle> particles, Random random,
                                      int x1, int y1, int x2, int y2) {
        // Vong xoay diem di
        for (int i = 0; i < 18; i++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double sp = 1.0 + random.nextDouble() * 2.0;
            particles.add(new Particle(x1, y1,
                    Math.cos(ang) * sp, Math.sin(ang) * sp,
                    10 + random.nextInt(6),
                    new Color(120, 220, 255), 3));
        }
        // Tia noi tu diem di -> diem den
        int steps = 14;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) (x1 + (x2 - x1) * t);
            int y = (int) (y1 + (y2 - y1) * t);
            particles.add(new Particle(x, y,
                    (random.nextDouble() - 0.5) * 1.5,
                    (random.nextDouble() - 0.5) * 1.5,
                    8 + random.nextInt(4),
                    new Color(180, 240, 255), 3));
        }
        // Toa hat tai diem den
        for (int i = 0; i < 18; i++) {
            double ang = random.nextDouble() * Math.PI * 2;
            double sp = 1.0 + random.nextDouble() * 2.5;
            particles.add(new Particle(x2, y2,
                    Math.cos(ang) * sp, Math.sin(ang) * sp,
                    10 + random.nextInt(8),
                    new Color(80, 200, 255), 3));
        }
    }
}
