/** Noi dung tieng Viet co dau cho InfoScreen. Dung Unicode escape. */
public final class InfoContent {
    private InfoContent() {}

    public static final String[] PAGE_TITLES = {
        "MA G\u1ED0C (4 con kinh \u0111i\u1EC3n)",
        "MA \u0110\u1EB6C BI\u1EC6T (5 lo\u1EA1i)",
        "K\u1EF8 N\u0102NG & V\u1EACT PH\u1EA8M",
        "BUFF THEO \u0110\u1ED8 KH\u00D3 - M\u00C0N"
    };

    public static final String[][] GHOSTS_BASIC = {
        {"blinky", "Blinky", "Ma \u0110\u1ECF",
         "\u0110u\u1ED5i tr\u1EF1c di\u1EC7n Pacman b\u1EB1ng BFS pathfinding.",
         "Cruise Elroy: t\u0103ng t\u1ED1c 2x khi food c\u00F2n \u00EDt."},
        {"pinky", "Pinky", "Ma H\u1ED3ng",
         "Ch\u1EB7n \u0111\u1EA7u 4 \u00F4 ph\u00EDa tr\u01B0\u1EDBc Pacman.",
         "H\u1EE3p t\u00E1c v\u1EDBi Blinky \u0111\u1EC3 k\u1EB9p 2 \u0111\u1EA7u."},
        {"inky", "Inky", "Ma Xanh",
         "\u0110\u1ED1i x\u1EE9ng qua Blinky c\u1EE7a \u0111i\u1EC3m 2 \u00F4 tr\u01B0\u1EDBc Pacman.",
         "Mai ph\u1EE5c 4s t\u1EA1i \u0111i\u1EC3m Pacman teleport."},
        {"clyde", "Clyde", "Ma Cam",
         "Xa Pacman > 8 \u00F4 \u0111u\u1ED5i, g\u1EA7n th\u00EC l\u00F9i v\u1EC1 g\u00F3c.",
         "T\u00EDnh c\u00E1ch l\u01B0\u1EDDi, kh\u00F4ng d\u00F9ng BFS \u0111\u1EA7y \u0111\u1EE7."}
    };

    public static final String[][] GHOSTS_SPECIAL = {
        {"trap", "Trap Ghost", "Ma T\u00EDm",
         "R\u1EA3i bom m\u1ED7i 3-4s t\u1EA1i v\u1ECB tr\u00ED. Bom n\u1ED5 lan 5 \u00F4.",
         "Kh\u00F4ng \u0111\u1EB7t bom khi Pacman t\u00E0ng h\u00ECnh."},
        {"lime", "Lime Ghost", "Ma V\u00E0ng Chanh",
         "T\u1EAFc t\u1EE5 tr\u01B0\u1EDDng b\u00E1n k\u00EDnh 4 \u00F4.",
         "Pacman trong v\u00F9ng b\u1ECB slow ~20%."},
        {"mirror", "Mirror Ghost", "Ma B\u1EA1c",
         "Swap v\u1ECB tr\u00ED v\u1EDBi Pacman m\u1ED7i 12s.",
         "C\u00F3 1.5s warning + b\u1EA5t t\u1EED 1s sau swap."},
        {"stalker", "Stalker", "Ma \u0110\u1ECF Th\u1EABm",
         "Xuy\u00EAn t\u00E0ng h\u00ECnh, ph\u00E1t hi\u1EC7n Pacman m\u1ECDi l\u00FAc.",
         "Phase Sprint: 2.5s nhanh +20% / 2.5s b\u00ECnh th\u01B0\u1EDDng."},
        {"boss", "Boss Ghost", "Boss",
         "Easy: y\u1EBFu, b\u1ECB stun 2s b\u1EDFi pellet.",
         "Hard: si\u00EAu c\u1EA5p, n\u1EA1nh \u0111\u1EA7u + Overheat 20s."}
    };

    public static final String[][] SKILLS = {
        {"teleport", "Teleport (T / SPACE)",
         "D\u1ECBch 2 \u00F4 theo h\u01B0\u1EDBng \u0111ang \u0111i.",
         "\u0102n ma th\u01B0\u1EDDng khi landing. CD: 5-14s."},
        {"dash", "Dash (Double-tap h\u01B0\u1EDBng)",
         "L\u01B0\u1EDBt 1 \u00F4 t\u1EE9c th\u00EC, ph\u00E1 t\u1EA5t c\u1EA3 bom d\u1ECDc \u0111\u01B0\u1EDDng.",
         "CD: 2-7s. Window double-tap: 250ms."},
        {"cherry", "Cherry H\u1ED3ng (T\u00E0ng H\u00ECnh)",
         "Pacman t\u00E0ng h\u00ECnh 5s, ma scatter v\u1EC1 4 g\u00F3c.",
         "Mi\u1EC5n nhi\u1EC5m ma + bom + l\u1ED1c \u0111i\u1EC7n."},
        {"pellet", "Power Pellet (Ch\u1EA5m To)",
         "Ma s\u1EE3 5s, \u0103n \u0111\u01B0\u1EE3c (+200/400/800/1600).",
         "Dr\u1EA3i \u1EDF 4 g\u00F3c map, c\u1ED1 \u0111\u1ECBnh."}
    };

    public static final String[][][] BUFFS = {
        {
            {"EASY (5 m\u1EA1ng)"},
            {"L1 - Gi\u00E0y Bay: cooldown chu\u1EA9n (TP 5s, Dash 2s)"},
            {"L2 - M\u01B0a Qu\u00E0: cherry m\u1ED7i 10s (g\u1EA5p \u0111\u00F4i)"},
            {"L3 - S\u1EA5m S\u00E9t: TP 3s / Dash 1.5s"},
            {"L4 - Khi\u00EAn Th\u1EA7n: respawn invincible 6s"}
        },
        {
            {"NORMAL (3 m\u1EA1ng)"},
            {"L2 - Ch\u00E2n Nh\u1EC7n: cherry mi\u1EC5n nhi\u1EC5m bom 5s"},
            {"L3 - Qu\u00E1 T\u1EA3i: dash ph\u00E1 to\u00E0n b\u1ED9 bom d\u1ECDc \u0111\u01B0\u1EDDng"},
            {"L4 - N\u1EA1p \u0110\u1EA1n: m\u1ED7i 30 food gi\u1EA3m 2s cooldown"}
        },
        {
            {"HARD (2 m\u1EA1ng)"},
            {"L1 - T\u1EADp Trung: teleport-frag h\u1ED3i 100% Dash"},
            {"L2 - Linh H\u1ED3n: trong t\u1EE5 tr\u01B0\u1EDDng, Dash h\u1ED3i x2"},
            {"L3 - Ph\u1EA3n Ph\u00E1o: Mirror swap b\u1EA5t t\u1EED 2.5s"},
            {"L4 - H\u00E0o Quang: pellet -> +30% t\u1ED1c 3s"}
        },
        {
            {"TEST (b\u1EA5t t\u1EED)"},
            {"T\u1EA5t c\u1EA3 ma + t\u1EA5t c\u1EA3 buff active c\u00F9ng l\u00FAc."},
            {"D\u00F9ng \u0111\u1EC3 soi t\u1EEBng c\u01A1 ch\u1EBF, kh\u00F4ng \u0111\u1EBFm \u0111i\u1EC3m."}
        }
    };
}
