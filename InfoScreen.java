import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** Man huong dan voi icon visual + mo ta tieng Viet co dau. */
public final class InfoScreen {
    private InfoScreen() {}

    public static int totalPages() { return 4; }

    public static void draw(Graphics2D g2, int W, int H, int page, int total) {
        // Background
        g2.setColor(new Color(15, 25, 45));
        g2.fillRect(0, 0, W, H);

        // Title
        g2.setColor(new Color(255, 235, 80));
        g2.setFont(new Font("Arial", Font.BOLD, 28));
        String t = "H\u01AF\u1EDANG D\u1EAAN";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(t, (W - fm.stringWidth(t)) / 2, 48);

        // Page title
        g2.setColor(new Color(180, 220, 255));
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        String pi = "[" + (page + 1) + "/" + total + "] " + InfoContent.PAGE_TITLES[page];
        fm = g2.getFontMetrics();
        g2.drawString(pi, (W - fm.stringWidth(pi)) / 2, 72);

        switch (page) {
            case 0: drawGhosts(g2, InfoContent.GHOSTS_BASIC); break;
            case 1: drawGhosts(g2, InfoContent.GHOSTS_SPECIAL); break;
            case 2: drawSkills(g2); break;
            case 3: drawBuffs(g2); break;
        }

        // Footer
        g2.setColor(new Color(180, 220, 255));
        g2.setFont(new Font("Arial", Font.PLAIN, 12));
        String foot = "M\u0168I T\u00CAN: chuy\u1EC3n trang   |   ESC/ENTER: v\u1EC1 menu";
        fm = g2.getFontMetrics();
        g2.drawString(foot, (W - fm.stringWidth(foot)) / 2, H - 14);
    }

    static void drawGhosts(Graphics2D g2, String[][] data) {
        int y = 95;
        for (String[] row : data) {
            InfoIcons.drawByKey(g2, row[0], 22, y);
            g2.setColor(new Color(255, 235, 80));
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString(row[1] + " - " + row[2], 78, y + 14);
            g2.setColor(new Color(220, 220, 240));
            g2.setFont(new Font("Arial", Font.PLAIN, 11));
            g2.drawString(row[3], 78, y + 30);
            if (row.length > 4 && row[4] != null) {
                g2.drawString(row[4], 78, y + 44);
            }
            y += 65;
        }
    }

    static void drawSkills(Graphics2D g2) {
        int y = 105;
        for (String[] row : InfoContent.SKILLS) {
            InfoIcons.drawByKey(g2, row[0], 22, y);
            g2.setColor(new Color(255, 235, 80));
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString(row[1], 78, y + 14);
            g2.setColor(new Color(220, 220, 240));
            g2.setFont(new Font("Arial", Font.PLAIN, 11));
            g2.drawString(row[2], 78, y + 30);
            if (row.length > 3 && row[3] != null) g2.drawString(row[3], 78, y + 44);
            y += 75;
        }
    }

    static void drawBuffs(Graphics2D g2) {
        int y = 100;
        Color[] cols = {
            new Color(120, 220, 120),
            new Color(255, 200, 80),
            new Color(255, 100, 100),
            new Color(120, 220, 255)
        };
        for (int i = 0; i < InfoContent.BUFFS.length; i++) {
            String[][] section = InfoContent.BUFFS[i];
            g2.setColor(cols[i]);
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString(section[0][0], 22, y);
            y += 18;
            for (int k = 1; k < section.length; k++) {
                g2.setColor(new Color(220, 220, 240));
                g2.setFont(new Font("Arial", Font.PLAIN, 11));
                g2.drawString(section[k][0], 32, y);
                y += 14;
            }
            y += 6;
        }
    }
}
