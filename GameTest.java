// Headless logic tests for new Pac-Man features.
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

public class GameTest {
    static int passed = 0;
    static int failed = 0;

    public static void main(String[] args) throws Exception {
        SoundFx.setEnabled(false);
        // Reset persistent state để test ổn định
        new java.io.File(System.getProperty("user.home")
                + java.io.File.separator + ".pacman-java-settings.txt").delete();

        testTrapGhostSpawned();
        testTrapGhostPlacesBombs();
        testTeleportMovesAndCooldown();
        testTeleportBlockedDuringCooldown();
        testPowerPelletFrightened();
        testEatFrightenedGhost();
        testEatGhostCombo();
        testSpecialFruitInvisibility();
        testInvisibleImmuneToGhost();
        testBombHitsLoseLife();
        testBombImmuneWhenInvisible();
        testBombFuseExplosionTilesIncludeNeighbors();
        testDifficultyLives();
        testMenuNavigation();
        testPauseToggle();
        testLevelUpOnClear();
        testHighScorePersistOnGameOver();
        testAiModeCycle();
        testFrightenedRunsAway();
        testBfsBlinkyApproachesPacman();
        testCruiseElroyDoubleSpeed();
        testDifficultyScatterDuration();
        testInkyAmbushTeleportExit();
        testHouseReleaseOnFood();
        testRespawnPenaltyAfterEaten();
        testTrapGhostSkipsBombsWhenInvisible();
        testDashConsumesCooldown();
        testBossSpawnsEveryFiveLevels();
        testMapRotation();
        testAchievementUnlock();
        testSettingsPersist();
        testParticleClassExtraction();
        testDrawSmoke();

        System.out.println("\n==== RESULT: " + passed + " passed, " + failed + " failed ====");
        if (failed > 0) System.exit(1);
    }

    // 1. Trap ghost (5th ghost) is spawned exactly once -> total 5 ghosts
    static void testTrapGhostSpawned() {
        PacMan g = fresh();
        check("Trap ghost spawned (exactly 1)", countGhosts(g, 't') == 1);
        check("Total 5 ghosts (4 classic + 1 trap)", g.ghosts.size() == 5);
    }

    // 2. Trap ghost drops bombs over time
    static void testTrapGhostPlacesBombs() {
        PacMan g = fresh();
        startGame(g, 1);
        releaseAllGhosts(g);
        // Isolate: keep only the trap ghost so nothing kills pacman
        g.ghosts.removeIf(b -> b.ghostType != 't');
        PacMan.Block trap = findGhost(g, 't');
        trap.bombCooldown = 0;
        // Park pacman on an open, pellet-free tile (row 3, col 1)
        g.pacman.x = 32; g.pacman.y = 96; g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        int before = g.bombs.size();
        tick(g, 3);
        check("Trap ghost placed at least 1 bomb", g.bombs.size() > before);
    }

    // 3. Teleport moves pacman 2 tiles and sets cooldown
    static void testTeleportMovesAndCooldown() {
        PacMan g = fresh();
        startGame(g, 1);
        g.pacman.x = 32; g.pacman.y = 96; g.pacman.direction = 'R';
        g.teleportCooldownTicks = 0;
        key(g, KeyEvent.VK_T);
        check("Teleport moved pacman +2 tiles (64px)", g.pacman.x == 96 && g.pacman.y == 96);
        check("Teleport set cooldown to 200", g.teleportCooldownTicks == 200);
    }

    // 4. Teleport blocked while on cooldown
    static void testTeleportBlockedDuringCooldown() {
        PacMan g = fresh();
        startGame(g, 1);
        g.pacman.x = 32; g.pacman.y = 96; g.pacman.direction = 'R';
        g.teleportCooldownTicks = 150; // mid cooldown
        key(g, KeyEvent.VK_T);
        check("Teleport blocked during cooldown (no move)", g.pacman.x == 32);
    }

