package novastriker;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import static novastriker.Enemy.Type.*;
import static novastriker.PowerUp.Kind.*;

/** Sector 1 "EMERALD VALE": a planet surface with a winding river, forests and gun emplacements. */
final class Level1 extends Level {
    private static final int T = 16;
    private static final int GRASS = 0x00A800, GRASS_L = 0x58D854, GRASS_D = 0x007800;
    private static final BufferedImage[] GRASS_T = {grass(1, 0), grass(2, 0), grass(3, 1)};
    private static final BufferedImage FLOWERS = grass(4, 2);
    private static final BufferedImage TREE = tree(5);
    private static final BufferedImage TREE2 = tree(6);
    private static final BufferedImage ROCK = rock(7);
    private static final BufferedImage SAND = sand(8);
    private static final BufferedImage[] WATER = {water(0), water(1)};

    Level1(Game g) {
        super(g, 1, "EMERALD VALE", 0.5, 5500, Sound.SONG_L1);
    }

    @Override
    Boss createBoss() { return new WardenBoss(g); }

    static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    private BufferedImage tileAt(int row, int col, int tick) {
        double cx = 7.5 + 4.2 * Math.sin(row * 0.06) + 1.8 * Math.sin(row * 0.021 + 1);
        double w = 1.6 + 1.1 * Math.sin(row * 0.045 + 2);
        double d = Math.abs(col + 0.5 - cx);
        if (d < w) return WATER[((tick / 24) + row) % 2];
        if (d < w + 0.9) return SAND;
        int h = hash(row, col) % 100;
        if (h < 9) return TREE;
        if (h < 14) return TREE2;
        if (h < 17) return ROCK;
        if (h < 24) return FLOWERS;
        return GRASS_T[h % 3];
    }

    @Override
    void renderBackground(Graphics2D g2, double scroll, int tick) {
        int first = (int) Math.floor(scroll / T);
        int rows = Game.PH / T + 2;
        for (int r = first; r < first + rows; r++) {
            int sy = (int) Math.round(Game.PH - T * (r + 1) + scroll);
            for (int c = 0; c < Game.PW / T; c++) g2.drawImage(tileAt(r, c, tick), c * T, sy, null);
        }
    }

    @Override
    protected void script() {
        final double P = Math.PI;
        final int W = Game.PW;
        // opening skirmish
        wave(90, 5, 16, i -> e(SCOUT, 70, -10).sine(28, 0.05, 0));
        wave(300, 5, 16, i -> e(SCOUT, 170, -10).sine(28, 0.05, P));
        wave(500, 6, 22, i -> e(DIVER, 30 + i * 36, -10).dive(60));
        carrier(640, 120, POWER);
        wave(760, 6, 12, i -> e(SCOUT, -10, 30).arc(0, 0.022, 70, 2.0));
        wave(920, 6, 12, i -> e(SCOUT, W + 10, 30).arc(P, -0.022, 70, 2.0));
        turret(1080, 40);
        turret(1080, 200);
        turret(1140, 120);
        gunship(1240, 120, 70);
        wave(1260, 4, 24, i -> e(SCOUT, i % 2 == 0 ? 30 : 210, -10).sine(14, 0.06, 0));
        vee(1500, 120, SCOUT, 7);
        wave(1680, 8, 18, i -> e(DIVER, i % 2 == 0 ? 40 + i * 10 : 200 - i * 10, -10).dive(50 + (i % 3) * 15));
        gunship(1900, 60, 60);
        gunship(1960, 180, 80);
        carrier(2100, 120, LASER);
        for (int i = 0; i < 4; i++) turret(2200, 30 + i * 60);
        wave(2300, 10, 12, i -> e(SCOUT, i % 2 == 0 ? 60 : 180, -10).sine(36, 0.045, i % 2 == 0 ? 0 : P));
        wave(2550, 6, 12, i -> e(SCOUT, -10, 60).arc(0, 0.02, 80, 2.2));
        wave(2620, 6, 12, i -> e(SCOUT, W + 10, 60).arc(P, -0.02, 80, 2.2));
        carrier(2800, 60, SHIELD);
        carrier(2800, 180, POWER);
        // heavy middle section
        gunship(3000, 40, 55);
        gunship(3000, 200, 55);
        gunship(3100, 120, 90);
        wave(3050, 6, 30, i -> e(DIVER, 20 + (i * 47) % 200, -10).dive(40));
        turret(3300, 120);
        turret(3330, 90);
        turret(3330, 150);
        turret(3360, 60);
        turret(3360, 180);
        vee(3500, 70, SCOUT, 5);
        vee(3560, 170, SCOUT, 5);
        carrier(3700, 120, SIDEKICK);
        wave(3800, 12, 10, i -> i % 2 == 0 ? e(SCOUT, -10, 40).arc(0, 0.024, 65, 2.2) : e(SCOUT, W + 10, 40).arc(P, -0.024, 65, 2.2));
        turret(4100, 50);
        turret(4100, 190);
        wave(4200, 8, 20, i -> e(DIVER, 30 + (i * 61) % 180, -10).dive(55));
        gunship(4300, 120, 70);
        carrier(4500, 120, POWER);
        wave(4600, 14, 10, i -> e(SCOUT, 40 + (i % 3) * 80, -10).sine(20, 0.06, i * 0.7));
        gunship(4900, 50, 60);
        gunship(4900, 120, 80);
        gunship(4900, 190, 60);
        wave(5000, 10, 15, i -> e(DIVER, i % 2 == 0 ? 30 : 210, -10).dive(70));
        carrier(5200, 60, ARMOR);
        carrier(5200, 180, BOMB);
    }

