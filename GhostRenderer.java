import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Cac ham ve cho ghost dac biet (Trap, Lime, Mirror, Stalker, eyes).
 * Tach khoi PacMan.java cho gon. Khong giu state - moi ham nhan parameter day du.
 *
 * Ghost goc (Blinky/Pinky/Inky/Clyde) dung sprite PNG -> ve bang drawImage truc tiep,
 * khong qua class nay.
 */
public final class GhostRenderer {

    private GhostRenderer() {}

    /** Trap Ghost: than tim + chom bom den tren dau. */
    public static void drawTrap(Graphics2D g2, PacMan.Block ghost, int tileSize, int pulse) {
        int x = ghost.x, y = ghost.y, w = ghost.width, h = ghost.height;
        g2.setColor(new Color(150, 60, 200)); // tim
        g2.fillArc(x, y, w, h, 0, 180);
        g2.fillRect(x, y + h / 2, w, h / 2 - 4);
        // vien rang cua duoi
        int[] xs = { x, x + w / 4, x + w / 2, x + 3 * w / 4, x + w };
        int[] ys = { y + h - 4, y + h, y + h - 4, y + h, y + h - 4 };
        g2.fillPolygon(xs, ys, 5);
        // mat
        g2.setColor(Color.WHITE);
        g2.fillOval(x + 6, y + 10, 8, 10);
        g2.fillOval(x + w - 14, y + 10, 8, 10);
        g2.setColor(Color.BLACK);
        g2.fillOval(x + 9, y + 13, 4, 5);
        g2.fillOval(x + w - 11, y + 13, 4, 5);
        // chom bom nho tren dau
        g2.setColor(Color.BLACK);
        g2.fillOval(x + w / 2 - 4, y + 2, 7, 7);
        g2.setColor(new Color(255, 180, 60));
        g2.fillOval(x + w / 2 + 2, y, 3, 3);
    }

    /** Lime Ghost: than vang chanh + vong tu truong xanh la. */
    public static void drawLime(Graphics2D g2, PacMan.Block ghost, int tileSize, int pulse) {
        int x = ghost.x, y = ghost.y, w = ghost.width, h = ghost.height;
        // Vong tu truong lan ra ngoai
        Composite old = g2.getComposite();
        int radius = 4 * tileSize;
        int cx = x + w / 2, cy = y + h / 2;
        for (int i = 0; i < 3; i++) {
            int r = (radius * (i + 1) / 3) + (pulse / 3) % 6;
            float a = 0.15f - i * 0.04f;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(new Color(180, 255, 40));
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        }
        g2.setComposite(old);

        // Than ma
        g2.setColor(new Color(200, 240, 60));
        g2.fillArc(x, y, w, h, 0, 180);
        g2.fillRect(x, y + h / 2, w, h / 2 - 4);
        int[] xs = { x, x + w / 4, x + w / 2, x + 3 * w / 4, x + w };
        int[] ys = { y + h - 4, y + h, y + h - 4, y + h, y + h - 4 };
        g2.fillPolygon(xs, ys, 5);
        // Mat
        g2.setColor(Color.WHITE);
        g2.fillOval(x + 6, y + 10, 8, 10);
        g2.fillOval(x + w - 14, y + 10, 8, 10);
        g2.setColor(Color.BLACK);
        g2.fillOval(x + 9, y + 13, 4, 5);
        g2.fillOval(x + w - 11, y + 13, 4, 5);
        // Tia dien tren dau
        g2.setColor(new Color(255, 255, 100));
        g2.drawLine(x + w / 2, y + 2, x + w / 2 - 3, y - 4);
        g2.drawLine(x + w / 2, y + 2, x + w / 2 + 3, y - 4);
    }

    /** Mirror Ghost: than bac phan chieu, hong khi sap swap. */
    public static void drawMirror(Graphics2D g2, PacMan.Block ghost, int tileSize, int pulse) {
        int x = ghost.x, y = ghost.y, w = ghost.width, h = ghost.height;
        int countdown = ghost.bombCooldown;
        boolean nearSwap = countdown < 30 && countdown > 0;
        g2.setColor(nearSwap ? new Color(255, 100, 200) : new Color(200, 220, 240));
        g2.fillArc(x, y, w, h, 0, 180);
        g2.fillRect(x, y + h / 2, w, h / 2 - 4);
        int[] xs = { x, x + w / 4, x + w / 2, x + 3 * w / 4, x + w };
        int[] ys = { y + h - 4, y + h, y + h - 4, y + h, y + h - 4 };
        g2.fillPolygon(xs, ys, 5);
        // Highlight phan chieu cheo
        g2.setColor(new Color(255, 255, 255, 120));
        g2.fillRect(x + 4, y + 6, 4, h - 14);
        // Mat
        g2.setColor(Color.WHITE);
        g2.fillOval(x + 6, y + 10, 8, 10);
        g2.fillOval(x + w - 14, y + 10, 8, 10);
        g2.setColor(Color.BLACK);
        g2.fillOval(x + 9, y + 13, 4, 5);
        g2.fillOval(x + w - 11, y + 13, 4, 5);
        // So dem nguoc nho tren dau
        g2.setColor(new Color(255, 255, 200));
        g2.setFont(new Font("Arial", Font.BOLD, 9));
        g2.drawString(String.valueOf(countdown / 20 + 1), x + w / 2 - 3, y - 2);
    }

    /** Stalker Ghost: than do tham, mat phat quang do, aura khi sprint. */
    public static void drawStalker(Graphics2D g2, PacMan.Block ghost, int tileSize,
                                    int pulse, boolean sprinting) {
        int x = ghost.x, y = ghost.y, w = ghost.width, h = ghost.height;
        if (sprinting) {
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
            g2.setColor(new Color(180, 20, 20));
            int pad = 3 + (pulse / 3) % 3;
            g2.fillOval(x - pad, y - pad, w + pad * 2, h + pad * 2);
            g2.setComposite(old);
        }
        g2.setColor(new Color(140, 20, 30));
        g2.fillArc(x, y, w, h, 0, 180);
        g2.fillRect(x, y + h / 2, w, h / 2 - 4);
        int[] xs = { x, x + w / 4, x + w / 2, x + 3 * w / 4, x + w };
        int[] ys = { y + h - 4, y + h, y + h - 4, y + h, y + h - 4 };
        g2.fillPolygon(xs, ys, 5);
        // Mat phat quang do
        g2.setColor(new Color(255, 230, 230));
        g2.fillOval(x + 6, y + 10, 8, 10);
        g2.fillOval(x + w - 14, y + 10, 8, 10);
        g2.setColor(new Color(255, 50, 50));
        g2.fillOval(x + 9, y + 13, 4, 5);
        g2.fillOval(x + w - 11, y + 13, 4, 5);
    }

    /** Doi mat ghost da bi an, dang ve chuong. */
    public static void drawEyes(Graphics2D g2, PacMan.Block ghost) {
        int x = ghost.x, y = ghost.y, w = ghost.width, h = ghost.height;
        g2.setColor(Color.WHITE);
        g2.fillOval(x + 6, y + 8, 8, 12);
        g2.fillOval(x + w - 14, y + 8, 8, 12);
        g2.setColor(new Color(40, 80, 200));
        g2.fillOval(x + 9, y + 12, 4, 6);
        g2.fillOval(x + w - 11, y + 12, 4, 6);
    }
}
