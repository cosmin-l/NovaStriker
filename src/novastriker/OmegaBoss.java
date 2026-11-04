package novastriker;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Final boss of sector 30. Four stages:
 * 1) six turrets guard the core; 2) sweeping lasers, curving barrages;
 * 3) hull cracks, twin lasers, minions; 4) desperation bullet storm.
 * Stage changes clear the screen and briefly make the boss invulnerable.
 */
final class OmegaBoss extends GenericBoss {
    private static final int W = 150, H = 88;
    private static final BossArt.Hull HULL = buildHull();
    private static final BufferedImage HULL_DMG = damaged(HULL.img());

    private int stage = 1;
    private int transition;
    private int sweepC = -1;

    OmegaBoss(Game g) {
        super(g, Theme.forSector(ThemedLevel.FINAL_SECTOR), "OMEGA SOVEREIGN");
        setup(HULL, 6, 220, 3400, ThemedLevel.FINAL_SECTOR);
        homeY = hh + 22;
        move = 0;
        twin = true;
    }

    @Override
    boolean shielded(Part p) { return super.shielded(p) || transition > 0; }

    private void beginStage(int n, String msg) {
        stage = n;
        transition = 110;
        pt = 0;
        beamState = 0;
        sweepC = -1;
        for (Bullet b : g.eBullets) { b.dead = true; g.burst(b.x, b.y, 1, 1, Game.SPARK); }
        g.flash = 14;
        g.shake = Math.max(g.shake, 40);
        g.sound.play("bigexplode");
        g.addText(x, y + hh + 8, msg, 0xF878F8);
        for (int i = 0; i < 6; i++) g.explode(x + (g.rng.nextDouble() - 0.5) * W * 0.8, y + (g.rng.nextDouble() - 0.5) * H * 0.6, 1);
    }

    @Override
    void update() {
        tickParts();
        if (entering) {
            y += 0.35;
            if (y >= homeY) { y = homeY; entering = false; t = 0; g.addText(x, y + hh + 8, "KNEEL BEFORE OMEGA", 0xF8B800); }
            return;
        }
        double cx = px(core), cy = py(core) + 6;
        if (stage == 1 && !coreShielded()) { phase2 = true; beginStage(2, "THE CORE AWAKENS"); }
        else if (stage == 2 && core.hp < core.max * 0.55) { beginStage(3, "HULL BREACH - RAGE MODE"); move = 3; }
        else if (stage == 3 && core.hp < core.max * 0.2) { beginStage(4, "OMEGA UNBOUND!"); move = 2; }
        if (transition > 0) {
            transition--;
            if (transition % 8 == 0) g.burst(x + (g.rng.nextDouble() - 0.5) * W, y + (g.rng.nextDouble() - 0.5) * H, 8, 2.5, Game.FIRE);
            return;
        }
        doMove();
        switch (stage) {
            case 1 -> stage1(cx, cy);
            case 2 -> {
                pt++;
                int c = pt % 260;
                switch ((pt / 260) % 3) {
                    case 0 -> sweep(c, cy);
                    case 1 -> { attack(CURVE, c, cx, cy, 1.0); attack(STREAM, c, cx, cy, 0.8); }
                    default -> { attack(FLOWER, c, cx, cy, 1.0); attack(WALL, c, cx, cy, 0.8); }
                }
            }
            case 3 -> {
                pt++;
                int c = pt % 260;
                switch ((pt / 260) % 3) {
                    case 0 -> { attack(LASER, c, cx, cy, 1.0); attack(RAIN, c, cx, cy, 0.4); }
                    case 1 -> { beamState = 0; attack(SPIRAL, c, cx, cy, 1.1); attack(CURVE, c, cx, cy, 0.7); }
                    default -> { beamState = 0; attack(MINIONS, c, cx, cy, 1.0); attack(RING, c, cx, cy, 0.9); }
                }
                if (t % 5 == 0) g.particles.add(new Fx.Particle(x + (g.rng.nextDouble() - 0.5) * W * 0.7, y, 0, -0.7, 35, 2, Game.SMOKE));
            }
            default -> {
                pt++;
                int dir = (pt / 200) % 2 == 0 ? 1 : -1;
                if (pt % 4 == 0)
                    for (int k = 0; k < 5; k++) g.shot(cx, cy, dir * pt * 0.07 + k * 2 * Math.PI / 5, 1.5 * s, false);
                attack(RING, pt, cx, cy, 0.6);
                attack(STREAM, pt, cx, cy, 0.6);
                if (pt % 300 == 150) for (int sgn = -1; sgn <= 1; sgn += 2) g.spawn(new Enemy(g, Enemy.Type.SPINNER, x + sgn * 50, y + 10).stop(y + 50, 160));
                if (t % 3 == 0) g.particles.add(new Fx.Particle(x + (g.rng.nextDouble() - 0.5) * W * 0.8, y + (g.rng.nextDouble() - 0.5) * H * 0.5, 0, -1, 25, 2, Game.FIRE));
            }
        }
    }

