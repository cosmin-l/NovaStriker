package novastriker;

import java.awt.Graphics2D;
import java.util.Random;

import static novastriker.Enemy.Type.*;
import static novastriker.PowerUp.Kind.*;

/** Sectors 3..30: background and boss come from a {@link Theme}, waves are generated from its pattern mix. */
final class ThemedLevel extends Level {
    static final int FINAL_SECTOR = 30;

    private final Theme th;
    private final Background bg;

    ThemedLevel(Game g, int number) {
        super(g, number, Theme.forSector(number).name, Theme.forSector(number).scroll, 4200 + number * 40, Sound.songForSector(number));
        th = Theme.forSector(number);
        bg = th.bg.get();
        scheme = th.scheme;
        ground = th.ground;
    }

    @Override
    void renderBackground(Graphics2D g2, double scroll, int tick) {
        bg.render(g2, scroll, tick);
        Backgrounds.weather(g2, th.weather, tick, th.weatherColor);
    }

    @Override
    Boss createBoss() { return number == FINAL_SECTOR ? new OmegaBoss(g) : new GenericBoss(g, th, number); }

    @Override
    int bossSong() { return number == FINAL_SECTOR ? Sound.SONG_FINAL : (number % 2 == 0 ? Sound.SONG_BOSS2 : Sound.SONG_BOSS); }

    @Override
    String tagline() { return number == FINAL_SECTOR ? "FINAL SECTOR" : "GET READY!"; }

    @Override
    protected void script() {
        Random r = new Random(number * 1337L + 7 + pass * 7919L);
        double d = g.diff();
        int end = segmentTime - 240;
        double[] at = {0.08, 0.26, 0.44, 0.62, 0.80, 0.93};
        PowerUp.Kind[][] opts = {{POWER}, {SHIELD, SIDEKICK, LASER, VULCAN}, {POWER}, {SHIELD, ARMOR, SIDEKICK}, {BOMB, POWER, ARMOR}, {SHIELD, BOMB}};
        for (int i = 0; i < at.length; i++) {
            PowerUp.Kind[] o = opts[i];
            carrier((int) (end * at[i]), 40 + r.nextInt(160), o[r.nextInt(o.length)]);
        }
        int t = 100;
        String pat = th.patterns;
        while (t < end) {
            char p = pat.charAt(r.nextInt(pat.length()));
            int dur = emit(p, t, r, d);
            if (r.nextDouble() < 0.18 + 0.4 * d) emit(pat.charAt(r.nextInt(pat.length())), t + 40, r, d);
            t += (int) (dur * (1.05 - 0.35 * d)) + 30;
        }
    }

    /** Schedules one wave starting at t; returns its approximate duration in frames. */
    private int emit(char p, int t, Random r, double d) {
        final double P = Math.PI;
        final int W = Game.PW;
        int extra = (int) Math.round(d * 4);
        if ((p == 'T' || p == 'K') && !ground) p = 'S';
        switch (p) {
            case 'S' -> {
                int n = 5 + extra;
                double x1 = 40 + r.nextInt(60), x2 = W - x1;
                wave(t, n, 16, i -> e(SCOUT, x1, -10).sine(26, 0.05, 0));
                wave(t + 8, n, 16, i -> e(SCOUT, x2, -10).sine(26, 0.05, P));
                return n * 16 + 60;
            }
            case 'A' -> {
                int n = 6 + extra, side = r.nextInt(3);
                double y0 = 25 + r.nextInt(50), rate = 0.02 + r.nextDouble() * 0.008;
                if (side != 1) wave(t, n, 12, i -> e(SCOUT, -10, y0).arc(0, rate, 75, 2.1));
                if (side != 0) wave(t + (side == 2 ? 6 : 0), n, 12, i -> e(SCOUT, W + 10, y0).arc(P, -rate, 75, 2.1));
                return n * 12 + 80;
            }
            case 'D' -> {
                int n = 6 + extra, off = r.nextInt(100);
                double[] stops = new double[n];
                for (int i = 0; i < n; i++) stops[i] = 40 + r.nextInt(40);
                wave(t, n, 20, i -> e(DIVER, 20 + (i * 47 + off) % 200, -10).dive(stops[i]));
                return n * 20 + 60;
            }
            case 'V' -> {
                vee(t, 50 + r.nextInt(140), SCOUT, extra > 2 ? 7 : 5);
                return 150;
            }
            case 'G' -> {
                int k = 1 + (d > 0.3 ? 1 : 0) + (d > 0.7 ? 1 : 0);
                for (int i = 0; i < k; i++) gunship(t + i * 50, 40 + (i * 80 + r.nextInt(40)) % 160, 50 + r.nextInt(40));
                return 260;
            }
            case 'T' -> {
                int k = 3 + extra / 2;
                for (int i = 0; i < k; i++) turret(t + i * 20, 25 + r.nextInt(190));
                return 180;
            }
            case 'K' -> {
                int k = 3 + extra / 2;
                boolean left = r.nextBoolean();
                double y0 = -10 - r.nextInt(30);
                for (int i = 0; i < k; i++) {
                    double y = y0;
                    at(t + i * 40, () -> g.spawn(e(TANK, left ? -8 : W + 8, y + 60).vel(left ? 0.6 : -0.6, 0)));
                }
                return 220;
            }
            case 'W' -> {
                int n = 6 + extra;
                boolean left = r.nextBoolean();
                double y0 = 30 + r.nextInt(50);
                wave(t, n, 18, i -> e(WEAVER, left ? -12 : W + 12, y0).side(left ? 1.4 : -1.4, 0.15));
                return n * 18 + 60;
            }
            case 'M' -> {
                int n = 5 + extra, off = r.nextInt(200);
                wave(t, n, 26, i -> e(MINE, 20 + (i * 67 + off) % 200, -10));
                return n * 26 + 40;
            }
            case 'R' -> {
                int n = 8 + extra * 2, off = r.nextInt(200);
                wave(t, n, 18, i -> e(i % 3 == 0 ? ROCK : ROCK_SMALL, 10 + (i * 97 + off) % 220, -14));
                return n * 18;
            }
            case 'B' -> {
                double x = 60 + r.nextInt(120);
                at(t, () -> g.spawn(e(BOMBER, x, -14)));
                if (d > 0.5) at(t + 90, () -> g.spawn(e(BOMBER, W - x, -14)));
                return 300;
            }
            case 'P' -> {
                int k = 1 + (d > 0.4 ? 1 : 0);
                for (int i = 0; i < k; i++) {
                    double x = k == 1 ? 120 : 70 + i * 100, sy = 50 + r.nextInt(40);
                    at(t + i * 30, () -> g.spawn(e(SPINNER, x, -10).stop(sy, 220)));
                }
                return 260;
            }
            default -> { // 'X' scout rain
                int n = 8 + extra * 2;
                double[] xs = new double[n];
                for (int i = 0; i < n; i++) xs[i] = 15 + r.nextInt(210);
                wave(t, n, 10, i -> e(SCOUT, xs[i], -10).vel(0, 1.9 + d * 0.6));
                return n * 10 + 60;
            }
        }
    }
}
