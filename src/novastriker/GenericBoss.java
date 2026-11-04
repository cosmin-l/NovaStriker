package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Boss for sectors 3..29, assembled from a procedural hull, 2-6 turrets and a shielded core.
 * Attack patterns and movement are picked per sector; everything scales with difficulty.
 */
class GenericBoss extends Boss {
    static final int SPIRAL = 0, RING = 1, STREAM = 2, FAN = 3, LASER = 4, RAIN = 5, WALL = 6, CURVE = 7, MINIONS = 8, FLOWER = 9;

    protected final double d, s;
    protected BufferedImage hull, turretImg;
    protected BufferedImage[] coreImg;
    protected int hw, hh;
    protected Part[] turrets;
    protected int move;
    protected int[] attacks;
    protected int phase1Attack, rageAttack;
    protected boolean phase2;
    protected int pt;
    protected double tx, homeY;
    protected final Theme th;
    // laser state
    protected int beamState;
    protected double beamOff;
    protected boolean twin;

    GenericBoss(Game g, Theme th, int number) {
        super(g, th.bossName);
        this.th = th;
        d = g.diff();
        s = 1 + 0.45 * d;
        Random r = new Random(number * 7919L);
        BossArt.Hull h = BossArt.hull(th.shape, th.bossColor, th.bossAccent, number, d);
        setup(h, Math.min(h.slots().length, 2 + (int) Math.round(d * 4)), (int) (55 + 75 * d), (int) (320 + 950 * d), number);
        move = r.nextInt(4);
        List<Integer> pool = new ArrayList<>(List.of(SPIRAL, RING, STREAM, FAN, RAIN, WALL, CURVE, MINIONS, FLOWER));
        if (number >= 4) pool.add(LASER);
        if (number >= 4) pool.add(LASER);
        attacks = new int[3];
        for (int i = 0; i < 3; i++) {
            attacks[i] = pool.remove(r.nextInt(pool.size()));
            if (attacks[i] == LASER) pool.remove(Integer.valueOf(LASER)); // LASER is weighted x2 but used once
        }
        int[] p1 = {SPIRAL, RING, FAN, FLOWER};
        phase1Attack = p1[r.nextInt(p1.length)];
        int[] rg = {SPIRAL, RAIN, CURVE, FLOWER};
        rageAttack = rg[r.nextInt(rg.length)];
        twin = d > 0.5;
    }

    /** For subclasses that build their own hull and attack schedule. */
    protected GenericBoss(Game g, Theme th, String name) {
        super(g, name);
        this.th = th;
        d = g.diff();
        s = 1 + 0.45 * d;
    }

    protected void setup(BossArt.Hull h, int nTurrets, int turretHp, int coreHp, int number) {
        hull = h.img();
        hw = hull.getWidth() / 2;
        hh = hull.getHeight() / 2;
        turrets = new Part[nTurrets];
        for (int i = 0; i < nTurrets; i++) {
            turrets[i] = new Part(h.slots()[i][0], h.slots()[i][1], 8, 8, turretHp, false, 1000 + number * 50);
            parts.add(turrets[i]);
        }
        core = new Part(h.core()[0], h.core()[1], 10, 9, coreHp, true, 4000 + number * 300);
        parts.add(core);
        turretImg = BossArt.turret(th.bossAccent);
        coreImg = BossArt.core(th.coreColor);
        homeY = hh + 24;
        y = -hh - 10;
        tx = x;
    }

    @Override int halfWidth() { return hw; }
    @Override int halfHeight() { return hh; }

    protected boolean rage() { return phase2 && core.hp < core.max * 0.35; }

    protected int every(int base, double intensity) { return Math.max(2, (int) (base / intensity * (1 - 0.3 * d))); }

