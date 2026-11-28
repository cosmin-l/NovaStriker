package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** All regular (non-boss) enemies. Behaviour is selected by type and movement pattern. */
final class Enemy {
    enum Type { SCOUT, DIVER, GUNSHIP, TURRET, CARRIER, MINE, ROCK, ROCK_SMALL, WEAVER, TANK, BOMBER, SPINNER }
    enum Move { STRAIGHT, SINE, DIVE, ARC, STOP, SIDE, GROUND }

    private static final Color BARREL = new Color(0x404040), BARREL_TIP = new Color(0xBCBCBC);

    final Game g;
    final Type type;
    Move move = Move.STRAIGHT;
    double x, y, vx, vy, baseX;
    int t, hp, maxHp, hw, hh, score, flash;
    boolean dead, ground;
    BufferedImage img;
    BufferedImage[] frames;
    double amp, freq, phase, angle, rate, speed = 2, stopY = 60, barrel = Math.PI / 2;
    int turnFrames, stopTime = 200, fireTimer, fireAt = -1;
    double dropChance = 0.10;
    PowerUp.Kind drop;
    private final double bs;      // enemy bullet speed multiplier
    private final double fr;      // fire interval multiplier (lower = faster)

    Enemy(Game g, Type type, double x, double y) {
        this.g = g;
        this.type = type;
        this.x = x;
        this.y = y;
        this.baseX = x;
        double d = g.diff();
        int sch = g.level == null ? 0 : g.level.scheme;
        // second half of a level (after the first pass of its script) is harder
        boolean late = g.level != null && g.frame >= g.level.segmentTime;
        bs = (1.1 + 0.5 * d + (g.levelIndex > 0 ? 0.1 : 0)) * (late ? 1.12 : 1);
        fr = (0.9 - 0.35 * d) * (late ? 0.85 : 1);
        switch (type) {
            case SCOUT -> {
                hp = 3; img = Sprites.SCOUTS[sch]; vy = 1.6; score = 100; hw = 5; hh = 4;
                if (g.rng.nextDouble() < 0.4 + 0.4 * d) fireAt = 30 + g.rng.nextInt(80);
            }
            case DIVER -> { hp = 4; img = Sprites.DIVERS[sch]; vy = 1.5; score = 150; hw = 5; hh = 5; }
            case GUNSHIP -> {
                hp = 30; img = Sprites.GUNSHIPS[sch]; vy = 0.8; score = 600; hw = 11; hh = 7;
                move = Move.STOP; dropChance = 0.6; fireTimer = 50;
            }
            case TURRET -> {
                hp = 12; img = Sprites.TURRET; score = 300; hw = 7; hh = 7; ground = true; move = Move.GROUND;
                fireTimer = 40 + g.rng.nextInt(60); dropChance = 0.2;
            }
            case TANK -> {
                hp = 16; img = Sprites.TANKS[sch]; score = 350; hw = 7; hh = 6; ground = true; move = Move.GROUND;
                fireTimer = 50 + g.rng.nextInt(60); dropChance = 0.2;
            }
            case CARRIER -> { hp = 16; img = Sprites.CARRIER; vy = 0.6; score = 500; hw = 7; hh = 6; dropChance = 0; }
            case MINE -> { hp = 6; frames = Sprites.MINE; img = frames[0]; vy = 0.7; score = 200; hw = 5; hh = 5; }
            case ROCK -> {
                hp = 14; img = Sprites.ROCK_BIG[g.rng.nextInt(Sprites.ROCK_BIG.length)]; score = 250; hw = 8; hh = 8;
                vy = 0.7 + g.rng.nextDouble() * 0.5; vx = (g.rng.nextDouble() - 0.5) * 0.6; dropChance = 0.12;
            }
            case ROCK_SMALL -> {
                hp = 4; img = Sprites.ROCK_SMALL[g.rng.nextInt(Sprites.ROCK_SMALL.length)]; score = 80; hw = 4; hh = 4;
                vy = 1.1 + g.rng.nextDouble() * 0.5; dropChance = 0.05;
            }
            case WEAVER -> { hp = 6; img = Sprites.WEAVER; score = 200; hw = 6; hh = 4; move = Move.SIDE; fireTimer = 30 + g.rng.nextInt(30); }
            case BOMBER -> {
                hp = 50; img = Sprites.BOMBERS[sch]; vy = 0.45; score = 800; hw = 12; hh = 6; dropChance = 0.6; fireTimer = 60;
            }
            case SPINNER -> {
                hp = 20; frames = Sprites.SPINNERS[sch]; img = frames[0]; score = 400; hw = 6; hh = 6;
                move = Move.STOP; stopTime = 220; vy = 1.0; dropChance = 0.3;
            }
        }
        if (type != Type.CARRIER) hp = (int) Math.ceil(hp * (1.25 + d) * (late ? 1.3 : 1));
        dropChance *= 0.5;
        maxHp = hp;
    }

