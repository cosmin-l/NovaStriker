package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Pixel-art sprite library. Sprites are authored as character grids, one char per pixel,
 * using a small NES-like palette. Symmetric sprites are authored as their left half only.
 */
final class Sprites {
    private Sprites() {}

    // ---- palette ------------------------------------------------------------------------
    static final Map<Character, Integer> PAL = new HashMap<>();
    static {
        Object[][] p = {
            {'k', 0x000000}, {'w', 0xFCFCFC}, {'g', 0xBCBCBC}, {'G', 0x7C7C7C}, {'d', 0x404040},
            {'r', 0xF83800}, {'R', 0xA81000}, {'o', 0xE45C10}, {'y', 0xF8B800}, {'Y', 0xFCE0A8},
            {'b', 0x0078F8}, {'B', 0x0000BC}, {'c', 0x3CBCFC}, {'C', 0xA4E4FC},
            {'e', 0x00B800}, {'E', 0x006800}, {'l', 0xB8F818},
            {'p', 0x6844FC}, {'P', 0x4428BC}, {'m', 0xD800CC}, {'M', 0xF878F8},
            {'n', 0xAC7C00}, {'N', 0x503000}, {'s', 0xFCA044}, {'t', 0x008888}, {'T', 0x004058},
        };
        for (Object[] e : p) PAL.put((Character) e[0], (Integer) e[1]);
    }

    static int rgb(char c) { return PAL.get(c); }