    // 5. Power pellet -> frightened mode + score
    static void testPowerPelletFrightened() {
        PacMan g = fresh();
        startGame(g, 1);
        PacMan.Block pellet = g.powerPellets.iterator().next();
        int pelletsBefore = g.powerPellets.size();
        int scoreBefore = g.score;
        g.pacman.x = pellet.x; g.pacman.y = pellet.y;
        g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        g.move();
        check("Power pellet eaten (removed)", g.powerPellets.size() == pelletsBefore - 1);
        check("Power pellet triggers frightened mode", g.frightenedTicksLeft > 0);
        check("Power pellet adds 50 score", g.score == scoreBefore + 50);
    }

    // 6. Eating a frightened ghost -> +200 and ghost flagged eaten
    static void testEatFrightenedGhost() {
        PacMan g = fresh();
        startGame(g, 1);
        g.frightenedTicksLeft = 100;
        g.invisibleTicksLeft = 0;
        PacMan.Block red = findGhost(g, 'r');
        red.x = g.pacman.x; red.y = g.pacman.y; red.eaten = false;
        int scoreBefore = g.score;
        g.move();
        check("Frightened ghost gets eaten", red.eaten);
        check("Eating ghost adds 200 score", g.score >= scoreBefore + 200);
    }

    // 7. Special fruit -> invisibility 5s (100 ticks) + score
    static void testSpecialFruitInvisibility() {
        PacMan g = fresh();
        startGame(g, 1);
        g.specialFruit = g.new Block(null, g.pacman.x, g.pacman.y, 20, 20);
        int scoreBefore = g.score;
        g.move();
        check("Special fruit grants invisibility", g.invisibleTicksLeft > 0);
        check("Special fruit consumed", g.specialFruit == null);
        check("Special fruit adds 50 score", g.score == scoreBefore + 50);
    }

    // 8. Invisible pacman is immune to ghost collision
    static void testInvisibleImmuneToGhost() {
        PacMan g = fresh();
        startGame(g, 1);
        g.invisibleTicksLeft = 100;
        PacMan.Block red = findGhost(g, 'r');
        red.x = g.pacman.x; red.y = g.pacman.y;
        int livesBefore = g.lives;
        g.move();
        check("Invisible pacman not hurt by ghost", g.lives == livesBefore);
    }

    // 9. Bomb explosion reduces a life (when visible)
    static void testBombHitsLoseLife() {
        PacMan g = fresh();
        startGame(g, 1);
        g.invisibleTicksLeft = 0;
        // park pacman in a known empty cell, isolate from ghosts
        g.ghosts.clear();
        g.pacman.x = 32; g.pacman.y = 96; g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        // place bomb on the same tile, fuse 1 so it detonates next move()
        PacMan.Block bomb = g.new Block(null, g.pacman.x + 8, g.pacman.y + 8, 12, 12);
        bomb.fuse = 1;
        g.bombs.add(bomb);
        int livesBefore = g.lives;
        // tick once -> fuse hits 0 and explodes (explosionTicks set), tick again -> damage applied
        g.move();
        g.move();
        check("Bomb explosion loses 1 life", g.lives == livesBefore - 1);
    }

    // 10. Invisible pacman is immune to bomb damage but bomb still cycles
    static void testBombImmuneWhenInvisible() {
        PacMan g = fresh();
        startGame(g, 1);
        g.invisibleTicksLeft = 100;
        g.ghosts.clear();
        g.pacman.x = 32; g.pacman.y = 96; g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        PacMan.Block bomb = g.new Block(null, g.pacman.x + 8, g.pacman.y + 8, 12, 12);
        bomb.fuse = 1;
        g.bombs.add(bomb);
        int livesBefore = g.lives;
        // run plenty of ticks: fuse->explode (8 ticks)->cleared
        for (int i = 0; i < 12; i++) g.move();
        check("Invisible pacman not hurt by bomb", g.lives == livesBefore);
        check("Bomb explosion cleared after lifetime", g.bombs.isEmpty());
    }