    @Override
    void update() {
        tickParts();
        if (entering) {
            y += 0.5;
            if (y >= homeY) { y = homeY; entering = false; t = 0; }
            return;
        }
        double cx = px(core), cy = py(core) + 6;
        if (!phase2 && !coreShielded()) {
            phase2 = true;
            pt = 0;
            g.addText(x, y + hh + 6, "CORE EXPOSED!", 0xF8B800);
            g.sound.play("coreopen");
        }
        doMove();
        if (!phase2) {
            int interval = (int) (90 - 40 * d);
            for (int i = 0; i < turrets.length; i++) {
                Part p = turrets[i];
                if (p.alive && (t + i * interval / turrets.length) % interval == 0)
                    g.fan(px(p), py(p) + 6, d > 0.5 ? 5 : 3, 0.25, 1.8 * s, false);
            }
            attack(phase1Attack, t, cx, cy, 0.55);
        } else {
            pt++;
            int window = 260;
            int a = attacks[(pt / window) % attacks.length];
            if (a != LASER) beamState = 0;
            attack(a, pt % window, cx, cy, 1.0);
            if (rage()) attack(rageAttack, pt, cx, cy, 0.45);
        }
        for (Part p : turrets)
            if (!p.alive && t % 6 == 0)
                g.particles.add(new Fx.Particle(px(p) + g.rng.nextInt(6) - 3, py(p), (g.rng.nextDouble() - 0.5) * 0.3, -0.6, 30, 2, Game.SMOKE));
    }

    protected void doMove() {
        double margin = hw + 4;
        double amp = Math.max(0, Game.PW / 2.0 - margin);
        if (beamState == 0) {
            switch (move) {
                case 0 -> x = Game.PW / 2.0 + amp * Math.sin(t * 0.011);
                case 1 -> x = Game.PW / 2.0 + amp * Math.sin(t * 0.009);
                case 2 -> x += (g.player.x - x) * 0.012;
                default -> {
                    if (t % 150 == 0) tx = margin + g.rng.nextDouble() * 2 * amp;
                    x += (tx - x) * 0.05;
                }
            }
        }
        y = homeY + (move == 1 ? 10 * Math.sin(t * 0.018) : 6 * Math.sin(t * 0.025));
        x = amp == 0 ? Game.PW / 2.0 : Math.max(margin, Math.min(Game.PW - margin, x));
    }

    /** One step of an attack pattern; c is the frame within the pattern window. */
    protected void attack(int kind, int c, double cx, double cy, double intensity) {
        switch (kind) {
            case SPIRAL -> {
                if (c % every(6, intensity) == 0) {
                    int arms = 2 + (int) (d * 2.5);
                    for (int k = 0; k < arms; k++) g.shot(cx, cy, c * 0.13 + k * 2 * Math.PI / arms, 1.6 * s, false);
                }
            }
            case RING -> { if (c % every(45, intensity) == 0) g.ring(cx, cy, 12 + (int) (8 * d), 1.5 * s, g.rng.nextDouble(), true); }
            case STREAM -> { if (c % 60 < 30 && c % every(5, intensity) == 0) g.aimShot(cx, cy, 2.5 * s, 0, false); }
            case FAN -> { if (c % every(50, intensity) == 0) g.fan(cx, cy, 5 + (int) (4 * d), 0.17, 2.0 * s, false); }
            case LASER -> laser(c, cy);
            case RAIN -> {
                if (c % every(7, intensity) == 0)
                    g.shot(8 + g.rng.nextDouble() * (Game.PW - 16), 2, Math.PI / 2 + (g.rng.nextDouble() - 0.5) * 0.3, 1.3 * s + g.rng.nextDouble() * 0.6, false);
            }
            case WALL -> {
                if (c % every(80, intensity) == 0) {
                    double gx = 30 + g.rng.nextDouble() * (Game.PW - 60);
                    for (int x = 6; x < Game.PW - 4; x += 12) if (Math.abs(x - gx) > 24) g.shot(x, cy + 10, Math.PI / 2, 1.1 * s, false);
                }
            }
            case CURVE -> {
                if (c % every(30, intensity) == 0) {
                    int dir = (c / 30) % 2 == 0 ? 1 : -1;
                    for (int k = 0; k < 8; k++) g.shot(cx, cy, k * Math.PI / 4 + c * 0.05, 1.4 * s, false).turn = 0.012 * dir;
                }
            }
            case MINIONS -> {
                if (c % every(110, intensity) == 30) {
                    for (int sgn = -1; sgn <= 1; sgn += 2) {
                        Enemy e = g.rng.nextBoolean() ? new Enemy(g, Enemy.Type.SCOUT, x + sgn * hw * 0.7, y).sine(16, 0.05, sgn > 0 ? Math.PI : 0)
                                : new Enemy(g, Enemy.Type.DIVER, x + sgn * hw * 0.7, y).dive(y + 30);
                        g.spawn(e);
                    }
                }
                if (c % every(40, intensity) == 0) g.aimShot(cx, cy, 2.0 * s, 0, true);
            }
            case FLOWER -> { if (c % every(10, intensity) == 0) g.ring(cx, cy, 6, 1.2 * s + 0.6 * Math.sin(c * 0.05), c * 0.21, false); }
            default -> { }
        }
    }