    // ---- tile art -----------------------------------------------------------------------
    private static BufferedImage grass(long seed, int detail) {
        Random r = new Random(seed);
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                int c = GRASS;
                double n = r.nextDouble();
                if (n < 0.08) c = GRASS_L;
                else if (n < 0.18) c = GRASS_D;
                img.setRGB(x, y, c);
            }
        if (detail == 1) // tufts
            for (int k = 0; k < 3; k++) {
                int x = 2 + r.nextInt(11), y = 3 + r.nextInt(10);
                img.setRGB(x, y, GRASS_D); img.setRGB(x + 2, y, GRASS_D); img.setRGB(x + 1, y + 1, GRASS_D);
            }
        if (detail == 2) // flowers
            for (int k = 0; k < 4; k++) {
                int x = 1 + r.nextInt(13), y = 1 + r.nextInt(13);
                int col = k % 2 == 0 ? 0xFCFCFC : 0xF8B800;
                img.setRGB(x, y, col); img.setRGB(x + 1, y, 0xF83800); img.setRGB(x, y + 1, col);
            }
        return img;
    }

    private static BufferedImage tree(long seed) {
        BufferedImage img = grass(seed, 0);
        Random r = new Random(seed);
        double cx = 7.5 + r.nextInt(3) - 1, cy = 7.5 + r.nextInt(3) - 1;
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                double d = Math.hypot(x - cx, y - cy) + (r.nextDouble() - 0.5) * 1.2;
                double ds = Math.hypot(x - cx - 2, y - cy - 2);
                if (d < 7) {
                    int c;
                    if (d > 6) c = 0x004800;
                    else if (x - cx + y - cy < -4 && Sprites.bayer(x, y) < 0.6) c = GRASS_L;
                    else if (x - cx + y - cy > 3) c = 0x005800;
                    else c = Sprites.bayer(x, y) < 0.3 ? GRASS : GRASS_D;
                    img.setRGB(x, y, c);
                } else if (ds < 7 && Sprites.bayer(x, y) < 0.5) img.setRGB(x, y, 0x005800);
            }
        return img;
    }

    private static BufferedImage rock(long seed) {
        BufferedImage img = grass(seed, 0);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                double nx = (x - 7.5) / 6.5, ny = (y - 8.5) / 5.0;
                double d = nx * nx + ny * ny;
                if (d < 1) {
                    double l = 0.6 - nx * 0.3 - ny * 0.4;
                    int c = d > 0.8 ? 0x404040 : l > 0.75 ? 0xBCBCBC : l > 0.45 ? 0x7C7C7C : 0x585858;
                    img.setRGB(x, y, c);
                } else if (Math.hypot(x - 9.5, y - 13) < 4 && y > 12) img.setRGB(x, y, 0x007000);
            }
        return img;
    }

    private static BufferedImage sand(long seed) {
        Random r = new Random(seed);
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                double n = r.nextDouble();
                img.setRGB(x, y, n < 0.1 ? 0xAC7C00 : n < 0.3 ? 0xE4C890 : 0xFCD8A0);
            }
        return img;
    }

    private static BufferedImage water(int frame) {
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                int c = 0x2038EC;
                if (Sprites.bayer(x, y) < 0.25) c = 0x0000BC;
                int wy = (y + frame * 4) % 8;
                int wx = (x + (y / 8) * 5 + frame * 3) % 16;
                if (wy == 0 && wx < 4) c = 0x3CBCFC;
                if (wy == 0 && wx == 1) c = 0xA4E4FC;
                img.setRGB(x, y, c);
            }
        return img;
    }
}