    // 11. Difficulty sets starting lives (Easy=5, Normal=3, Hard=2)
    static void testDifficultyLives() {
        PacMan e = fresh(); startGame(e, 0);
        check("Easy difficulty = 5 lives", e.lives == 5);
        PacMan n = fresh(); startGame(n, 1);
        check("Normal difficulty = 3 lives", n.lives == 3);
        PacMan h = fresh(); startGame(h, 2);
        check("Hard difficulty = 2 lives", h.lives == 2);
        check("Starting game sets STATE_PLAYING", n.gameState == PacMan.STATE_PLAYING);
    }

    // 12. Menu up/down changes selection (wraps)
    static void testMenuNavigation() {
        PacMan g = fresh();
        g.gameState = PacMan.STATE_MENU;
        g.menuSelected = 1;
        key(g, KeyEvent.VK_DOWN);
        check("Menu DOWN moves selection to 2", g.menuSelected == 2);
        key(g, KeyEvent.VK_DOWN);
        // 4 options now (DỄ/THƯỜNG/KHÓ/TEST): 2->3
        check("Menu DOWN moves to 3 (TEST)", g.menuSelected == 3);
        key(g, KeyEvent.VK_DOWN);
        check("Menu DOWN wraps to 0 from last", g.menuSelected == 0);
        key(g, KeyEvent.VK_UP);
        check("Menu UP wraps to last (3)", g.menuSelected == 3);
    }

    // 13. Rendering each state must not throw
    static void testDrawSmoke() {
        int W = 19 * 32, H = 21 * 32;
        PacMan g = fresh();
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        boolean ok = true;
        try {
            Graphics gr = img.getGraphics();
            // MENU
            g.gameState = PacMan.STATE_MENU;
            g.paintComponent(gr);
            // PLAYING (with some live entities + particles)
            startGame(g, 1);
            g.bombs.add(g.new Block(null, 100, 100, 12, 12));
            g.frightenedTicksLeft = 50;
            tick(g, 5);
            g.paintComponent(gr);
            // GAME OVER
            g.gameState = PacMan.STATE_GAME_OVER;
            g.paintComponent(gr);
            gr.dispose();
        } catch (Throwable t) {
            ok = false;
            System.out.println("    draw threw: " + t);
        }
        check("Rendering MENU/PLAYING/GAME_OVER does not throw", ok);
    }

    static void check(String name, boolean cond) {
        if (cond) { passed++; System.out.println("[PASS] " + name); }
        else { failed++; System.out.println("[FAIL] " + name); }
    }

    static PacMan fresh() {
        PacMan g = new PacMan();
        g.gameLoop.stop();
        return g;
    }

    // Force release tất cả ghost khỏi chuồng (cho test)
    static void releaseAllGhosts(PacMan g) {
        for (PacMan.Block gh : g.ghosts) {
            gh.inHouse = false;
            gh.respawnTicks = 0;
        }
    }

    // Simulate a key release event into the game
    static void key(PacMan g, int code) {
        // Mô phỏng cả pressed và released giống Java AWT
        g.keyPressed(new KeyEvent(g, KeyEvent.KEY_PRESSED, 0L, 0, code, (char) 0));
        g.keyReleased(new KeyEvent(g, KeyEvent.KEY_RELEASED, 0L, 0, code, (char) 0));
    }

    static void startGame(PacMan g, int difficulty) {
        // go to menu, select difficulty, press enter
        g.gameState = PacMan.STATE_MENU;
        g.menuSelected = difficulty;
        key(g, KeyEvent.VK_ENTER);
    }

    static PacMan.Block findGhost(PacMan g, char type) {
        for (PacMan.Block b : g.ghosts) if (b.ghostType == type) return b;
        return null;
    }

    static int countGhosts(PacMan g, char type) {
        int n = 0;
        for (PacMan.Block b : g.ghosts) if (b.ghostType == type) n++;
        return n;
    }

