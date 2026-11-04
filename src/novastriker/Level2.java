package novastriker;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static novastriker.Enemy.Type.*;
import static novastriker.PowerUp.Kind.*;

/** Sector 2 "VOID STATION": deep space, an asteroid belt and the hull of a derelict station. */
final class Level2 extends Level {
    private static final int T = 16;
    private static final int BASE = 0x3C3C50, HI = 0x5C5C78, LO = 0x202030, RIVET = 0x8888A0;
    private static final BufferedImage PANEL = panel(0);
    private static final BufferedImage VENT = panel(1);
    private static final BufferedImage[] LIGHT = {panel(2), panel(3)};
    private static final BufferedImage PIPE = panel(4);
    private static final BufferedImage EDGE_L = edge(false), EDGE_R = edge(true);
    private static final BufferedImage TRUSS = truss();
    private static final BufferedImage PLANET = planet(96);

    private final Starfield stars = new Starfield(120, 99, Game.PW);

    Level2(Game g) {
        super(g, 2, "VOID STATION", 0.7, 6000, Sound.SONG_L2);
        scheme = 1;
        ground = false;
    }

    @Override
    Boss createBoss() { return new HiveBoss(g); }

    private static int wallWidth(int row, double phase) {
        if (Math.sin(row * 0.018 + phase) < -0.55) return 0;
        double w = 1.6 + 1.4 * Math.sin(row * 0.11 + phase) + 0.8 * Math.sin(row * 0.037 + phase * 2);
        return (int) Math.max(0, Math.min(4, Math.round(w)));
    }

    private BufferedImage wallTile(int row, int col, int tick, boolean inner) {
        if (inner) return null;
        int h = Level1.hash(row, col) % 20;
        if (h == 0) return LIGHT[((tick / 30) + col) % 2];
        if (h < 3) return VENT;
        if (h < 5) return PIPE;
        return PANEL;
    }

    @Override
    void renderBackground(Graphics2D g2, double scroll, int tick) {
        g2.setColor(java.awt.Color.BLACK);
        g2.fillRect(0, 0, Game.PW, Game.PH);
        stars.render(g2, tick);
        int py = (int) ((scroll * 0.12) % 900) - 140;
        g2.drawImage(PLANET, 120, py, null);

        int first = (int) Math.floor(scroll / T);
        int rows = Game.PH / T + 2;
        int cols = Game.PW / T;
        for (int r = first; r < first + rows; r++) {
            int sy = (int) Math.round(Game.PH - T * (r + 1) + scroll);
            if (Math.floorMod(r, 56) == 30) {
                for (int c = 0; c < cols; c++) g2.drawImage(TRUSS, c * T, sy, null);
            }
            int wl = wallWidth(r, 0), wr = wallWidth(r, 2.1);
            for (int c = 0; c < wl; c++) g2.drawImage(c == wl - 1 ? EDGE_L : wallTile(r, c, tick, false), c * T, sy, null);
            for (int c = 0; c < wr; c++) {
                int cc = cols - 1 - c;
                g2.drawImage(c == wr - 1 ? EDGE_R : wallTile(r, cc, tick, false), cc * T, sy, null);
            }
        }
    }

