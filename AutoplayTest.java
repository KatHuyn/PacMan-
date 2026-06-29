// Bot autoplay self-test: bat autoplay, chay 10k tick, theo doi crash + behavior.
import java.awt.event.KeyEvent;

public class AutoplayTest {
    public static void main(String[] args) throws Exception {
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
        // Bat autoplay
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_L, (char) 0));

        int ticks = 10_000;
        int restarts = 0;
        int peakScore = 0;
        int peakLevel = 1;
        int teleports = 0, dashes = 0;
        int prevTpCd = 0, prevDashCd = 0;
        int crashes = 0;

        for (int i = 0; i < ticks; i++) {
            if (g.gameState == PacMan.STATE_GAME_OVER) {
                peakScore = Math.max(peakScore, g.score);
                peakLevel = Math.max(peakLevel, g.level);
                g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, (char) 0));
                g.gameLoop.stop();
                g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_L, (char) 0));
                restarts++;
                continue;
            }
            try {
                g.move();
            } catch (Throwable t) {
                crashes++;
                System.out.println("[diff=" + diff + " tick=" + i + "] CRASH: " + t);
                t.printStackTrace();
                if (crashes > 3) break;
                continue;
            }
            // Detect skill usage
            if (g.teleportCooldownTicks > prevTpCd) teleports++;
            if (g.dashCooldownTicks > prevDashCd) dashes++;
            prevTpCd = g.teleportCooldownTicks;
            prevDashCd = g.dashCooldownTicks;

            peakScore = Math.max(peakScore, g.score);
            peakLevel = Math.max(peakLevel, g.level);

            // Sanity bounds
            if (g.pacman.x < 0 || g.pacman.x > 19 * 32) {
                System.out.println("[diff=" + diff + " tick=" + i + "] OOB pacman.x=" + g.pacman.x);
                break;
            }
            if (g.lives < 0) {
                System.out.println("[diff=" + diff + " tick=" + i + "] lives went negative");
                break;
            }
        }

        String name = diff == 0 ? "Easy" : diff == 1 ? "Normal" : "Hard";
        System.out.printf("[%s] %d tick: peakScore=%d, peakLevel=%d, restarts=%d, "
                + "teleports=%d, dashes=%d, crashes=%d%n",
                name, ticks, peakScore, peakLevel, restarts, teleports, dashes, crashes);

        // Achievements achieved
        int aCount = g.achievements.unlockedCount();
        System.out.println("       achievements: " + aCount + "/" + g.achievements.totalCount());
    }
}