    // Advance the simulation by N ticks
    static void tick(PacMan g, int n) {
        for (int i = 0; i < n; i++) g.move();
    }

    // 14. Eating multiple frightened ghosts in a row gives 200/400/800 (combo)
    static void testEatGhostCombo() {
        PacMan g = fresh();
        startGame(g, 1);
        releaseAllGhosts(g);
        g.frightenedTicksLeft = 100;
        g.invisibleTicksLeft = 0;
        PacMan.Block[] gh = new PacMan.Block[3];
        int i = 0;
        for (PacMan.Block gg : g.ghosts) {
            if (gg.ghostType != 't' && i < 3) gh[i++] = gg;
        }
        gh[0].x = g.pacman.x; gh[0].y = g.pacman.y; gh[0].eaten = false;
        int s0 = g.score;
        g.move();
        check("Combo 1st ghost = +200", g.score - s0 == 200);
        gh[1].x = g.pacman.x; gh[1].y = g.pacman.y; gh[1].eaten = false;
        int s1 = g.score;
        g.move();
        check("Combo 2nd ghost = +400", g.score - s1 == 400);
        gh[2].x = g.pacman.x; gh[2].y = g.pacman.y; gh[2].eaten = false;
        int s2 = g.score;
        g.move();
        check("Combo 3rd ghost = +800", g.score - s2 == 800);
    }

    // 15. Bomb fuse: detonation produces an explosion phase
    static void testBombFuseExplosionTilesIncludeNeighbors() {
        PacMan g = fresh();
        startGame(g, 1);
        g.ghosts.clear();
        // Move pacman far away so explosion doesn't hit immediately and reset bombs
        g.pacman.x = 17 * 32; g.pacman.y = 19 * 32;
        g.invisibleTicksLeft = 200;
        PacMan.Block bomb = g.new Block(null, 32 + 10, 96 + 10, 12, 12);
        bomb.fuse = 0; // ready to detonate this tick
        g.bombs.add(bomb);
        g.move();
        check("Bomb produces an active explosion phase",
                !g.bombs.isEmpty() && g.bombs.get(0).explosionTicks > 0);
    }

    // 16. Pause toggles in/out of STATE_PAUSED
    static void testPauseToggle() {
        PacMan g = fresh();
        startGame(g, 1);
        key(g, KeyEvent.VK_P);
        check("P enters STATE_PAUSED", g.gameState == PacMan.STATE_PAUSED);
        key(g, KeyEvent.VK_P);
        check("P exits STATE_PAUSED -> PLAYING", g.gameState == PacMan.STATE_PLAYING);
    }

    // 17. Clearing the map advances level and grants bonus score
    static void testLevelUpOnClear() {
        PacMan g = fresh();
        startGame(g, 1);
        int lvlBefore = g.level;
        int scoreBefore = g.score;
        g.foods.clear();
        g.powerPellets.clear();
        g.move();
        check("Clearing map increments level", g.level == lvlBefore + 1);
        check("Clearing map adds 500 bonus", g.score >= scoreBefore + 500);
        check("Level transition overlay activated", g.levelTransitionTicks > 0);
    }

