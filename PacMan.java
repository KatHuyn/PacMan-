import java.awt.*;
import java.awt.event.*;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import javax.swing.*;

public class PacMan extends JPanel implements ActionListener, KeyListener {
    class Block {
        int x;
        int y;
        int width;
        int height;
        Image image;

        int startX;
        int startY;
        char direction = 'U'; // U D L R
        int velocityX = 0;
        int velocityY = 0;
        char ghostType = ' '; // r/p/b/o/t (trap), ' ' nếu không phải ghost
        int bombCooldown = 0; // dùng cho trap ghost
        boolean eaten = false; // ghost đã bị ăn (khi frightened) - sẽ về chuồng
        int fuse = 0;          // bom: tick còn lại trước khi nổ
        int explosionTicks = 0; // bom: số tick còn hiển thị vùng nổ (0 nếu chưa nổ)
        int extraSpeedTicks = 0; // bonus speed: skip (1) hoặc step kép cho ghost
        boolean inHouse = false;     // còn trong chuồng, đợi release
        int releaseFoodCount = 0;    // ăn đủ N food thì ra chuồng
        int respawnTicks = 0;        // ghost vừa bị ăn, chờ tái xuất sau N tick
        boolean isBoss = false;      // boss ghost - to gấp 1.5, miễn frightened
        int stunTicks = 0;           // boss/ghost bị choáng (đứng yên)
        int overheatTicks = 0;       // boss đã rượt liên tục bao tick (trigger overheat)
        int overheatCooldown = 0;    // boss đang trong pha mệt mỏi (slow)
        int stuckTicks = 0;          // số tick ghost không di chuyển (anti-stuck)
        int lastX = 0, lastY = 0;    // vị trí trước đó để detect stuck

        Block(Image image, int x, int y, int width, int height) {
            this.image = image;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.startX = x;
            this.startY = y;
        }

        void updateDirection(char direction) {
            char prevDirection = this.direction;
            this.direction = direction;
            updateVelocity();
            this.x += this.velocityX;
            this.y += this.velocityY;
            for (Block wall : walls) {
                if (collision(this, wall)) {
                    this.x -= this.velocityX;
                    this.y -= this.velocityY;
                    this.direction = prevDirection;
                    updateVelocity();
                }
            }
        }

        void updateVelocity() {
            if (this.direction == 'U') {
                this.velocityX = 0;
                this.velocityY = -tileSize/4;
            }
            else if (this.direction == 'D') {
                this.velocityX = 0;
                this.velocityY = tileSize/4;
            }
            else if (this.direction == 'L') {
                this.velocityX = -tileSize/4;
                this.velocityY = 0;
            }
            else if (this.direction == 'R') {
                this.velocityX = tileSize/4;
                this.velocityY = 0;
            }
        }

        void reset() {
            this.x = this.startX;
            this.y = this.startY;
        }
    }

    // Particle đã tách sang file Particle.java

    private int rowCount = MapData.ROW_COUNT;
    private int columnCount = MapData.COLUMN_COUNT;
    private int tileSize = 32;
    private int boardWidth = columnCount * tileSize;
    private int boardHeight = rowCount * tileSize;

    private Image wallImage;
    private Image blueGhostImage;
    private Image orangeGhostImage;
    private Image pinkGhostImage;
    private Image redGhostImage;

    private Image pacmanUpImage;
    private Image pacmanDownImage;
    private Image pacmanLeftImage;
    private Image pacmanRightImage;

    private Image cherryImage; // trái cây tàng hình

    // Tile maps đã tách sang MapData.java (xem ký hiệu chi tiết tại đó)
    private String[][] tileMaps = MapData.TILE_MAPS;
    private String[] tileMap;
    int currentMapIndex = 0;

    HashSet<Block> walls;
    HashSet<Block> foods;
    HashSet<Block> ghosts;
    HashSet<Block> powerPellets;                          // chấm to
    Block pacman;

    // ============================================================
    // ==================  GAME STATE & CONFIG  ==================
    // ============================================================

    // ==== Tính năng mới ====
    ArrayList<Block> bombs = new ArrayList<>();           // Bom do trap ghost rải
    Block specialFruit = null;                            // Trái cây tàng hình
    int specialFruitSpawnTimer = 200;                     // Tick còn lại để spawn fruit kế tiếp
    int invisibleTicksLeft = 0;                           // Pac-Man tàng hình còn bao nhiêu tick (20fps -> 100 tick = 5s)
    int teleportCooldownTicks = 0;                        // Cooldown teleport (200 tick = 10s)
    int teleportExitX = -1, teleportExitY = -1;           // điểm vừa teleport tới (Inky mai phục)
    int teleportExitTicks = 0;                            // còn bao tick Inky còn nhớ điểm này
    int dashCooldownTicks = 0;                            // cooldown dash 5s
    int respawnInvincibleTicks = 0;                       // bất tử sau khi respawn (2s)
    int physicsAccumulator = 0;                           // accumulator cho physics tick 20 Hz trong loop 60 FPS
    char lastTapDir = ' ';                                // hướng tap cuối
    char pendingDirection = ' ';                          // hướng buffer chờ tới ngã rẽ
    long lastTapTimeMs = 0;                               // timestamp ms tap cuối
    boolean autoPlay = false;                             // bot tự chơi
    boolean pacmanBlink = false;                          // Hiệu ứng nhấp nháy khi tàng hình
    ArrayList<Particle> particles = new ArrayList<>();    // hạt hiệu ứng nổ + teleport
    int frightenedTicksLeft = 0;                          // ma đang sợ (5s) sau khi ăn power pellet
    int powerPelletPulse = 0;                             // tick để nhấp nháy chấm to
    int eatGhostCombo = 0;                                // 0=200, 1=400, 2=800, 3=1600
    int comboFlashTicks = 0;                              // hiệu ứng chữ điểm thưởng
    int comboFlashScore = 0;
    int comboFlashX, comboFlashY;
    int mouthFrame = 0;                                   // 0..3 cho animation miệng
    Image scaredGhostImage;

    // ==== Trạng thái game ====
    static final int STATE_MENU = 0;
    static final int STATE_PLAYING = 1;
    static final int STATE_GAME_OVER = 2;
    static final int STATE_PAUSED = 3;
    static final int STATE_INFO = 4;
    int gameState = STATE_MENU;
    int infoPage = 0; // 0..3 cho 4 trang hướng dẫn

    // ==== Độ khó ====
    // 0 = Easy, 1 = Normal, 2 = Hard, 3 = Test
    int difficulty = 1;
    int menuSelected = 1; // mặc định Normal
    String[] difficultyNames = { "D\u1EC4", "B\u00CCNH TH\u01AF\u1EDCNG", "KH\u00D3", "TEST (B\u1EA4T T\u1EEC)" };

    Timer gameLoop;
    char[] directions = {'U', 'D', 'L', 'R'}; //up down left right
    Random random = new Random();
    int score = 0;
    int lives = 3;
    boolean gameOver = false;

    int level = 1;
    int levelTransitionTicks = 0; // hiển thị overlay "MÀN x" khi chuyển màn
    int initialFoodCount = 0;     // tổng food + pellet đầu màn (dùng cho Cruise Elroy)
    int foodEatenCount = 0;       // số food đã ăn (release ma trong chuồng)

    boolean isElroy() {
        // Easy: 15% (rất muộn). Normal: 30% level 1, +10% mỗi level. Hard: 60% (sớm)
        if (initialFoodCount == 0) return false;
        int remain = foods.size() + powerPellets.size();
        double pct = remain / (double) initialFoodCount;
        double threshold;
        switch (difficulty) {
            case 0: threshold = 0.15; break;
            case 2: threshold = 0.6; break;
            default: threshold = 0.3 + Math.min(0.3, (level - 1) * 0.1);
        }
        return pct < threshold;
    }

    // ==== Ghost AI mode (chase / scatter cycle) ====
    static final int MODE_CHASE = 0;
    static final int MODE_SCATTER = 1;
    int aiMode = MODE_SCATTER;
    int aiModeTicksLeft = 140; // 7s scatter mở màn

    private void updateAiMode() {
        if (aiModeTicksLeft > 0) {
            aiModeTicksLeft--;
            if (aiModeTicksLeft > 0) return;
        }
        if (aiMode == MODE_SCATTER) {
            aiMode = MODE_CHASE;
            aiModeTicksLeft = chaseDurationTicks();
        } else {
            aiMode = MODE_SCATTER;
            aiModeTicksLeft = scatterDurationTicks();
        }
    }

    private int scatterDurationTicks() {
        // Easy: 200 (10s), Normal: 140 (7s), Hard: 60 (3s)
        switch (difficulty) {
            case 0: return 200;
            case 2: return 60;
            default: return 140;
        }
    }

    private int chaseDurationTicks() {
        switch (difficulty) {
            case 0: return 300;  // 15s
            case 2: return 600;  // 30s
            default: return 400; // 20s
        }
    }
    private boolean useBfsForGhosts() {
        // Easy: tắt BFS để pacman dễ né hơn
        return difficulty != 0;
    }

    private int[] scatterCorner(char ghostType) {
        // Chia 4 góc cho từng ma (giống Pac-Man gốc)
        switch (ghostType) {
            case 'r': return new int[] { boardWidth, 0 };           // top-right
            case 'p': return new int[] { 0, 0 };                    // top-left
            case 'b': return new int[] { boardWidth, boardHeight }; // bottom-right
            case 'o': return new int[] { 0, boardHeight };          // bottom-left
            default:  return new int[] { 0, 0 };
        }
    }

    private int frightenedDurationTicks() {
        // Easy: 7s -> 3.5s floor. Normal: 5s -> 2.5s floor. Hard: 3s -> 2.0s floor.
        int base, floor;
        switch (difficulty) {
            case 0: base = 140; floor = 70; break;   // 7s -> 3.5s
            case 2: base = 60;  floor = 40; break;   // 3s -> 2.0s
            default: base = 100; floor = 50;         // 5s -> 2.5s
        }
        return Math.max(floor, base - (level - 1) * 10);
    }

    private int ghostBombInterval() {
        // Easy: không có trap ghost. Normal: 80 (4s). Hard: 50 (2.5s).
        switch (difficulty) {
            case 2: return Math.max(20, 50 - (level - 1) * 4);
            default: return Math.max(40, 80 - (level - 1) * 5);
        }
    }

    private int maxBombsOnField() {
        // Easy: 0 (no trap). Normal: 3. Hard: unlimited (10 = effectively unlimited)
        // AI Budget Quy tắc 3: Hard mode khi Arena Lockdown active -> giới hạn 3
        if (difficulty == 2 && arenaLockdownActive) return 3;
        switch (difficulty) {
            case 0: return 0;
            case 2: return 10;
            default: return 3;
        }
    }

    private int teleportCooldownMax() {
        // Easy: 5s base. Normal: 10s. Hard: 14s.
        // Easy lv3 Sấm Sét -> Teleport 3s. Easy lv4 Khiên Thần (giữ 5s).
        if (hasBuffSamSet()) return 60; // 3s
        switch (difficulty) {
            case 0:
                if (level >= 5) return 80;     // 4s legacy
                return 100;
            case 2: return 280;
            case 3: return 200;
            default: return 200;
        }
    }

    private int dashCooldownMax() {
        // Easy: 2s base. Normal: 5s. Hard: 7s.
        // Easy lv3 Sấm Sét -> Dash 1.5s.
        if (hasBuffSamSet()) return 30; // 1.5s
        switch (difficulty) {
            case 0:
                if (level >= 5) return 36;     // 1.8s legacy
                return 40;
            case 2: return 140;
            case 3: return 100;
            default: return 100;
        }
    }

    private int respawnInvincibleMax() {
        // Easy lv4 Khiên Thần - 6s + ép ma về chuồng. Mặc định 4s.
        if (hasBuffKhienThan()) return 120;
        return 80;
    }

    private int initialFruitTimerScaled() {
        // Easy lv2 Mưa Quà Tặng - cherry mỗi 10s.
        if (hasBuffMuaQua()) return 200;
        return initialFruitTimer();
    }

    private double ghostSlowFactor() {
        // tỉ lệ skip để ma chậm hơn pacman: Easy 20%, Normal 12.5%, Hard ngang pacman
        double base;
        switch (difficulty) {
            case 0: base = 0.20; break;
            case 2: base = 0.0; break;
            default: base = 0.125;
        }
        // Scaling theo level: l5-10 -1.5% mỗi màn, l11-20 -0.5% mỗi màn, l21+ cap.
        double reduce = 0;
        if (level >= 5 && level <= 10) reduce = (level - 4) * 0.015;
        else if (level >= 11 && level <= 20) reduce = 6 * 0.015 + (level - 10) * 0.005;
        else if (level >= 21) reduce = 6 * 0.015 + 10 * 0.005; // cap = 0.14
        // Hard mode tăng tốc nhẹ hơn vì đã ở mức nhanh nhất
        if (difficulty == 2) reduce *= 0.5;
        return Math.max(0, base - reduce);
    }

    private int releaseFoodFor(char ghostType) {
        // TEST mode: tất cả ma ra ngay
        if (isTestMode()) return 0;
        // Easy: Inky 40, Clyde 80. Normal: 30/60. Hard: 15/30. Trap: Easy=disabled, Normal=90, Hard=45
        switch (ghostType) {
            case 'p': return 0;
            case 'b':
                switch (difficulty) { case 0: return 40; case 2: return 15; default: return 30; }
            case 'o':
                switch (difficulty) { case 0: return 80; case 2: return 30; default: return 60; }
            case 't':
                switch (difficulty) { case 2: return 45; default: return 90; }
            default: return 0;
        }
    }

    private boolean isTestMode() {
        return difficulty == 3;
    }

    // Helper: buff active nếu match difficulty/level, hoặc đang ở TEST mode (luôn on)
    private boolean hasBuffMuaQua()      { return isTestMode() || (difficulty == 0 && level == 2); }
    private boolean hasBuffSamSet()      { return isTestMode() || (difficulty == 0 && level == 3); }
    private boolean hasBuffKhienThan()   { return isTestMode() || (difficulty == 0 && level == 4); }
    private boolean hasBuffNapDan()      { return isTestMode() || (difficulty == 1 && level == 4); }
    private boolean hasBuffTapTrung()    { return isTestMode() || (difficulty == 2 && level == 1); }
    private boolean hasBuffLinhHon()     { return isTestMode() || (difficulty == 2 && level == 2); }
    private boolean hasBuffPhanPhao()    { return isTestMode() || (difficulty == 2 && level == 3); }
    private boolean hasBuffHaoQuang()    { return isTestMode() || (difficulty == 2 && level == 4); }

    private boolean spawnTrapGhost() {
        // Easy không có trap ghost. TEST mode có hết.
        return difficulty != 0;
    }

    private boolean spawnLimeGhost() {
        // Normal level 3+, Hard level 2+, TEST: luôn có
        if (difficulty == 3) return true;
        if (difficulty == 0) return false;
        if (difficulty == 1) return level >= 3;
        return level >= 2;
    }

    private boolean spawnMirrorGhost() {
        // Hard mode level 3+, TEST: luôn có
        if (difficulty == 3) return true;
        return difficulty == 2 && level >= 3;
    }

    private boolean spawnStalkerGhost() {
        // Hard mode level 4+, TEST: luôn có
        if (difficulty == 3) return true;
        return difficulty == 2 && level >= 4;
    }

    private boolean spawnBoss() {
        // Easy không có boss MẶC ĐỊNH, nhưng Easy lv3+ có boss "yếu"
        if (isTestMode()) return true;
        if (difficulty == 0) return level >= 3; // Easy lv3-4 có boss yếu (theo spec)
        return true;
    }

    private int firstBossLevel() {
        if (difficulty == 0) return 3;       // Easy: boss từ level 3
        if (difficulty == 2) return 1;       // Hard: boss từ level 1
        return 5;                            // Normal: boss từ level 5
    }