    @Override
    protected void script() {
        final double P = Math.PI;
        final int W = Game.PW;
        // asteroid belt opening
        for (int i = 0; i < 12; i++) {
            final int k = i;
            at(60 + i * 40, () -> g.spawn(e(ROCK, 20 + (k * 73) % 200, -14)));
        }
        wave(300, 6, 20, i -> e(WEAVER, -12, 40).side(1.4, 0.15));
        wave(450, 6, 20, i -> e(WEAVER, W + 12, 70).side(-1.4, 0.15));
        carrier(600, 120, POWER);
        wave(700, 8, 14, i -> e(SCOUT, -10, 30).arc(0, 0.024, 65, 2.3));
        wave(900, 6, 30, i -> e(MINE, 30 + (i * 67) % 180, -10));
        gunship(1100, 70, 60);
        gunship(1100, 170, 60);
        wave(1200, 10, 12, i -> e(SCOUT, i % 2 == 0 ? 50 : 190, -10).sine(30, 0.05, i % 2 == 0 ? 0 : P));
        for (int i = 0; i < 24; i++) {
            final int k = i;
            at(1400 + i * 20, () -> g.spawn(e(k % 3 == 0 ? ROCK : ROCK_SMALL, 10 + (k * 97) % 220, -14)));
        }
        wave(1500, 5, 24, i -> e(WEAVER, -12, 50).side(1.3, 0.1));
        wave(1560, 5, 24, i -> e(WEAVER, W + 12, 30).side(-1.3, 0.1));
        carrier(1800, 120, SIDEKICK);
        wave(2000, 10, 16, i -> e(DIVER, 20 + (i * 53) % 200, -10).dive(50 + (i % 2) * 20));
        gunship(2300, 50, 55);
        gunship(2300, 190, 55);
        gunship(2380, 120, 85);
        wave(2500, 6, 25, i -> e(MINE, 40 + i * 32, -10));
        wave(2520, 8, 18, i -> i % 2 == 0 ? e(WEAVER, -12, 60).side(1.5, 0.2) : e(WEAVER, W + 12, 60).side(-1.5, 0.2));
        carrier(2700, 60, VULCAN);
        carrier(2700, 180, SHIELD);
        vee(2900, 80, SCOUT, 7);
        vee(3000, 160, SCOUT, 7);
        for (int i = 0; i < 18; i++) {
            final int k = i;
            at(3200 + i * 22, () -> g.spawn(k % 4 == 0 ? e(MINE, 20 + (k * 59) % 200, -10) : e(ROCK, 20 + (k * 83) % 200, -14)));
        }
        gunship(3700, 120, 70);
        wave(3700, 12, 10, i -> i % 2 == 0 ? e(SCOUT, -10, 50).arc(0, 0.026, 60, 2.4) : e(SCOUT, W + 10, 50).arc(P, -0.026, 60, 2.4));
        carrier(3900, 120, POWER);
        wave(4100, 16, 14, i -> i % 2 == 0 ? e(WEAVER, -12, 30 + (i % 4) * 15).side(1.6, 0.1) : e(WEAVER, W + 12, 40 + (i % 4) * 15).side(-1.6, 0.1));
        wave(4400, 12, 14, i -> e(DIVER, 20 + (i * 41) % 200, -10).dive(45));
        gunship(4600, 40, 50);
        gunship(4600, 200, 50);
        gunship(4680, 90, 80);
        gunship(4680, 150, 80);
        at(4800, () -> {
            for (int i = 0; i < 8; i++) g.spawn(e(MINE, 120 + Math.cos(i * P / 4) * 60, -40 + Math.sin(i * P / 4) * 30));
        });
        carrier(5100, 60, ARMOR);
        carrier(5100, 180, BOMB);
        wave(5200, 14, 10, i -> e(SCOUT, 30 + (i % 4) * 60, -10).sine(18, 0.07, i));
        wave(5350, 10, 16, i -> i % 2 == 0 ? e(WEAVER, -12, 45).side(1.6, 0.2) : e(WEAVER, W + 12, 45).side(-1.6, 0.2));
        gunship(5500, 120, 70);
        wave(5550, 8, 20, i -> e(DIVER, 30 + (i * 29) % 180, -10).dive(60));
        carrier(5750, 120, POWER);
    }

    // ---- tile art -----------------------------------------------------------------------
    private static BufferedImage panel(int kind) {
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                int c = BASE;
                if (x == 0 || y == 0) c = HI;
                if (x == T - 1 || y == T - 1) c = LO;
                if ((x == 2 || x == T - 3) && (y == 2 || y == T - 3)) c = RIVET;
                img.setRGB(x, y, c);
            }
        switch (kind) {
            case 1 -> { for (int y = 4; y < 12; y += 2) for (int x = 3; x < 13; x++) img.setRGB(x, y, LO); }
            case 2, 3 -> {
                int col = kind == 2 ? 0xF83800 : 0x3CBCFC;
                for (int y = 6; y < 10; y++) for (int x = 6; x < 10; x++) img.setRGB(x, y, (x == 6 || y == 6) ? 0xFCFCFC : col);
            }
            case 4 -> {
                for (int y = 0; y < T; y++) {
                    img.setRGB(6, y, 0x585870);
                    img.setRGB(7, y, 0x8888A0);
                    img.setRGB(8, y, 0x585870);
                    img.setRGB(9, y, LO);
                }
            }
            default -> { }
        }
        return img;
    }

    private static BufferedImage edge(boolean right) {
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < 10; x++) {
                int c = BASE;
                if (x == 9) c = HI;
                if (x == 8) c = 0x484860;
                if (y % 8 == 0) c = LO;
                if (x == 4 && y % 8 == 4) c = 0xF8B800;
                img.setRGB(right ? T - 1 - x : x, y, 0xFF000000 | c);
            }
        return img;
    }

    private static BufferedImage truss() {
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < T; i++) {
            img.setRGB(i, 2, 0xFF303048);
            img.setRGB(i, 13, 0xFF303048);
            img.setRGB(i, 3, 0xFF242436);
            img.setRGB(i, 12, 0xFF242436);
            int d = 2 + (i * 11) / 15;
            img.setRGB(i, d, 0xFF2C2C40);
            img.setRGB(i, 15 - d, 0xFF2C2C40);
        }
        return img;
    }

    private static BufferedImage planet(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        int[] tones = {0x140820, 0x281040, 0x4428BC, 0x6844FC, 0x9878F8};
        double c = (s - 1) / 2.0, R = s / 2.0 - 1;
        for (int y = 0; y < s; y++)
            for (int x = 0; x < s; x++) {
                double dx = (x - c) / R, dy = (y - c) / R;
                double d = dx * dx + dy * dy;
                if (d > 1) continue;
                double nz = Math.sqrt(1 - d);
                double light = (-dx * 0.6 - dy * 0.3 + nz * 0.6) * 0.75 + 0.15;
                double band = Math.sin(dy * 11 + Math.sin(dx * 3) * 0.6) * 0.12;
                int idx = (int) Math.floor((light + band) * 4.2 + Sprites.bayer(x, y) * 0.9);
                idx = Math.max(0, Math.min(tones.length - 1, idx));
                img.setRGB(x, y, 0xFF000000 | tones[idx]);
            }
        return img;
    }
}