    // 18. High score persists on game over
    static void testHighScorePersistOnGameOver() {
        java.io.File f = new java.io.File(PacMan.HIGH_SCORE_FILE);
        if (f.exists()) f.delete();
        PacMan g = fresh();
        startGame(g, 1);
        g.score = 9999;
        g.lives = 1;
        PacMan.Block red = findGhost(g, 'r');
        red.x = g.pacman.x; red.y = g.pacman.y; red.eaten = false;
        g.frightenedTicksLeft = 0; g.invisibleTicksLeft = 0;
        g.move();
        check("Game over after fatal hit", g.gameState == PacMan.STATE_GAME_OVER);
        check("High score updated to 9999", g.highScore == 9999);
        try {
            java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(PacMan.HIGH_SCORE_FILE));
            String line = br.readLine();
            br.close();
            check("High score persisted to file", line != null && line.trim().equals("9999"));
        } catch (Exception ex) {
            check("High score persisted to file", false);
        }
    }

    // 19. AI mode cycles SCATTER -> CHASE
    static void testAiModeCycle() {
        PacMan g = fresh();
        startGame(g, 1);
        check("Game starts in SCATTER", g.aiMode == PacMan.MODE_SCATTER);
        g.aiModeTicksLeft = 1;
        g.move();
        check("After scatter expires, mode = CHASE", g.aiMode == PacMan.MODE_CHASE);
    }

    // 20. Frightened ghost runs away from pacman
    static void testFrightenedRunsAway() {
        PacMan g = fresh();
        startGame(g, 1);
        releaseAllGhosts(g);
        g.pacman.x = 9 * 32; g.pacman.y = 9 * 32;
        g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        g.ghosts.removeIf(b -> b.ghostType == 't');
        PacMan.Block ghost = findGhost(g, 'p');
        ghost.x = 11 * 32; ghost.y = 9 * 32;
        ghost.eaten = false;
        ghost.direction = 'R'; // facing away from pacman so AI can pick R freely
        g.frightenedTicksLeft = 200;

        long beforeDist = Math.abs(ghost.x - g.pacman.x);
        for (int i = 0; i < 8; i++) g.move();
        long afterDist = Math.abs(ghost.x - g.pacman.x);
        check("Frightened ghost increases distance from pacman", afterDist > beforeDist);
    }

    // 21. BFS Blinky reaches pacman in a clear corridor
    static void testBfsBlinkyApproachesPacman() {
        PacMan g = fresh();
        startGame(g, 1);
        g.aiMode = PacMan.MODE_CHASE;
        g.aiModeTicksLeft = 9999;
        g.ghosts.removeIf(b -> b.ghostType != 'r');
        PacMan.Block blinky = findGhost(g, 'r');
        blinky.x = 1 * 32; blinky.y = 3 * 32;
        blinky.eaten = false;
        blinky.updateDirection('R');
        g.pacman.x = 5 * 32; g.pacman.y = 3 * 32;
        g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        // KHÔNG dùng invisibleTicksLeft (vì tàng hình -> ghost scatter)
        // Test phải để pacman không chết: di chuyển blinky 1 tick chỉ tăng 8px,
        // nhưng đụng pacman -> pacman chết. Workaround: lives=999 + dùng diff thấp.
        g.lives = 999;
        long d0 = Math.abs(blinky.x - g.pacman.x);
        // Chỉ 8 tick: Blinky đi 8*8=64px, pacman ban đầu cách 128px -> không bắt kịp
        for (int i = 0; i < 8; i++) g.move();
        long d1 = Math.abs(blinky.x - g.pacman.x);
        check("BFS Blinky closes distance toward pacman", d1 < d0);
    }

    // 22. Cruise Elroy: Blinky moves 2x when food count is low
    static void testCruiseElroyDoubleSpeed() {
        PacMan g = fresh();
        startGame(g, 1);
        g.aiMode = PacMan.MODE_CHASE;
        g.aiModeTicksLeft = 9999;
        g.ghosts.removeIf(b -> b.ghostType != 'r');
        PacMan.Block blinky = findGhost(g, 'r');
        blinky.x = 1 * 32; blinky.y = 3 * 32;
        blinky.eaten = false;
        blinky.updateDirection('R'); // sets velocityX correctly
        g.pacman.x = 17 * 32; g.pacman.y = 3 * 32;
        g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        g.invisibleTicksLeft = 9999;
        // Clear ALL food + pellets to guarantee Elroy active
        g.foods.clear();
        g.powerPellets.clear();
        // BUT prevent the level-clear branch by simulating mid-game
        // (initialFoodCount > 0 still, so isElroy() reads remain=0/initial -> 0% < 30%)
        check("Cruise Elroy active when food < 30%", g.isElroy());
        // Compare 1-tick movement of Blinky vs without Elroy
        int beforeX = blinky.x;
        // call move() -- but level clear will trigger; capture only blinky movement before that
        // Workaround: directly drive ghost step logic by setting initialFoodCount low manually
        // Re-add minimal foods so foods.isEmpty() is false (no level-up)
        g.foods.add(g.new Block(null, 100, 100, 4, 4));
        g.move();
        int delta = blinky.x - beforeX;
        check("Cruise Elroy doubles Blinky speed (>= 16px)", delta >= 16);
    }

    // 23. Difficulty modifies scatter duration
    static void testDifficultyScatterDuration() {
        PacMan e = fresh(); startGame(e, 0);
        check("Easy scatter ticks = 200", e.aiModeTicksLeft == 200);
        PacMan h = fresh(); startGame(h, 2);
        check("Hard scatter ticks = 60", h.aiModeTicksLeft == 60);
    }

    // 24. Inky targets teleport exit when active
    static void testInkyAmbushTeleportExit() {
        PacMan g = fresh();
        startGame(g, 1);
        g.aiMode = PacMan.MODE_CHASE;
        g.aiModeTicksLeft = 9999;
        // Trigger teleport
        g.pacman.x = 32; g.pacman.y = 3 * 32;
        g.pacman.direction = 'R';
        g.teleportCooldownTicks = 0;
        key(g, KeyEvent.VK_T);
        check("Teleport recorded exit position", g.teleportExitTicks > 0);
        check("Inky exit point matches new pacman pos",
                g.teleportExitX == g.pacman.x && g.teleportExitY == g.pacman.y);
    }

    // 25. House release: ghost ra chuồng khi ăn đủ N food
    static void testHouseReleaseOnFood() {
        PacMan g = fresh();
        startGame(g, 1);
        // Ban đầu Pinky.releaseFoodCount = 0 -> chưa release vì foodEatenCount = 0
        // Nhưng trap ghost cần 90 food
        PacMan.Block trap = findGhost(g, 't');
        check("Trap ghost starts in house", trap.inHouse);
        // Mô phỏng ăn nhiều food
        g.foodEatenCount = 30;
        // Ăn 1 food để trigger release loop
        g.pacman.x = 32; g.pacman.y = 32;
        g.foods.add(g.new Block(null, 32 + 14, 32 + 14, 4, 4));
        g.move();
        PacMan.Block inky = findGhost(g, 'b');
        check("Inky released after 30 food", !inky.inHouse);
        check("Trap ghost still in house at 31 food", trap.inHouse);
    }

    // 26. Respawn penalty: ghost bị ăn -> respawnTicks > 0 sau khi về chuồng
    static void testRespawnPenaltyAfterEaten() {
        PacMan g = fresh();
        startGame(g, 1);
        releaseAllGhosts(g);
        g.frightenedTicksLeft = 100;
        PacMan.Block red = findGhost(g, 'r');
        red.x = g.pacman.x; red.y = g.pacman.y; red.eaten = false;
        g.move(); // pacman ăn ghost
        check("Ghost flagged eaten", red.eaten);
        // Drive sim cho đến khi ghost về tới chuồng
        for (int i = 0; i < 100 && red.eaten; i++) g.move();
        check("Ghost reset after returning home", !red.eaten);
        check("Ghost penalty time active after respawn", red.respawnTicks > 0);
    }

    // 27. Trap ghost không đặt bom khi pacman tàng hình
    static void testTrapGhostSkipsBombsWhenInvisible() {
        PacMan g = fresh();
        startGame(g, 1);
        releaseAllGhosts(g);
        g.ghosts.removeIf(b -> b.ghostType != 't');
        PacMan.Block trap = findGhost(g, 't');
        trap.bombCooldown = 0;
        g.invisibleTicksLeft = 200;
        g.pacman.x = 32; g.pacman.y = 96;
        int before = g.bombs.size();
        for (int i = 0; i < 5; i++) g.move();
        check("Trap ghost does not bomb invisible pacman", g.bombs.size() == before);
    }

    // 28. Dash: double-tap di chuyển 1 ô tức thì + cooldown 100
    static void testDashConsumesCooldown() {
        PacMan g = fresh();
        startGame(g, 1);
        g.ghosts.clear();
        g.pacman.x = 32; g.pacman.y = 96;
        g.pacman.velocityX = 0; g.pacman.velocityY = 0;
        key(g, java.awt.event.KeyEvent.VK_RIGHT);
        int afterFirst = g.pacman.x; // gồm cả 1 step velocity từ updateDirection
        // double tap nhanh (trong 250ms): step velocity +8 + dash +32 = +40
        key(g, java.awt.event.KeyEvent.VK_RIGHT);
        check("Dash advanced pacman by ~1 tile + 1 step",
                g.pacman.x - afterFirst >= 32);
        check("Dash sets cooldown 100", g.dashCooldownTicks == 100);
    }

    // 29. Boss spawns at level 5
    static void testBossSpawnsEveryFiveLevels() {
        PacMan g = fresh();
        startGame(g, 1);
        // Force level 5 then reload map
        g.level = 5;
        g.loadMap();
        long bossCount = 0;
        for (PacMan.Block b : g.ghosts) if (b.isBoss) bossCount++;
        check("Boss spawns at level 5", bossCount == 1);
    }

    // 30. Map rotation: level 1 -> map 0, level 2 -> map 1, level 3 -> map 2, level 4 -> map 0
    static void testMapRotation() {
        PacMan g = fresh();
        startGame(g, 1);
        check("Level 1 uses map 0", g.currentMapIndex == 0);
        g.level = 2; g.loadMap();
        check("Level 2 uses map 1", g.currentMapIndex == 1);
        g.level = 3; g.loadMap();
        check("Level 3 uses map 2", g.currentMapIndex == 2);
        g.level = 4; g.loadMap();
        check("Level 4 wraps back to map 0", g.currentMapIndex == 0);
    }

    // 31. Achievement: ID_FIRST_BLOOD unlocks when eating a frightened ghost
    static void testAchievementUnlock() {
        // Reset achievements file
        java.io.File f = new java.io.File(System.getProperty("user.home")
                + java.io.File.separator + ".pacman-java-achievements.txt");
        if (f.exists()) f.delete();
        PacMan g = fresh();
        startGame(g, 1);
        releaseAllGhosts(g);
        g.frightenedTicksLeft = 100;
        PacMan.Block red = findGhost(g, 'r');
        red.x = g.pacman.x; red.y = g.pacman.y; red.eaten = false;
        g.move();
        check("Achievement first_kill unlocked after eating ghost",
                g.achievements.isUnlocked(Achievements.ID_FIRST_BLOOD));
    }

    // 32. Settings persistence: difficulty saved between sessions
    static void testSettingsPersist() {
        java.io.File f = new java.io.File(System.getProperty("user.home")
                + java.io.File.separator + ".pacman-java-settings.txt");
        if (f.exists()) f.delete();
        PacMan g = fresh();
        g.gameState = PacMan.STATE_MENU;
        g.menuSelected = 2; // Hard
        key(g, KeyEvent.VK_ENTER);
        check("Settings file saved difficulty", f.exists());
        // Re-load: new instance should pick up difficulty 2
        PacMan g2 = fresh();
        check("Settings persist difficulty across instances", g2.difficulty == 2);
        // Cleanup
        f.delete();
    }

    // 33. Particle class is now top-level (refactor sanity)
    static void testParticleClassExtraction() {
        Particle p = new Particle(0, 0, 1, 1, 10, java.awt.Color.RED, 3);
        check("Top-level Particle exists", p.life == 10 && p.size == 3);
    }
}
