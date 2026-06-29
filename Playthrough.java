// Tu choi game de tim bug logic / UI inconsistency.
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class Playthrough {
    static int W = 19 * 32, H = 21 * 32;
    static List<String> issues = new ArrayList<>();

    static void startGame(PacMan g, int difficulty) {
        g.menuSelected = difficulty;
        key(g, KeyEvent.VK_ENTER);
        g.gameLoop.stop(); // stop timer restarted by startNewGame
    }

    public static void main(String[] args) throws Exception {
        SoundFx.setEnabled(false);

        PacMan g = new PacMan();
        g.gameLoop.stop();

        // 1. MENU render
        renderSafe(g, "MENU");

        // 2. Menu navigation wrap
        g.menuSelected = 0;
        key(g, KeyEvent.VK_UP);
        if (g.menuSelected != 2) issues.add("Menu UP from 0 should wrap to 2, got " + g.menuSelected);
        key(g, KeyEvent.VK_DOWN);
        if (g.menuSelected != 0) issues.add("Menu DOWN from 2 should wrap to 0, got " + g.menuSelected);

        // 3. Start game NORMAL
        startGame(g, 1);
        if (g.gameState != PacMan.STATE_PLAYING) issues.add("ENTER from menu should go PLAYING");
        if (g.lives != 3) issues.add("Normal lives should be 3, got " + g.lives);
        if (g.currentMapIndex != 0) issues.add("Level 1 should use map 0, got " + g.currentMapIndex);
        if (g.ghosts.size() != 5) issues.add("Should have 5 ghosts, got " + g.ghosts.size());
        renderSafe(g, "PLAYING (level 1)");

        // 4. Eat some food
        g.pacman.updateDirection('R');
        for (int i = 0; i < 30; i++) g.move();
        if (g.score == 0) issues.add("Should have eaten food after 30 ticks moving R");

        // 5. Teleport
        int beforeX = g.pacman.x;
        g.teleportCooldownTicks = 0;
        key(g, KeyEvent.VK_T);
        if (g.pacman.x == beforeX) issues.add("Teleport did not move pacman");
        if (g.teleportCooldownTicks != 200) issues.add("Teleport cooldown should be 200, got " + g.teleportCooldownTicks);

        // 6. Try teleport again -> should be blocked
        int blockedX = g.pacman.x;
        key(g, KeyEvent.VK_T);
        if (g.pacman.x != blockedX) issues.add("Teleport should be blocked during cooldown");

        // 7. Combo eating ghosts (clear food/pellet around pacman first)
        for (PacMan.Block gh : g.ghosts) { gh.inHouse = false; gh.respawnTicks = 0; }
        // Move pacman to empty corridor and clear nearby food/pellets
        g.pacman.x = 1 * 32; g.pacman.y = 9 * 32;
        g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        g.foods.removeIf(b -> Math.abs(b.x - g.pacman.x) < 32 && Math.abs(b.y - g.pacman.y) < 32);
        g.powerPellets.removeIf(b -> Math.abs(b.x - g.pacman.x) < 32 && Math.abs(b.y - g.pacman.y) < 32);
        g.frightenedTicksLeft = 200;
        g.eatGhostCombo = 0;
        g.ghostsEatenThisFrightened = 0;
        int[] expected = { 200, 400, 800, 1600 };
        char[] types = { 'r', 'p', 'b', 'o' };
        for (int i = 0; i < 4; i++) {
            PacMan.Block gh = findGhost(g, types[i]);
            if (gh == null) continue;
            gh.x = g.pacman.x; gh.y = g.pacman.y; gh.eaten = false;
            int before = g.score;
            g.move();
            int diff = g.score - before;
            if (diff != expected[i]) {
                issues.add("Combo " + (i+1) + ": expected +" + expected[i] + ", got +" + diff);
            }
        }
        if (!g.achievements.isUnlocked(Achievements.ID_GHOST_FEAST)) {
            issues.add("Achievement GHOST_FEAST should unlock after eating 4 ghosts");
        }

        // 8. Special fruit invisibility
        g.specialFruit = g.new Block(null, g.pacman.x, g.pacman.y, 20, 20);
        g.move();
        if (g.invisibleTicksLeft <= 0) issues.add("Special fruit should grant invisibility");

        // 9. Invisibility immunity
        PacMan.Block r = findGhost(g, 'r');
        r.x = g.pacman.x; r.y = g.pacman.y; r.eaten = false; r.respawnTicks = 0;
        int livesB = g.lives;
        g.move();
        if (g.lives != livesB) issues.add("Invisible pacman should NOT lose life on ghost hit");

        // 10. Dash double-tap
        g.invisibleTicksLeft = 0;
        g.frightenedTicksLeft = 0;
        g.ghosts.clear();
        g.pacman.x = 32; g.pacman.y = 96;
        g.pacman.updateDirection('R');
        g.dashCooldownTicks = 0;
        key(g, KeyEvent.VK_RIGHT);
        int beforeDash = g.pacman.x;
        key(g, KeyEvent.VK_RIGHT);
        if (g.pacman.x - beforeDash < 32) {
            issues.add("Dash should advance >= 32px, got " + (g.pacman.x - beforeDash));
        }
        if (g.dashCooldownTicks != 100) issues.add("Dash cooldown should be 100, got " + g.dashCooldownTicks);

        // 11. Pause toggle
        key(g, KeyEvent.VK_P);
        if (g.gameState != PacMan.STATE_PAUSED) issues.add("P should pause");
        renderSafe(g, "PAUSED");
        key(g, KeyEvent.VK_P);
        if (g.gameState != PacMan.STATE_PLAYING) issues.add("P should unpause");

        // 12. Level rotation 1 -> 2 -> 3 -> 4 (= 0)
        g.foods.clear();
        g.powerPellets.clear();
        g.move();
        if (g.level != 2) issues.add("Level should be 2 after clear, got " + g.level);
        if (g.currentMapIndex != 1) issues.add("Level 2 should use map 1, got " + g.currentMapIndex);
        renderSafe(g, "PLAYING (level 2 - map 1)");

        g.foods.clear();
        g.powerPellets.clear();
        g.move();
        if (g.currentMapIndex != 2) issues.add("Level 3 should use map 2, got " + g.currentMapIndex);
        renderSafe(g, "PLAYING (level 3 - map 2)");

        g.foods.clear();
        g.powerPellets.clear();
        g.move();
        if (g.currentMapIndex != 0) issues.add("Level 4 should wrap to map 0, got " + g.currentMapIndex);

        // 13. Force level 5 -> boss
        g.level = 5;
        g.loadMap();
        long bosses = 0;
        for (PacMan.Block gh : g.ghosts) if (gh.isBoss) bosses++;
        if (bosses != 1) issues.add("Level 5 should spawn 1 boss, got " + bosses);
        renderSafe(g, "PLAYING (level 5 - boss)");

        // 14. Game over -> high score saved
        g.lives = 1;
        g.invisibleTicksLeft = 0;
        g.frightenedTicksLeft = 0;
        for (PacMan.Block gh : g.ghosts) { gh.inHouse = false; gh.respawnTicks = 0; }
        g.score = Math.max(g.score, g.highScore + 100);
        for (PacMan.Block gh : g.ghosts) {
            if (!gh.isBoss) {
                gh.x = g.pacman.x; gh.y = g.pacman.y; gh.eaten = false;
                break;
            }
        }
        g.move();
        if (g.gameState != PacMan.STATE_GAME_OVER) issues.add("Should be GAME_OVER after fatal hit");
        renderSafe(g, "GAME_OVER");

        // 15. Difficulty Hard scatter ticks
        PacMan h = new PacMan();
        h.gameLoop.stop();
        startGame(h, 2);
        if (h.aiModeTicksLeft != 60) issues.add("Hard scatter should be 60, got " + h.aiModeTicksLeft);
        if (h.lives != 2) issues.add("Hard lives should be 2, got " + h.lives);

        // ===== Report =====
        if (issues.isEmpty()) {
            System.out.println("\n[OK] No issues found across the simulated playthrough.");
        } else {
            System.out.println("\n[ISSUES FOUND]");
            for (String s : issues) System.out.println("  - " + s);
        }
        System.exit(0);
    }

    static void renderSafe(PacMan g, String label) {
        try {
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gr = img.createGraphics();
            g.paintComponent(gr);
            gr.dispose();
        } catch (Throwable t) {
            issues.add("Render threw at state " + label + ": " + t);
        }
    }

    static void key(PacMan g, int code) {
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0L, 0, code, (char) 0));
    }

    static PacMan.Block findGhost(PacMan g, char type) {
        for (PacMan.Block gh : g.ghosts) if (gh.ghostType == type) return gh;
        return null;
    }
}
