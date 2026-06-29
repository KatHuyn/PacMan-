import java.awt.Color;

/**
 * Particle hieu ung (no bom, tia teleport, dash, eat-ghost).
 * Tach khoi PacMan de file game logic gon hon.
 */
public class Particle {
    public double x, y, vx, vy;
    public int life, maxLife;
    public Color color;
    public int size;

    public Particle(double x, double y, double vx, double vy,
                    int life, Color color, int size) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        this.life = life; this.maxLife = life;
        this.color = color; this.size = size;
    }
}