    // ---- builders -----------------------------------------------------------------------
    static BufferedImage make(String... rows) {
        int h = rows.length, w = 0;
        for (String r : rows) w = Math.max(w, r.length());
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < rows[y].length(); x++) {
                Integer c = PAL.get(rows[y].charAt(x));
                if (c != null) img.setRGB(x, y, 0xFF000000 | c);
            }
        return img;
    }

    static String[] mirrorRows(String... half) {
        int w = 0;
        for (String r : half) w = Math.max(w, r.length());
        String[] out = new String[half.length];
        for (int i = 0; i < half.length; i++) {
            StringBuilder sb = new StringBuilder(half[i]);
            while (sb.length() < w) sb.append('.');
            String left = sb.toString();
            out[i] = left + new StringBuilder(left).reverse();
        }
        return out;
    }

    /** Horizontally symmetric sprite from its left half. */
    static BufferedImage sym(String... half) { return make(mirrorRows(half)); }

    /** Fully symmetric sprite (both axes) from its top-left quadrant. */
    static BufferedImage quad(String... topLeft) {
        String[] top = mirrorRows(topLeft);
        String[] all = new String[top.length * 2];
        for (int i = 0; i < top.length; i++) {
            all[i] = top[i];
            all[all.length - 1 - i] = top[i];
        }
        return make(all);
    }

    /** Palette swap on the source rows. */
    static String[] swap(String[] rows, String from, String to) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            char[] cs = rows[i].toCharArray();
            for (int j = 0; j < cs.length; j++) {
                int k = from.indexOf(cs[j]);
                if (k >= 0) cs[j] = to.charAt(k);
            }
            out[i] = new String(cs);
        }
        return out;
    }

    private static final Map<BufferedImage, BufferedImage> WHITE = new IdentityHashMap<>();

    /** White silhouette used for hit-flash. */
    static synchronized BufferedImage white(BufferedImage src) {
        BufferedImage w = WHITE.get(src);
        if (w == null) {
            w = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < src.getHeight(); y++)
                for (int x = 0; x < src.getWidth(); x++)
                    if ((src.getRGB(x, y) >>> 24) != 0) w.setRGB(x, y, 0xFFFCFCFC);
            WHITE.put(src, w);
        }
        return w;
    }

    static BufferedImage flipV(BufferedImage src) {
        BufferedImage o = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++)
                o.setRGB(x, src.getHeight() - 1 - y, src.getRGB(x, y));
        return o;
    }

    static BufferedImage scale2(BufferedImage src) {
        BufferedImage o = new BufferedImage(src.getWidth() * 2, src.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.drawImage(src, 0, 0, o.getWidth(), o.getHeight(), null);
        g.dispose();
        return o;
    }

    static void draw(Graphics2D g, BufferedImage img, double cx, double cy) {
        g.drawImage(img, (int) Math.round(cx - img.getWidth() / 2.0), (int) Math.round(cy - img.getHeight() / 2.0), null);
    }

    /** 4x4 ordered-dither threshold (0..1). */
    static double bayer(int x, int y) {
        int[] m = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
        return (m[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0;
    }

    // ---- player -------------------------------------------------------------------------
    static final BufferedImage PLAYER = sym(
            ".......c",
            "......cw",
            "......cw",
            "......Bc",
            ".....dBb",
            ".....GBb",
            "....dgBc",
            "...dGgBw",
            "..dGggGB",
            ".dGgggGB",
            "dGgrgggG",
            "dGrrGggG",
            "dGr.dGgG",
            "dd...dGd",
            "......dr",
            "........");

    static final BufferedImage[] FLAME = {
            sym(".y", "yo", ".r"),
            sym(".w", "yy", "yo", ".r"),
    };

    static final BufferedImage DRONE = quad(
            "..dG",
            ".dGc",
            "dGcC",
            "GcCw");

    static final BufferedImage SHIP_ICON = sym(
            "...c",
            "..Bc",
            ".gBb",
            "gggG",
            "r..d");

    // ---- player shots -------------------------------------------------------------------
    static final BufferedImage[] VULCAN = {
            make(".w.", "wCw", "cCc", ".c.", ".b."),
            make(".w.", "wwC", "cCc", ".c.", ".b."),
    };
    static final BufferedImage[] LASER = {
            make(".C.", "cwc", "cwc", "cwc", "cwc", "cwc", "cwc", "cwc", "cwc", ".c."),
            make(".w.", "CwC", "CwC", "cwc", "CwC", "cwc", "CwC", "cwc", "cwc", ".c."),
    };
    static final BufferedImage[] LASER_BIG = {
            make(".cCc.", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", "cCwCc", ".cCc."),
            make(".CwC.", "cwwwc", "cCwCc", "cwwwc", "cCwCc", "cwwwc", "cCwCc", "cwwwc", "cCwCc", "cwwwc", "cCwCc", "cCwCc", ".cCc."),
    };
    static final BufferedImage[] MISSILE = {
            make(".o.", "oyo", "oYo", ".r."),
            make(".y.", "yYy", "oyo", ".R."),
    };

    // ---- enemy shots --------------------------------------------------------------------
    private static final String[] ORB_S = {".rMr.", "rMwMr", "MwwwM", "rMwMr", ".rMr."};
    private static final String[] ORB_B = {"..ppp..", ".pMMMp.", "pMwwwMp", "pMwwwMp", "pMwwwMp", ".pMMMp.", "..ppp.."};
    static final BufferedImage[] ORB_SMALL = {make(ORB_S), make(swap(ORB_S, "rM", "oy"))};
    static final BufferedImage[] ORB_BIG = {make(ORB_B), make(swap(ORB_B, "pM", "Pm"))};

    // ---- enemies ------------------------------------------------------------------------
    private static final String[] SCOUT_H = {
            "R.....",
            "Rr....",
            "Rr..dG",
            "Rrr.Gg",
            ".RrrGw",
            "..RrrY",
            "...Rry",
            "....Rr",
            ".....r",
            ".....R"};
    static final BufferedImage SCOUT = sym(SCOUT_H);
    static final BufferedImage SCOUT_B = sym(swap(SCOUT_H, "rRYy", "cBCw"));

    private static final String[] DIVER_H = {
            "P......",
            "Pp.....",
            "Ppp....",
            ".PppP.m",
            ".PpppMm",
            "..PppMw",
            "...PpMm",
            "....PpM",
            ".....Pp",
            "......p",
            "......P"};
    static final BufferedImage DIVER = sym(DIVER_H);
    static final BufferedImage DIVER_B = sym(swap(DIVER_H, "PpMm", "NnYs"));

    private static final String[] GUNSHIP_H = {
            "..dd........",
            ".dGGd...dddd",
            ".dgwd..dGGGG",
            ".dGGd.dGEEEE",
            ".dGGddGEeeee",
            "ddGGdGEelllw",
            "dGGGGGEellee",
            "dRGGGGEeeeee",
            "dRdGGGEEeeEE",
            ".R.ddGdEEEEG",
            ".R..ddGGdGcc",
            ".....dGgdGcC",
            "......dGddcw",
            "......d..ddc",
            "..........dd",
            "...........d"};
    static final BufferedImage GUNSHIP = sym(GUNSHIP_H);
    static final BufferedImage GUNSHIP_B = sym(swap(GUNSHIP_H, "Eelcw", "PpMmY"));

    static final BufferedImage TURRET = quad(
            "...ddddd",
            "..dGGGGG",
            ".dGggggg",
            "dGgGGGGG",
            "dGgGdRRR",
            "dGgGRrrr",
            "dGgGRrMM",
            "dGgGRrMw");

    static final BufferedImage CARRIER = sym(
            "....dddd",
            "..ddnnnn",
            ".dnyyyyy",
            ".nyYYYYY",
            "dnyYwwYY",
            "dnyYwYYy",
            "dnyyYYyy",
            "dnnyyyyy",
            ".dnnnyyy",
            ".dGdnnnn",
            "dGg.dddd",
            "dG......",
            ".d......");

    private static final String[] MINE_Q = {
            "d.....",
            ".d...G",
            "..dRRR",
            "..RrrR",
            ".GRrrM",
            ".gRrMw"};
    static final BufferedImage[] MINE = {quad(MINE_Q), quad(swap(MINE_Q, "Mw", "ry"))};

    static final BufferedImage WEAVER = sym(
            "C.......",
            "cC......",
            "bcC...pp",
            ".bcC.pPP",
            "..bcCPMm",
            "..bbcPmw",
            ".bccbPmm",
            "bcc..bPm",
            "cc....bP",
            "c......p");

    private static final String[] TANK_H = {
            "dddd....",
            "dGGd.ddd",
            "dddd.dEE",
            "dGGd.dEe",
            "dddd.dEe",
            "dGGd.dEl",
            "dddd.dEl",
            "dGGd.dEe",
            "dddd.dEe",
            "dGGd.dEE",
            "dddd.ddd",
            "dGGd....",
            "dddd...."};

    private static final String[] BOMBER_H = {
            "dd............",
            "dGd...........",
            "dGGd.......ddd",
            "dGgGd....ddGGG",
            ".dGgGdddGGgggg",
            ".dGggGGGggEEEE",
            "..dGgggggEeeee",
            "..dGgggggEelll",
            "...dGggGGEeelw",
            "...dGGdddGEeee",
            "....dd...dGEEE",
            "..........dGGG",
            "...........ddd"};

    private static final String[] SPINNER_Q = {
            "M......",
            ".Mm....",
            ".mMm...",
            "..mMdGg",
            "...dGgR",
            "...GgRr",
            "...gRrw"};

    // ---- enemy colour schemes -----------------------------------------------------------
    static final int SCHEMES = 7;
    private static final String SCHEME_FROM = "rRyYPpMmEel";
    private static final String[] SCHEME_TO = {
            "rRyYPpMmEel", // 0 default
            "cBwCTtCcBbC", // 1 ice
            "ynwYNnYsNny", // 2 gold
            "lEYwEellTtl", // 3 toxic
            "mPCwbcCcmMw", // 4 neon
            "gGYwGgwYdGg", // 5 bone
            "oRyYRryoRry", // 6 fire
    };

    private static BufferedImage[] symSchemes(String[] half) {
        BufferedImage[] o = new BufferedImage[SCHEMES];
        for (int i = 0; i < SCHEMES; i++) o[i] = sym(swap(half, SCHEME_FROM, SCHEME_TO[i]));
        return o;
    }

    private static BufferedImage[][] spinnerSchemes() {
        BufferedImage[][] o = new BufferedImage[SCHEMES][];
        for (int i = 0; i < SCHEMES; i++) {
            BufferedImage a = quad(swap(SPINNER_Q, SCHEME_FROM, SCHEME_TO[i]));
            o[i] = new BufferedImage[]{a, rotate45(a)};
        }
        return o;
    }

    static final BufferedImage[] SCOUTS = symSchemes(SCOUT_H);
    static final BufferedImage[] DIVERS = symSchemes(DIVER_H);
    static final BufferedImage[] GUNSHIPS = symSchemes(GUNSHIP_H);
    static final BufferedImage[] TANKS = symSchemes(TANK_H);
    static final BufferedImage[] BOMBERS = symSchemes(BOMBER_H);
    static final BufferedImage[][] SPINNERS = spinnerSchemes();

    /** Nearest-neighbour 45 degree rotation about the centre. */
    static BufferedImage rotate45(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        double cx = (w - 1) / 2.0, cy = (h - 1) / 2.0, c = Math.cos(Math.PI / 4), s = Math.sin(Math.PI / 4);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                double dx = x - cx, dy = y - cy;
                int sx = (int) Math.round(cx + dx * c + dy * s), sy = (int) Math.round(cy - dx * s + dy * c);
                if (sx >= 0 && sy >= 0 && sx < w && sy < h) o.setRGB(x, y, src.getRGB(sx, sy));
            }
        return o;
    }

    /** Replace exact colours (from[i] -> to[i]) in a copy of the image. */
    static BufferedImage recolor(BufferedImage src, int[] from, int[] to) {
        BufferedImage o = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++) {
                int p = src.getRGB(x, y);
                int c = p & 0xFFFFFF;
                for (int i = 0; i < from.length; i++) if (from[i] == c) { p = (p & 0xFF000000) | to[i]; break; }
                o.setRGB(x, y, p);
            }
        return o;
    }

    /** Darken (f < 1) or lighten toward white (f > 1). */
    static int shade(int rgb, double f) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        if (f <= 1) { r = (int) (r * f); g = (int) (g * f); b = (int) (b * f); }
        else {
            double t = Math.min(1, f - 1);
            r = (int) (r + (255 - r) * t); g = (int) (g + (255 - g) * t); b = (int) (b + (255 - b) * t);
        }
        return (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    static int lerp(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static final BufferedImage[] ROCK_BIG ={asteroid(20, 11), asteroid(20, 23), asteroid(22, 37)};
    static final BufferedImage[] ROCK_SMALL = {asteroid(10, 5), asteroid(10, 17), asteroid(9, 29)};

    // ---- effects ------------------------------------------------------------------------
    static final BufferedImage[] EXPLO_S = explosionFrames(16, 7, 1);
    static final BufferedImage[] EXPLO_M = scaleAll(explosionFrames(16, 9, 2));
    static final BufferedImage[] EXPLO_L = scaleAll(explosionFrames(28, 11, 3));
    static final BufferedImage CRATER = crater(16, 4);
    static final BufferedImage CRATER_BIG = crater(24, 9);

    static BufferedImage[] scaleAll(BufferedImage[] a) {
        BufferedImage[] o = new BufferedImage[a.length];
        for (int i = 0; i < a.length; i++) o[i] = scale2(a[i]);
        return o;
    }

    static BufferedImage[] explosionFrames(int s, int n, long seed) {
        Random r = new Random(seed);
        double c = (s - 1) / 2.0;
        double[][] noise = new double[s][s];
        for (double[] row : noise) for (int i = 0; i < row.length; i++) row[i] = r.nextDouble();
        int[][] stages = {
                {0xFCFCFC, 0xFCE0A8}, {0xFCE0A8, 0xF8B800}, {0xF8B800, 0xE45C10},
                {0xE45C10, 0xF83800}, {0xF83800, 0xA81000}, {0xA81000, 0x404040}, {0x7C7C7C, 0x404040}};
        BufferedImage[] out = new BufferedImage[n];
        for (int f = 0; f < n; f++) {
            double p = (f + 1.0) / n;
            double rad = c * Math.min(1, 0.35 + p * 0.85) + 0.5;
            double hole = p > 0.5 ? (p - 0.5) / 0.5 * rad * 0.9 : 0;
            int stage = (int) Math.min(stages.length - 1, p * stages.length);
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < s; y++)
                for (int x = 0; x < s; x++) {
                    double nz = noise[y][x];
                    double dd = Math.hypot(x - c, y - c) + (nz - 0.5) * s * 0.18;
                    if (dd >= rad || dd < hole) continue;
                    if (p > 0.7 && nz < (p - 0.7) * 2.2) continue;
                    boolean inner = dd < hole + (rad - hole) * 0.55;
                    img.setRGB(x, y, 0xFF000000 | (inner ? stages[stage][0] : stages[stage][1]));
                }
            out[f] = img;
        }
        return out;
    }

    static BufferedImage asteroid(int s, long seed) {
        Random r = new Random(seed);
        double[] radii = new double[12];
        for (int i = 0; i < radii.length; i++) radii[i] = 0.72 + r.nextDouble() * 0.28;
        double c = (s - 1) / 2.0, R = s / 2.0;
        int[][] craters = new int[3][];
        for (int i = 0; i < 3; i++) craters[i] = new int[]{(int) (c + (r.nextDouble() - 0.5) * s * 0.5), (int) (c + (r.nextDouble() - 0.5) * s * 0.5), 1 + r.nextInt(Math.max(1, s / 7))};
        int[] tones = {0x2A1C10, 0x503000, 0x7C5830, 0xAC7C50, 0xD8B080};
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < s; y++)
            for (int x = 0; x < s; x++) {
                double dx = x - c, dy = y - c;
                double a = (Math.atan2(dy, dx) + Math.PI) / (2 * Math.PI) * radii.length;
                int i0 = (int) a % radii.length, i1 = (i0 + 1) % radii.length;
                double fr = a - Math.floor(a);
                double rr = (radii[i0] * (1 - fr) + radii[i1] * fr) * R;
                double d = Math.hypot(dx, dy);
                if (d > rr) continue;
                double light = 0.55 - (dx * 0.5 + dy * 0.6) / R * 0.5 - (d / rr) * 0.25;
                for (int[] cr : craters) {
                    double cd = Math.hypot(x - cr[0], y - cr[1]);
                    if (cd <= cr[2]) light -= 0.3;
                    else if (cd <= cr[2] + 1 && x < cr[0]) light += 0.15;
                }
                int idx = (int) Math.floor(light * 4 + bayer(x, y) * 0.9);
                if (d > rr - 1) idx = 0;
                idx = Math.max(0, Math.min(tones.length - 1, idx));
                img.setRGB(x, y, 0xFF000000 | tones[idx]);
            }
        return img;
    }

    static BufferedImage crater(int s, long seed) {
        Random r = new Random(seed);
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        double c = (s - 1) / 2.0;
        for (int y = 0; y < s; y++)
            for (int x = 0; x < s; x++) {
                double d = Math.hypot(x - c, y - c) / (s / 2.0) + (r.nextDouble() - 0.5) * 0.35;
                if (d > 1) continue;
                int col = d < 0.45 ? 0x1C1008 : d < 0.75 ? 0x3C2810 : 0x503000;
                if (d > 0.75 && bayer(x, y) > 0.5) continue;
                img.setRGB(x, y, 0xFF000000 | col);
            }
        return img;
    }

    // ---- pickups ------------------------------------------------------------------------
    static BufferedImage capsule(int fill, int dark) {
        BufferedImage img = new BufferedImage(11, 11, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 11; y++)
            for (int x = 0; x < 11; x++) {
                double d = Math.hypot(x - 5, y - 5);
                if (d > 5.4) continue;
                int col = d > 4.5 ? 0x000000 : d > 3.6 ? dark : fill;
                if (d <= 4.5 && x + y >= 3 && x + y <= 4 && x > 0 && y > 0) col = 0xFCFCFC;
                img.setRGB(x, y, 0xFF000000 | col);
            }
        return img;
    }

    static BufferedImage[] coinFrames() {
        int[] widths = {4, 3, 1, 3};
        BufferedImage[] out = new BufferedImage[widths.length];
        for (int f = 0; f < widths.length; f++) {
            BufferedImage img = new BufferedImage(9, 9, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 9; y++) {
                int hw = (int) Math.round((4 - Math.abs(y - 4)) * widths[f] / 4.0);
                for (int x = 4 - hw; x <= 4 + hw; x++) {
                    boolean edge = x == 4 - hw || x == 4 + hw || y == 0 || y == 8;
                    int col = edge ? 0xAC7C00 : (x < 4 && y < 4 ? 0xFCFCFC : 0xF8B800);
                    img.setRGB(x, y, 0xFF000000 | col);
                }
            }
            out[f] = img;
        }
        return out;
    }

    static final BufferedImage[] COIN = coinFrames();

    static Color color(int rgb) { return new Color(rgb); }

    /** Application icon: the player ship on a starry badge, drawn at 32x32 and scaled up. */
    static BufferedImage appIcon(int size) {
        int n = 32;
        BufferedImage s = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                double ax = Math.abs(x - 15.5), ay = Math.abs(y - 15.5);
                double d = Math.max(ax, ay) + 0.25 * Math.min(ax, ay);
                if (d > 17) continue;
                int c = d > 15.6 ? 0x3CBCFC : d > 14.6 ? 0x0078F8 : (bayer(x, y) < (y / 40.0) ? 0x101848 : 0x080C28);
                s.setRGB(x, y, 0xFF000000 | c);
            }
        Graphics2D g = s.createGraphics();
        for (int i = 0; i < 14; i++) {
            g.setColor(new Color(i % 3 == 0 ? 0xFCFCFC : 0x7C7C7C));
            g.fillRect((i * 7 + 3) % 28 + 2, (i * 11 + 5) % 28 + 2, 1, 1);
        }
        g.drawImage(FLAME[1], 14, 22, null);
        g.drawImage(PLAYER, 8, 7, null);
        g.dispose();
        BufferedImage o = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D og = o.createGraphics();
        og.drawImage(s, 0, 0, size, size, null);
        og.dispose();
        return o;
    }
}