    // ---- fluent pattern builders ---------------------------------------------------------
    Enemy sine(double amp, double freq, double phase) { move = Move.SINE; this.amp = amp; this.freq = freq; this.phase = phase; return this; }
    Enemy dive(double stopY) { move = Move.DIVE; this.stopY = stopY; return this; }
    Enemy arc(double angle, double rate, int frames, double speed) { move = Move.ARC; this.angle = angle; this.rate = rate; this.turnFrames = frames; this.speed = speed; return this; }
    Enemy stop(double stopY, int time) { move = Move.STOP; this.stopY = stopY; this.stopTime = time; return this; }
    Enemy side(double vx, double vy) { move = Move.SIDE; this.vx = vx; this.vy = vy; return this; }
    Enemy vel(double vx, double vy) { this.vx = vx; this.vy = vy; return this; }
    Enemy drops(PowerUp.Kind k) { drop = k; return this; }

    boolean canFire() { return y > 8 && y < Game.PH - 50 && x > 4 && x < Game.PW - 4 && !g.player.dead; }

    private void aimBarrel() {
        double want = g.aimAngle(x, y);
        double diff = Math.atan2(Math.sin(want - barrel), Math.cos(want - barrel));
        barrel += Math.max(-0.05, Math.min(0.05, diff));
    }

    void update() {
        t++;
        if (flash > 0) flash--;
        switch (move) {
            case STRAIGHT -> { x += vx; y += vy; }
            case SINE -> { y += vy; x = baseX + amp * Math.sin(t * freq + phase); }
            case DIVE -> {
                if (y < stopY) y += vy;
                else {
                    vx += Math.signum(g.player.x - x) * 0.07;
                    vx = Math.max(-1.8, Math.min(1.8, vx));
                    vy = Math.min(vy + 0.06, 3.2);
                    x += vx;
                    y += vy;
                }
            }
            case ARC -> {
                if (t <= turnFrames) angle += rate;
                x += Math.cos(angle) * speed;
                y += Math.sin(angle) * speed;
            }
            case STOP -> {
                if (t < stopTime) {
                    if (y < stopY) y += Math.max(0.25, (stopY - y) * 0.04);
                    if (type != Type.SPINNER) x = baseX + 12 * Math.sin(t * 0.02);
                } else {
                    vy = Math.min(vy + 0.03, 2.0);
                    y += vy;
                }
            }
            case SIDE -> { x += vx; y += vy + 0.35 * Math.sin(t * 0.08); }
            case GROUND -> { y += g.level.scrollSpeed; x += vx; }
        }

        switch (type) {
            case SCOUT -> { if (t == fireAt && canFire()) g.aimShot(x, y + 4, 1.8 * bs, 0, false); }
            case GUNSHIP -> {
                if (y > 16 && t < stopTime + 40 && --fireTimer <= 0 && canFire()) {
                    fireTimer = (int) (85 * fr);
                    g.fan(x, y + 8, g.diff() > 0.4 ? 5 : 3, 0.28, 1.8 * bs, false);
                    g.sound.play("enemyshot");
                }
            }
            case TURRET, TANK -> {
                aimBarrel();
                if (--fireTimer <= 0 && canFire()) {
                    fireTimer = (int) ((type == Type.TANK ? 110 : 100) * fr);
                    g.shot(x + Math.cos(barrel) * 9, y + Math.sin(barrel) * 9, barrel, 1.8 * bs, true);
                }
            }
            case WEAVER -> {
                if (--fireTimer <= 0 && canFire()) {
                    fireTimer = (int) (70 * fr);
                    g.aimShot(x, y + 4, 1.9 * bs, 0, false);
                }
            }
            case BOMBER -> {
                if (--fireTimer <= 0 && canFire()) {
                    fireTimer = (int) (100 * fr);
                    g.ring(x, y + 4, 10, 1.3 * bs, g.rng.nextDouble(), false);
                    g.aimShot(x, y + 6, 2.0 * bs, 0, true);
                }
            }
            case SPINNER -> {
                img = frames[(t / 4) % 2];
                if (t < stopTime && y > 20 && t % Math.max(4, (int) (8 * fr)) == 0 && canFire()) {
                    double a = t * 0.35;
                    g.shot(x, y, a, 1.4 * bs, false);
                    g.shot(x, y, a + Math.PI, 1.4 * bs, false);
                }
            }
            case MINE -> img = frames[(t / 10) % 2];
            default -> { }
        }

        if (t > 20 && (y > Game.PH + 24 || y < -90 || x < -40 || x > Game.PW + 40)) dead = true;
    }

    void render(Graphics2D g2) {
        BufferedImage im = flash > 0 ? Sprites.white(img) : img;
        Sprites.draw(g2, im, x, y);
        if (type == Type.TURRET || type == Type.TANK) {
            for (int i = 3; i <= 8; i++) {
                int px = (int) Math.round(x + Math.cos(barrel) * i) - 1;
                int py = (int) Math.round(y + Math.sin(barrel) * i) - 1;
                g2.setColor(i == 8 ? BARREL_TIP : BARREL);
                g2.fillRect(px, py, 2, 2);
            }
        }
    }
}
