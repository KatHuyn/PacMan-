import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

public final class InfoIcons {
    private InfoIcons() {}
    static final int S = 40;

    public static void drawByKey(Graphics2D g2, String key, int x, int y) {
        switch (key) {
            case "blinky": blinky(g2, x, y); break;
            case "pinky": pinky(g2, x, y); break;
            case "inky": inky(g2, x, y); break;
            case "clyde": clyde(g2, x, y); break;
            case "trap": trap(g2, x, y); break;
            case "lime": lime(g2, x, y); break;
            case "mirror": mirror(g2, x, y); break;
            case "stalker": stalker(g2, x, y); break;
            case "boss": boss(g2, x, y); break;
            case "teleport": teleport(g2, x, y); break;
            case "dash": dash(g2, x, y); break;
            case "cherry": cherry(g2, x, y); break;
            case "pellet": pellet(g2, x, y); break;
            default: break;
        }
    }

    private static void ghostBody(Graphics2D g2, int x, int y, Color c) {
        int w = S, h = S;
        g2.setColor(c);
        g2.fillArc(x, y, w, h, 0, 180);
        g2.fillRect(x, y + h / 2, w, h / 2 - 4);
        int[] xs = { x, x + w / 4, x + w / 2, x + 3 * w / 4, x + w };
        int[] ys = { y + h - 4, y + h, y + h - 4, y + h, y + h - 4 };
        g2.fillPolygon(xs, ys, 5);
        g2.setColor(Color.WHITE);
        g2.fillOval(x + 8, y + 12, 9, 11);
        g2.fillOval(x + w - 17, y + 12, 9, 11);
        g2.setColor(Color.BLACK);
        g2.fillOval(x + 11, y + 15, 4, 6);
        g2.fillOval(x + w - 14, y + 15, 4, 6);
    }

    public static void blinky(Graphics2D g2, int x, int y) { ghostBody(g2, x, y, new Color(255, 60, 60)); }
    public static void pinky(Graphics2D g2, int x, int y) { ghostBody(g2, x, y, new Color(255, 150, 200)); }
    public static void inky(Graphics2D g2, int x, int y) { ghostBody(g2, x, y, new Color(80, 200, 255)); }
    public static void clyde(Graphics2D g2, int x, int y) { ghostBody(g2, x, y, new Color(255, 170, 60)); }

    public static void trap(Graphics2D g2, int x, int y) {
        ghostBody(g2, x, y, new Color(150, 60, 200));
        g2.setColor(Color.BLACK);
        g2.fillOval(x + S / 2 - 4, y + 2, 7, 7);
        g2.setColor(new Color(255, 180, 60));
        g2.fillOval(x + S / 2 + 2, y, 3, 3);
    }
    public static void lime(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(180, 255, 40, 60));
        g2.fillOval(x - 6, y - 6, S + 12, S + 12);
        ghostBody(g2, x, y, new Color(200, 240, 60));
        g2.setColor(new Color(255, 255, 100));
        g2.drawLine(x + S / 2, y + 2, x + S / 2 - 3, y - 4);
        g2.drawLine(x + S / 2, y + 2, x + S / 2 + 3, y - 4);
    }
    public static void mirror(Graphics2D g2, int x, int y) {
        ghostBody(g2, x, y, new Color(200, 220, 240));
        g2.setColor(new Color(255, 255, 255, 120));
        g2.fillRect(x + 4, y + 6, 4, S - 14);
    }
    public static void stalker(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(180, 20, 20, 80));
        g2.fillOval(x - 4, y - 4, S + 8, S + 8);
        ghostBody(g2, x, y, new Color(140, 20, 30));
        g2.setColor(new Color(255, 50, 50));
        g2.fillOval(x + 11, y + 15, 4, 6);
        g2.fillOval(x + S - 14, y + 15, 4, 6);
    }
    public static void boss(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(180, 60, 220, 100));
        g2.fillOval(x - 5, y - 5, S + 10, S + 10);
        ghostBody(g2, x, y, new Color(200, 80, 220));
        g2.setColor(new Color(255, 100, 240));
        g2.setFont(new Font("Arial", Font.BOLD, 9));
        g2.drawString("BOSS", x + 6, y - 2);
    }

    private static void pacmanShape(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(255, 230, 70));
        g2.fillArc(x, y, S, S, 30, 300);
        g2.setColor(Color.BLACK);
        g2.fillOval(x + S * 3 / 5, y + S / 4, 4, 4);
    }

    public static void teleport(Graphics2D g2, int x, int y) {
        pacmanShape(g2, x, y);
        g2.setColor(new Color(120, 220, 255));
        for (int i = 0; i < 3; i++) g2.fillOval(x + S + 2 + i * 6, y + S / 2 - 2, 4, 4);
    }
    public static void dash(Graphics2D g2, int x, int y) {
        pacmanShape(g2, x, y);
        g2.setColor(Color.WHITE);
        g2.fillRect(x - 12, y + S / 2 - 1, 10, 2);
        g2.fillRect(x - 6, y + S / 2 - 5, 4, 10);
    }
    public static void cherry(Graphics2D g2, int x, int y) {
        // Game ve cherry hong = vien hong + sprite cherry.png nho ben trong.
        // Trong info icon: ve hinh tron hong outer + chấm sáng + cherry mini bên trong
        // Vong tron hong viền
        g2.setColor(new Color(255, 105, 180));
        g2.fillOval(x + 2, y + 2, S - 4, S - 4);
        // Lop trong sang hon
        g2.setColor(new Color(255, 180, 220));
        g2.fillOval(x + 6, y + 6, S - 12, S - 12);
        // Highlight tren cung
        g2.setColor(new Color(255, 230, 240));
        g2.fillOval(x + 10, y + 9, 8, 5);
        // Cherry mini (2 quả đỏ + cuống xanh)
        g2.setColor(new Color(200, 30, 50));
        g2.fillOval(x + 12, y + 22, 6, 6);
        g2.fillOval(x + 21, y + 22, 6, 6);
        g2.setColor(new Color(60, 130, 60));
        g2.fillRect(x + 18, y + 16, 2, 7);
    }
    public static void pellet(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(255, 220, 80));
        g2.fillOval(x + 8, y + 8, S - 16, S - 16);
        g2.setColor(new Color(255, 255, 200));
        g2.fillOval(x + 12, y + 12, 6, 6);
    }
}
