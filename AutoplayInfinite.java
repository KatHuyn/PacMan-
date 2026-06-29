// Test pacman bat tu (lives=999) de xem co pass duoc level khong
import java.awt.event.KeyEvent;

public class AutoplayInfinite {
    public static void main(String[] args) throws Exception {
        SoundFx.setEnabled(false);
        PacMan g = new PacMan();
        g.gameLoop.stop();
        g.menuSelected = 0;
        g.gameState = PacMan.STATE_MENU;
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, (char) 0));
        g.gameLoop.stop();
        g.lives = 999;
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_L, (char) 0));

        int prevLevel = g.level;
        int prevFoods = g.foods.size() + g.powerPellets.size();
        for (int i = 0; i < 30_000; i++) {
            g.lives = 999; // keep alive forever
            g.move();
            int curFoods = g.foods.size() + g.powerPellets.size();
            if (g.level != prevLevel) {
                System.out.printf("[tick %d] LEVEL UP: %d -> %d, score=%d, mapIndex=%d%n",
                        i, prevLevel, g.level, g.score, g.currentMapIndex);
                prevLevel = g.level;
            }
            if (curFoods != prevFoods && curFoods % 20 == 0) {
                System.out.printf("[tick %d] foods remain: %d, score=%d, lvl=%d%n",
                        i, curFoods, g.score, g.level);
            }
            prevFoods = curFoods;
            if (g.gameState == PacMan.STATE_GAME_OVER) {
                System.out.println("[tick " + i + "] GAME OVER unexpected!");
                break;
            }
        }
        System.out.println("\n=== FINAL ===");
        System.out.println("level=" + g.level + " score=" + g.score
                + " foodsRemain=" + g.foods.size() + " pellets=" + g.powerPellets.size()
                + " lives=" + g.lives);
        System.exit(0);
    }
}
