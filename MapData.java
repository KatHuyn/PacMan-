/**
 * Du lieu map cho Pac-Man+. Tach khoi PacMan.java de gon hon.
 *
 * Quy uoc ki tu trong tile map (rong 19 cot x cao 21 hang):
 *   X = wall
 *   O = skip (khong render)
 *   P = vi tri spawn cua Pac-Man
 *   ' ' (space) = food (cham nho)
 *   @ = power pellet (cham to)
 *   r = Blinky (red ghost)
 *   p = Pinky (pink ghost)
 *   b = Inky (blue ghost)
 *   o = Clyde (orange ghost)
 *
 * Co 3 map xoay tua theo level: classic / open arena / corridor maze.
 * Hang 9 (giua map) co 1 tunnel duy nhat de tao tactical wrap-around.
 */
public final class MapData {

    public static final int COLUMN_COUNT = 19;
    public static final int ROW_COUNT = 21;

    public static final String[][] TILE_MAPS = {
        // ===== MAP 0 (classic) - 1 tunnel duy nhat o hang 9 =====
        {
            "XXXXXXXXXXXXXXXXXXX",
            "X@       X       @X",
            "X XX XXX X XXX XX X",
            "X                 X",
            "X XX X XXXXX X XX X",
            "X    X       X    X",
            "XXXX XXXX XXXX XXXX",
            "XXXX X       X XXXX",
            "XXXX X XXrXX X XXXX",
            "O       bpo       O",
            "XXXX X XXXXX X XXXX",
            "XXXX X       X XXXX",
            "XXXX X XXXXX X XXXX",
            "X        X        X",
            "X XX XXX X XXX XX X",
            "X@ X     P     X @X",
            "XX X X XXXXX X X XX",
            "X    X   X   X    X",
            "X XXXXXX X XXXXXX X",
            "X                 X",
            "XXXXXXXXXXXXXXXXXXX"
        },
        // ===== MAP 1 (open arena) - 1 tunnel o hang 9 =====
        {
            "XXXXXXXXXXXXXXXXXXX",
            "X@               @X",
            "X XXXXX XXX XXXXX X",
            "X                 X",
            "X X XXX X X XXX X X",
            "X X     X X     X X",
            "X X XXX X X XXX X X",
            "XXX             XXX",
            "XXX X XXrXX X X XXX",
            "O       bpo       O",
            "XXX X XXXXX X X XXX",
            "XXX             XXX",
            "X X XXX X X XXX X X",
            "X X     X X     X X",
            "X X XXX X X XXX X X",
            "X        P        X",
            "X XXXXX X X XXXXX X",
            "X                 X",
            "X XXXXXXX XXXXXXX X",
            "X@               @X",
            "XXXXXXXXXXXXXXXXXXX"
        },
        // ===== MAP 2 (corridor maze) - 1 tunnel o hang 9 =====
        {
            "XXXXXXXXXXXXXXXXXXX",
            "X@ X X X X X X X @X",
            "X                 X",
            "XXX XXXX X XXXX XXX",
            "X     X     X     X",
            "X XXX X XXX X X X X",
            "X X     X X X X X X",
            "XXX XXX X X X X X X",
            "X X X r b   X X X X",
            "O   X X X p   X   O",
            "X X X o     X X X X",
            "XXX XXX X X X X X X",
            "X X     X X X X X X",
            "X XXX X XXX X X X X",
            "X     X     X     X",
            "XXX XXXX X XXXX XXX",
            "X    P            X",
            "X XXXXXXX X XXXXX X",
            "X                 X",
            "X@  X X X X X X  @X",
            "XXXXXXXXXXXXXXXXXXX"
        }
    };

    private MapData() {} // tien ich, khong instantiate
}