    /** Telegraphed vertical laser(s) that track the player before firing. */
    protected void laser(int c, double cy) {
        beamOff = twin ? hw * 0.6 : 0;
        if (c < 40) {
            beamState = 0;
            double target = g.player.x;
            if (twin) target += (g.player.x < x ? beamOff : -beamOff);
            x += (target - x) * 0.08;
            if (c == 0) g.sound.play("charge");
        } else if (c < 100) beamState = 1;
        else if (c < 155) {
            if (beamState != 2) { g.sound.play("beam"); g.shake = Math.max(g.shake, 40); }
            beamState = 2;
            Player p = g.player;
            if (!p.dead && p.y > cy) {
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    double bx = x + sgn * beamOff;
                    if (Math.abs(p.x - bx) < 6 + Player.HIT) p.damage(5);
                    if (!twin) break;
                }
            }
        } else {
            beamState = 0;
            if (c % 40 == 0) g.fan(px(core), cy, 3, 0.2, 2.0 * s, false);
        }
    }

    @Override
    boolean bodyHits(double px, double py) {
        double nx = (px - x) / (hw * 0.85), ny = (py - y) / (hh * 0.8);
        return nx * nx + ny * ny < 1;
    }

    protected void renderBeams(Graphics2D g2) {
        if (beamState != 1 && beamState != 2) return;
        double ey = py(core);
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            int bx = (int) Math.round(x + sgn * beamOff);
            if (beamState == 1) {
                if ((t / 3) % 2 == 0) {
                    g2.setColor(new Color(0xF83800));
                    g2.fillRect(bx, (int) ey, 1, Game.PH);
                }
            } else {
                int w = 12 + (t % 4 < 2 ? 2 : 0);
                g2.setColor(new Color(th.coreColor));
                g2.fillRect(bx - w / 2, (int) ey, w, Game.PH);
                g2.setColor(new Color(Sprites.shade(th.coreColor, 1.5)));
                g2.fillRect(bx - w / 2 + 2, (int) ey, w - 4, Game.PH);
                g2.setColor(new Color(0xFCFCFC));
                g2.fillRect(bx - 2, (int) ey, 4, Game.PH);
            }
            if (!twin) break;
        }
    }

    @Override
    void render(Graphics2D g2) {
        renderBeams(g2);
        g2.drawImage(hull, (int) Math.round(x) - hw, (int) Math.round(y) - hh, null);
        for (Part p : turrets) {
            if (p.alive) {
                drawPart(g2, turretImg, p);
                double a = g.aimAngle(px(p), py(p));
                for (int i = 4; i <= 10; i++) {
                    g2.setColor(new Color(i >= 9 ? 0xBCBCBC : 0x404040));
                    g2.fillRect((int) Math.round(px(p) + Math.cos(a) * i) - 1, (int) Math.round(py(p) + Math.sin(a) * i) - 1, 3, 3);
                }
            } else Sprites.draw(g2, WardenBoss.WRECK, px(p), py(p));
        }
        boolean sh = shielded(core);
        drawPart(g2, sh ? coreImg[1] : coreImg[(t / 6) % 2], core);
        if (sh && !entering) {
            g2.setColor(new Color((t / 4) % 2 == 0 ? 0x3CBCFC : 0x0078F8));
            g2.drawOval((int) px(core) - 12, (int) py(core) - 12, 24, 24);
        }
    }
}
