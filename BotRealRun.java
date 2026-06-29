// Test bot voi lives binh thuong (khong infinite) de xem co qua duoc man 1
import java.awt.event.KeyEvent;

public class BotRealRun {
    public static void main(String[] a) throws Exception {
        SoundFx.setEnabled(false);
        for (int diff = 0; diff < 3; diff++) {
            run(diff);
        }
        System.exit(0);
    }

    static void run(int diff) throws Exception {
        PacMan g = new PacMan();
        g.gameLoop.stop();
        g.menuSelected = diff;
        g.gameState = PacMan.STATE_MENU;
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, (char) 0));
        g.gameLoop.stop();
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_L, (char) 0));

        String name = diff == 0 ? "Easy" : diff == 1 ? "Normal" : "Hard";
        int prevLives = g.lives;
        int prevLevel = g.level;
        int deathTicks[] = new int[g.lives];
        int deathIdx = 0;

        int totalGames = 0;
        int totalDeaths = 0;
        int peakLevel = 1;

        for (int t = 0; t < 30_000; t++) {
            if (g.gameState == PacMan.STATE_GAME_OVER) {
                totalGames++;
                System.out.printf("  [%s game#%d] GAME OVER tick=%d level=%d score=%d%n",
                        name, totalGames, t, g.level, g.score);
                if (totalGames >= 3) break;
                g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, (char) 0));
                g.gameLoop.stop();
                // autoplay flag preserved through restart - don't toggle again
                prevLives = g.lives;
                prevLevel = 1;
                continue;
            }
            g.move();
            if (g.lives < prevLives) {
                totalDeaths++;
                System.out.printf("  [%s] DEATH at tick=%d level=%d lives=%d->%d score=%d food=%d%n",
                        name, t, g.level, prevLives, g.lives, g.score,
                        g.foods.size() + g.powerPellets.size());
                prevLives = g.lives;
            }
            if (g.level > prevLevel) {
                System.out.printf("  [%s] LEVEL %d -> %d at tick=%d score=%d%n",
                        name, prevLevel, g.level, t, g.score);
                prevLevel = g.level;
            }
            peakLevel = Math.max(peakLevel, g.level);
        }
        System.out.printf("[%s] peakLevel=%d totalDeaths=%d totalGames=%d%n%n",
                name, peakLevel, totalDeaths, totalGames);
    }
}