    int highScore = 0;
    static final String HIGH_SCORE_FILE = System.getProperty("user.home")
            + java.io.File.separator + ".pacman-java-highscore.txt";

    Achievements achievements = new Achievements();
    Settings settings = new Settings();
    int ghostsEatenThisFrightened = 0;
    boolean diedThisLevel = false;
    int arenaLevelTicks = 0;  // tổng tick đã chơi trong level hiện tại
    boolean arenaLockdownActive = false; // tường điện đang bật?
    boolean inLimeField = false; // pacman trong vùng từ trường lime ghost
    int mirrorSwapWarning = 0;   // tick warning trước swap (30 tick = 1.5s)
    int mirrorPostSwapInvincible = 0; // bất tử 1s sau swap (Hard nội tại) hoặc 2.5s (Phản Pháo lv3)
    int lastDodgeWindowEnd = 0;  // timestamp tick lúc swap kết thúc (cho Matrix Neo achievement)
    int rageTicks = 0;            // Hào Quang Thịnh Nộ - tăng tốc pacman 3s

    // ============================================================
    // ==================  PERSISTENCE (HIGH SCORE)  ==============
    // ============================================================

    private void loadHighScore() {
        try (BufferedReader br = new BufferedReader(new FileReader(HIGH_SCORE_FILE))) {
            String line = br.readLine();
            if (line != null) highScore = Integer.parseInt(line.trim());
        } catch (Exception ignored) {
            highScore = 0;
        }
    }

