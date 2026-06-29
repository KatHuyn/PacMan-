import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.ArrayList;

/**
 * Ve bom (fuse, explosion).
 * Tach khoi PacMan.java cho gon. Khong giu state - caller cung cap params.
 */
public final class BombRenderer {

    private BombRenderer() {}

    /**
     * Ve 1 qua bom hoac vung no.
     *
     * @param g2 graphics context
     * @param bomb bom Block (co fuse, explosionTicks)
     * @param tileSize kich thuoc tile
     * @param pulse powerPelletPulse cho hieu ung dap
     * @param explosionTiles list cac o (x, y) trong vung no, hoac null neu chua no
     */
    public static void draw(Graphics2D g2, PacMan.Block bomb, int tileSize, int pulse,
                             ArrayList<int[]> explosionTiles) {
        if (bomb.explosionTicks > 0) {
            // Vung no: o vuong sang + chom giua
            float alpha = bomb.explosionTicks / 8f;
            Composite oldComp = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            for (int[] t : explosionTiles) {
                g2.setColor(new Color(255, 230, 80));
                g2.fillRect(t[0] + 2, t[1] + 2, tileSize - 4, tileSize - 4);
                g2.setColor(new Color(255, 100, 30));
                g2.fillOval(t[0] + 6, t[1] + 6, tileSize - 12, tileSize - 12);
            }
            g2.setComposite(oldComp);
            return;
        }

        int x = bomb.x, y = bomb.y, w = bomb.width, h = bomb.height;

        // Toc do nhap nhay den-do tang theo do gan no
        int period = Math.max(2, bomb.fuse / 5);
        boolean isRed = (pulse / period) % 2 == 0;

        // Aura do phat sang ngoai bom
        Composite oldC = g2.getComposite();
        float auraAlpha = isRed ? 0.55f : 0.2f;
        int auraPad = isRed ? 8 : 4;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, auraAlpha));
        g2.setColor(new Color(255, 40, 40));
        g2.fillOval(x - auraPad, y - auraPad, w + auraPad * 2, h + auraPad * 2);
        g2.setComposite(oldC);

        // Than bom: nhap nhay den <-> do
        g2.setColor(isRed ? new Color(220, 30, 30) : new Color(20, 20, 20));
        g2.fillOval(x, y, w, h);
        // Highlight nhe tren than
        g2.setColor(isRed ? new Color(255, 120, 120) : new Color(80, 80, 80));
        g2.fillOval(x + 2, y + 2, w / 3, h / 3);
        // Vien
        g2.setColor(new Color(200, 200, 200));
        g2.drawOval(x, y, w, h);

        // Ngoi: duong cong nho + tia lua
        g2.setColor(new Color(120, 80, 30));
        g2.fillRect(x + w / 2, y - 4, 2, 5);
        // Spark animation
        int sparkSize = 4 + (pulse % 3);
        g2.setColor(new Color(255, 200, 60));
        g2.fillOval(x + w / 2 - sparkSize / 2, y - 6 - sparkSize / 2, sparkSize, sparkSize);
        g2.setColor(new Color(255, 255, 200));
        g2.fillOval(x + w / 2 - 1, y - 6, 2, 2);

        // So dem nguoc
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 10));
        int sec = bomb.fuse / 20 + 1;
        g2.drawString(String.valueOf(sec), x + w / 2 - 3, y + h - 2);
    }
}
