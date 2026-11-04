package novastriker;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;


/** Shared helpers, weather overlays and the four parametric background generators. */
final class Backgrounds {
    private Backgrounds() {}

    static final int T = 16;

    enum Weather { NONE, SNOW, EMBERS, BUBBLES, RAIN, LIGHTNING, SPORES, DATA, ASH, DUST, SPARKLE }

    static int hash(int a, int b) { return Level1.hash(a, b); }

    /** Smooth value noise in [0,1]; optionally periodic in y. */
    static double vnoise(double x, double y, int seed, int periodY) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = lat(x0, y0, seed, periodY), b = lat(x0 + 1, y0, seed, periodY);
        double c = lat(x0, y0 + 1, seed, periodY), d = lat(x0 + 1, y0 + 1, seed, periodY);
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy;
    }

    private static double lat(int x, int y, int seed, int periodY) {
        if (periodY > 0) y = Math.floorMod(y, periodY);
        return (hash(x * 31 + seed, y * 17 - seed) % 10000) / 10000.0;
    }

    static double fbm(double x, double y, int seed, int periodY) {
        return vnoise(x, y, seed, periodY) * 0.6 + vnoise(x * 2, y * 2, seed + 7, periodY * 2) * 0.3
                + vnoise(x * 4, y * 4, seed + 13, periodY * 4) * 0.1;
    }

    static BufferedImage gradient(int w, int h, int top, int bottom) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int steps = 6;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                double t = y / (double) (h - 1) * steps;
                int k = (int) Math.floor(t + Sprites.bayer(x, y) - 0.5);
                k = Math.max(0, Math.min(steps, k));
                img.setRGB(x, y, Sprites.lerp(top, bottom, k / (double) steps));
            }
        return img;
    }

    private static final Color WHITE = new Color(0xFCFCFC);

    /** Stateless weather particles derived purely from the tick. */
    static void weather(Graphics2D g, Weather w, int tick, int rgb) {
        Color c = new Color(rgb);
        int pw = Game.PW, ph = Game.PH;
        switch (w) {
            case SNOW, ASH -> {
                for (int i = 0; i < 55; i++) {
                    int h1 = hash(i, 3), h2 = hash(i, 9);
                    double sp = w == Weather.SNOW ? 0.5 + (i % 3) * 0.3 : 0.35 + (i % 3) * 0.15;
                    int x = (int) Math.floorMod((long) (h1 % pw + Math.sin((tick + h2 % 100) * 0.02) * 8 + (w == Weather.ASH ? tick * 0.2 : 0)), pw);
                    int y = (int) ((h2 % ph + tick * sp) % ph);
                    g.setColor(i % 4 == 0 ? WHITE : c);
                    g.fillRect(x, y, i % 3 == 0 ? 2 : 1, i % 3 == 0 ? 2 : 1);
                }
            }
            case EMBERS, SPORES -> {
                for (int i = 0; i < 40; i++) {
                    int h1 = hash(i, 5), h2 = hash(i, 11);
                    double sp = w == Weather.EMBERS ? 0.6 + (i % 4) * 0.25 : 0.25 + (i % 3) * 0.12;
                    int x = (int) Math.floorMod((long) (h1 % pw + Math.sin((tick + h2 % 200) * 0.03) * 10), pw);
                    int y = ph - (int) ((h2 % ph + tick * sp) % ph);
                    boolean bright = ((tick + h1) / 6) % 3 == 0;
                    g.setColor(bright ? (w == Weather.EMBERS ? new Color(0xFCE0A8) : WHITE) : c);
                    g.fillRect(x, y, i % 5 == 0 ? 2 : 1, i % 5 == 0 ? 2 : 1);
                }
            }
            case BUBBLES -> {
                g.setColor(c);
                for (int i = 0; i < 28; i++) {
                    int h1 = hash(i, 21), h2 = hash(i, 23);
                    int s = 2 + i % 3;
                    int x = (int) Math.floorMod((long) (h1 % pw + Math.sin((tick + h2 % 90) * 0.05) * 4), pw);
                    int y = ph - (int) ((h2 % ph + tick * (0.6 + (i % 3) * 0.3)) % ph);
                    g.drawOval(x, y, s, s);
                }
            }
            case RAIN, LIGHTNING -> {
                g.setColor(c);
                for (int i = 0; i < 70; i++) {
                    int h1 = hash(i, 31), h2 = hash(i, 37);
                    int y = (int) ((h2 % ph + tick * 6.5) % ph);
                    int x = Math.floorMod(h1 % pw - y / 4, pw);
                    g.drawLine(x, y, x - 1, y + 4);
                }
                if (w == Weather.LIGHTNING) {
                    int cyc = tick % 420;
                    if (cyc < 8 && cyc % 4 < 2) {
                        Random r = new Random(tick / 420);
                        Composite old = g.getComposite();
                        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                        g.setColor(WHITE);
                        g.fillRect(0, 0, pw, ph);
                        g.setComposite(old);
                        int x = 30 + r.nextInt(pw - 60), y = 0;
                        g.setColor(new Color(0xFCF8C0));
                        while (y < ph * 0.7) {
                            int nx = x + r.nextInt(17) - 8, ny = y + 8 + r.nextInt(10);
                            g.drawLine(x, y, nx, ny);
                            g.drawLine(x + 1, y, nx + 1, ny);
                            x = nx;
                            y = ny;
                        }
                    }
                }
            }
            case DATA -> {
                for (int col = 0; col < 24; col++) {
                    int h = hash(col, 41);
                    int x = col * 10 + h % 6;
                    int head = (int) ((h % 300 + tick * (1.2 + (h % 5) * 0.35)) % (ph + 80)) - 40;
                    for (int k = 0; k < 7; k++) {
                        int yy = head - k * 5;
                        if (yy < 0 || yy > ph) continue;
                        g.setColor(k == 0 ? WHITE : new Color(Sprites.shade(rgb, 1 - k * 0.12)));
                        if (((hash(col * 7 + k, tick / 10)) & 1) == 0) g.fillRect(x, yy, 2, 3);
                        else g.fillRect(x, yy + 1, 3, 1);
                    }
                }
            }
            case DUST -> {
                g.setColor(c);
                for (int i = 0; i < 40; i++) {
                    int h1 = hash(i, 51), h2 = hash(i, 53);
                    int x = (int) ((h1 % pw + tick * (1.2 + (i % 3) * 0.5)) % pw);
                    int y = (int) ((h2 % ph + tick * 0.4) % ph);
                    g.fillRect(x, y, 2, 1);
                }
            }
            case SPARKLE -> {
                for (int i = 0; i < 30; i++) {
                    int h1 = hash(i, 61), h2 = hash(i, 67);
                    if (((tick + h1) / 7) % 6 != 0) continue;
                    int x = h1 % pw, y = (int) ((h2 % ph + tick * 0.3) % ph);
                    g.setColor(c);
                    g.fillRect(x - 1, y, 3, 1);
                    g.fillRect(x, y - 1, 1, 3);
                    g.setColor(WHITE);
                    g.fillRect(x, y, 1, 1);
                }
            }
            default -> { }
        }
    }

    // ======================================================================================
    /** Planet surface: river or island terrain with themed decorations. */
    static final class Terrain implements Background {
        enum Mode { RIVER, ISLANDS }
        enum Decor { CANOPY, SPOTTED, BOULDER, PINE, CACTUS, SKULL, PALM, CRYSTAL }

        record Deco(Decor kind, int c0, int c1, int c2, int c3) {}

        private final BufferedImage[] ground = new BufferedImage[3];
        private final BufferedImage[] liquid = new BufferedImage[2];
        private final BufferedImage shore;
        private final BufferedImage[] decor;
        private final Mode mode;
        private final double liquidParam;
        private final int density, seed;

        /**
         * @param g  ground colours {base, light, dark}
         * @param l  liquid colours {base, dark, highlight, sparkle}
         * @param s  shore colours {base, light, dark}
         * @param liquidParam river width scale (RIVER) or water threshold 0..1 (ISLANDS)
         */
        Terrain(int seed, int[] g, int[] l, int[] s, Mode mode, double liquidParam, int density, Deco... decos) {
            this.seed = seed;
            this.mode = mode;
            this.liquidParam = liquidParam;
            this.density = density;
            for (int i = 0; i < 3; i++) ground[i] = groundTile(seed + i, g, i == 2);
            for (int i = 0; i < 2; i++) liquid[i] = liquidTile(i, l);
            shore = groundTile(seed + 9, s, false);
            decor = new BufferedImage[decos.length];
            for (int i = 0; i < decos.length; i++) decor[i] = decoTile(groundTile(seed + 20 + i, g, false), decos[i], seed + i);
        }

        private BufferedImage tileAt(int row, int col, int tick) {
            int lf = ((tick / 24) + row) % 2;
            if (mode == Mode.RIVER) {
                double cx = 7.5 + 4.2 * Math.sin(row * 0.06 + seed) + 1.8 * Math.sin(row * 0.021 + 1);
                double w = (1.6 + 1.1 * Math.sin(row * 0.045 + 2)) * liquidParam;
                double d = Math.abs(col + 0.5 - cx);
                if (d < w) return liquid[lf];
                if (d < w + 0.9) return shore;
            } else {
                double n = fbm(col * 0.18, row * 0.18, seed, 0);
                if (n < liquidParam) return liquid[lf];
                if (n < liquidParam + 0.05) return shore;
            }
            int h = hash(row + seed * 1000, col) % 100;
            if (h < density && decor.length > 0) return decor[h % decor.length];
            return ground[h % 3];
        }

        @Override
        public void render(Graphics2D g2, double scroll, int tick) {
            int first = (int) Math.floor(scroll / T);
            for (int r = first; r < first + Game.PH / T + 2; r++) {
                int sy = (int) Math.round(Game.PH - T * (r + 1) + scroll);
                for (int c = 0; c < Game.PW / T; c++) g2.drawImage(tileAt(r, c, tick), c * T, sy, null);
            }
        }

        static BufferedImage groundTile(long seed, int[] c, boolean specks) {
            Random r = new Random(seed);
            BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    double n = r.nextDouble();
                    img.setRGB(x, y, n < 0.08 ? c[1] : n < 0.18 ? c[2] : c[0]);
                }
            if (specks)
                for (int k = 0; k < 3; k++) {
                    int x = 2 + r.nextInt(11), y = 3 + r.nextInt(10);
                    img.setRGB(x, y, c[2]); img.setRGB(x + 2, y, c[2]); img.setRGB(x + 1, y + 1, c[2]);
                }
            return img;
        }

        static BufferedImage liquidTile(int frame, int[] c) {
            BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    int col = Sprites.bayer(x, y) < 0.25 ? c[1] : c[0];
                    int wy = (y + frame * 4) % 8;
                    int wx = (x + (y / 8) * 5 + frame * 3) % 16;
                    if (wy == 0 && wx < 4) col = c[2];
                    if (wy == 0 && wx == 1) col = c[3];
                    img.setRGB(x, y, col);
                }
            return img;
        }

        static BufferedImage decoTile(BufferedImage img, Deco d, long seed) {
            Random r = new Random(seed * 31 + d.kind().ordinal());
            switch (d.kind()) {
                case CANOPY, SPOTTED -> {
                    double cx = 7.5 + r.nextInt(3) - 1, cy = 7.5 + r.nextInt(3) - 1;
                    for (int y = 0; y < T; y++)
                        for (int x = 0; x < T; x++) {
                            double dd = Math.hypot(x - cx, y - cy) + (d.kind() == Decor.CANOPY ? (r.nextDouble() - 0.5) * 1.2 : 0);
                            if (dd < 7) {
                                int c;
                                if (dd > 6) c = d.c0();
                                else if (x - cx + y - cy < -4 && Sprites.bayer(x, y) < 0.6) c = d.c2();
                                else if (x - cx + y - cy > 3) c = d.c3();
                                else c = d.c1();
                                img.setRGB(x, y, c);
                            } else if (Math.hypot(x - cx - 2, y - cy - 2) < 7 && Sprites.bayer(x, y) < 0.5) img.setRGB(x, y, Sprites.shade(img.getRGB(x, y) & 0xFFFFFF, 0.6));
                        }
                    if (d.kind() == Decor.SPOTTED)
                        for (int k = 0; k < 4; k++) {
                            int x = (int) cx - 3 + r.nextInt(6), y = (int) cy - 3 + r.nextInt(6);
                            img.setRGB(x, y, 0xFCFCFC); img.setRGB(x + 1, y, 0xFCFCFC); img.setRGB(x, y + 1, 0xFCFCFC);
                        }
                }
                case BOULDER -> {
                    for (int y = 0; y < T; y++)
                        for (int x = 0; x < T; x++) {
                            double nx = (x - 7.5) / 6.5, ny = (y - 8.5) / 5.0, dd = nx * nx + ny * ny;
                            if (dd < 1) {
                                double l = 0.6 - nx * 0.3 - ny * 0.4;
                                int c = dd > 0.8 ? d.c0() : l > 0.75 ? d.c2() : d.c1();
                                img.setRGB(x, y, c);
                            }
                        }
                    if (d.c3() != 0) for (int k = 0; k < 5; k++) img.setRGB(4 + r.nextInt(8), 6 + r.nextInt(5), d.c3());
                }
                case PINE -> {
                    for (int y = 0; y < T; y++)
                        for (int x = 0; x < T; x++) {
                            double dx = x - 7.5, dy = y - 7.5;
                            double a = Math.atan2(dy, dx), rr = Math.hypot(dx, dy);
                            double edge = 6.5 + Math.cos(a * 8) * 1.2;
                            if (rr > edge) continue;
                            int ring = (int) (rr / 2.2);
                            int c = ring % 2 == 0 ? d.c1() : d.c0();
                            if (rr < 2) c = d.c2();
                            if (dx + dy < -3 && Sprites.bayer(x, y) < 0.35) c = d.c3();
                            img.setRGB(x, y, c);
                        }
                }
                case CACTUS -> {
                    fill(img, 6, 2, 4, 12, d.c1());
                    fill(img, 6, 2, 1, 12, d.c2());
                    fill(img, 9, 2, 1, 12, d.c0());
                    fill(img, 2, 5, 4, 2, d.c1());
                    fill(img, 2, 3, 2, 3, d.c1());
                    fill(img, 10, 7, 4, 2, d.c1());
                    fill(img, 12, 4, 2, 4, d.c1());
                    fill(img, 7, 14, 3, 1, d.c3());
                }
                case SKULL -> {
                    for (int y = 3; y < 11; y++)
                        for (int x = 3; x < 13; x++)
                            if (Math.hypot(x - 7.5, y - 7) < 4.6) img.setRGB(x, y, x < 7 ? d.c0() : d.c1());
                    fill(img, 5, 10, 6, 3, d.c1());
                    fill(img, 5, 6, 2, 2, d.c2());
                    fill(img, 9, 6, 2, 2, d.c2());
                    fill(img, 7, 9, 2, 1, d.c2());
                    fill(img, 6, 12, 1, 1, d.c2());
                    fill(img, 9, 12, 1, 1, d.c2());
                    for (int i = 0; i < 6; i++) img.setRGB(1 + i, 14 - i / 2, d.c0());
                }
                case PALM -> {
                    for (int k = 0; k < 6; k++) {
                        double a = k * Math.PI / 3 + 0.3;
                        for (int i = 1; i < 8; i++) {
                            int x = (int) Math.round(7.5 + Math.cos(a) * i), y = (int) Math.round(7.5 + Math.sin(a) * i);
                            int c = i < 3 ? d.c2() : i < 6 ? d.c1() : d.c0();
                            fill(img, x, y, 2, 1, c);
                            if (i > 2 && i < 7) img.setRGB(Math.max(0, Math.min(15, x)), Math.max(0, Math.min(15, y + 1)), d.c0());
                        }
                    }
                    fill(img, 7, 7, 2, 2, d.c3());
                }
                case CRYSTAL -> {
                    int[][] shards = {{7, 8, 3, 7}, {4, 10, 2, 4}, {11, 10, 2, 5}};
                    for (int[] s : shards)
                        for (int y = 0; y < T; y++)
                            for (int x = 0; x < T; x++) {
                                double v = Math.abs(x - s[0]) / (double) s[2] + Math.abs(y - s[1]) / (double) s[3];
                                if (v > 1) continue;
                                int c = v > 0.8 ? d.c0() : x < s[0] ? d.c2() : d.c1();
                                img.setRGB(x, y, c);
                            }
                    img.setRGB(6, 4, d.c3());
                    img.setRGB(6, 5, d.c3());
                }
            }
            return img;
        }
    }

    static void fill(BufferedImage img, int x, int y, int w, int h, int c) {
        for (int yy = y; yy < y + h; yy++)
            for (int xx = x; xx < x + w; xx++)
                if (xx >= 0 && yy >= 0 && xx < img.getWidth() && yy < img.getHeight()) img.setRGB(xx, yy, 0xFF000000 | c);
    }

    // ======================================================================================
    /** Space / cavern backdrop with optional side walls and structures. */
    static final class Corridor implements Background {
        enum Back { STARS, GRADIENT, NEBULA, SUN, BLACKHOLE, RIFT, DEEPWATER }
        enum Wall { METAL, ROCK, CRYSTAL, FLESH, CORAL, ICE }

        private final Back back;
        private final int c1, c2;
        private final Starfield stars;
        private BufferedImage backImg, objImg, planet;
        private final BufferedImage[] tiles = new BufferedImage[4];
        private BufferedImage edgeL, edgeR, truss;
        private final int wallMax;
        private final boolean beams;
        private final int seed;

        /** @param wc wall palette {base, hi, lo, accent1, accent2}; wallMax 0 disables walls */
        Corridor(int seed, Back back, int c1, int c2, Wall wall, int[] wc, int wallMax, boolean beams, int planetColor) {
            this.seed = seed;
            this.back = back;
            this.c1 = c1;
            this.c2 = c2;
            this.wallMax = wallMax;
            this.beams = beams;
            stars = new Starfield(back == Back.BLACKHOLE ? 150 : 110, seed, Game.PW);
            switch (back) {
                case GRADIENT, DEEPWATER, RIFT -> backImg = gradient(Game.PW, Game.PH, c1, c2);
                case NEBULA -> backImg = nebula(c1, c2, seed);
                case SUN -> objImg = sun(150, c1, c2);
                case BLACKHOLE -> objImg = blackHole(200, c1, c2);
                default -> { }
            }
            if (planetColor != 0) planet = planet(80, planetColor);
            if (wallMax > 0) {
                for (int i = 0; i < 4; i++) tiles[i] = wallTile(wall, wc, i, seed + i);
                edgeL = edgeTile(wall, wc, false, seed);
                edgeR = edgeTile(wall, wc, true, seed);
            }
            if (beams) truss = trussTile(wc);
        }

        private int wallWidth(int row, double phase) {
            if (Math.sin(row * 0.018 + phase + seed) < -0.55) return 0;
            double w = 1.6 + 1.4 * Math.sin(row * 0.11 + phase) + 0.8 * Math.sin(row * 0.037 + phase * 2);
            return (int) Math.max(0, Math.min(wallMax, Math.round(w * wallMax / 4.0)));
        }

        @Override
        public void render(Graphics2D g, double scroll, int tick) {
            int pw = Game.PW, ph = Game.PH;
            switch (back) {
                case STARS -> { g.setColor(Color.BLACK); g.fillRect(0, 0, pw, ph); stars.render(g, tick); }
                case GRADIENT -> {
                    g.drawImage(backImg, 0, 0, null);
                    g.setColor(new Color(Sprites.shade(c2, 1.4)));
                    for (int i = 0; i < 40; i++) {
                        int y = (int) ((hash(i, 71) % ph + scroll * (0.6 + (i % 3) * 0.4)) % ph);
                        g.fillRect(hash(i, 73) % pw, y, 1, 1 + i % 2);
                    }
                }
                case DEEPWATER -> {
                    g.drawImage(backImg, 0, 0, null);
                    Composite old = g.getComposite();
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.12f));
                    g.setColor(new Color(0xA4E4FC));
                    for (int k = 0; k < 5; k++) {
                        int x = (int) (k * 60 + Math.sin(tick * 0.01 + k) * 20);
                        g.fillPolygon(new int[]{x, x + 14, x + 70, x + 50}, new int[]{0, 0, ph, ph}, 4);
                    }
                    g.setComposite(old);
                    g.setColor(new Color(Sprites.shade(c1, 1.6)));
                    for (int i = 0; i < 40; i++) {
                        int y = (int) ((hash(i, 79) % ph + scroll * (0.4 + (i % 3) * 0.3)) % ph);
                        g.fillRect(hash(i, 83) % pw, y, 1, 1);
                    }
                }
                case NEBULA -> {
                    int h = backImg.getHeight();
                    int off = (int) ((scroll * 0.35) % h);
                    g.drawImage(backImg, 0, off - h, null);
                    g.drawImage(backImg, 0, off, null);
                    stars.render(g, tick);
                }
                case SUN -> {
                    g.setColor(Color.BLACK);
                    g.fillRect(0, 0, pw, ph);
                    stars.render(g, tick);
                    int y = (int) ((scroll * 0.1) % 700) - 160;
                    g.drawImage(objImg, 110, y, null);
                }
                case BLACKHOLE -> {
                    g.setColor(Color.BLACK);
                    g.fillRect(0, 0, pw, ph);
                    stars.render(g, tick * 2.0);
                    int y = (int) ((scroll * 0.08) % 600) - 120;
                    g.drawImage(objImg, 20, y, null);
                }
                case RIFT -> {
                    g.drawImage(backImg, 0, 0, null);
                    stars.render(g, tick);
                    Random r = new Random(tick / 8);
                    Composite old = g.getComposite();
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
                    for (int k = 0; k < 4; k++) {
                        g.setColor(new Color(k % 2 == 0 ? 0xD800CC : 0x3CBCFC));
                        g.fillRect(r.nextInt(pw) - 40, r.nextInt(ph), 40 + r.nextInt(120), 1 + r.nextInt(3));
                    }
                    g.setComposite(old);
                }
            }
            if (planet != null) {
                int y = (int) ((scroll * 0.12) % 800) - 120;
                g.drawImage(planet, 30, y, null);
            }
            int first = (int) Math.floor(scroll / T);
            int cols = pw / T;
            for (int r = first; r < first + ph / T + 2; r++) {
                int sy = (int) Math.round(ph - T * (r + 1) + scroll);
                if (beams && Math.floorMod(r, 48) == 30)
                    for (int c = 0; c < cols; c++) g.drawImage(truss, c * T, sy, null);
                if (wallMax == 0) continue;
                int wl = wallWidth(r, 0), wr = wallWidth(r, 2.1);
                for (int c = 0; c < wl; c++) g.drawImage(c == wl - 1 ? edgeL : tiles[hash(r, c) % 4], c * T, sy, null);
                for (int c = 0; c < wr; c++) {
                    int cc = cols - 1 - c;
                    g.drawImage(c == wr - 1 ? edgeR : tiles[hash(r, cc) % 4], cc * T, sy, null);
                }
            }
        }

        static BufferedImage nebula(int c1, int c2, int seed) {
            int w = Game.PW, h = 480;
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            int period = 8;
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) {
                    double sx = x / 60.0, sy = y / 60.0;
                    double a = fbm(sx, sy, seed, period), b = fbm(sx + 5, sy, seed + 3, period);
                    int col = 0;
                    double va = (a - 0.45) * 3 + Sprites.bayer(x, y) * 0.4, vb = (b - 0.5) * 3 + Sprites.bayer(x + 1, y) * 0.4;
                    if (va > 0.2) col = Sprites.shade(c1, Math.min(1, 0.3 + va * 0.5));
                    if (vb > 0.3) col = Sprites.lerp(col, Sprites.shade(c2, Math.min(1, 0.3 + vb * 0.5)), 0.6);
                    img.setRGB(x, y, col);
                }
            return img;
        }

        static BufferedImage sun(int s, int c1, int c2) {
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            double c = s / 2.0, R = s * 0.36;
            for (int y = 0; y < s; y++)
                for (int x = 0; x < s; x++) {
                    double d = Math.hypot(x - c, y - c);
                    double a = Math.atan2(y - c, x - c);
                    if (d < R) {
                        double n = vnoise(x * 0.12, y * 0.12, 5, 0);
                        double v = 1 - d / R * 0.5 + (n - 0.5) * 0.5 + Sprites.bayer(x, y) * 0.3;
                        img.setRGB(x, y, 0xFF000000 | (v > 0.95 ? 0xFCF0A0 : v > 0.7 ? c1 : c2));
                    } else {
                        double flare = R + 6 + Math.sin(a * 9) * 5 + Math.sin(a * 23) * 3;
                        if (d < flare && Sprites.bayer(x, y) < (flare - d) / 10) img.setRGB(x, y, 0xFF000000 | c2);
                    }
                }
            return img;
        }

        static BufferedImage blackHole(int s, int c1, int c2) {
            int h = s / 2;
            BufferedImage img = new BufferedImage(s, h, BufferedImage.TYPE_INT_ARGB);
            double cx = s / 2.0, cy = h / 2.0;
            for (int y = 0; y < h; y++)
                for (int x = 0; x < s; x++) {
                    double nx = (x - cx) / (s / 2.0), ny = (y - cy) / (h / 2.0);
                    double d = Math.sqrt(nx * nx + ny * ny * 1.0);
                    double core = Math.hypot((x - cx) / 22.0, (y - cy) / 22.0);
                    if (core < 1) { img.setRGB(x, y, 0xFF000000); continue; }
                    if (core < 1.15) { img.setRGB(x, y, 0xFFFCFCFC); continue; }
                    double disk = Math.abs(ny * 3.2) + Math.abs(d - 0.55) * 1.6;
                    if (disk < 1) {
                        double v = 1 - disk + Math.sin(Math.atan2(ny, nx) * 6 + d * 12) * 0.15 + Sprites.bayer(x, y) * 0.35;
                        img.setRGB(x, y, 0xFF000000 | (v > 1.0 ? 0xFCF0A0 : v > 0.7 ? c1 : v > 0.45 ? c2 : Sprites.shade(c2, 0.5)));
                    }
                }
            return img;
        }

        static BufferedImage planet(int s, int base) {
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            int[] tones = {Sprites.shade(base, 0.2), Sprites.shade(base, 0.45), Sprites.shade(base, 0.7), base, Sprites.shade(base, 1.35)};
            double c = (s - 1) / 2.0, R = s / 2.0 - 1;
            for (int y = 0; y < s; y++)
                for (int x = 0; x < s; x++) {
                    double dx = (x - c) / R, dy = (y - c) / R, d = dx * dx + dy * dy;
                    if (d > 1) continue;
                    double nz = Math.sqrt(1 - d);
                    double light = (-dx * 0.6 - dy * 0.3 + nz * 0.6) * 0.75 + 0.15 + (vnoise(x * 0.15, y * 0.15, 3, 0) - 0.5) * 0.3;
                    int idx = (int) Math.floor(light * 4.2 + Sprites.bayer(x, y) * 0.9);
                    img.setRGB(x, y, 0xFF000000 | tones[Math.max(0, Math.min(4, idx))]);
                }
            return img;
        }

        static BufferedImage wallTile(Wall w, int[] c, int variant, long seed) {
            Random r = new Random(seed * 13 + variant);
            BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    int col = c[0];
                    switch (w) {
                        case METAL -> {
                            if (x == 0 || y == 0) col = c[1];
                            if (x == T - 1 || y == T - 1) col = c[2];
                            if ((x == 2 || x == T - 3) && (y == 2 || y == T - 3)) col = c[4];
                            if (variant == 1 && y > 3 && y < 12 && y % 2 == 0 && x > 2 && x < 13) col = c[2];
                            if (variant == 2 && x > 5 && x < 10 && y > 5 && y < 10) col = (x == 6 || y == 6) ? 0xFCFCFC : c[3];
                            if (variant == 3 && (x == 7 || x == 8)) col = x == 7 ? c[1] : c[2];
                        }
                        case ROCK -> {
                            double n = vnoise(x * 0.35 + variant * 4, y * 0.35, (int) seed, 0);
                            col = n > 0.62 ? c[1] : n < 0.35 ? c[2] : c[0];
                            if (variant == 2 && x > 6 && x < 9 && y > 8 && r.nextDouble() < 0.6) col = c[3];
                        }
                        case CRYSTAL, ICE -> {
                            int facet = ((x + y + variant * 5) / 6 + (x - y + 32) / 7) % 3;
                            col = facet == 0 ? c[1] : facet == 1 ? c[0] : c[2];
                            if (w == Wall.ICE && (x + y * 2 + variant) % 17 == 0) col = c[3];
                        }
                        case FLESH -> {
                            double vein = Math.abs(Math.sin(x * 0.6 + Math.sin(y * 0.4 + variant) * 2));
                            col = vein < 0.15 ? c[2] : (Sprites.bayer(x, y) < 0.2 ? c[1] : c[0]);
                        }
                        case CORAL -> {
                            double n = vnoise(x * 0.5 + variant * 3, y * 0.5, (int) seed + 5, 0);
                            col = n > 0.65 ? c[1] : n < 0.3 ? c[2] : c[0];
                        }
                    }
                    img.setRGB(x, y, col);
                }
            if (w == Wall.FLESH && variant >= 2) {
                int px = 4 + r.nextInt(8), py = 4 + r.nextInt(8);
                for (int y = -2; y <= 2; y++)
                    for (int x = -2; x <= 2; x++)
                        if (x * x + y * y <= 5) img.setRGB(px + x, py + y, (x < 0 && y < 0) ? c[4] : c[3]);
            }
            if (w == Wall.CORAL && variant >= 2)
                for (int k = 0; k < 3; k++) img.setRGB(2 + r.nextInt(12), 2 + r.nextInt(12), k == 0 ? c[3] : c[4]);
            if (w == Wall.CRYSTAL && variant == 3) { img.setRGB(5, 5, c[4]); img.setRGB(6, 5, c[3]); img.setRGB(5, 6, c[3]); }
            return img;
        }

        static BufferedImage edgeTile(Wall w, int[] c, boolean right, long seed) {
            BufferedImage base = wallTile(w, c, 0, seed + 99);
            BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < T; y++) {
                int lim = w == Wall.METAL ? 10 : 7 + (int) Math.round(Math.sin(y * 0.8 + seed) * 2 + Math.sin(y * 0.33) * 1.5);
                for (int x = 0; x < lim; x++) {
                    int col = base.getRGB(x, y) & 0xFFFFFF;
                    if (x == lim - 1) col = c[1];
                    if (x == lim - 2 && w != Wall.METAL) col = c[0];
                    if (w == Wall.METAL && y % 8 == 0) col = c[2];
                    if (w == Wall.METAL && x == 4 && y % 8 == 4) col = c[3];
                    img.setRGB(right ? T - 1 - x : x, y, 0xFF000000 | col);
                }
            }
            return img;
        }

        static BufferedImage trussTile(int[] c) {
            BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
            int a = 0xFF000000 | Sprites.shade(c[0], 0.8), b = 0xFF000000 | Sprites.shade(c[0], 0.6);
            for (int i = 0; i < T; i++) {
                img.setRGB(i, 2, a);
                img.setRGB(i, 13, a);
                img.setRGB(i, 3, b);
                img.setRGB(i, 12, b);
                int d = 2 + (i * 11) / 15;
                img.setRGB(i, d, b);
                img.setRGB(i, 15 - d, b);
            }
            return img;
        }
    }

    // ======================================================================================
    /** Top-down city / industrial / tech grid. */
    static final class City implements Background {
        enum Style { NEON, FACTORY, CIRCUIT, RUINS, FORTRESS, THRONE }

        private final Style style;
        private final BufferedImage[] roadV = new BufferedImage[2], roadH = new BufferedImage[2], cross = new BufferedImage[2];
        private final BufferedImage[] blocks = new BufferedImage[3];
        private final BufferedImage[] special = new BufferedImage[2];
        private final int seed;

        /** @param c palette {base, light, dark, accent1, accent2, accent3} */
        City(int seed, Style style, int[] c) {
            this.seed = seed;
            this.style = style;
            for (int f = 0; f < 2; f++) {
                roadV[f] = road(style, c, f, false);
                roadH[f] = road(style, c, f, true);
                cross[f] = crossTile(style, c, f);
                special[f] = special(style, c, f, seed);
            }
            for (int i = 0; i < 3; i++) blocks[i] = block(style, c, i, seed + i);
        }

        private boolean roadCol(int col) {
            if (style == Style.THRONE) return col >= 6 && col <= 8;
            return col == 4 || col == 10;
        }

        private boolean roadRow(int row) {
            if (style == Style.THRONE) return false;
            return Math.floorMod(row, 9) == 0;
        }

        @Override
        public void render(Graphics2D g, double scroll, int tick) {
            int first = (int) Math.floor(scroll / T);
            int f = (tick / 16) % 2;
            for (int r = first; r < first + Game.PH / T + 2; r++) {
                int sy = (int) Math.round(Game.PH - T * (r + 1) + scroll);
                boolean rr = roadRow(r);
                for (int col = 0; col < Game.PW / T; col++) {
                    boolean rc = roadCol(col);
                    BufferedImage img;
                    if (rr && rc) img = cross[f];
                    else if (rc) img = roadV[style == Style.FACTORY ? (tick / 4) % 2 : f];
                    else if (rr) img = roadH[style == Style.FACTORY ? (tick / 4) % 2 : f];
                    else {
                        int h = hash(r + seed * 77, col) % 100;
                        img = h < 12 ? special[(f + col) % 2] : blocks[h % 3];
                    }
                    g.drawImage(img, col * T, sy, null);
                }
            }
        }

        private static BufferedImage tile() { return new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB); }

        private static void base(BufferedImage img, int[] c, boolean border) {
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    int col = c[0];
                    if (border && (x == 0 || y == 0)) col = c[1];
                    if (border && (x == T - 1 || y == T - 1)) col = c[2];
                    img.setRGB(x, y, col);
                }
        }

        static BufferedImage road(Style s, int[] c, int f, boolean horizontal) {
            BufferedImage img = tile();
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    int u = horizontal ? y : x, v = horizontal ? x : y; // u = across road, v = along road
                    int col;
                    switch (s) {
                        case NEON -> {
                            col = 0x202028;
                            if (u == 0 || u == T - 1) col = 0x484850;
                            if ((u == 7 || u == 8) && (v + f * 4) % 8 < 4) col = c[3];
                        }
                        case FACTORY -> { // conveyor belt
                            col = u < 2 || u > 13 ? c[2] : ((v + f * 2) % 4 < 2 ? 0x303030 : 0x484848);
                            if (u == 2 || u == 13) col = 0xF8B800;
                        }
                        case CIRCUIT -> {
                            col = c[0];
                            if (u == 5 || u == 10) col = c[3];
                            if ((u == 5 || u == 10) && v % 8 == 3) col = c[4];
                        }
                        case RUINS -> {
                            col = Sprites.bayer(x, y) < 0.2 ? 0x484848 : 0x383838;
                            if ((u == 7) && v % 6 < 3) col = 0x787060;
                            if (hash(x * 3 + f, y) % 23 == 0) col = 0x202020;
                        }
                        case FORTRESS -> { // lava moat
                            boolean wave = ((v + f * 3 + u / 3) % 6) == 0;
                            col = wave ? c[4] : (Sprites.bayer(x, y) < 0.3 ? Sprites.shade(c[3], 0.7) : c[3]);
                            if (u == 0 || u == T - 1) col = c[2];
                        }
                        default -> { // THRONE: royal carpet
                            col = 0x501020;
                            if (u == 1 || u == T - 2) col = c[3];
                            if ((u + v + f) % 8 == 0 && u > 2 && u < 13) col = 0x782038;
                        }
                    }
                    img.setRGB(x, y, col);
                }
            return img;
        }

        static BufferedImage crossTile(Style s, int[] c, int f) {
            BufferedImage a = road(s, c, f, false), b = road(s, c, f, true);
            BufferedImage img = tile();
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) img.setRGB(x, y, (x + y) % 2 == 0 ? a.getRGB(x, y) : b.getRGB(x, y));
            if (s == Style.NEON || s == Style.RUINS) for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) img.setRGB(x, y, 0x282830);
            if (s == Style.CIRCUIT) {
                base(img, c, false);
                fill(img, 4, 4, 8, 8, c[3]);
                fill(img, 6, 6, 4, 4, c[2]);
            }
            return img;
        }

        static BufferedImage block(Style s, int[] c, int variant, long seed) {
            Random r = new Random(seed);
            BufferedImage img = tile();
            switch (s) {
                case NEON -> {
                    base(img, c, true);
                    if (variant == 1) { fill(img, 4, 4, 6, 5, c[2]); fill(img, 5, 5, 4, 1, c[1]); }
                    if (variant == 2) for (int y = 3; y < 13; y += 3) for (int x = 3; x < 13; x += 3) fill(img, x, y, 2, 1, 0xF8D878);
                }
                case FACTORY -> {
                    base(img, c, true);
                    for (int i = 0; i < T; i++) if (variant == 1 && (i / 2) % 2 == 0) { img.setRGB(i, 1, 0xF8B800); img.setRGB(i, 14, 0x202020); }
                    if (variant == 2) { fill(img, 3, 3, 10, 10, c[2]); fill(img, 4, 4, 8, 8, c[1]); fill(img, 7, 4, 2, 8, c[2]); }
                    if (variant == 0) { img.setRGB(2, 2, c[1]); img.setRGB(13, 13, c[1]); }
                }
                case CIRCUIT -> {
                    base(img, c, false);
                    if (variant == 0) {
                        fill(img, 3, 3, 10, 10, 0x181818);
                        fill(img, 4, 4, 8, 8, 0x303030);
                        for (int i = 4; i < 12; i += 2) { img.setRGB(i, 2, 0xBCBCBC); img.setRGB(i, 13, 0xBCBCBC); img.setRGB(2, i, 0xBCBCBC); img.setRGB(13, i, 0xBCBCBC); }
                        img.setRGB(5, 5, 0x7C7C7C);
                    } else if (variant == 1) {
                        fill(img, 5, 6, 6, 3, 0xC8A878);
                        fill(img, 7, 6, 1, 3, 0xA81000);
                        fill(img, 9, 6, 1, 3, 0x0078F8);
                        fill(img, 2, 7, 3, 1, c[3]);
                        fill(img, 11, 7, 3, 1, c[3]);
                    } else {
                        for (int k = 0; k < 6; k++) img.setRGB(1 + r.nextInt(14), 1 + r.nextInt(14), c[1]);
                        fill(img, 0, 11, 16, 1, c[3]);
                    }
                }
                case RUINS -> {
                    base(img, c, true);
                    for (int k = 0; k < 10; k++) {
                        int x = r.nextInt(15), y = r.nextInt(15);
                        fill(img, x, y, 2, 2, k % 3 == 0 ? c[2] : 0x504840);
                    }
                    if (variant == 1) for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (Math.hypot(x - 8, y - 8) < 5) img.setRGB(x, y, Math.hypot(x - 8, y - 8) < 3 ? 0x181010 : 0x302820);
                    if (variant == 2) { fill(img, 2, 2, 12, 2, c[1]); fill(img, 2, 2, 2, 12, c[1]); }
                }
                case FORTRESS -> {
                    for (int y = 0; y < T; y++)
                        for (int x = 0; x < T; x++) {
                            int row = y / 4, off = (row % 2) * 4;
                            boolean mortar = y % 4 == 3 || (x + off) % 8 == 7;
                            img.setRGB(x, y, mortar ? c[2] : (Sprites.bayer(x, y) < 0.15 ? c[1] : c[0]));
                        }
                    if (variant == 2) {
                        for (int y = 0; y < T; y++)
                            for (int x = 0; x < T; x++) {
                                double d = Math.hypot(x - 7.5, y - 7.5);
                                if (d < 7) img.setRGB(x, y, d > 6 ? c[2] : ((int) (Math.atan2(y - 7.5, x - 7.5) * 4) % 2 == 0 ? c[1] : c[0]));
                                if (d < 3) img.setRGB(x, y, 0x101010);
                            }
                    }
                }
                case THRONE -> {
                    for (int y = 0; y < T; y++)
                        for (int x = 0; x < T; x++) {
                            int col = (x + y) % 16 < 8 == (x - y + 16) % 16 < 8 ? c[0] : c[1];
                            if (x == 0 || y == 0) col = c[3];
                            if (x == 8 && y == 8) col = c[4];
                            img.setRGB(x, y, col);
                        }
                    if (variant == 2)
                        for (int y = 0; y < T; y++)
                            for (int x = 0; x < T; x++) {
                                double d = Math.hypot(x - 7.5, y - 7.5);
                                if (d < 3.6) img.setRGB(x, y, d > 2.6 ? c[5] : (x < 7 && y < 7 ? c[3] : c[2]));
                            }
                }
            }
            return img;
        }

        static BufferedImage special(Style s, int[] c, int f, long seed) {
            BufferedImage img = block(s, c, 0, seed + 5);
            switch (s) {
                case NEON -> {
                    int col = f == 0 ? c[3] : c[4];
                    fill(img, 3, 6, 10, 4, 0x101018);
                    for (int x = 4; x < 12; x++) img.setRGB(x, 7 + (x % 2), col);
                    fill(img, 3, 6, 10, 1, c[5]);
                }
                case FACTORY -> {
                    fill(img, 2, 2, 12, 12, c[2]);
                    for (int y = 3; y < 13; y++)
                        for (int x = 3; x < 13; x++)
                            img.setRGB(x, y, ((x + y + f * 2) % 5 == 0) ? c[4] : c[3]);
                }
                case CIRCUIT -> {
                    fill(img, 6, 6, 4, 4, 0x181818);
                    fill(img, 7, 7, 2, 2, f == 0 ? c[5] : 0x303030);
                }
                case RUINS -> {
                    for (int k = 0; k < 9; k++) {
                        int x = 4 + hash(k, f) % 8, y = 3 + hash(f, k) % 10;
                        img.setRGB(x, y, k % 3 == 0 ? 0xFCE0A8 : k % 3 == 1 ? c[3] : 0xA81000);
                    }
                }
                case FORTRESS -> {
                    fill(img, 5, 5, 6, 6, 0x101010);
                    fill(img, 6, 6, 4, 4, f == 0 ? c[4] : c[3]);
                }
                case THRONE -> {
                    int col = f == 0 ? c[5] : c[4];
                    for (int i = 2; i < 14; i++) { img.setRGB(i, 8, col); img.setRGB(8, i, col); }
                    for (int i = -3; i <= 3; i++) { img.setRGB(8 + i, 8 + i, col); img.setRGB(8 + i, 8 - i, col); }
                }
            }
            return img;
        }
    }

    // ======================================================================================
    /** Open sky with parallax cloud layers, or a cyberspace grid. */
    static final class Sky implements Background {
        private final BufferedImage backImg;
        private final BufferedImage[] clouds;
        private final boolean grid;
        private final int gridColor;

        /** @param cc cloud colours {shadow, base, highlight}; null for no clouds */
        Sky(int seed, int top, int bottom, int[] cc, boolean grid, int gridColor) {
            backImg = gradient(Game.PW, Game.PH, top, bottom);
            this.grid = grid;
            this.gridColor = gridColor;
            if (cc == null) clouds = new BufferedImage[0];
            else {
                clouds = new BufferedImage[4];
                for (int i = 0; i < 4; i++) clouds[i] = cloud(48 + i * 10, 24 + i * 4, cc, seed + i);
            }
        }

        @Override
        public void render(Graphics2D g, double scroll, int tick) {
            g.drawImage(backImg, 0, 0, null);
            if (grid) {
                g.setColor(new Color(gridColor));
                int off = (int) (scroll * 1.5) % 24;
                for (int y = off - 24; y < Game.PH; y += 24) g.fillRect(0, y, Game.PW, 1);
                for (int x = 0; x < Game.PW; x += 24) g.fillRect(x, 0, 1, Game.PH);
                g.setColor(new Color(Sprites.shade(gridColor, 0.5)));
                for (int y = off - 12; y < Game.PH; y += 24) g.fillRect(0, y, Game.PW, 1);
            }
            for (int layer = 0; layer < 2 && clouds.length > 0; layer++) {
                double sp = layer == 0 ? 0.5 : 1.4;
                int n = layer == 0 ? 7 : 5;
                Composite old = g.getComposite();
                if (layer == 0) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                for (int k = 0; k < n; k++) {
                    int span = Game.PH + 90;
                    int y = (int) ((hash(k, layer * 3 + 1) % span + scroll * sp) % span) - 60;
                    int x = hash(k, layer * 5 + 2) % (Game.PW + 30) - 40;
                    g.drawImage(clouds[(k + layer) % clouds.length], x, y, null);
                }
                g.setComposite(old);
            }
        }

        static BufferedImage cloud(int w, int h, int[] cc, long seed) {
            Random r = new Random(seed);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            int n = 5;
            double[][] puffs = new double[n][3];
            for (int i = 0; i < n; i++) {
                puffs[i][0] = w * (0.2 + 0.6 * i / (n - 1.0)) + r.nextInt(5) - 2;
                puffs[i][1] = h * (0.45 + (r.nextDouble() - 0.5) * 0.3);
                puffs[i][2] = h * (0.3 + r.nextDouble() * 0.2);
            }
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) {
                    double best = 9;
                    for (double[] p : puffs) best = Math.min(best, Math.hypot(x - p[0], y - p[1]) / p[2]);
                    if (best > 1) continue;
                    double l = (y / (double) h) - (best * 0.3) + Sprites.bayer(x, y) * 0.25;
                    int col = l < 0.35 ? cc[2] : l < 0.7 ? cc[1] : cc[0];
                    img.setRGB(x, y, 0xFF000000 | col);
                }
            return img;
        }
    }
}