    private void saveHighScore() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(HIGH_SCORE_FILE))) {
            bw.write(Integer.toString(highScore));
        } catch (Exception ignored) {}
    }

    private void maybeUpdateHighScore() {
        if (score > highScore) {
            highScore = score;
            saveHighScore();
        }
    }

    // Trả về số tick spawn fruit dựa độ khó (Easy spawn nhanh, Hard spawn chậm)
    private int initialFruitTimer() {
        switch (difficulty) {
            case 0: return 200;  // 10s
            case 2: return 600;  // 30s
            default: return 400; // 20s
        }
    }

    // Số mạng khởi đầu theo độ khó
    private int initialLives() {
        switch (difficulty) {
            case 0: return 5;
            case 2: return 2;
            case 3: return 99;  // TEST mode bất tử
            default: return 3;
        }
    }

    // ============================================================
    // ==================  GAME LIFECYCLE  ========================
    // ============================================================

    private void startNewGame() {
        loadMap();
        resetPositions();
        lives = initialLives();
        score = 0;
        level = 1;
        levelTransitionTicks = 0;
        bombs.clear();
        particles.clear();
        specialFruit = null;
        specialFruitSpawnTimer = initialFruitTimerScaled();
        invisibleTicksLeft = 0;
        teleportCooldownTicks = 0;
        teleportExitX = -1; teleportExitY = -1; teleportExitTicks = 0;
        dashCooldownTicks = 0;
        respawnInvincibleTicks = 0;
        lastTapDir = ' ';
        frightenedTicksLeft = 0;
        eatGhostCombo = 0;
        ghostsEatenThisFrightened = 0;
        foodEatenCount = 0;
        diedThisLevel = false;
        arenaLevelTicks = 0;
        arenaLockdownActive = false;
        aiMode = MODE_SCATTER;
        aiModeTicksLeft = scatterDurationTicks();
        gameOver = false;
        gameState = STATE_PLAYING;
        gameLoop.start();
    }

    PacMan() {
        setPreferredSize(new Dimension(boardWidth, boardHeight));
        setBackground(Color.BLACK);
        addKeyListener(this);
        setFocusable(true);

        //load images
        wallImage = new ImageIcon(getClass().getResource("./wall.png")).getImage();
        blueGhostImage = new ImageIcon(getClass().getResource("./blueGhost.png")).getImage();
        orangeGhostImage = new ImageIcon(getClass().getResource("./orangeGhost.png")).getImage();
        pinkGhostImage = new ImageIcon(getClass().getResource("./pinkGhost.png")).getImage();
        redGhostImage = new ImageIcon(getClass().getResource("./redGhost.png")).getImage();

        pacmanUpImage = new ImageIcon(getClass().getResource("./pacmanUp.png")).getImage();
        pacmanDownImage = new ImageIcon(getClass().getResource("./pacmanDown.png")).getImage();
        pacmanLeftImage = new ImageIcon(getClass().getResource("./pacmanLeft.png")).getImage();
        pacmanRightImage = new ImageIcon(getClass().getResource("./pacmanRight.png")).getImage();

        cherryImage = new ImageIcon(getClass().getResource("./cherry.png")).getImage();
        scaredGhostImage = new ImageIcon(getClass().getResource("./scaredGhost.png")).getImage();

        loadHighScore();

        // Apply persisted settings
        SoundFx.setEnabled(settings.getBool("sound", true));
        difficulty = settings.getInt("difficulty", 1);
        menuSelected = difficulty;

        loadMap();
        for (Block ghost : ghosts) {
            char newDirection = directions[random.nextInt(4)];
            ghost.updateDirection(newDirection);
        }
        //how long it takes to start timer, milliseconds gone between frames
        // Game loop: render 60 FPS, physics 20 Hz (mỗi 3 frame mới move()).
        // Cách này giữ nguyên logic tick-based nhưng render mượt + input nhạy hơn.
        gameLoop = new Timer(1000 / 60, this); // ~16.67ms/frame = 60 FPS
        gameLoop.start();

    }

    public void loadMap() {
        // Chọn map theo level (xoay tua 3 map)
        currentMapIndex = (level - 1) % tileMaps.length;
        tileMap = tileMaps[currentMapIndex];

        walls = new HashSet<Block>();
        foods = new HashSet<Block>();
        ghosts = new HashSet<Block>();
        powerPellets = new HashSet<Block>();

        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < columnCount; c++) {
                String row = tileMap[r];
                char tileMapChar = row.charAt(c);

                int x = c*tileSize;
                int y = r*tileSize;

                if (tileMapChar == 'X') { //block wall
                    Block wall = new Block(wallImage, x, y, tileSize, tileSize);
                    walls.add(wall);
                }
                else if (tileMapChar == 'b') { //blue ghost (Inky)
                    Block ghost = new Block(blueGhostImage, x, y, tileSize, tileSize);
                    ghost.ghostType = 'b';
                    ghost.inHouse = true;
                    ghost.releaseFoodCount = releaseFoodFor('b');
                    ghosts.add(ghost);
                }
                else if (tileMapChar == 'o') { //orange ghost (Clyde)
                    Block ghost = new Block(orangeGhostImage, x, y, tileSize, tileSize);
                    ghost.ghostType = 'o';
                    ghost.inHouse = true;
                    ghost.releaseFoodCount = releaseFoodFor('o');
                    ghosts.add(ghost);
                }
                else if (tileMapChar == 'p') { //pink ghost (Pinky)
                    Block ghost = new Block(pinkGhostImage, x, y, tileSize, tileSize);
                    ghost.ghostType = 'p';
                    ghost.inHouse = true;
                    ghost.releaseFoodCount = releaseFoodFor('p');
                    ghosts.add(ghost);
                }
                else if (tileMapChar == 'r') { //red ghost (Blinky)
                    Block ghost = new Block(redGhostImage, x, y, tileSize, tileSize);
                    ghost.ghostType = 'r';
                    // Blinky không ở trong chuồng, ra map ngay
                    ghosts.add(ghost);

                    // Easy mode không có trap ghost
                    if (spawnTrapGhost()) {
                        int[] tp = findOpenTileNear(x, y);
                        Block trap = new Block(null, tp[0], tp[1], tileSize, tileSize);
                        trap.startX = tp[0];
                        trap.startY = tp[1];
                        trap.ghostType = 't';
                        trap.bombCooldown = 30;
                        trap.inHouse = true;
                        trap.releaseFoodCount = releaseFoodFor('t');
                        ghosts.add(trap);
                    }
                    // Lime ghost (từ trường hút) - Normal lv3+ / Hard lv2+ / TEST
                    if (spawnLimeGhost()) {
                        // Spawn tại tile gần Blinky, đảm bảo open
                        int[] lp = findOpenTileNear(x, y + tileSize);
                        Block lime = new Block(null, lp[0], lp[1], tileSize, tileSize);
                        lime.startX = lp[0];
                        lime.startY = lp[1];
                        lime.ghostType = 'l';
                        lime.inHouse = true;
                        lime.releaseFoodCount = isTestMode() ? 0 : ((difficulty == 2) ? 20 : 50);
                        ghosts.add(lime);
                    }
                    // Mirror ghost (hoán đổi vị trí) - chỉ Hard lv3+ / TEST
                    if (spawnMirrorGhost()) {
                        int[] mp = findOpenTileNear(x - tileSize, y);
                        Block mirror = new Block(null, mp[0], mp[1], tileSize, tileSize);
                        mirror.startX = mp[0];
                        mirror.startY = mp[1];
                        mirror.ghostType = 'm';
                        mirror.inHouse = true;
                        mirror.releaseFoodCount = isTestMode() ? 0 : 60;
                        mirror.bombCooldown = 240;
                        ghosts.add(mirror);
                    }
                    // Stalker ghost (xuyên tàng hình) - chỉ Hard lv4+ / TEST
                    if (spawnStalkerGhost()) {
                        int[] sp = findOpenTileNear(x, y - tileSize);
                        Block stalker = new Block(null, sp[0], sp[1], tileSize, tileSize);
                        stalker.startX = sp[0];
                        stalker.startY = sp[1];
                        stalker.ghostType = 's';
                        stalker.inHouse = true;
                        stalker.releaseFoodCount = isTestMode() ? 0 : 75;
                        ghosts.add(stalker);
                    }
                }
                else if (tileMapChar == 'P') { //pacman
                    if (pacman == null) {
                        pacman = new Block(pacmanRightImage, x, y, tileSize, tileSize);
                    } else {
                        // re-load map: keep pacman instance, just update start position
                        pacman.startX = x; pacman.startY = y;
                        pacman.x = x; pacman.y = y;
                    }
                }
                else if (tileMapChar == ' ') { //food
                    Block food = new Block(null, x + 14, y + 14, 4, 4);
                    foods.add(food);
                }
                else if (tileMapChar == '@') { //power pellet
                    Block pellet = new Block(null, x + tileSize / 2 - 6, y + tileSize / 2 - 6, 12, 12);
                    powerPellets.add(pellet);
                }
            }
        }
        initialFoodCount = foods.size() + powerPellets.size();
        spawnBossIfNeeded();
    }

    private void spawnBossIfNeeded() {
        if (!spawnBoss()) return;
        boolean shouldSpawn;
        if (difficulty == 3) {
            shouldSpawn = true; // TEST mode luôn có boss
        } else if (difficulty == 0) {
            shouldSpawn = level == 3 || level == 4; // Easy lv3+lv4 có boss yếu
        } else if (difficulty == 2) {
            shouldSpawn = (level >= firstBossLevel()) && (level % 3 == firstBossLevel() % 3);
        } else {
            shouldSpawn = (level >= firstBossLevel()) && (level % 5 == 0);
        }
        if (!shouldSpawn) return;
        // tìm Blinky để spawn boss bên cạnh, ưu tiên ô open KHÁC vị trí Blinky
        Block ref = getBlinky();
        int sx, sy;
        if (ref != null) {
            // Thử các ô lân cận Blinky theo thứ tự, không trùng Blinky
            int[][] offsets = { {tileSize, 0}, {-tileSize, 0}, {0, tileSize}, {0, -tileSize} };
            int[] tp = null;
            for (int[] off : offsets) {
                int tx = ref.x + off[0], ty = ref.y + off[1];
                if (tx >= 0 && tx + tileSize <= boardWidth
                    && ty >= 0 && ty + tileSize <= boardHeight
                    && !wallAt(tx, ty)) {
                    tp = new int[] { tx, ty };
                    break;
                }
            }
            if (tp == null) tp = findOpenTileNear(ref.x + tileSize, ref.y);
            sx = tp[0]; sy = tp[1];
        } else {
            int[] tp = findOpenTileNear(9 * tileSize, 9 * tileSize);
            sx = tp[0]; sy = tp[1];
        }
        Block boss = new Block(redGhostImage, sx, sy, tileSize, tileSize);
        boss.ghostType = 'B';
        boss.isBoss = true;
        boss.startX = sx;
        boss.startY = sy;
        ghosts.add(boss);
    }

    // Tìm ô open (không có wall, trong board) gần (x, y) bằng BFS spiral
    private int[] findOpenTileNear(int x, int y) {
        int sCol = clamp(x / tileSize, 0, columnCount - 1);
        int sRow = clamp(y / tileSize, 0, rowCount - 1);
        if (!wallAt(sCol * tileSize, sRow * tileSize)) {
            return new int[] { sCol * tileSize, sRow * tileSize };
        }
        // BFS từ vị trí gốc
        boolean[][] visited = new boolean[rowCount][columnCount];
        int[][] queue = new int[rowCount * columnCount][2];
        int head = 0, tail = 0;
        queue[tail][0] = sCol; queue[tail][1] = sRow; tail++;
        visited[sRow][sCol] = true;
        int[][] dirs = { {0, -1}, {0, 1}, {-1, 0}, {1, 0} };
        while (head < tail) {
            int cc = queue[head][0], rr = queue[head][1]; head++;
            for (int[] d : dirs) {
                int nc = cc + d[0], nr = rr + d[1];
                if (nc < 0 || nc >= columnCount || nr < 0 || nr >= rowCount) continue;
                if (visited[nr][nc]) continue;
                visited[nr][nc] = true;
                if (!wallAt(nc * tileSize, nr * tileSize)) {
                    return new int[] { nc * tileSize, nr * tileSize };
                }
                queue[tail][0] = nc; queue[tail][1] = nr; tail++;
            }
        }
        // Không tìm được - dùng vị trí gốc
        return new int[] { sCol * tileSize, sRow * tileSize };
    }

    // ============================================================
    // ==================  RENDERING  =============================
    // ============================================================

    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (gameState == STATE_MENU) {
            drawMenu(g2);
        } else if (gameState == STATE_INFO) {
            drawInfoScreen(g2);
        } else {
            draw(g2);
            if (gameState == STATE_GAME_OVER) {
                drawGameOverOverlay(g2);
            } else if (gameState == STATE_PAUSED) {
                drawPauseOverlay(g2);
            } else if (levelTransitionTicks > 0) {
                drawLevelOverlay(g2);
            }
        }
    }

    private void drawPauseOverlay(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(0, 0, boardWidth, boardHeight);
        g2.setColor(new Color(255, 235, 80));
        g2.setFont(new Font("Arial", Font.BOLD, 42));
        String s = "T\u1EA0M D\u1EEANG";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, (boardWidth - fm.stringWidth(s)) / 2, boardHeight / 2 - 10);
        g2.setColor(new Color(180, 220, 255));
        g2.setFont(new Font("Arial", Font.PLAIN, 16));
        String s2 = "P / ENTER: ti\u1EBFp t\u1EE5c     ESC: v\u1EC1 menu";
        fm = g2.getFontMetrics();
        g2.drawString(s2, (boardWidth - fm.stringWidth(s2)) / 2, boardHeight / 2 + 30);
    }

    private void drawLevelOverlay(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRect(0, 0, boardWidth, boardHeight);
        g2.setColor(new Color(80, 220, 255));
        g2.setFont(new Font("Arial", Font.BOLD, 56));
        String s = "M\u00C0N " + level;
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, (boardWidth - fm.stringWidth(s)) / 2, boardHeight / 2);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.PLAIN, 18));
        String s2 = "+500 \u0111i\u1EC3m";
        fm = g2.getFontMetrics();
        g2.drawString(s2, (boardWidth - fm.stringWidth(s2)) / 2, boardHeight / 2 + 30);
        // Cảnh báo boss
        if (level % 5 == 0) {
            g2.setColor(new Color(255, 80, 200));
            g2.setFont(new Font("Arial", Font.BOLD, 26));
            String s3 = "BOSS XU\u1EA4T HI\u1EC6N!";
            fm = g2.getFontMetrics();
            g2.drawString(s3, (boardWidth - fm.stringWidth(s3)) / 2, boardHeight / 2 + 70);
        }
    }

    private void drawMenu(Graphics2D g2) {
        // Tiêu đề
        g2.setColor(new Color(255, 235, 80));
        g2.setFont(new Font("Arial", Font.BOLD, 48));
        String title = "PAC-MAN+";
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(title);
        g2.drawString(title, (boardWidth - tw) / 2, 110);

        g2.setColor(new Color(180, 180, 220));
        g2.setFont(new Font("Arial", Font.PLAIN, 14));
        String sub = "Ma \u0111\u1EB7t b\u1EABy - T\u1ED1c bi\u1EBFn - T\u00E0ng h\u00ECnh - \u0102n ma";
        fm = g2.getFontMetrics();
        g2.drawString(sub, (boardWidth - fm.stringWidth(sub)) / 2, 140);

        // Pac-Man minh hoạ
        g2.drawImage(pacmanRightImage, boardWidth / 2 - 24, 170, 48, 48, null);

        // High score
        g2.setColor(new Color(255, 200, 80));
        g2.setFont(new Font("Arial", Font.BOLD, 16));
        String hs = "K\u1EF6 L\u1EE4C: " + highScore;
        FontMetrics fmHs = g2.getFontMetrics();
        g2.drawString(hs, (boardWidth - fmHs.stringWidth(hs)) / 2, 240);

        // Achievements progress
        g2.setColor(new Color(200, 220, 255));
        g2.setFont(new Font("Arial", Font.PLAIN, 13));
        String ach = "Th\u00E0nh t\u1EF1u: " + achievements.unlockedCount() + "/" + achievements.totalCount();
        FontMetrics fmA = g2.getFontMetrics();
        g2.drawString(ach, (boardWidth - fmA.stringWidth(ach)) / 2, 258);

        // Sound state
        g2.setColor(SoundFx.isEnabled() ? new Color(120, 220, 120) : new Color(200, 100, 100));
        String snd = SoundFx.isEnabled()
                ? "[M] \u00C2m thanh: B\u1EACT"
                : "[M] \u00C2m thanh: T\u1EAET";
        FontMetrics fmS = g2.getFontMetrics();
        g2.drawString(snd, (boardWidth - fmS.stringWidth(snd)) / 2, 276);

        // Autoplay note
        g2.setColor(new Color(200, 200, 220));
        String ap = "[L] trong game: B\u1EADt/t\u1EAFt bot t\u1EF1 ch\u01A1i";
        FontMetrics fmAp = g2.getFontMetrics();
        g2.drawString(ap, (boardWidth - fmAp.stringWidth(ap)) / 2, 294);

        // Info hint
        g2.setColor(new Color(120, 220, 255));
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        String info = "[I] H\u01B0\u1EDBng d\u1EABn ma & skill";
        FontMetrics fmI = g2.getFontMetrics();
        g2.drawString(info, (boardWidth - fmI.stringWidth(info)) / 2, 312);

        // Lựa chọn độ khó
        g2.setFont(new Font("Arial", Font.BOLD, 22));
        int yStart = 348;
        for (int i = 0; i < difficultyNames.length; i++) {
            String label = difficultyNames[i];
            FontMetrics fmL = g2.getFontMetrics();
            int lw = fmL.stringWidth(label);
            int x = (boardWidth - lw) / 2;
            int y = yStart + i * 42;
            if (i == menuSelected) {
                g2.setColor(new Color(255, 235, 80));
                g2.drawString("> " + label + " <", x - 20, y);
            } else {
                g2.setColor(new Color(200, 200, 220));
                g2.drawString(label, x, y);
            }
        }

        // Hướng dẫn
        g2.setColor(new Color(150, 200, 255));
        g2.setFont(new Font("Arial", Font.PLAIN, 14));
        String[] help = {
            "M\u0168I T\u00CAN: di chuy\u1EC3n     T / SPACE: T\u1ED1c bi\u1EBFn (h\u1ED3i 10s)",
            "Double-tap h\u01B0\u1EDBng: Dash 1 \u00F4 (h\u1ED3i 5s)",
            "Ch\u1EA5m to: \u0103n ma 5s      Cherry h\u1ED3ng: t\u00E0ng h\u00ECnh 5s",
            "L\u00CAN/XU\u1ED0NG: ch\u1ECDn \u0111\u1ED9 kh\u00F3   ENTER: B\u1EAET \u0110\u1EA6U"
        };
        int hy = boardHeight - 90;
        for (String s : help) {
            FontMetrics fmH = g2.getFontMetrics();
            g2.drawString(s, (boardWidth - fmH.stringWidth(s)) / 2, hy);
            hy += 22;
        }
    }

    private void drawInfoScreen(Graphics2D g2) {
        InfoScreen.draw(g2, boardWidth, boardHeight, infoPage, InfoScreen.totalPages());
    }

    private void drawGameOverOverlay(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, boardWidth, boardHeight);
        g2.setColor(new Color(255, 90, 90));
        g2.setFont(new Font("Arial", Font.BOLD, 42));
        String s = "GAME OVER";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, (boardWidth - fm.stringWidth(s)) / 2, boardHeight / 2 - 20);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.PLAIN, 18));
        String s2 = "\u0110i\u1EC3m: " + score;
        fm = g2.getFontMetrics();
        g2.drawString(s2, (boardWidth - fm.stringWidth(s2)) / 2, boardHeight / 2 + 14);

        g2.setColor(new Color(255, 200, 80));
        String s2b = (score >= highScore && score > 0)
                ? "K\u1EF6 L\u1EE4C M\u1EDAI! " + highScore
                : "K\u1EF7 l\u1EE5c: " + highScore;
        fm = g2.getFontMetrics();
        g2.drawString(s2b, (boardWidth - fm.stringWidth(s2b)) / 2, boardHeight / 2 + 38);

        g2.setColor(new Color(180, 220, 255));
        String s3 = "ENTER: ch\u01A1i l\u1EA1i     ESC: v\u1EC1 menu";
        fm = g2.getFontMetrics();
        g2.drawString(s3, (boardWidth - fm.stringWidth(s3)) / 2, boardHeight / 2 + 70);
    }

    public void draw(Graphics2D g2) {

        // Pac-Man (nhấp nháy nhẹ khi đang tàng hình hoặc respawn invincible)
        boolean blinkSkip = invisibleTicksLeft > 0 && pacmanBlink;
        boolean respBlink = respawnInvincibleTicks > 0 && (respawnInvincibleTicks / 4) % 2 == 0;
        if (blinkSkip || respBlink) {
            // bỏ qua frame -> tạo hiệu ứng nháy
        } else {
            Composite oldComp = g2.getComposite();
            if (invisibleTicksLeft > 0) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            }
            drawPacman(g2);
            g2.setComposite(oldComp);
        }

        for (Block ghost : ghosts) {
            Image img;
            // Ghost trong chuồng hoặc đang penalty - vẽ mờ + nháy
            if (ghost.inHouse || ghost.respawnTicks > 0) {
                Composite oldC = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
                if (ghost.ghostType == 't') {
                    GhostRenderer.drawTrap(g2, ghost, tileSize, powerPelletPulse);
                } else if (ghost.ghostType == 'l') {
                    GhostRenderer.drawLime(g2, ghost, tileSize, powerPelletPulse);
                } else if (ghost.ghostType == 'm') {
                    GhostRenderer.drawMirror(g2, ghost, tileSize, powerPelletPulse);
                } else if (ghost.ghostType == 's') {
                    boolean sprinting = invisibleTicksLeft > 0 && (powerPelletPulse % 100) < 50;
                    GhostRenderer.drawStalker(g2, ghost, tileSize, powerPelletPulse, sprinting);
                } else {
                    g2.drawImage(ghost.image, ghost.x, ghost.y, ghost.width, ghost.height, null);
                }
                g2.setComposite(oldC);
                continue;
            }
            // Boss có viền tím + chữ "BOSS"
            if (ghost.isBoss) {
                Composite oldC = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
                // Aura đổi màu theo trạng thái
                Color aura;
                if (ghost.stunTicks > 0) aura = new Color(255, 230, 80); // vàng - stun
                else if (ghost.overheatCooldown > 0) aura = new Color(255, 120, 40); // cam - overheat
                else aura = new Color(180, 60, 220); // tím - bình thường
                g2.setColor(aura);
                int pad = 4 + (powerPelletPulse / 4) % 4;
                // Easy: 1.2x. Normal/Hard: 1.5x
                double scale = (difficulty == 0) ? 1.2 : 1.5;
                int drawW = (int)(ghost.width * scale);
                int drawH = (int)(ghost.height * scale);
                int drawX = ghost.x - (drawW - ghost.width) / 2;
                int drawY = ghost.y - (drawH - ghost.height) / 2;
                g2.fillOval(drawX - pad, drawY - pad,
                        drawW + pad * 2, drawH + pad * 2);
                g2.setComposite(oldC);
                g2.drawImage(ghost.image, drawX, drawY, drawW, drawH, null);
                g2.setColor(new Color(255, 100, 240));
                g2.setFont(new Font("Arial", Font.BOLD, 10));
                String label = "BOSS";
                if (ghost.stunTicks > 0) label = "CHO\u00C1NG";
                else if (ghost.overheatCooldown > 0) label = "M\u1EC6T M\u1ECEI";
                g2.drawString(label, drawX + 6, drawY - 2);
                continue;
            }
            if (ghost.eaten) {
                // chỉ vẽ "đôi mắt" khi đã bị ăn, đang về chuồng
                GhostRenderer.drawEyes(g2, ghost);
                continue;
            } else if (frightenedTicksLeft > 0 && ghost.ghostType != 't') {
                // các ma thường (không phải trap) chuyển sang trạng thái sợ
                // nhấp nháy 1.5s cuối
                if (frightenedTicksLeft < 30 && (frightenedTicksLeft / 4) % 2 == 0) {
                    img = ghost.image;
                } else {
                    img = scaredGhostImage;
                }
                g2.drawImage(img, ghost.x, ghost.y, ghost.width, ghost.height, null);
            } else if (ghost.ghostType == 't') {
                GhostRenderer.drawTrap(g2, ghost, tileSize, powerPelletPulse);
            } else if (ghost.ghostType == 'l') {
                GhostRenderer.drawLime(g2, ghost, tileSize, powerPelletPulse);
            } else if (ghost.ghostType == 'm') {
                GhostRenderer.drawMirror(g2, ghost, tileSize, powerPelletPulse);
            } else if (ghost.ghostType == 's') {
                boolean sprinting = invisibleTicksLeft > 0 && (powerPelletPulse % 100) < 50;
                GhostRenderer.drawStalker(g2, ghost, tileSize, powerPelletPulse, sprinting);
            } else {
                // Cruise Elroy aura cho Blinky
                if (ghost.ghostType == 'r' && isElroy()) {
                    Composite oldC = g2.getComposite();
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
                    g2.setColor(new Color(255, 60, 30));
                    int pad = 3 + (powerPelletPulse / 4) % 3;
                    g2.fillOval(ghost.x - pad, ghost.y - pad,
                            ghost.width + pad * 2, ghost.height + pad * 2);
                    g2.setComposite(oldC);
                }
                g2.drawImage(ghost.image, ghost.x, ghost.y, ghost.width, ghost.height, null);
            }
        }

        for (Block wall : walls) {
            g2.drawImage(wall.image, wall.x, wall.y, wall.width, wall.height, null);
        }

        // Arena Lockdown: vẽ tường điện ở border (map 1 only)
        if (currentMapIndex == 1 && arenaLevelTicks > 600) { // hiện cảnh báo từ 30s
            int phase = (arenaLevelTicks - 800) % 240;
            int countdownToOn = (arenaLevelTicks <= 800)
                    ? (800 - arenaLevelTicks)
                    : (phase < 160 ? -1 : (240 - phase));
            if (arenaLockdownActive) {
                // Tường điện sáng - viền sáng pulsate
                int alpha = 100 + (int)(80 * Math.sin(arenaLevelTicks * 0.3));
                g2.setColor(new Color(120, 200, 255, alpha));
                int t = 4;
                g2.fillRect(0, 0, boardWidth, t);
                g2.fillRect(0, boardHeight - t, boardWidth, t);
                g2.fillRect(0, 0, t, boardHeight);
                g2.fillRect(boardWidth - t, 0, t, boardHeight);
                // Cảnh báo
                g2.setColor(new Color(255, 80, 80, 200));
                g2.setFont(new Font("Arial", Font.BOLD, 14));
                g2.drawString("LOCKDOWN!", boardWidth / 2 - 40, 22);
            } else if (countdownToOn > 0 && countdownToOn < 60) {
                // 3s đếm ngược trước khi tường bật
                g2.setColor(new Color(255, 200, 80));
                g2.setFont(new Font("Arial", Font.PLAIN, 12));
                g2.drawString("Lockdown: " + (countdownToOn / 20 + 1) + "s",
                        boardWidth / 2 - 40, 22);
            }
        }

        // Bom do trap ghost rải
        for (Block bomb : bombs) {
            drawBomb(g2, bomb);
        }

        // Particles (nổ, teleport)
        drawParticles(g2);

        // Trái cây tàng hình (dùng cherry image, viền hồng để phân biệt)
        if (specialFruit != null) {
            g2.setColor(new Color(255, 105, 180));
            g2.fillOval(specialFruit.x - 2, specialFruit.y - 2,
                    specialFruit.width + 4, specialFruit.height + 4);
            g2.drawImage(specialFruit.image, specialFruit.x, specialFruit.y,
                    specialFruit.width, specialFruit.height, null);
        }

        g2.setColor(Color.WHITE);
        for (Block food : foods) {
            g2.fillRect(food.x, food.y, food.width, food.height);
        }

        // Power pellets - chấm to nhấp nháy
        boolean pulseOn = (powerPelletPulse / 6) % 2 == 0;
        if (pulseOn) {
            g2.setColor(new Color(255, 230, 120));
        } else {
            g2.setColor(new Color(255, 200, 60));
        }
        for (Block pellet : powerPellets) {
            g2.fillOval(pellet.x, pellet.y, pellet.width, pellet.height);
        }

        //score + HUD
        g2.setFont(new Font("Arial", Font.PLAIN, 16));
        if (gameState == STATE_GAME_OVER) {
            // overlay được vẽ ở paintComponent
        }
        g2.setColor(Color.WHITE);
        g2.drawString("M\u00E0n " + level + "  Score: " + score + "  Best: " + highScore, tileSize / 2, tileSize / 2);

        // Indicator mode AI (chấm nhỏ, trên cùng giữa)
        if (frightenedTicksLeft > 0) {
            g2.setColor(new Color(120, 180, 255));
        } else if (aiMode == MODE_SCATTER) {
            g2.setColor(new Color(120, 220, 120));
        } else {
            g2.setColor(new Color(255, 100, 100));
        }
        g2.fillOval(boardWidth / 2 - 4, tileSize / 2 - 12, 8, 8);

        // Auto-play badge
        if (autoPlay) {
            g2.setColor(new Color(80, 220, 255));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("AUTO", boardWidth / 2 + 10, tileSize / 2 - 4);
        }

        // Lives bằng icon pacman (cap 5 icons, dư hiện text +N)
        // TEST mode: hiện badge ∞ thay vì 99 icon
        int iconSize = 18;
        if (isTestMode()) {
            g2.setColor(new Color(120, 220, 255));
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            String tt = "TEST \u221E"; // infinity symbol
            FontMetrics fmT = g2.getFontMetrics();
            g2.drawString(tt, boardWidth - tileSize / 2 - fmT.stringWidth(tt),
                    tileSize / 2);
        } else {
            int displayedIcons = Math.min(lives, 5);
            int lx = boardWidth - tileSize / 2 - displayedIcons * (iconSize + 4);
            for (int i = 0; i < displayedIcons; i++) {
                g2.drawImage(pacmanRightImage,
                        lx + i * (iconSize + 4),
                        tileSize / 2 - iconSize + 4,
                        iconSize, iconSize, null);
            }
            if (lives > 5) {
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Arial", Font.BOLD, 14));
                g2.drawString("x" + lives, lx - 30, tileSize / 2);
            }
        }

        // HUD teleport
        String tpInfo;
        int barW = 110, barH = 8;
        int tpBarX = tileSize / 2;
        int tpBarY = boardHeight - tileSize / 4 - barH - 14;
        if (teleportCooldownTicks <= 0) {
            tpInfo = "[T] T\u1ED1c bi\u1EBFn: S\u1EB4N S\u00C0NG";
            g2.setColor(new Color(80, 220, 120));
        } else {
            tpInfo = "[T] T\u1ED1c bi\u1EBFn: " + (teleportCooldownTicks / 20 + 1) + "s";
            g2.setColor(new Color(220, 180, 80));
        }
        g2.drawString(tpInfo, tileSize / 2, boardHeight - tileSize / 4);
        // bar teleport
        float tpProgress = teleportCooldownTicks <= 0 ? 1f : 1f - teleportCooldownTicks / (float) teleportCooldownMax();
        g2.setColor(new Color(40, 40, 60));
        g2.fillRect(tpBarX, tpBarY, barW, barH);
        g2.setColor(teleportCooldownTicks <= 0 ? new Color(80, 220, 120) : new Color(220, 180, 80));
        g2.fillRect(tpBarX, tpBarY, (int) (barW * tpProgress), barH);

        // HUD dash
        int dashBarX = tpBarX + barW + 18;
        int dashBarY = tpBarY;
        String dashInfo = dashCooldownTicks <= 0
                ? "[2x] Dash: OK"
                : "[2x] Dash: " + (dashCooldownTicks / 20 + 1) + "s";
        g2.setColor(dashCooldownTicks <= 0 ? new Color(180, 220, 255) : new Color(150, 150, 180));
        g2.drawString(dashInfo, dashBarX, boardHeight - tileSize / 4);
        float dashProgress = dashCooldownTicks <= 0 ? 1f : 1f - dashCooldownTicks / (float) dashCooldownMax();
        g2.setColor(new Color(40, 40, 60));
        g2.fillRect(dashBarX, dashBarY, barW, barH);
        g2.setColor(dashCooldownTicks <= 0 ? new Color(120, 180, 255) : new Color(100, 100, 130));
        g2.fillRect(dashBarX, dashBarY, (int) (barW * dashProgress), barH);

        // HUD invisibility (ngoài cùng phải)
        if (invisibleTicksLeft > 0) {
            int inX = boardWidth - barW - tileSize / 2;
            int inY = boardHeight - tileSize / 4;
            g2.setColor(new Color(255, 105, 180));
            g2.drawString("T\u00C0NG H\u00CCNH: " + (invisibleTicksLeft / 20 + 1) + "s", inX, inY);
            g2.fillRect(inX, inY - barH - 14, (int) (barW * (invisibleTicksLeft / 100f)), barH);
            g2.setColor(new Color(80, 30, 60));
            g2.drawRect(inX, inY - barH - 14, barW, barH);
        }

        // HUD frightened (ăn được ma) - đặt trên Tăng hình bar 1 dòng
        if (frightenedTicksLeft > 0) {
            int frX = boardWidth - barW - tileSize / 2;
            int frY = boardHeight - tileSize / 4 - barH - 30;
            g2.setColor(new Color(120, 180, 255));
            g2.drawString("\u0102N MA: " + (frightenedTicksLeft / 20 + 1) + "s", frX, frY);
            int max = frightenedDurationTicks();
            g2.fillRect(frX, frY - barH - 14, (int) (barW * (frightenedTicksLeft / (float) max)), barH);
            g2.setColor(new Color(40, 60, 100));
            g2.drawRect(frX, frY - barH - 14, barW, barH);
        }

        // Combo flash điểm thưởng (200/400/800/1600)
        if (comboFlashTicks > 0) {
            float alpha = Math.min(1f, comboFlashTicks / 30f);
            Composite oldC = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(new Color(120, 220, 255));
            g2.setFont(new Font("Arial", Font.BOLD, 20));
            int yOff = 30 - comboFlashTicks; // bay lên
            g2.drawString("+" + comboFlashScore, comboFlashX, comboFlashY - yOff);
            g2.setComposite(oldC);
        }

        // Achievement toasts
        drawAchievementToasts(g2);

        // Mirror swap warning flash
        if (mirrorSwapWarning > 0) {
            float a = (mirrorSwapWarning % 6 < 3) ? 0.25f : 0.05f;
            Composite oldC = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(new Color(255, 100, 200));
            g2.fillRect(0, 0, boardWidth, boardHeight);
            g2.setComposite(oldC);
            g2.setColor(new Color(255, 200, 240));
            g2.setFont(new Font("Arial", Font.BOLD, 18));
            String s = "MIRROR SWAP!";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(s, (boardWidth - fm.stringWidth(s)) / 2, 50);
        }
    }

    private void drawAchievementToasts(Graphics2D g2) {
        java.util.List<Achievements.Toast> toasts = achievements.activeToasts();
        int y = 70;
        for (Achievements.Toast t : toasts) {
            int total = t.totalTicks > 0 ? t.totalTicks : 100;
            int elapsed = total - t.ticksLeft;
            // Slide-in trong 12 tick đầu, hold ở giữa, fade-out 30 tick cuối
            int w = 240, h = 56;
            int targetX = boardWidth - w - 12;
            int slideInTicks = 12;
            int fadeOutTicks = 30;
            int x;
            float alpha;
            if (elapsed < slideInTicks) {
                // ease-out: x từ ngoài (boardWidth) -> targetX
                float p = elapsed / (float) slideInTicks;
                p = 1f - (1f - p) * (1f - p); // ease-out quad
                x = (int) (boardWidth - p * (boardWidth - targetX));
                alpha = p;
            } else if (t.ticksLeft < fadeOutTicks) {
                // Slide-out + fade
                float p = t.ticksLeft / (float) fadeOutTicks;
                x = (int) (targetX + (1f - p) * 30); // trượt sang phải nhẹ
                alpha = p;
            } else {
                x = targetX;
                alpha = 1f;
            }

            Composite oldC = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

            // Glow viền
            g2.setColor(new Color(255, 215, 90, 80));
            g2.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 14, 14);
            // Background
            g2.setColor(new Color(20, 30, 50, 240));
            g2.fillRoundRect(x, y, w, h, 12, 12);
            g2.setColor(new Color(255, 215, 90));
            g2.drawRoundRect(x, y, w, h, 12, 12);
            // Icon trophy bên trái
            g2.setFont(new Font("Arial", Font.BOLD, 26));
            g2.drawString("\u2605", x + 8, y + 32);
            // Tiêu đề
            g2.setColor(new Color(255, 215, 90));
            g2.setFont(new Font("Arial", Font.BOLD, 13));
            g2.drawString("TH\u00C0NH T\u1EF0U", x + 38, y + 16);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString(t.title, x + 38, y + 32);
            // Mô tả
            g2.setColor(new Color(200, 220, 240));
            g2.setFont(new Font("Arial", Font.PLAIN, 11));
            g2.drawString(t.desc, x + 38, y + 48);

            g2.setComposite(oldC);
            y += h + 8;
        }
    }

    // Vẽ Pac-Man với animation miệng đóng/mở
    private void drawPacman(Graphics2D g2) {
        int x = pacman.x, y = pacman.y, w = pacman.width, h = pacman.height;
        int[] openAngles = { 0, 25, 45, 25 };
        int open = openAngles[mouthFrame & 3];
        int startAngle;
        switch (pacman.direction) {
            case 'U': startAngle = 90 + open; break;
            case 'D': startAngle = 270 + open; break;
            case 'L': startAngle = 180 + open; break;
            default:  startAngle = 0 + open; break; // R hoặc chưa di chuyển
        }
        int extent = 360 - 2 * open;
        g2.setColor(new Color(255, 230, 70));
        g2.fillArc(x, y, w, h, startAngle, extent);
        // mắt
        g2.setColor(Color.BLACK);
        int ex, ey = y + h / 4;
        if (pacman.direction == 'U') { ex = x + w / 4; ey = y + h / 2; }
        else if (pacman.direction == 'D') { ex = x + w / 4; }
        else if (pacman.direction == 'L') { ex = x + w / 4; }
        else { ex = x + 3 * w / 5; }
        g2.fillOval(ex, ey, 4, 4);
    }

    // Cac ham ve ghost (Trap/Lime/Mirror/Stalker/Eyes) da tach sang GhostRenderer.java

    // Vẽ bom (logic da tach sang BombRenderer.java)
    private void drawBomb(Graphics2D g2, Block bomb) {
        ArrayList<int[]> tiles = bomb.explosionTicks > 0
                ? explosionTilesAt(bomb.x, bomb.y) : null;
        BombRenderer.draw(g2, bomb, tileSize, powerPelletPulse, tiles);
    }

    // ============================================================
    // ==================  GAME LOGIC (move tick)  ================
    // ============================================================

    public void move() {
        if (autoPlay) runAutoPlay();

        // Lime Ghost từ trường: pacman trong 4 ô của lime active -> bị slow 15-20%
        inLimeField = false;
        for (Block g : ghosts) {
            if (g.ghostType != 'l' || g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
            long dx = g.x - pacman.x, dy = g.y - pacman.y;
            long limit = (long)(4 * tileSize) * (long)(4 * tileSize);
            if (dx * dx + dy * dy < limit) { inLimeField = true; break; }
        }
        // Apply slow nếu trong từ trường: skip 1/5 tick (~20%)
        if (inLimeField && (powerPelletPulse % 5 == 0) && invisibleTicksLeft <= 0) {
            // skip frame movement bằng cách 0 velocity tạm 1 frame
            pacman.velocityX = 0;
            pacman.velocityY = 0;
        }

        // Mirror Ghost: cứ mỗi 12s đổi vị trí pacman <-> mirror.
        // 1.5s warning trước swap (man hinh nhap nhay), 1s bat tu sau swap.
        if (mirrorPostSwapInvincible > 0) mirrorPostSwapInvincible--;
        for (Block g : ghosts) {
            if (g.ghostType != 'm' || g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
            // AI Budget: hoãn swap nếu boss <= 3 ô khỏi pacman
            boolean bossNearby = false;
            for (Block b : ghosts) {
                if (!b.isBoss || b.eaten || b.respawnTicks > 0) continue;
                long ddx = b.x - pacman.x, ddy = b.y - pacman.y;
                if (ddx*ddx + ddy*ddy < (3L * tileSize) * (3L * tileSize)) bossNearby = true;
            }
            if (bossNearby) continue;

            if (g.bombCooldown > 0) {
                g.bombCooldown--;
                // Warning 1.5s trước
                if (g.bombCooldown == 30) {
                    mirrorSwapWarning = 30;
                    // Phản Pháo lv3 Hard / TEST: bất tử 2.5s (1.5s trước + 1s sau swap)
                    if (hasBuffPhanPhao()) {
                        mirrorPostSwapInvincible = 50; // 1.5s warning + 1s sau
                    }
                }
            } else {
                // SWAP - hoán đổi vị trí pacman và mirror
                int tmpX = pacman.x, tmpY = pacman.y;
                pacman.x = g.x; pacman.y = g.y;
                g.x = tmpX; g.y = tmpY;
                spawnExplosion(pacman.x + pacman.width / 2, pacman.y + pacman.height / 2);
                SoundFx.playTeleport();
                lastDodgeWindowEnd = arenaLevelTicks;
                // Hard scaling lv5+: bất tử 1s sau swap (legacy)
                if (mirrorPostSwapInvincible == 0) {
                    mirrorPostSwapInvincible = (difficulty == 2 && level == 3) ? 20 : 20;
                }
                g.bombCooldown = 240; // 12s đến lần swap kế
                mirrorSwapWarning = 0;
            }
        }
        if (mirrorSwapWarning > 0) mirrorSwapWarning--;

        // Arena Lockdown: trên map 1 (open arena), sau 40s mở chu kỳ 8s on / 4s off
        arenaLevelTicks++;
        if (currentMapIndex == 1 && arenaLevelTicks > 800) {
            int phase = (arenaLevelTicks - 800) % 240; // chu kỳ 12s = 240 tick
            arenaLockdownActive = phase < 160; // 8s on, 4s off
        } else {
            arenaLockdownActive = false;
        }
        // Pacman chạm tường điện -> chết (test mode bất tử)
        if (arenaLockdownActive && invisibleTicksLeft <= 0 && respawnInvincibleTicks <= 0
                && !isTestMode()) {
            int margin = 4;
            if (pacman.x <= margin || pacman.x + pacman.width >= boardWidth - margin
                || pacman.y <= margin || pacman.y + pacman.height >= boardHeight - margin) {
                lives -= 1;
                diedThisLevel = true;
                SoundFx.playDeath();
                if (lives == 0) {
                    gameOver = true;
                    gameState = STATE_GAME_OVER;
                    maybeUpdateHighScore();
                    return;
                }
                resetPositions();
                respawnInvincibleTicks = respawnInvincibleMax();
                return;
            }
        }

        // Buffered turn: thử áp dụng hướng pending mỗi tick
        if (pendingDirection != ' ' && !autoPlay) {
            int nx = pacman.x, ny = pacman.y;
            if (pendingDirection == 'U') ny -= tileSize / 4;
            else if (pendingDirection == 'D') ny += tileSize / 4;
            else if (pendingDirection == 'L') nx -= tileSize / 4;
            else if (pendingDirection == 'R') nx += tileSize / 4;
            if (canMoveTo(nx, ny)) {
                pacman.direction = pendingDirection;
                pacman.updateVelocity();
                if (pacman.direction == 'U')      pacman.image = pacmanUpImage;
                else if (pacman.direction == 'D') pacman.image = pacmanDownImage;
                else if (pacman.direction == 'L') pacman.image = pacmanLeftImage;
                else if (pacman.direction == 'R') pacman.image = pacmanRightImage;
                pendingDirection = ' ';
            }
        }
        // ==== Cập nhật cooldown / timers ====
        if (teleportCooldownTicks > 0) teleportCooldownTicks--;
        // Linh Hồn Kháng Cự (Hard lv2): trong từ trường Lime -> dash hồi gấp đôi
        if (dashCooldownTicks > 0) {
            dashCooldownTicks--;
            if (hasBuffLinhHon() && inLimeField && dashCooldownTicks > 0) {
                dashCooldownTicks--;
            }
        }
        if (respawnInvincibleTicks > 0) respawnInvincibleTicks--;
        powerPelletPulse++;
        if (teleportExitTicks > 0) teleportExitTicks--;
        if (levelTransitionTicks > 0) levelTransitionTicks--;
        achievements.tick();
        // chase/scatter cycle (chỉ chạy khi không frightened)
        if (frightenedTicksLeft <= 0) {
            int prevMode = aiMode;
            updateAiMode();
            if (prevMode != aiMode) {
                // Đổi pha -> ép ma quay đầu
                for (Block g : ghosts) {
                    if (!g.eaten && g.ghostType != 't') {
                        g.updateDirection(oppositeDir(g.direction));
                    }
                }
            }
        }
        // animation miệng pacman: chỉ chạy khi đang di chuyển
        if (pacman.velocityX != 0 || pacman.velocityY != 0) {
            mouthFrame++;
        }
        if (frightenedTicksLeft > 0) {
            frightenedTicksLeft--;
            if (frightenedTicksLeft == 0) eatGhostCombo = 0;
        }
        if (comboFlashTicks > 0) comboFlashTicks--;
        if (invisibleTicksLeft > 0) {
            invisibleTicksLeft--;
            pacmanBlink = !pacmanBlink;
        } else {
            pacmanBlink = false;
        }
        if (specialFruit == null) {
            specialFruitSpawnTimer--;
            if (specialFruitSpawnTimer <= 0) {
                spawnSpecialFruit();
                specialFruitSpawnTimer = initialFruitTimerScaled() + random.nextInt(initialFruitTimerScaled());
            }
        }
        updateParticles();

        if (rageTicks > 0) rageTicks--;
        pacman.x += pacman.velocityX;
        pacman.y += pacman.velocityY;
        // Hào Quang Thịnh Nộ: thêm 30% step (mỗi 3 tick đi thêm 1)
        // Check wall trước, không thêm step nếu sẽ kẹt
        if (rageTicks > 0 && (powerPelletPulse % 3 == 0)
                && (pacman.velocityX != 0 || pacman.velocityY != 0)) {
            int extraX = pacman.x + pacman.velocityX;
            int extraY = pacman.y + pacman.velocityY;
            // Probe ô đích, không thực hiện step phụ nếu va tường
            Block probe = new Block(null, extraX, extraY, pacman.width, pacman.height);
            boolean willHitWall = false;
            for (Block w : walls) {
                if (collision(probe, w)) { willHitWall = true; break; }
            }
            if (!willHitWall) {
                pacman.x = extraX;
                pacman.y = extraY;
            }
        }

        // Tunnel wrap-around (giống Pac-Man gốc)
        if (pacman.x + pacman.width <= 0) {
            pacman.x = boardWidth - pacman.width;
        } else if (pacman.x >= boardWidth) {
            pacman.x = 0;
        }

        //check wall collisions
        for (Block wall : walls) {
            if (collision(pacman, wall)) {
                pacman.x -= pacman.velocityX;
                pacman.y -= pacman.velocityY;
                break;
            }
        }

        //check ghost collisions
        for (Block ghost : ghosts) {
            // Ghost đang trong chuồng -> chưa kích hoạt
            if (ghost.inHouse) continue;
            // Ghost đang chờ tái xuất (penalty time sau khi bị ăn)
            if (ghost.respawnTicks > 0) {
                ghost.respawnTicks--;
                continue;
            }

            // Ghost đã bị ăn -> đang về chuồng, không gây sát thương, đi nhanh
            if (ghost.eaten) {
                // Tới startX/startY thì tái sinh nhưng phải chờ penalty
                if (Math.abs(ghost.x - ghost.startX) < tileSize / 2 &&
                    Math.abs(ghost.y - ghost.startY) < tileSize / 2) {
                    ghost.eaten = false;
                    ghost.reset();
                    ghost.respawnTicks = 60; // chờ 3s mới hoạt động lại
                    // Pick direction hợp lệ ngay sau respawn để không stuck
                    char d = pickInitialGhostDir(ghost);
                    ghost.direction = d;
                    ghost.updateVelocity();
                }
                // Đi nhanh về chuồng
                int gx = ghost.x, gy = ghost.y;
                int tgtX = ghost.startX, tgtY = ghost.startY;
                int sx = Integer.signum(tgtX - gx);
                int sy = Integer.signum(tgtY - gy);
                ghost.x += sx * (tileSize / 2);
                ghost.y += sy * (tileSize / 2);
                continue;
            }

            // Va chạm pacman <-> ghost
            // Va chạm pacman <-> ghost
            if (invisibleTicksLeft <= 0 && respawnInvincibleTicks <= 0
                    && mirrorPostSwapInvincible <= 0 && !isTestMode()
                    && collision(ghost, pacman)) {
                // Boss frightened behavior theo difficulty:
                // Easy: bị stun 2s -> ăn được bằng Teleport Frag (collision pacman thường vẫn chết)
                // Normal: giảm 15% tốc 5s (đã handle ở bossSlow)
                // Hard: miễn nhiễm hoàn toàn
                boolean canEatBoss = ghost.isBoss && difficulty == 0 && ghost.stunTicks > 0;
                if (frightenedTicksLeft > 0 && ghost.ghostType != 't'
                        && (!ghost.isBoss || canEatBoss)) {
                    // Pac-Man ăn được ghost (boss miễn nhiễm)
                    ghost.eaten = true;
                    int bonus = 200 << Math.min(eatGhostCombo, 3); // 200/400/800/1600
                    score += bonus;
                    eatGhostCombo++;
                    ghostsEatenThisFrightened++;
                    achievements.unlock(Achievements.ID_FIRST_BLOOD,
                        "L\u1EA7n \u0103n ma \u0111\u1EA7u ti\u00EAn",
                        "B\u1EAFt \u0111\u01B0\u1EE3c con ma \u0111\u1EA7u ti\u00EAn!");
                    if (ghostsEatenThisFrightened >= 4) {
                        achievements.unlock(Achievements.ID_GHOST_FEAST,
                            "\u0102n s\u1EA1ch ma",
                            "\u0102n c\u1EA3 4 ma trong 1 l\u1EA7n!");
                    }
                    if (bonus >= 1600) {
                        achievements.unlock(Achievements.ID_GHOST_EATER,
                            "Ghost Eater",
                            "Combo \u0103n ma \u0111\u1EA1t m\u1ED1c 1600 \u0111i\u1EC3m!");
                    }
                    comboFlashScore = bonus;
                    comboFlashTicks = 30;
                    comboFlashX = ghost.x;
                    comboFlashY = ghost.y;
                    SoundFx.playEatGhost();
                    spawnExplosion(ghost.x + ghost.width / 2, ghost.y + ghost.height / 2);
                    continue;
                }
                lives -= 1;
                diedThisLevel = true;
                SoundFx.playDeath();
                if (lives == 0) {
                    gameOver = true;
                    gameState = STATE_GAME_OVER;
                    maybeUpdateHighScore();
                    return;
                }
                resetPositions();
                respawnInvincibleTicks = respawnInvincibleMax();
                aiMode = MODE_SCATTER;       // ép ghost scatter để giãn ra
                aiModeTicksLeft = 80;
                // Easy lv4 / TEST - Khiên Thần: ép tất cả ma về chuồng
                if (hasBuffKhienThan()) {
                    for (Block g : ghosts) {
                        if (!g.eaten && !g.isBoss) {
                            g.reset();
                            g.respawnTicks = 60;
                        }
                    }
                }
            }

            if (ghost.y == tileSize*9 && ghost.direction != 'U' && ghost.direction != 'D') {
                ghost.updateDirection('U');
            }

            // ==== AI: chọn hướng tại ngã rẽ dựa trên ghostType ====
            if (isAtTileCenter(ghost)) {
                // Anti-stuck: nếu velocity = 0, chắc chắn pick direction mới
                if (ghost.velocityX == 0 && ghost.velocityY == 0) {
                    char d = pickInitialGhostDir(ghost);
                    ghost.direction = d;
                    ghost.updateVelocity();
                }
                char chosen = chooseGhostDirection(ghost);
                if (chosen != ' ') {
                    if (chosen != ghost.direction || ghost.velocityX == 0 && ghost.velocityY == 0) {
                        ghost.updateDirection(chosen);
                    }
                }
            }

            // Boss bị stun -> đứng yên, không di chuyển
            if (ghost.stunTicks > 0) {
                ghost.stunTicks--;
                continue;
            }

            // Ma sợ -> di chuyển chậm hơn (skip xen kẽ qua biến lớp)
            boolean slow = (frightenedTicksLeft > 0 && ghost.ghostType != 't');
            // Cruise Elroy: Blinky tăng tốc khi food còn ít
            boolean cruiseElroy = ghost.ghostType == 'r' && !slow && !ghost.eaten && isElroy();
            // Ghost thường (không Elroy, không trap) chậm hơn pacman ~12.5% (skip 1/8 tick)
            boolean normalSlow = !cruiseElroy && !slow && ghost.ghostType != 't' && !ghost.isBoss
                              && ghostSlowFactor() > 0
                              && (powerPelletPulse % Math.max(2, (int)Math.round(1.0/ghostSlowFactor()))) == 0;
            // Boss chậm hơn pacman 20% (Normal) hoặc bằng pacman (Hard)
            boolean bossSlow = ghost.isBoss && !slow && difficulty != 2
                            && (powerPelletPulse % 5 == 0);
            // Boss bị giảm tốc 15% trong frightened (Normal mode)
            if (ghost.isBoss && frightenedTicksLeft > 0 && difficulty == 1
                && (powerPelletPulse % 7 == 0)) {
                bossSlow = true;
            }
            int steps = 1;
            if (cruiseElroy) steps = 2;
            if (normalSlow || bossSlow) steps = 0;
            // Hard mode: Boss nhanh hơn pacman 5% -> mỗi 20 tick đi 1 step phụ
            if (ghost.isBoss && difficulty == 2 && !slow && (powerPelletPulse % 20 == 0)) {
                steps = 2;
            }
            // Stalker phase sprint khi pacman tàng hình:
            // 2.5s nhanh (50 tick) -> 2.5s slow. AI Budget Quy tắc 2.
            if (ghost.ghostType == 's' && !slow && invisibleTicksLeft > 0) {
                int phase = (powerPelletPulse % 100); // chu kỳ 5s
                if (phase < 50 && (powerPelletPulse % 5 == 0)) {
                    steps = 2; // sprint +20% (skip 0, 1 trong 5 tick có 2 step)
                }
            }
            // Boss Overheat (Hard): rượt liên tục 20s -> mệt mỏi 3s slow 10%
            if (ghost.isBoss && difficulty == 2) {
                if (ghost.overheatCooldown > 0) {
                    ghost.overheatCooldown--;
                } else {
                    ghost.overheatTicks++;
                    if (ghost.overheatTicks >= 400) { // 20s @ 20Hz
                        ghost.overheatTicks = 0;
                        ghost.overheatCooldown = 60; // 3s mệt mỏi
                    }
                }
                // Đang overheat -> skip 1/10 tick (10% slow)
                boolean bossOverheat = ghost.overheatCooldown > 0 && (powerPelletPulse % 10 == 0);
                if (bossOverheat) steps = 0;
            }
            if (!slow || (powerPelletPulse % 2 == 0)) {
                for (int s = 0; s < steps; s++) {
                    ghost.x += ghost.velocityX;
                    ghost.y += ghost.velocityY;

                    // Tunnel wrap - chỉ ở row 9 (tunnel duy nhất)
                    int gRow = ghost.y / tileSize;
                    if (gRow == 9) {
                        if (ghost.x + ghost.width <= 0) ghost.x = boardWidth - ghost.width;
                        else if (ghost.x >= boardWidth) ghost.x = 0;
                    }

                    boolean hit = false;
                    for (Block wall : walls) {
                        if (collision(ghost, wall)) {
                            ghost.x -= ghost.velocityX;
                            ghost.y -= ghost.velocityY;
                            char newDirection = directions[random.nextInt(4)];
                            ghost.updateDirection(newDirection);
                            hit = true;
                            break;
                        }
                    }
                    // Out-of-bounds bảo vệ (không phải row tunnel)
                    if (!hit && (ghost.x < -ghost.width || ghost.x > boardWidth)) {
                        ghost.x -= ghost.velocityX;
                        ghost.y -= ghost.velocityY;
                        char newDirection = directions[random.nextInt(4)];
                        ghost.updateDirection(newDirection);
                        hit = true;
                    }
                    if (hit) break;
                }
            }

            // Anti-stuck: nếu ghost không di chuyển 60 tick liên tục, thử ép quay đầu / nhảy sang ô khác
            if (ghost.x == ghost.lastX && ghost.y == ghost.lastY) {
                ghost.stuckTicks++;
                if (ghost.stuckTicks > 60) {
                    // Tìm ô open lân cận (không trùng vị trí hiện tại)
                    int[][] offsets = { {tileSize, 0}, {-tileSize, 0}, {0, tileSize}, {0, -tileSize} };
                    for (int[] o : offsets) {
                        int nx = ghost.x + o[0], ny = ghost.y + o[1];
                        if (nx < 0 || ny < 0 || nx + tileSize > boardWidth || ny + tileSize > boardHeight) continue;
                        if (!wallAt(nx, ny)) {
                            ghost.x = nx; ghost.y = ny;
                            char d = pickInitialGhostDir(ghost);
                            ghost.direction = d;
                            ghost.updateVelocity();
                            break;
                        }
                    }
                    ghost.stuckTicks = 0;
                }
            } else {
                ghost.stuckTicks = 0;
                ghost.lastX = ghost.x;
                ghost.lastY = ghost.y;
            }

            // Trap ghost rải bom định kỳ (~3s/lần) - bỏ qua khi pacman tàng hình
            if (ghost.ghostType == 't') {
                if (ghost.bombCooldown > 0) {
                    ghost.bombCooldown--;
                } else if (invisibleTicksLeft <= 0) {
                    placeBomb(ghost);
                    ghost.bombCooldown = ghostBombInterval() + random.nextInt(20);
                } else {
                    // pacman tàng hình -> trì hoãn ngắn
                    ghost.bombCooldown = 10;
                }
            }
        }

        //check bomb fuse + explosion damage
        Iterator<Block> bIt = bombs.iterator();
        while (bIt.hasNext()) {
            Block bomb = bIt.next();

            if (bomb.explosionTicks > 0) {
                // đang trong vùng nổ
                bomb.explosionTicks--;
                ArrayList<int[]> tiles = explosionTilesAt(bomb.x, bomb.y);

                // Vùng nổ giết ma (kể cả trap ghost tự nó). Boss miễn nhiễm.
                // Hard mode: bom KHÔNG hại ma khác - chỉ nhắm pacman
                if (difficulty != 2) {
                    for (Block g : ghosts) {
                        if (g.isBoss || g.eaten || g.inHouse || g.respawnTicks > 0) continue;
                        for (int[] t : tiles) {
                            if (blockOverlapsTile(g, t[0], t[1])) {
                                g.eaten = true;
                                score += 100;
                                spawnExplosion(g.x + g.width / 2, g.y + g.height / 2);
                                break;
                            }
                        }
                    }
                }

                if (invisibleTicksLeft <= 0 && respawnInvincibleTicks <= 0 && !isTestMode()) {
                    for (int[] t : tiles) {
                        if (blockOverlapsTile(pacman, t[0], t[1])) {
                            lives -= 1;
                            diedThisLevel = true;
                            SoundFx.playDeath();
                            if (lives == 0) {
                                gameOver = true;
                                gameState = STATE_GAME_OVER;
                                maybeUpdateHighScore();
                                return;
                            }
                            resetPositions(); // đã clear bombs nên không gọi bIt.remove()
                            respawnInvincibleTicks = respawnInvincibleMax();
                            aiMode = MODE_SCATTER;
                            aiModeTicksLeft = 80;
                            return;
                        }
                    }
                }
                if (bomb.explosionTicks <= 0) {
                    bIt.remove();
                }
                continue;
            }

            // chưa nổ - chạm trực tiếp gây nổ tức thì
            if (collision(pacman, bomb)) {
                bomb.fuse = 0;
            }
            if (bomb.fuse > 0) {
                bomb.fuse--;
                continue;
            }

            // FUSE = 0 -> kích nổ
            int cx = bomb.x + bomb.width / 2;
            int cy = bomb.y + bomb.height / 2;
            spawnExplosion(cx, cy);
            // particles ở 4 hướng
            ArrayList<int[]> tiles = explosionTilesAt(bomb.x, bomb.y);
            for (int[] t : tiles) {
                spawnExplosion(t[0] + tileSize / 2, t[1] + tileSize / 2);
            }
            SoundFx.playExplosion();
            bomb.explosionTicks = 8; // hiện vùng nổ ~0.4s
        }

        //check food collision
        Block foodEaten = null;
        for (Block food : foods) {
            if (collision(pacman, food)) {
                foodEaten = food;
                score += 10;
            }
        }
        if (foodEaten != null) {
            foods.remove(foodEaten);
            foodEatenCount++;
            SoundFx.playEatFood();
            // Release ma trong chuồng nếu đủ ngưỡng
            for (Block g : ghosts) {
                if (g.inHouse && foodEatenCount >= g.releaseFoodCount) {
                    g.inHouse = false;
                    // Force chọn hướng đầu để khỏi stuck
                    char d = pickInitialGhostDir(g);
                    g.direction = d;
                    g.updateVelocity();
                }
            }
            // Normal lv4 / TEST - Nạp Đạn: mỗi 30 food giảm 2s cooldown skill
            if (hasBuffNapDan() && foodEatenCount % 30 == 0) {
                teleportCooldownTicks = Math.max(0, teleportCooldownTicks - 40);
                dashCooldownTicks = Math.max(0, dashCooldownTicks - 40);
            }
        }

        //check power pellet collision -> ăn ma 5s
        Block pelletEaten = null;
        for (Block pellet : powerPellets) {
            if (collision(pacman, pellet)) {
                pelletEaten = pellet;
                break;
            }
        }
        if (pelletEaten != null) {
            powerPellets.remove(pelletEaten);
            frightenedTicksLeft = frightenedDurationTicks();
            eatGhostCombo = 0;
            ghostsEatenThisFrightened = 0;
            score += 50;
            SoundFx.playFruit();
            // Hard lv4 / TEST - Hào Quang Thịnh Nộ: pacman tăng 30% tốc 3s
            if (hasBuffHaoQuang()) {
                rageTicks = 60;
            }
            // ép ghost quay đầu (kiểu Pac-Man gốc) + boss-easy bị stun 2s
            for (Block g : ghosts) {
                if (!g.eaten && g.ghostType != 't') {
                    g.updateDirection(oppositeDir(g.direction));
                }
                // Easy: Boss bị stun 2s khi pacman ăn pellet
                if (g.isBoss && difficulty == 0 && !g.eaten) {
                    g.stunTicks = 40; // 2s @ 20Hz
                }
            }
        }

        //check special fruit collision -> tàng hình 5s (100 tick @ 20fps)
        if (specialFruit != null && collision(pacman, specialFruit)) {
            specialFruit = null;
            invisibleTicksLeft = 100;
            score += 50;
            SoundFx.playFruit();
        }

        if (foods.isEmpty() && powerPellets.isEmpty()) {
            level++;
            int bonus = 500;
            // Bonus thêm nếu có boss (sống)
            boolean hadBoss = false;
            for (Block g : ghosts) {
                if (g.isBoss) hadBoss = true;
                if (g.isBoss && !g.eaten) { bonus += 1000; break; }
            }
            score += bonus;
            // Achievements
            if (!diedThisLevel) {
                achievements.unlock(Achievements.ID_NO_DEATH,
                    "Ho\u00E0n h\u1EA3o",
                    "Qua m\u00E0n kh\u00F4ng m\u1EA5t m\u1EA1ng n\u00E0o!");
            }
            if (hadBoss) {
                achievements.unlock(Achievements.ID_BOSS_BEATEN,
                    "Di\u1EC7t Boss",
                    "Vu\u1ED9t qua m\u00E0n c\u00F3 boss");
            }
            if (level >= 5) {
                achievements.unlock(Achievements.ID_LEVEL_5,
                    "Ch\u1EE7 t\u1EBF 5 m\u00E0n",
                    "\u0110\u1EBFn \u0111\u01B0\u1EE3c m\u00E0n 5");
            }
            diedThisLevel = false;
            levelTransitionTicks = 60; // 3s overlay
            arenaLevelTicks = 0;
            arenaLockdownActive = false;
            loadMap();
            resetPositions();
        }
        // Score-based achievement
        if (score >= 5000) {
            achievements.unlock(Achievements.ID_SCORE_5K,
                "5,000 \u0111i\u1EC3m",
                "T\u00EDch \u0111\u01B0\u1EE3c 5000+ \u0111i\u1EC3m");
        }
    }

    // Trap ghost đặt bom với chiến thuật: chặn đường pacman
    private void placeBomb(Block ghost) {
        // Trap ghost chỉ đặt bom khi đã ra khỏi chuồng và không bị penalty
        if (ghost.inHouse || ghost.respawnTicks > 0 || ghost.eaten) return;

        // Đặt bom NGAY TẠI VỊ TRÍ trap ghost - người chơi thấy được nguồn gốc bom
        int targetTileX = (ghost.x / tileSize) * tileSize;
        int targetTileY = (ghost.y / tileSize) * tileSize;
        if (wallAt(targetTileX, targetTileY)) return; // an toàn

        int bx = targetTileX + tileSize / 2 - 6;
        int by = targetTileY + tileSize / 2 - 6;
        // không đặt nếu đã có bom gần đó
        for (Block b : bombs) {
            if (Math.abs(b.x - bx) < tileSize / 2 && Math.abs(b.y - by) < tileSize / 2) {
                return;
            }
        }
        int maxBombs = maxBombsOnField();
        if (maxBombs > 0 && bombs.size() >= maxBombs) {
            bombs.remove(0); // giới hạn theo difficulty (Hard = 10 ~ unlimited)
        }
        Block bomb = new Block(null, bx, by, 12, 12);
        bomb.fuse = 60; // 3s đếm ngược
        bombs.add(bomb);
    }

    // Tạo vùng nổ tại ô của bomb -> 4 ô xung quanh nếu không bị tường chặn
    private ArrayList<int[]> explosionTilesAt(int bx, int by) {
        ArrayList<int[]> tiles = new ArrayList<>();
        int cx = (bx / tileSize) * tileSize;
        int cy = (by / tileSize) * tileSize;
        tiles.add(new int[] { cx, cy });
        int[][] dirs = { {0, -tileSize}, {0, tileSize}, {-tileSize, 0}, {tileSize, 0} };
        for (int[] d : dirs) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (!wallAt(nx, ny)) {
                tiles.add(new int[] { nx, ny });
            }
        }
        return tiles;
    }

    private boolean blockOverlapsTile(Block b, int tx, int ty) {
        return b.x < tx + tileSize && b.x + b.width > tx
            && b.y < ty + tileSize && b.y + b.height > ty;
    }

    // Spawn trái cây đặc biệt tại 1 ô food ngẫu nhiên
    private void spawnSpecialFruit() {
        if (foods.isEmpty()) return;
        int idx = random.nextInt(foods.size());
        int i = 0;
        Block target = null;
        for (Block f : foods) {
            if (i == idx) { target = f; break; }
            i++;
        }
        if (target == null) return;
        int fx = (target.x / tileSize) * tileSize + 4;
        int fy = (target.y / tileSize) * tileSize + 4;
        specialFruit = new Block(cherryImage, fx, fy, tileSize - 8, tileSize - 8);
    }

    // ==== AI helpers ====

    private boolean isAtTileCenter(Block b) {
        return (b.x % tileSize == 0) && (b.y % tileSize == 0);
    }

    // BFS trên grid tile, trả về hướng bước đầu để đi từ (sx,sy) tới (tx,ty).
    // banDir: cấm quay đầu ở bước đầu tiên. Trả về ' ' nếu không tìm được đường.
    private char bfsNextDir(int sx, int sy, int tx, int ty, char banDir) {
        int cols = columnCount, rows = rowCount;
        int sCol = clamp(sx / tileSize, 0, cols - 1);
        int sRow = clamp(sy / tileSize, 0, rows - 1);
        int tCol = clamp(tx / tileSize, 0, cols - 1);
        int tRow = clamp(ty / tileSize, 0, rows - 1);
        if (sCol == tCol && sRow == tRow) return ' ';

        // Đánh dấu ô có bom sắp nổ (fuse < 30 = 1.5s) là nguy hiểm cho ma thường.
        // Chỉ áp dụng khi bom có thể hại ma khác (Normal mode, không phải Hard).
        boolean[][] bombDanger = null;
        if (difficulty != 2 && !bombs.isEmpty()) {
            bombDanger = new boolean[rows][cols];
            for (Block b : bombs) {
                if (b.fuse < 30 || b.explosionTicks > 0) {
                    int bc = b.x / tileSize, br = b.y / tileSize;
                    // Ô bom + 4 ô lân cận (vùng nổ tương lai)
                    int[][] off = { {0,0}, {0,-1}, {0,1}, {-1,0}, {1,0} };
                    for (int[] o : off) {
                        int rr = br + o[1], cc = bc + o[0];
                        if (rr >= 0 && rr < rows && cc >= 0 && cc < cols) {
                            bombDanger[rr][cc] = true;
                        }
                    }
                }
            }
        }

        char[][] cameFrom = new char[rows][cols];
        boolean[][] visited = new boolean[rows][cols];
        int[][] queue = new int[rows * cols][2];
        int head = 0, tail = 0;
        queue[tail][0] = sCol; queue[tail][1] = sRow; tail++;
        visited[sRow][sCol] = true;

        int[][] dirs = { {0, -1, 'U'}, {0, 1, 'D'}, {-1, 0, 'L'}, {1, 0, 'R'} };
        while (head < tail) {
            int cc = queue[head][0], rr = queue[head][1]; head++;
            for (int[] d : dirs) {
                char dirChar = (char) d[2];
                if (cc == sCol && rr == sRow && dirChar == banDir) continue;
                int nc = cc + d[0], nr = rr + d[1];
                if (nc < 0 || nc >= cols || nr < 0 || nr >= rows) continue;
                if (visited[nr][nc]) continue;
                if (wallAt(nc * tileSize, nr * tileSize)) continue;
                if (bombDanger != null && bombDanger[nr][nc]) continue; // né ô bom sắp nổ
                visited[nr][nc] = true;
                cameFrom[nr][nc] = dirChar;
                if (nc == tCol && nr == tRow) {
                    // truy ngược về source -> first step
                    int curC = nc, curR = nr;
                    char firstDir = dirChar;
                    while (!(curC == sCol && curR == sRow)) {
                        firstDir = cameFrom[curR][curC];
                        if (firstDir == 'U') curR++;
                        else if (firstDir == 'D') curR--;
                        else if (firstDir == 'L') curC++;
                        else curC--;
                    }
                    return firstDir;
                }
                queue[tail][0] = nc; queue[tail][1] = nr; tail++;
            }
        }
        return ' ';
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ====== AUTOPLAY BOT ======
    // Mỗi tick chỉ bám 1 hướng để di chuyển mượt. Quyết định khi pacman tới tâm ô:
    //  - Tìm ô an toàn (xa ghost) gần nhất chứa food/pellet/fruit.
    //  - Nếu ghost frightened: target = ghost gần nhất (ăn).
    //  - Nếu kẹt giữa 2 ghost: dùng teleport hoặc dash nếu sẵn sàng.
    private void runAutoPlay() {
        if (gameState != STATE_PLAYING) return;

        // EMERGENCY ESCAPE: ghost rất gần (1.5 ô), không cần đợi tile center
        if (invisibleTicksLeft <= 0 && respawnInvincibleTicks <= 0) {
            Block urgent = closestThreat();
            if (urgent != null) {
                long dx = urgent.x - pacman.x, dy = urgent.y - pacman.y;
                long d2 = dx * dx + dy * dy;
                if (d2 < (long)(1.5 * tileSize) * (long)(1.5 * tileSize)) {
                    // Reverse direction immediately
                    char rev = oppositeDir(pacman.direction);
                    int nx = pacman.x, ny = pacman.y;
                    if (rev == 'U') ny -= tileSize;
                    else if (rev == 'D') ny += tileSize;
                    else if (rev == 'L') nx -= tileSize;
                    else if (rev == 'R') nx += tileSize;
                    if (rev != ' ' && !wallAt(nx, ny)) {
                        applyAutoMove(rev);
                        // Try teleport/dash
                        if (teleportCooldownTicks == 0 && safeToTeleport(urgent)) tryTeleport();
                        else if (dashCooldownTicks == 0 && safeToDash(urgent)) tryDash();
                        return;
                    }
                }
            }
        }

        if (!isAtTileCenter(pacman)) return;

        char dir;

        // 1) Frightened: ăn ghost gần nhất
        if (frightenedTicksLeft > 20) {
            int[] gtgt = nearestEatableGhost();
            if (gtgt != null) {
                dir = bfsNextDir(pacman.x, pacman.y, gtgt[0], gtgt[1], ' ');
                if (dir != ' ') { applyAutoMove(dir); return; }
            }
        }

        // 2) Tránh ghost - chỉ khi gần (3.5 ô), nếu không tập trung ăn chấm
        // Khi gần xong màn (<15 chấm còn), chấp nhận liều ăn để qua màn
        // Vừa respawn: dùng khoảng cách rộng hơn để chạy thoát
        int remainingFood = foods.size() + powerPellets.size();
        boolean endgame = remainingFood < 15;
        boolean recentlyRespawned = respawnInvincibleTicks > 0;
        Block closestThreat = closestThreat();
        if (closestThreat != null && invisibleTicksLeft <= 0 && !endgame) {
            long dx0 = closestThreat.x - pacman.x, dy0 = closestThreat.y - pacman.y;
            long d2 = dx0 * dx0 + dy0 * dy0;
            // Critical: 3.5 ô, respawn: 5 ô
            double critTiles = recentlyRespawned ? 5.0 : 3.5;
            long crit = (long)(critTiles * tileSize) * (long)(critTiles * tileSize);
            // Predict 4 tick tới
            long predX = closestThreat.x + closestThreat.velocityX * 4L;
            long predY = closestThreat.y + closestThreat.velocityY * 4L;
            long predDx = predX - pacman.x, predDy = predY - pacman.y;
            long predD2 = predDx * predDx + predDy * predDy;
            boolean threatened = d2 < crit
                    || predD2 < (long)(2.5 * tileSize) * (long)(2.5 * tileSize);
            if (threatened) {
                // Chiến thuật: nếu có power pellet trong 6 ô -> chạy tới ăn để biến ghost thành prey
                Block pellet = nearestPowerPellet();
                if (pellet != null && frightenedTicksLeft <= 0) {
                    long pdx = pellet.x - pacman.x, pdy = pellet.y - pacman.y;
                    if (pdx * pdx + pdy * pdy < (6L * tileSize) * (6L * tileSize)) {
                        char d = bfsAvoidingGhosts(pacman.x, pacman.y, pellet.x, pellet.y);
                        if (d == ' ') d = bfsNextDir(pacman.x, pacman.y, pellet.x, pellet.y, ' ');
                        if (d != ' ') { applyAutoMove(d); return; }
                    }
                }
                // Teleport chỉ khi điểm đến không có ghost trong 4 ô
                if (teleportCooldownTicks == 0 && safeToTeleport(closestThreat)) {
                    tryTeleport();
                    return;
                }
                // Dash chỉ khi đang chạy ra xa ghost
                if (dashCooldownTicks == 0 && safeToDash(closestThreat)) {
                    tryDash();
                    return;
                }
                // Mặc định: chạy ra hướng xa ghost nhất
                char esc = farthestDirFromGhost(closestThreat);
                if (esc != ' ') { applyAutoMove(esc); return; }
            }
        }

        // 3) BFS tới food gần nhất, tránh ô có ghost trong radius 2
        int[] target = nearestSafeFood();
        if (target != null) {
            dir = bfsAvoidingGhosts(pacman.x, pacman.y, target[0], target[1]);
            if (dir != ' ') { applyAutoMove(dir); return; }
            // fallback BFS thường
            dir = bfsNextDir(pacman.x, pacman.y, target[0], target[1], ' ');
            if (dir != ' ') { applyAutoMove(dir); return; }
        }

        // 4) Fallback: ngẫu nhiên
        char[] dirs = {'U', 'D', 'L', 'R'};
        for (char d : dirs) {
            int nx = pacman.x, ny = pacman.y;
            if (d == 'U') ny -= tileSize;
            else if (d == 'D') ny += tileSize;
            else if (d == 'L') nx -= tileSize;
            else if (d == 'R') nx += tileSize;
            if (!wallAt(nx, ny)) { applyAutoMove(d); return; }
        }
    }

    private Block closestThreat() {
        Block best = null;
        long bestD = Long.MAX_VALUE;
        for (Block g : ghosts) {
            if (g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
            if (frightenedTicksLeft > 0 && !g.isBoss && g.ghostType != 't') continue;
            long dx = g.x - pacman.x, dy = g.y - pacman.y;
            long d2 = dx * dx + dy * dy;
            if (d2 < bestD) { bestD = d2; best = g; }
        }
        return best;
    }

    private char farthestDirFromGhost(Block ghost) {
        char[] dirs = {'U', 'D', 'L', 'R'};
        char best = ' ';
        long bestScore = Long.MIN_VALUE;
        for (char d : dirs) {
            int nx = pacman.x, ny = pacman.y;
            if (d == 'U') ny -= tileSize;
            else if (d == 'D') ny += tileSize;
            else if (d == 'L') nx -= tileSize;
            else if (d == 'R') nx += tileSize;
            if (wallAt(nx, ny)) continue;
            // Score = tổng khoảng cách bình phương đến TẤT CẢ ghost (xa hơn = tốt hơn)
            long score = 0;
            for (Block g : ghosts) {
                if (g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
                long dx = nx - g.x, dy = ny - g.y;
                score += dx * dx + dy * dy;
            }
            if (score > bestScore) { bestScore = score; best = d; }
        }
        return best;
    }

    // Teleport CHỈ khi điểm đến (2 ô theo hướng đi) xa ghost hiện tại
    // VÀ không có ghost nào trong 3 ô quanh điểm đến
    private boolean safeToTeleport(Block threat) {
        int dx = 0, dy = 0;
        if (pacman.direction == 'U') dy = -tileSize * 2;
        else if (pacman.direction == 'D') dy = tileSize * 2;
        else if (pacman.direction == 'L') dx = -tileSize * 2;
        else if (pacman.direction == 'R') dx = tileSize * 2;
        else return false;
        int nx = pacman.x + dx, ny = pacman.y + dy;
        if (nx < 0 || nx + pacman.width > boardWidth ||
            ny < 0 || ny + pacman.height > boardHeight) return false;
        // Điểm đến phải xa threat hơn vị trí hiện tại
        long curD = (threat.x - pacman.x) * (long)(threat.x - pacman.x)
                  + (threat.y - pacman.y) * (long)(threat.y - pacman.y);
        long newD = (threat.x - nx) * (long)(threat.x - nx)
                  + (threat.y - ny) * (long)(threat.y - ny);
        if (newD <= curD) return false;
        // Ghost nào ở gần điểm đến (3 ô) -> không an toàn
        for (Block g : ghosts) {
            if (g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
            long gdx = g.x - nx, gdy = g.y - ny;
            if (gdx * gdx + gdy * gdy < (3L * tileSize) * (3L * tileSize)) return false;
        }
        return true;
    }

    // Dash CHỈ khi điểm đến (1 ô) xa ghost hơn vị trí hiện tại
    private boolean safeToDash(Block threat) {
        int dx = 0, dy = 0;
        if (pacman.direction == 'U') dy = -tileSize;
        else if (pacman.direction == 'D') dy = tileSize;
        else if (pacman.direction == 'L') dx = -tileSize;
        else if (pacman.direction == 'R') dx = tileSize;
        else return false;
        int nx = pacman.x + dx, ny = pacman.y + dy;
        if (nx < 0 || nx + pacman.width > boardWidth ||
            ny < 0 || ny + pacman.height > boardHeight) return false;
        long curD = (threat.x - pacman.x) * (long)(threat.x - pacman.x)
                  + (threat.y - pacman.y) * (long)(threat.y - pacman.y);
        long newD = (threat.x - nx) * (long)(threat.x - nx)
                  + (threat.y - ny) * (long)(threat.y - ny);
        return newD > curD;
    }

    // BFS coi ghost như tường (mềm) - tránh đi vào ô có ghost trong radius 1
    private char bfsAvoidingGhosts(int sx, int sy, int tx, int ty) {
        boolean[][] dangerous = new boolean[rowCount][columnCount];
        if (invisibleTicksLeft <= 0 && frightenedTicksLeft <= 0) {
            for (Block g : ghosts) {
                if (g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
                int gc = g.x / tileSize, gr = g.y / tileSize;
                // Chỉ block ô ghost đang đứng + 1 ô lân cận theo hướng đi
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        int rr = gr + dr, cc = gc + dc;
                        if (rr >= 0 && rr < rowCount && cc >= 0 && cc < columnCount) {
                            dangerous[rr][cc] = true;
                        }
                    }
                }
            }
        }
        int sCol = clamp(sx / tileSize, 0, columnCount - 1);
        int sRow = clamp(sy / tileSize, 0, rowCount - 1);
        int tCol = clamp(tx / tileSize, 0, columnCount - 1);
        int tRow = clamp(ty / tileSize, 0, rowCount - 1);
        if (sCol == tCol && sRow == tRow) return ' ';

        char[][] cameFrom = new char[rowCount][columnCount];
        boolean[][] visited = new boolean[rowCount][columnCount];
        int[][] queue = new int[rowCount * columnCount][2];
        int head = 0, tail = 0;
        queue[tail][0] = sCol; queue[tail][1] = sRow; tail++;
        visited[sRow][sCol] = true;
        int[][] dirs = { {0, -1, 'U'}, {0, 1, 'D'}, {-1, 0, 'L'}, {1, 0, 'R'} };
        while (head < tail) {
            int cc = queue[head][0], rr = queue[head][1]; head++;
            for (int[] d : dirs) {
                char dirChar = (char) d[2];
                int nc = cc + d[0], nr = rr + d[1];
                if (nc < 0 || nc >= columnCount || nr < 0 || nr >= rowCount) continue;
                if (visited[nr][nc]) continue;
                if (wallAt(nc * tileSize, nr * tileSize)) continue;
                if (dangerous[nr][nc]) continue; // tránh ô có ghost gần
                visited[nr][nc] = true;
                cameFrom[nr][nc] = dirChar;
                if (nc == tCol && nr == tRow) {
                    int curC = nc, curR = nr;
                    char firstDir = dirChar;
                    while (!(curC == sCol && curR == sRow)) {
                        firstDir = cameFrom[curR][curC];
                        if (firstDir == 'U') curR++;
                        else if (firstDir == 'D') curR--;
                        else if (firstDir == 'L') curC++;
                        else curC--;
                    }
                    return firstDir;
                }
                queue[tail][0] = nc; queue[tail][1] = nr; tail++;
            }
        }
        return ' ';
    }

    private void applyAutoMove(char dir) {
        // Set trực tiếp để tránh updateDirection() revert về prevDirection khi gặp tường
        // (Bug: pacman ở tile center, prevDirection có thể là 'U' chỉ vào tường, dẫn tới đứng yên).
        pacman.direction = dir;
        pacman.updateVelocity();
        if (dir == 'U') pacman.image = pacmanUpImage;
        else if (dir == 'D') pacman.image = pacmanDownImage;
        else if (dir == 'L') pacman.image = pacmanLeftImage;
        else if (dir == 'R') pacman.image = pacmanRightImage;
    }

    private Block nearestPowerPellet() {
        Block best = null;
        long bestD = Long.MAX_VALUE;
        for (Block p : powerPellets) {
            long dx = p.x - pacman.x, dy = p.y - pacman.y;
            long d2 = dx * dx + dy * dy;
            if (d2 < bestD) { bestD = d2; best = p; }
        }
        return best;
    }

    private int[] nearestEatableGhost() {
        long best = Long.MAX_VALUE;
        int[] tgt = null;
        for (Block g : ghosts) {
            if (g.inHouse || g.respawnTicks > 0 || g.eaten) continue;
            if (g.ghostType == 't' || g.isBoss) continue;
            long dx = g.x - pacman.x, dy = g.y - pacman.y;
            long d2 = dx * dx + dy * dy;
            if (d2 < best) { best = d2; tgt = new int[] { g.x, g.y }; }
        }
        return tgt;
    }

    private int[] nearestSafeFood() {
        long best = Long.MAX_VALUE;
        int[] tgt = null;
        // Food + power pellet + special fruit
        java.util.Iterator<Block> it = foods.iterator();
        while (it.hasNext()) tgt = pickCloser(it.next(), tgt);
        for (Block p : powerPellets) tgt = pickCloser(p, tgt);
        if (specialFruit != null) tgt = pickCloser(specialFruit, tgt);
        return tgt;
    }

    private int[] pickCloser(Block b, int[] cur) {
        long dx = b.x - pacman.x, dy = b.y - pacman.y;
        long d2 = dx * dx + dy * dy;
        if (cur == null) return new int[] { b.x, b.y, (int) d2 };
        if (d2 < cur[2]) return new int[] { b.x, b.y, (int) d2 };
        return cur;
    }

    // ====== Phần helpers cũ tiếp tục bên dưới ======

    private Block getBlinky() {
        for (Block g : ghosts) {
            if (g.ghostType == 'r') return g;
        }
        return null;
    }

    // Trả về (tx, ty) là toạ độ pixel ô đích cho ghost
    private int[] targetForGhost(Block ghost) {
        // Stalker ghost: xuyên tàng hình, luôn đuổi pacman trực tiếp
        if (ghost.ghostType == 's' && !ghost.eaten) {
            return new int[] { pacman.x, pacman.y };
        }
        // Boss: luôn đuổi pacman bằng BFS, miễn frightened (NHƯNG vẫn không thấy khi tàng hình)
        if (ghost.isBoss && invisibleTicksLeft <= 0) {
            // Hard mode: Boss kết hợp Pinky-style chặn đầu (target = 4 ô trước pacman)
            if (difficulty == 2) {
                int tx = pacman.x, ty = pacman.y;
                if (pacman.direction == 'U') ty -= tileSize * 4;
                else if (pacman.direction == 'D') ty += tileSize * 4;
                else if (pacman.direction == 'L') tx -= tileSize * 4;
                else if (pacman.direction == 'R') tx += tileSize * 4;
                return new int[] { tx, ty };
            }
            return new int[] { pacman.x, pacman.y };
        }
        // Pacman tàng hình -> ma không nhìn thấy: tản về góc (scatter behavior)
        if (invisibleTicksLeft > 0 && !ghost.eaten) {
            if (ghost.ghostType == 't') return null; // trap ghost vẫn random
            return scatterCorner(ghost.ghostType);
        }
        // Frightened: chạy xa pacman (ngược chiều nhất có thể)
        if (frightenedTicksLeft > 0 && ghost.ghostType != 't' && !ghost.eaten) {
            int dx = ghost.x - pacman.x;
            int dy = ghost.y - pacman.y;
            // mở rộng vector ra ngoài map -> ép ghost chọn hướng xa pacman nhất
            return new int[] { ghost.x + dx * 6, ghost.y + dy * 6 };
        }
        // Eaten ghost: target = chuồng
        if (ghost.eaten) {
            return new int[] { ghost.startX, ghost.startY };
        }
        // Scatter: ai về góc nấy
        if (aiMode == MODE_SCATTER && ghost.ghostType != 't') {
            return scatterCorner(ghost.ghostType);
        }

        int px = pacman.x;
        int py = pacman.y;
        switch (ghost.ghostType) {
            case 'r': // Blinky - đuổi trực diện
                return new int[] { px, py };
            case 'p': { // Pinky - flank ngược hướng Blinky để dồn pacman 2 đầu
                int tx = px, ty = py;
                if (pacman.direction == 'U') ty -= tileSize * 4;
                else if (pacman.direction == 'D') ty += tileSize * 4;
                else if (pacman.direction == 'L') tx -= tileSize * 4;
                else if (pacman.direction == 'R') tx += tileSize * 4;
                // Cooperation: nếu Blinky đang ở hướng (tx,ty), Pinky đổi sang đối diện
                Block bl = getBlinky();
                if (bl != null && !bl.eaten) {
                    long dpx = bl.x - tx, dpy = bl.y - ty;
                    long distSqBlinky = dpx * dpx + dpy * dpy;
                    if (distSqBlinky < (tileSize * 4L) * (tileSize * 4L)) {
                        // Blinky cũng gần điểm chặn -> Pinky vòng phía đối diện pacman
                        tx = px - (bl.x - px);
                        ty = py - (bl.y - py);
                    }
                }
                return new int[] { tx, ty };
            }
            case 'b': { // Inky - đối xứng qua Blinky (2 ô trước pacman)
                // Mai phục đầu kia của teleport nếu pacman vừa teleport
                if (teleportExitTicks > 0 && teleportExitX >= 0) {
                    return new int[] { teleportExitX, teleportExitY };
                }
                int ax = px, ay = py;
                if (pacman.direction == 'U') ay -= tileSize * 2;
                else if (pacman.direction == 'D') ay += tileSize * 2;
                else if (pacman.direction == 'L') ax -= tileSize * 2;
                else if (pacman.direction == 'R') ax += tileSize * 2;
                Block blinky = getBlinky();
                if (blinky == null) return new int[] { ax, ay };
                int tx = ax + (ax - blinky.x);
                int ty = ay + (ay - blinky.y);
                return new int[] { tx, ty };
            }
            case 'o': { // Clyde - xa thì đuổi, gần thì lùi về góc dưới-trái
                int dx = ghost.x - px;
                int dy = ghost.y - py;
                long dist2 = (long) dx * dx + (long) dy * dy;
                long thr = (long) (tileSize * 8) * (tileSize * 8);
                if (dist2 > thr) return new int[] { px, py };
                return new int[] { 0, boardHeight };
            }
            case 't': // Trap ghost - lượn lờ ngẫu nhiên
            case 'l': // Lime ghost - lượn lờ ngẫu nhiên (giữ Pac-Man trong từ trường)
            default:
                return null;
        }
    }

    // Có tường tại pixel (x,y) tới (x+tileSize, y+tileSize) hay không
    private boolean wallAt(int x, int y) {
        if (x < 0 || y < 0 || x + tileSize > boardWidth || y + tileSize > boardHeight) {
            return true;
        }
        Block probe = new Block(null, x + 2, y + 2, tileSize - 4, tileSize - 4);
        for (Block wall : walls) {
            if (collision(probe, wall)) return true;
        }
        return false;
    }

    // Chọn hướng tốt nhất cho ghost (không quay đầu trừ khi cụt đường)
    private char chooseGhostDirection(Block ghost) {
        int[] target = targetForGhost(ghost);
        if (target == null) {
            // Trap ghost: ngẫu nhiên trong các hướng đi được, không quay đầu
            return chooseRandomDirection(ghost);
        }
        char opposite = oppositeDir(ghost.direction);

        // Dùng BFS pathfinding cho ma chính (Blinky/Pinky/Inky), không phải khi frightened
        boolean useBfs = useBfsForGhosts()
                         && (ghost.ghostType == 'r' || ghost.ghostType == 'p'
                             || ghost.ghostType == 'b' || ghost.ghostType == 's')
                         && frightenedTicksLeft <= 0
                         && !ghost.eaten;
        if (useBfs) {
            char d = bfsNextDir(ghost.x, ghost.y, target[0], target[1], opposite);
            if (d != ' ') return d;
        }

        // Fallback: greedy theo khoảng cách Euclid (cho Clyde, frightened, eaten)
        char best = ' ';
        long bestDist = Long.MAX_VALUE;
        for (char dir : directions) {
            if (dir == opposite) continue;
            int nx = ghost.x, ny = ghost.y;
            if (dir == 'U') ny -= tileSize;
            else if (dir == 'D') ny += tileSize;
            else if (dir == 'L') nx -= tileSize;
            else if (dir == 'R') nx += tileSize;
            if (wallAt(nx, ny)) continue;
            long dx = nx - target[0];
            long dy = ny - target[1];
            long dist = dx * dx + dy * dy;
            if (dist < bestDist) {
                bestDist = dist;
                best = dir;
            }
        }
        if (best == ' ') {
            return opposite;
        }
        return best;
    }

    private char chooseRandomDirection(Block ghost) {
        char opposite = oppositeDir(ghost.direction);
        ArrayList<Character> options = new ArrayList<>();
        for (char d : directions) {
            if (d == opposite) continue;
            int nx = ghost.x, ny = ghost.y;
            if (d == 'U') ny -= tileSize;
            else if (d == 'D') ny += tileSize;
            else if (d == 'L') nx -= tileSize;
            else if (d == 'R') nx += tileSize;
            if (!wallAt(nx, ny)) options.add(d);
        }
        if (options.isEmpty()) {
            // Cụt đường: cho phép quay đầu nếu hướng đó đi được
            int nx = ghost.x, ny = ghost.y;
            if (opposite == 'U') ny -= tileSize;
            else if (opposite == 'D') ny += tileSize;
            else if (opposite == 'L') nx -= tileSize;
            else if (opposite == 'R') nx += tileSize;
            if (opposite != ' ' && !wallAt(nx, ny)) return opposite;
            return opposite; // fallback dù sao cũng quay đầu
        }
        return options.get(random.nextInt(options.size()));
    }

    private char oppositeDir(char d) {
        if (d == 'U') return 'D';
        if (d == 'D') return 'U';
        if (d == 'L') return 'R';
        if (d == 'R') return 'L';
        return ' ';
    }

    // Tốc biến: dịch pacman 2 ô theo hướng đang đi nếu phía sau bức tường có ô trống
    // ============================================================
    // ==================  SKILLS (Teleport / Dash)  ==============
    // ============================================================

    private void tryTeleport() {
        if (teleportCooldownTicks > 0) return;
        int dx = 0, dy = 0;
        if (pacman.direction == 'U') dy = -tileSize * 2;
        else if (pacman.direction == 'D') dy = tileSize * 2;
        else if (pacman.direction == 'L') dx = -tileSize * 2;
        else if (pacman.direction == 'R') dx = tileSize * 2;
        else return;

        int oldX = pacman.x;
        int oldY = pacman.y;
        int newX = pacman.x + dx;
        int newY = pacman.y + dy;

        // Phải nằm trong board
        if (newX < 0 || newX + pacman.width > boardWidth ||
            newY < 0 || newY + pacman.height > boardHeight) {
            return;
        }

        // Kiểm tra điểm đến không phải tường
        Block ghostBlock = new Block(null, newX, newY, pacman.width, pacman.height);
        for (Block wall : walls) {
            if (collision(ghostBlock, wall)) {
                return;
            }
        }

        pacman.x = newX;
        pacman.y = newY;
        teleportCooldownTicks = teleportCooldownMax();
        teleportExitX = newX;
        teleportExitY = newY;
        teleportExitTicks = 80; // 4s -> Inky mai phục
        spawnTeleportEffect(oldX + pacman.width / 2, oldY + pacman.height / 2,
                newX + pacman.width / 2, newY + pacman.height / 2);
        SoundFx.playTeleport();
        achievements.unlock(Achievements.ID_TELEPORT_USED,
            "Tu\u1EA5n t\u1ED1c",
            "L\u1EA7n t\u1ED1c bi\u1EBFn \u0111\u1EA7u ti\u00EAn");
        // Matrix Neo: né đòn ngay sau Mirror swap (10 tick = 0.5s)
        if (lastDodgeWindowEnd > 0 && arenaLevelTicks - lastDodgeWindowEnd < 10) {
            achievements.unlock("matrix_neo", "Matrix Neo",
                "Su\u00FDt ch\u1EBFt: n\u00E9 \u0111\u00F2n trong 0.5s sau swap!");
            score += 500;
        }

        // Teleport Frag: nếu landing trúng ma thường (không boss/trap) -> ăn ma đó
        boolean fragged = false;
        for (Block g : ghosts) {
            if (g.isBoss || g.eaten || g.inHouse || g.respawnTicks > 0) continue;
            if (g.ghostType == 't') continue; // không ăn trap ghost
            if (collision(pacman, g)) {
                g.eaten = true;
                score += 200;
                SoundFx.playEatGhost();
                spawnExplosion(g.x + g.width / 2, g.y + g.height / 2);
                comboFlashScore = 200;
                comboFlashTicks = 30;
                comboFlashX = g.x;
                comboFlashY = g.y;
                fragged = true;
            }
        }
        // Vệt sáng vàng đuôi teleport-frag để cảm giác "máu lửa"
        if (fragged) {
            spawnTrailEffect(oldX + pacman.width / 2, oldY + pacman.height / 2,
                    newX + pacman.width / 2, newY + pacman.height / 2,
                    new Color(255, 200, 80));
            // Hard lv1 / TEST - Tập Trung: Teleport Frag thành công hồi 100% Dash
            if (hasBuffTapTrung()) {
                dashCooldownTicks = 0;
            }
        }
    }

    // Dash 1 ô theo hướng đang đi (double-tap)
    private void tryDash() {
        if (dashCooldownTicks > 0) return;
        int dx = 0, dy = 0;
        if (pacman.direction == 'U') dy = -tileSize;
        else if (pacman.direction == 'D') dy = tileSize;
        else if (pacman.direction == 'L') dx = -tileSize;
        else if (pacman.direction == 'R') dx = tileSize;
        else return;

        int newX = pacman.x + dx;
        int newY = pacman.y + dy;
        if (newX < 0 || newX + pacman.width > boardWidth ||
            newY < 0 || newY + pacman.height > boardHeight) return;

        Block probe = new Block(null, newX, newY, pacman.width, pacman.height);
        for (Block wall : walls) {
            if (collision(probe, wall)) return;
        }
        pacman.x = newX;
        pacman.y = newY;
        dashCooldownTicks = dashCooldownMax();
        // Vệt sáng xanh đuôi dash
        spawnTrailEffect(pacman.x - dx + pacman.width / 2, pacman.y - dy + pacman.height / 2,
                pacman.x + pacman.width / 2, pacman.y + pacman.height / 2,
                new Color(120, 220, 255));
        // EOD: dash phá ≥3 bom dọc đường đi
        // Đếm bom trong vùng dash trước khi xoá
        int bombsDestroyed = 0;
        java.util.Iterator<Block> bIt = bombs.iterator();
        while (bIt.hasNext()) {
            Block b = bIt.next();
            // Bom nằm trong khoảng giữa pacman start và end
            int minX = Math.min(pacman.x - dx, pacman.x), maxX = Math.max(pacman.x - dx, pacman.x) + pacman.width;
            int minY = Math.min(pacman.y - dy, pacman.y), maxY = Math.max(pacman.y - dy, pacman.y) + pacman.height;
            if (b.x + b.width >= minX && b.x <= maxX
                && b.y + b.height >= minY && b.y <= maxY) {
                spawnExplosion(b.x + b.width / 2, b.y + b.height / 2);
                bIt.remove();
                bombsDestroyed++;
            }
        }
        if (bombsDestroyed >= 3) {
            achievements.unlock(Achievements.ID_EOD,
                "EOD Technician",
                "Ph\u00E1 \u0111\u01B0\u1EE3c " + bombsDestroyed + " bom trong 1 l\u1EA7n dash!");
        }
        achievements.unlock(Achievements.ID_DASH_USED,
            "B\u01B0\u1EDBc nh\u1EA3y",
            "L\u1EA7n dash \u0111\u1EA7u ti\u00EAn");
        // Matrix Neo: né đòn ngay sau Mirror swap (10 tick = 0.5s)
        if (lastDodgeWindowEnd > 0 && arenaLevelTicks - lastDodgeWindowEnd < 10) {
            achievements.unlock("matrix_neo", "Matrix Neo",
                "Su\u00FDt ch\u1EBFt: n\u00E9 \u0111\u00F2n trong 0.5s sau swap!");
            score += 500;
        }
    }

    // ==== Particle helpers (logic da tach sang ParticleSystem.java) ====

    private void updateParticles() {
        ParticleSystem.update(particles);
    }

    private void spawnExplosion(int cx, int cy) {
        ParticleSystem.spawnExplosion(particles, random, cx, cy);
    }

    private void spawnTrailEffect(int x1, int y1, int x2, int y2, Color baseColor) {
        ParticleSystem.spawnTrail(particles, random, x1, y1, x2, y2, baseColor);
    }

    private void spawnTeleportEffect(int x1, int y1, int x2, int y2) {
        ParticleSystem.spawnTeleport(particles, random, x1, y1, x2, y2);
    }

    private void drawParticles(Graphics2D g2) {
        ParticleSystem.draw(g2, particles);
    }

    public boolean collision(Block a, Block b) {
        return  a.x < b.x + b.width &&
                a.x + a.width > b.x &&
                a.y < b.y + b.height &&
                a.y + a.height > b.y;
    }

    public void resetPositions() {
        pacman.reset();
        pacman.velocityX = 0;
        pacman.velocityY = 0;
        for (Block ghost : ghosts) {
            ghost.reset();
            ghost.eaten = false;
            ghost.velocityX = 0;
            ghost.velocityY = 0;
            // Chọn hướng đầu không bị tường, tránh ghost stuck
            char d = pickInitialGhostDir(ghost);
            ghost.direction = d;
            ghost.updateVelocity();
        }
        bombs.clear();
        particles.clear();
        invisibleTicksLeft = 0;
        frightenedTicksLeft = 0;
        pacmanBlink = false;
    }

    // Chọn hướng đầu cho ghost: trong các hướng không phải tường, ưu tiên U/L/D/R
    private char pickInitialGhostDir(Block ghost) {
        char[] order = {'U', 'L', 'D', 'R'};
        for (char d : order) {
            int nx = ghost.x, ny = ghost.y;
            if (d == 'U') ny -= tileSize;
            else if (d == 'D') ny += tileSize;
            else if (d == 'L') nx -= tileSize;
            else if (d == 'R') nx += tileSize;
            if (!wallAt(nx, ny)) return d;
        }
        return 'U';
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        // 60 FPS render, 20 Hz physics: chỉ chạy move() mỗi 3 frame
        physicsAccumulator++;
        boolean physicsTick = (physicsAccumulator >= 3);
        if (physicsTick) physicsAccumulator = 0;

        if (gameState == STATE_PLAYING) {
            if (physicsTick) move();
        } else if (physicsTick) {
            // vẫn chạy particle update để hiệu ứng game-over fade dần
            updateParticles();
        }
        repaint();
        if (gameState == STATE_GAME_OVER) {
            // dừng vòng lặp gameplay nhưng giữ Timer để repaint overlay
            // (không cần stop vì move() đã không chạy)
        }
    }

    // ============================================================
    // ==================  INPUT HANDLING  ========================
    // ============================================================

    @Override
    public void keyTyped(KeyEvent e) {}

    @Override
    public void keyPressed(KeyEvent e) {
        // Phản hồi tức thì cho input gameplay
        if (gameState != STATE_PLAYING) return;
        int code = e.getKeyCode();

        // ==== Skill keys: xử lý ngay khi nhấn (không đợi thả) ====
        if (code == KeyEvent.VK_T || code == KeyEvent.VK_SPACE) {
            tryTeleport();
            return;
        }

        // ==== Phím di chuyển + double-tap dash detection ====
        char want = ' ';
        if (code == KeyEvent.VK_UP)         want = 'U';
        else if (code == KeyEvent.VK_DOWN)  want = 'D';
        else if (code == KeyEvent.VK_LEFT)  want = 'L';
        else if (code == KeyEvent.VK_RIGHT) want = 'R';
        else return;

        // Double-tap detection -> dash (xử lý ở keyPressed cho phản hồi nhanh)
        long now = System.currentTimeMillis();
        if (want == lastTapDir && now - lastTapTimeMs < 300) {
            tryDash();
            lastTapDir = ' ';
        } else {
            lastTapDir = want;
            lastTapTimeMs = now;
        }

        // Thử quẹo NGAY: nếu hướng mới đi được, áp dụng luôn
        int nx = pacman.x, ny = pacman.y;
        if (want == 'U') ny -= tileSize / 4;
        else if (want == 'D') ny += tileSize / 4;
        else if (want == 'L') nx -= tileSize / 4;
        else if (want == 'R') nx += tileSize / 4;
        boolean canTurn = canMoveTo(nx, ny);
        if (canTurn) {
            pacman.direction = want;
            pacman.updateVelocity();
            pendingDirection = ' ';
        } else {
            // Lưu hướng pending - sẽ áp dụng khi tới ngã rẽ trong move()
            pendingDirection = want;
        }
        if (pacman.direction == 'U')      pacman.image = pacmanUpImage;
        else if (pacman.direction == 'D') pacman.image = pacmanDownImage;
        else if (pacman.direction == 'L') pacman.image = pacmanLeftImage;
        else if (pacman.direction == 'R') pacman.image = pacmanRightImage;
    }

    private boolean canMoveTo(int x, int y) {
        if (x < 0 || y < 0 || x + pacman.width > boardWidth || y + pacman.height > boardHeight) {
            // tunnel wrap được phép
            return x + pacman.width <= 0 || x >= boardWidth;
        }
        Block probe = new Block(null, x, y, pacman.width, pacman.height);
        for (Block w : walls) {
            if (collision(probe, w)) return false;
        }
        return true;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();

        if (gameState == STATE_MENU) {
            if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
                menuSelected = (menuSelected + difficultyNames.length - 1) % difficultyNames.length;
                SoundFx.playEatFood();
            } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
                menuSelected = (menuSelected + 1) % difficultyNames.length;
                SoundFx.playEatFood();
            } else if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                difficulty = menuSelected;
                settings.setInt("difficulty", difficulty);
                SoundFx.playFruit();
                startNewGame();
            } else if (code == KeyEvent.VK_M) {
                SoundFx.setEnabled(!SoundFx.isEnabled());
                settings.setBool("sound", SoundFx.isEnabled());
            } else if (code == KeyEvent.VK_I) {
                gameState = STATE_INFO;
                infoPage = 0;
            }
            return;
        }

        if (gameState == STATE_INFO) {
            if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
                infoPage = (infoPage - 1 + InfoScreen.totalPages()) % InfoScreen.totalPages();
            } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D
                       || code == KeyEvent.VK_SPACE) {
                infoPage = (infoPage + 1) % InfoScreen.totalPages();
            } else if (code == KeyEvent.VK_ESCAPE || code == KeyEvent.VK_ENTER
                       || code == KeyEvent.VK_I) {
                gameState = STATE_MENU;
            }
            return;
        }

        if (gameState == STATE_GAME_OVER) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                startNewGame();
            } else if (code == KeyEvent.VK_ESCAPE) {
                gameState = STATE_MENU;
            }
            return;
        }

        if (gameState == STATE_PAUSED) {
            if (code == KeyEvent.VK_P || code == KeyEvent.VK_ENTER || code == KeyEvent.VK_ESCAPE) {
                gameState = STATE_PLAYING;
            }
            return;
        }

        // ==== STATE_PLAYING ====
        // Phím di chuyển + T/Space (teleport) + double-tap dash đã xử lý ở keyPressed.
        // Ở đây chỉ xử lý các action không cần phản hồi tức thì.
        if (code == KeyEvent.VK_P) {
            gameState = STATE_PAUSED;
        }
        else if (code == KeyEvent.VK_L) {
            autoPlay = !autoPlay;
        }
        else if (code == KeyEvent.VK_M) {
            SoundFx.setEnabled(!SoundFx.isEnabled());
            settings.setBool("sound", SoundFx.isEnabled());
        }
        else if (code == KeyEvent.VK_ESCAPE) {
            gameState = STATE_MENU;
        }

        // Double-tap detection và đổi image đã chuyển sang keyPressed.
    }
}
