// Stress test: chay nhieu game phien thuc te, fire timer, check khong crash.
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Random;

public class StressTest {
    static int W = 19 * 32, H = 21 * 32;
    static int issues = 0;
    static int passed = 0;
    static Random rnd = new Random(42); // deterministic

    public static void main(String[] args) throws Exception {
        SoundFx.setEnabled(false);

        System.out.println("=== Phase 1: Logic playthrough (deterministic, sync) ===");
        runLogicPlaythrough();

        System.out.println("\n=== Phase 2: Long simulation (5000 ticks, real input) ===");
        runLongSimulation();

        System.out.println("\n=== Phase 3: All-states render (paint every state with crowded entities) ===");
        runRenderStress();

        System.out.println("\n=== Phase 4: Save/load roundtrip ===");
        runPersistenceTest();

        System.out.println("\n==================================================");
        System.out.printf("Result: %d checks passed, %d issues%n", passed, issues);
        System.exit(issues == 0 ? 0 : 1);
    }

    // ---- Phase 1: simulated playthrough ----
    static void runLogicPlaythrough() {
        PacMan g = newGame();
        startGame(g, 1);
        check("Game starts on level 1 map 0", g.level == 1 && g.currentMapIndex == 0);
        check("Has 5 ghosts initially", g.ghosts.size() == 5);
        check("Has 4 power pellets", g.powerPellets.size() == 4);

        // Eat food for 200 ticks moving back and forth
        for (int i = 0; i < 200; i++) {
            char dir = "RDLU".charAt(i / 50 % 4);
            g.pacman.updateDirection(dir);
            g.move();
        }
        check("Score increased after eating food", g.score > 0);

        // Trigger frightened with combo
        for (PacMan.Block gh : g.ghosts) { gh.inHouse = false; gh.respawnTicks = 0; }
        // Park pacman in the open horizontal corridor (row 9, leftmost)
        g.pacman.x = 1 * 32; g.pacman.y = 9 * 32;
        g.foods.removeIf(b -> Math.abs(b.x - g.pacman.x) < 32 && Math.abs(b.y - g.pacman.y) < 32);
        g.powerPellets.removeIf(b -> Math.abs(b.x - g.pacman.x) < 32 && Math.abs(b.y - g.pacman.y) < 32);
        g.frightenedTicksLeft = 200;
        g.eatGhostCombo = 0;
        g.ghostsEatenThisFrightened = 0;
        int s = g.score;
        char[] gt = { 'r', 'p', 'b', 'o' };
        int[] expected = { 200, 400, 800, 1600 };
        for (int i = 0; i < 4; i++) {
            PacMan.Block gh = findGhost(g, gt[i]);
            if (gh == null) continue;
            gh.x = g.pacman.x; gh.y = g.pacman.y; gh.eaten = false;
            int before = g.score;
            g.move();
            check("Combo " + (i + 1) + " score = +" + expected[i],
                    g.score - before == expected[i]);
        }
        check("GHOST_FEAST achievement unlocked",
                g.achievements.isUnlocked(Achievements.ID_GHOST_FEAST));

        // Map rotation
        for (int lvl = 1; lvl <= 6; lvl++) {
            g.level = lvl;
            g.loadMap();
            int expectedMap = (lvl - 1) % 3;
            check("Level " + lvl + " uses map " + expectedMap, g.currentMapIndex == expectedMap);
        }

        // Boss
        g.level = 5;
        g.loadMap();
        long bosses = 0;
        for (PacMan.Block gh : g.ghosts) if (gh.isBoss) bosses++;
        check("Level 5 spawns 1 boss", bosses == 1);
        g.level = 10;
        g.loadMap();
        bosses = 0;
        for (PacMan.Block gh : g.ghosts) if (gh.isBoss) bosses++;
        check("Level 10 spawns 1 boss", bosses == 1);
    }

    // ---- Phase 2: long simulation with random inputs ----
    static void runLongSimulation() {
        for (int seed = 0; seed < 3; seed++) {
            PacMan g = newGame();
            startGame(g, seed); // each difficulty
            int restarts = 0;
            for (int i = 0; i < 5000; i++) {
                if (g.gameState == PacMan.STATE_GAME_OVER) {
                    key(g, KeyEvent.VK_ENTER);
                    g.gameLoop.stop();
                    restarts++;
                    if (restarts > 5) break; // avoid infinite restart loop
                    continue;
                }
                if (i % 7 == 0) {
                    char[] dirs = {'U', 'D', 'L', 'R'};
                    g.pacman.updateDirection(dirs[rnd.nextInt(4)]);
                }
                if (i % 200 == 0) key(g, KeyEvent.VK_T); // teleport
                if (i % 173 == 0) {
                    key(g, KeyEvent.VK_RIGHT);
                    key(g, KeyEvent.VK_RIGHT);
                }
                try {
                    g.move();
                } catch (Throwable t) {
                    fail("Simulation crashed at tick " + i + " diff " + seed + ": " + t);
                    return;
                }
                // sanity bounds (allow tunnel transit ~ 1 tile beyond)
                if (g.pacman.x < -32 || g.pacman.x > W + 32) {
                    fail("Pacman x out of bounds: " + g.pacman.x);
                    return;
                }
                if (g.lives < 0) {
                    fail("Lives went negative: " + g.lives);
                    return;
                }
            }
            check("Difficulty " + seed + " survived 5000 ticks (restarts=" + restarts + ")", true);
        }
    }

