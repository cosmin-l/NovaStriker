package novastriker;

import java.awt.Polygon;
import java.awt.image.BufferedImage;

/** Procedural boss hulls: a shape mask shaded with a dithered 5-tone ramp, plus sockets for parts. */
final class BossArt {
    private BossArt() {}

    enum Shape { WEDGE, SAUCER, CRAB, FORTRESS, CRYSTAL, ORGANIC }

    interface Mask { boolean in(double nx, double ny); } // nx, ny in [0,1] across the image

    /** Generated hull: image plus part offsets relative to the image centre. */
    record Hull(BufferedImage img, double[][] slots, double[] core) {}

    static int[] tones(int base) {
        return new int[]{Sprites.shade(base, 0.22), Sprites.shade(base, 0.45), Sprites.shade(base, 0.7), base, Sprites.shade(base, 1.3)};
    }

    /** Shade a mask into an image: dark outline, light from the upper left, ordered dithering. */
    static BufferedImage render(int w, int h, Mask m, int base, boolean facets) {
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) in[y][x] = m.in((x + 0.5) / w, (y + 0.5) / h);
        int[] t = tones(base);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                if (!in[y][x]) continue;
                int edge = 9;
                for (int r = 1; r <= 2 && edge == 9; r++)
                    if (!at(in, x - r, y) || !at(in, x + r, y) || !at(in, x, y - r) || !at(in, x, y + r)) edge = r;
                double nx = (x - w / 2.0) / (w / 2.0), ny = (y - h / 2.0) / (h / 2.0);
                double light = 0.62 - nx * 0.22 - ny * 0.32;
                if (facets) light += ((nx > 0) == (ny > 0) ? 0.15 : -0.1);
                int idx = (int) Math.floor(light * 4 + Sprites.bayer(x, y) * 0.9);
                idx = Math.max(1, Math.min(4, idx));
                if (edge == 1) idx = 0;
                else if (edge == 2) idx = Math.min(idx, 2);
                img.setRGB(x, y, 0xFF000000 | t[idx]);
            }
        return img;
    }

    private static boolean at(boolean[][] in, int x, int y) {
        return y >= 0 && y < in.length && x >= 0 && x < in[0].length && in[y][x];
    }

    static void disc(BufferedImage img, double cx, double cy, double r, int col) {
        for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++)
            for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++)
                if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight() && Math.hypot(x - cx, y - cy) <= r)
                    img.setRGB(x, y, 0xFF000000 | col);
    }

    static void stripe(BufferedImage img, int y, int x0, int x1, int col) {
        for (int x = x0; x <= x1; x++)
            for (int yy = y; yy < y + 2; yy++)
                if (x >= 0 && x < img.getWidth() && yy >= 0 && yy < img.getHeight() && (img.getRGB(x, yy) >>> 24) != 0)
                    img.setRGB(x, yy, 0xFF000000 | (yy == y ? Sprites.shade(col, 1.3) : col));
    }

    static Hull hull(Shape shape, int base, int accent, int seed, double d) {
        int w = 84 + 2 * (int) Math.round(13 * d);
        int h = (int) Math.round(w * 0.68);
        Mask m;
        double[][] slots;
        double[] core;
        switch (shape) {
            case WEDGE -> {
                Polygon p = new Polygon();
                double[][] pts = {{0.12, 0.08}, {0.88, 0.08}, {1, 0.4}, {0.85, 0.72}, {0.62, 1}, {0.38, 1}, {0.15, 0.72}, {0, 0.4}};
                for (double[] q : pts) p.addPoint((int) (q[0] * 1000), (int) (q[1] * 1000));
                m = (nx, ny) -> p.contains(nx * 1000, ny * 1000) || (ny < 0.1 && (Math.abs(nx - 0.28) < 0.07 || Math.abs(nx - 0.72) < 0.07));
                slots = new double[][]{{-0.3, -0.1}, {0.3, -0.1}, {-0.38, 0.12}, {0.38, 0.12}, {-0.15, -0.28}, {0.15, -0.28}};
                core = new double[]{0, 0.1};
            }
            case SAUCER -> {
                m = (nx, ny) -> {
                    double a = (nx - 0.5) / 0.5, b = (ny - 0.58) / 0.3;
                    double c = (nx - 0.5) / 0.26, e = (ny - 0.4) / 0.32;
                    return a * a + b * b <= 1 || c * c + e * e <= 1;
                };
                slots = new double[][]{{-0.36, 0.08}, {0.36, 0.08}, {-0.18, 0.26}, {0.18, 0.26}, {-0.42, -0.02}, {0.42, -0.02}};
                core = new double[]{0, -0.1};
            }
            case CRAB -> {
                m = (nx, ny) -> {
                    double a = (nx - 0.5) / 0.3, b = (ny - 0.42) / 0.36;
                    if (a * a + b * b <= 1) return true;
                    for (int s = -1; s <= 1; s += 2) {
                        double cx = 0.5 + s * 0.33, cy = 0.76;
                        double dx = (nx - cx) / 0.16, dy = (ny - cy) / 0.22;
                        boolean claw = dx * dx + dy * dy <= 1;
                        double nd = Math.hypot((nx - cx) / 0.06, (ny - 0.98) / 0.12);
                        if (claw && nd > 1) return true;
                        double t = (nx - 0.5) / (cx - 0.5);
                        if (t > 0 && t < 1 && Math.abs(ny - (0.45 + t * 0.3)) < 0.06) return true;
                        for (int k = 0; k < 3; k++) {
                            double ly = 0.15 + k * 0.12;
                            double lt = (nx - 0.5) * s;
                            if (lt > 0.2 && lt < 0.5 && Math.abs(ny - (ly - (lt - 0.2) * 0.4)) < 0.025) return true;
                        }
                    }
                    return false;
                };
                slots = new double[][]{{-0.33, 0.26}, {0.33, 0.26}, {-0.18, -0.06}, {0.18, -0.06}, {-0.1, -0.27}, {0.1, -0.27}};
                core = new double[]{0, -0.04};
            }
            case FORTRESS -> {
                m = (nx, ny) -> {
                    if (nx > 0.1 && nx < 0.9 && ny > 0.14 && ny < 0.9) return ny > 0.2 || ((int) (nx * 14)) % 2 == 0;
                    for (double cx : new double[]{0.11, 0.89})
                        for (double cy : new double[]{0.15, 0.82})
                            if (Math.abs(nx - cx) < 0.11 && Math.abs(ny - cy) < 0.15) return true;
                    return false;
                };
                slots = new double[][]{{-0.39, -0.35}, {0.39, -0.35}, {-0.39, 0.32}, {0.39, 0.32}, {-0.2, 0.12}, {0.2, 0.12}};
                core = new double[]{0, -0.02};
            }
            case CRYSTAL -> {
                m = (nx, ny) -> Math.abs(nx - 0.5) / 0.3 + Math.abs(ny - 0.5) / 0.5 <= 1
                        || Math.abs(nx - 0.12) / 0.12 + Math.abs(ny - 0.6) / 0.3 <= 1
                        || Math.abs(nx - 0.88) / 0.12 + Math.abs(ny - 0.6) / 0.3 <= 1;
                slots = new double[][]{{-0.38, 0.1}, {0.38, 0.1}, {-0.13, -0.18}, {0.13, -0.18}, {-0.12, 0.24}, {0.12, 0.24}};
                core = new double[]{0, 0.02};
            }
            default -> { // ORGANIC
                double ph = seed * 0.7;
                m = (nx, ny) -> {
                    double dx = (nx - 0.5) / 0.48, dy = (ny - 0.45) / 0.38;
                    double a = Math.atan2(dy, dx);
                    double r = 1 + 0.07 * Math.sin(a * 5 + ph) + 0.04 * Math.sin(a * 11);
                    if (dx * dx + dy * dy <= r * r) return true;
                    for (double sx : new double[]{0.22, 0.4, 0.6, 0.78}) {
                        double t = (ny - 0.72) / 0.28;
                        if (t > 0 && t < 1 && Math.abs(nx - sx) < 0.035 * (1 - t)) return true;
                    }
                    return false;
                };
                slots = new double[][]{{-0.33, -0.08}, {0.33, -0.08}, {-0.18, 0.2}, {0.18, 0.2}, {-0.15, -0.28}, {0.15, -0.28}};
                core = new double[]{0, 0};
            }
        }
        BufferedImage img = render(w, h, m, base, shape == Shape.CRYSTAL);
        // decoration: accent stripes and dark sockets
        int ay = (int) (h * (shape == Shape.SAUCER ? 0.62 : 0.5));
        stripe(img, ay, (int) (w * 0.06), (int) (w * 0.3), accent);
        stripe(img, ay, (int) (w * 0.7), (int) (w * 0.94), accent);
        if (shape == Shape.SAUCER)
            for (int k = 0; k < 9; k++) disc(img, w * (0.1 + k * 0.1), h * 0.72, 1.2, k % 2 == 0 ? accent : 0xFCFCFC);
        double[][] abs = new double[slots.length][2];
        for (int i = 0; i < slots.length; i++) {
            abs[i][0] = Math.round(slots[i][0] * w);
            abs[i][1] = Math.round(slots[i][1] * h);
            disc(img, w / 2.0 + abs[i][0], h / 2.0 + abs[i][1], 9, 0x181818);
        }
        double[] c = {Math.round(core[0] * w), Math.round(core[1] * h)};
        disc(img, w / 2.0 + c[0], h / 2.0 + c[1], 12, 0x181818);
        disc(img, w / 2.0 + c[0], h / 2.0 + c[1], 11, 0x282828);
        return new Hull(img, abs, c);
    }

    static BufferedImage turret(int accent) {
        return Sprites.recolor(WardenBoss.TURRET, new int[]{0xAC7C00, 0xF8B800, 0xFCE0A8},
                new int[]{Sprites.shade(accent, 0.6), accent, Sprites.shade(accent, 1.4)});
    }

    static BufferedImage[] core(int color) {
        int[] from = {0xA81000, 0xF83800, 0xE45C10, 0xF8B800, 0xFCE0A8};
        int[] to = {Sprites.shade(color, 0.45), Sprites.shade(color, 0.75), Sprites.shade(color, 0.9), color, Sprites.shade(color, 1.45)};
        return new BufferedImage[]{Sprites.recolor(WardenBoss.CORE[0], from, to), Sprites.recolor(WardenBoss.CORE[1], from, to)};
    }
}