    private void stage1(double cx, double cy) {
        for (int i = 0; i < turrets.length; i++) {
            Part p = turrets[i];
            if (!p.alive) continue;
            double tx0 = px(p), ty0 = py(p);
            switch (i) {
                case 0, 1 -> { if ((t + i * 35) % 70 == 0) g.fan(tx0, ty0 + 6, 5, 0.2, 1.9 * s, false); }
                case 2, 3 -> { if ((t + i * 11) % 22 == 0) g.shot(8 + g.rng.nextDouble() * (Game.PW - 16), 2, Math.PI / 2, 1.5 * s, false); }
                default -> { if (t % 9 == 0) g.shot(tx0, ty0, t * 0.11 * (i == 4 ? 1 : -1), 1.4 * s, false); }
            }
        }
        attack(RING, t, cx, cy, 0.5);
    }

    /** Two beams sweep in from the screen edges toward the boss; the safe spot is directly below it. */
    private void sweep(int c, double cy) {
        sweepC = c;
        if (c < 60) beamState = 3;
        else if (c < 150) {
            if (c == 60) { g.sound.play("beam"); g.shake = Math.max(g.shake, 50); }
            beamState = 4;
            Player p = g.player;
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                double bx = sweepX(c, sgn);
                if (!p.dead && p.y > cy && Math.abs(p.x - bx) < 6 + Player.HIT) p.damage(5);
            }
        } else {
            beamState = 0;
            sweepC = -1;
            if (c % 30 == 0) g.fan(px(core), cy, 5, 0.18, 2.1 * s, false);
        }
    }

    private double sweepX(int c, int sgn) {
        double f = Math.max(0, Math.min(1, (c - 60) / 90.0));
        double edge = sgn < 0 ? 8 : Game.PW - 8;
        double stop = x + sgn * 30;
        return edge + (stop - edge) * f;
    }

    @Override
    protected void doMove() {
        if (beamState >= 3) return;
        super.doMove();
    }

    @Override
    void render(Graphics2D g2) {
        if (stage == 4 && !dead) {
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.12 + 0.08 * Math.sin(t * 0.1))));
            g2.setColor(new Color(0xA81000));
            g2.fillRect(0, 0, Game.PW, Game.PH);
            g2.setComposite(old);
        }
        if (beamState >= 3 && sweepC >= 0) {
            double ey = py(core);
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                if (beamState == 3) {
                    if ((t / 3) % 2 == 0) {
                        g2.setColor(new Color(0xF83800));
                        g2.fillRect((int) sweepX(60, sgn), (int) ey, 1, Game.PH);
                        g2.fillRect((int) sweepX(150, sgn), (int) ey, 1, Game.PH);
                    }
                } else {
                    int bx = (int) sweepX(sweepC, sgn), w = 12 + (t % 4 < 2 ? 2 : 0);
                    g2.setColor(new Color(0xD800CC));
                    g2.fillRect(bx - w / 2, (int) ey, w, Game.PH);
                    g2.setColor(new Color(0xF8B800));
                    g2.fillRect(bx - w / 2 + 2, (int) ey, w - 4, Game.PH);
                    g2.setColor(new Color(0xFCFCFC));
                    g2.fillRect(bx - 2, (int) ey, 4, Game.PH);
                }
            }
        }
        BufferedImage keep = hull;
        if (stage >= 3) hull = HULL_DMG;
        if (transition > 0 && transition % 6 < 3) hull = Sprites.white(hull);
        super.render(g2);
        hull = keep;
    }

    // ---- art ----------------------------------------------------------------------------
    private static BossArt.Hull buildHull() {
        Polygon wingL = new Polygon(new int[]{0, 52, 52, 12, 0}, new int[]{18, 26, 62, 84, 52}, 5);
        Polygon wingR = new Polygon(new int[]{150, 98, 98, 138, 150}, new int[]{18, 26, 62, 84, 52}, 5);
        BossArt.Mask m = (nx, ny) -> {
            double px = nx * W, py = ny * H;
            double ex = (px - 75) / 34, ey = (py - 44) / 42;
            if (ex * ex + ey * ey <= 1) return true;
            if (wingL.contains(px, py) || wingR.contains(px, py)) return true;
            for (int k = -2; k <= 2; k++) { // crown spikes
                double sx = 75 + k * 13, t = (14 - py) / 14;
                if (t > 0 && t < 1 && Math.abs(px - sx) < 5 * (1 - t) && Math.abs(k) != 0) return true;
            }
            return false;
        };
        BufferedImage img = BossArt.render(W, H, m, 0x6030A0, true);
        int gold = 0xF8B800;
        BossArt.stripe(img, 40, 4, 50, gold);
        BossArt.stripe(img, 40, 100, 146, gold);
        BossArt.stripe(img, 70, 50, 100, gold);
        for (int k = 0; k < 8; k++) {
            BossArt.disc(img, 12 + k * 4, 50 + k * 3, 1, 0xFCE0A8);
            BossArt.disc(img, 138 - k * 4, 50 + k * 3, 1, 0xFCE0A8);
        }
        double[][] slots = {{-54, 4}, {54, 4}, {-66, -16}, {66, -16}, {-18, -28}, {18, -28}};
        for (double[] s : slots) BossArt.disc(img, W / 2.0 + s[0], H / 2.0 + s[1], 9, 0x181818);
        double[] core = {0, 6};
        BossArt.disc(img, W / 2.0, H / 2.0 + core[1], 13, 0xAC7C00);
        BossArt.disc(img, W / 2.0, H / 2.0 + core[1], 11, 0x181818);
        return new BossArt.Hull(img, slots, core);
    }

    private static BufferedImage damaged(BufferedImage src) {
        BufferedImage o = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.getGraphics().drawImage(src, 0, 0, null);
        Random r = new Random(66);
        for (int k = 0; k < 26; k++) {
            int cx = r.nextInt(src.getWidth()), cy = r.nextInt(src.getHeight()), rad = 2 + r.nextInt(4);
            for (int y = cy - rad; y <= cy + rad; y++)
                for (int x = cx - rad; x <= cx + rad; x++) {
                    if (x < 0 || y < 0 || x >= o.getWidth() || y >= o.getHeight() || (o.getRGB(x, y) >>> 24) == 0) continue;
                    double dd = Math.hypot(x - cx, y - cy);
                    if (dd <= rad) o.setRGB(x, y, dd < rad - 1.5 ? 0xFF100808 : 0xFF401010);
                    if (dd <= 1 && k % 3 == 0) o.setRGB(x, y, 0xFFF85800);
                }
        }
        return o;
    }
}