    // ---- Phase 3: render every state with crowded entities ----
    static void runRenderStress() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gr = img.createGraphics();
        try {
            // MENU
            PacMan g1 = newGame();
            g1.gameState = PacMan.STATE_MENU;
            g1.paintComponent(gr);

            // PLAYING with all HUD active
            PacMan g2 = newGame();
            startGame(g2, 1);
            g2.frightenedTicksLeft = 50;
            g2.invisibleTicksLeft = 80;
            g2.dashCooldownTicks = 60;
            g2.teleportCooldownTicks = 120;
            g2.bombs.add(g2.new Block(null, 100, 100, 12, 12));
            // pop a level transition
            g2.levelTransitionTicks = 30;
            // achievement toast
            g2.achievements.unlock("test_toast", "Toast Test", "Render with toast");
            g2.paintComponent(gr);

            // PAUSED
            g2.gameState = PacMan.STATE_PAUSED;
            g2.paintComponent(gr);
            g2.gameState = PacMan.STATE_PLAYING;

            // GAME_OVER
            g2.gameState = PacMan.STATE_GAME_OVER;
            g2.paintComponent(gr);

            // Boss level
            PacMan g3 = newGame();
            startGame(g3, 1);
            g3.level = 5;
            g3.loadMap();
            g3.paintComponent(gr);

            check("All rendering states paint without error", true);
        } catch (Throwable t) {
            fail("Render crashed: " + t);
        } finally {
            gr.dispose();
        }
    }

    // ---- Phase 4: persistence ----
    static void runPersistenceTest() {
        java.io.File hsFile = new java.io.File(PacMan.HIGH_SCORE_FILE);
        java.io.File acFile = new java.io.File(System.getProperty("user.home")
                + java.io.File.separator + ".pacman-java-achievements.txt");
        java.io.File stFile = new java.io.File(System.getProperty("user.home")
                + java.io.File.separator + ".pacman-java-settings.txt");
        hsFile.delete(); acFile.delete(); stFile.delete();

        PacMan g = newGame();
        g.gameState = PacMan.STATE_MENU;
        g.menuSelected = 2;
        key(g, KeyEvent.VK_ENTER);
        g.gameLoop.stop();

        check("Settings file created", stFile.exists());

        // Reload simulates app restart
        PacMan g2 = newGame();
        check("Difficulty restored to Hard (2)", g2.difficulty == 2);
        SoundFx.setEnabled(false);

        // Trigger high score
        g2.score = 12345;
        g2.lives = 1;
        for (PacMan.Block gh : g2.ghosts) { gh.inHouse = false; gh.respawnTicks = 0; }
        startGame(g2, 0); // restart on Easy
        g2.gameLoop.stop();
        // Manually save
        g2.score = 12345;
        try {
            java.lang.reflect.Method m = g2.getClass().getDeclaredMethod("maybeUpdateHighScore");
            m.setAccessible(true);
            m.invoke(g2);
        } catch (Exception ex) {
            fail("Reflection saveHighScore failed: " + ex);
        }
        check("highscore file created", hsFile.exists());

        // Cleanup test artifacts so next run is clean
        hsFile.delete();
    }

    // ---- helpers ----
    static PacMan newGame() {
        PacMan g = new PacMan();
        g.gameLoop.stop();
        return g;
    }

    static void startGame(PacMan g, int diff) {
        g.menuSelected = diff;
        g.gameState = PacMan.STATE_MENU;
        key(g, KeyEvent.VK_ENTER);
        g.gameLoop.stop();
    }

    static void key(PacMan g, int code) {
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0L, 0, code, (char) 0));
    }

    static PacMan.Block findGhost(PacMan g, char type) {
        for (PacMan.Block gh : g.ghosts) if (gh.ghostType == type) return gh;
        return null;
    }

    static void check(String name, boolean cond) {
        if (cond) {
            passed++;
            System.out.println("  [PASS] " + name);
        } else {
            issues++;
            System.out.println("  [FAIL] " + name);
        }
    }

    static void fail(String msg) {
        issues++;
        System.out.println("  [FAIL] " + msg);
    }
}
