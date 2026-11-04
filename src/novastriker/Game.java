package novastriker;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Game state, world simulation and rendering. */
final class Game {
    static final int W = 320, H = 240, PW = 240, PH = 240;

    enum State { TITLE, PLAYING, BOSS_DEATH, LEVEL_CLEAR, SHOP, GAME_OVER, VICTORY }

    static final Color[] FIRE = cols(0xFCFCFC, 0xFCE0A8, 0xF8B800, 0xE45C10, 0xF83800, 0xA81000, 0x404040);
    static final Color[] SPARK = cols(0xFCFCFC, 0xFCE0A8, 0xF8B800);
    static final Color[] BLUE = cols(0xFCFCFC, 0xA4E4FC, 0x3CBCFC, 0x0078F8);
    static final Color[] SMOKE = cols(0x7C7C7C, 0x606060, 0x404040);

    static Color[] cols(int... c) {
        Color[] o = new Color[c.length];
        for (int i = 0; i < c.length; i++) o[i] = new Color(c[i]);
        return o;
    }

    static boolean overlap(double ax, double ay, double ahw, double ahh, double bx, double by, double bhw, double bhh) {
        return Math.abs(ax - bx) < ahw + bhw && Math.abs(ay - by) < ahh + bhh;
    }

    static final int LEVEL_COUNT = 30;
    static final long EXTRA_LIFE_EVERY = 100_000;
    static final int MAX_LIVES = 5;

    final Input in;
    final Sound sound = new Sound();
    final Random rng = new Random();
    State state = State.TITLE;
    int stateTimer;
    boolean paused;

    final Player player = new Player(this);
    final List<Enemy> enemies = new ArrayList<>();
    final List<Enemy> spawnQueue = new ArrayList<>();
    final List<Bullet> pBullets = new ArrayList<>();
    final List<Bullet> eBullets = new ArrayList<>();
    final List<PowerUp> powerups = new ArrayList<>();
    final List<Fx.Particle> particles = new ArrayList<>();
    final List<Fx.Explosion> explosions = new ArrayList<>();
    final List<Fx.Text> texts = new ArrayList<>();
    final List<Fx.Decal> decals = new ArrayList<>();

    Boss boss;
    boolean bossSpawned;
    int bossWarning;
    Level level;
    int levelIndex;
    int frame, globalTick;
    double scrollY;
    long score, hiScore = Save.hiScore(), nextLife = EXTRA_LIFE_EVERY;
    private int titleSel, checkpoint = Save.checkpointSector();
    int credits, lives;
    int shake, flash, introTimer;
    int kills, spawned, clearBonus;
    boolean diedThisLevel;

    final Shop shop = new Shop(this);
    private final Starfield titleStars = new Starfield(110, 42, W);

    Game(Input in) {
        this.in = in;
        sound.music(Sound.SONG_L1);
    }

    // ==== flow ===========================================================================
    void newGame() {
        score = 0;
        credits = 0;
        lives = 3;
        nextLife = EXTRA_LIFE_EVERY;
        player.resetLoadout();
        startLevel(0);
    }

    void continueGame() {
        int idx = Save.restore(this);
        nextLife = (score / EXTRA_LIFE_EVERY + 1) * EXTRA_LIFE_EVERY;
        startLevel(idx);
    }

    /** 0 for the first sector, 1 for the last. */
    double diff() { return levelIndex / (double) (LEVEL_COUNT - 1); }

    static String sectorName(int idx) {
        return switch (idx) {
            case 0 -> "EMERALD VALE";
            case 1 -> "VOID STATION";
            default -> Theme.forSector(idx + 1).name;
        };
    }

    static Level createLevel(Game g, int idx) {
        return switch (idx) {
            case 0 -> new Level1(g);
            case 1 -> new Level2(g);
            default -> new ThemedLevel(g, idx + 1);
        };
    }

    void startLevel(int idx) {
        levelIndex = idx;
        level = createLevel(this, idx);
        level.buildScript();
        if (idx > 0) { Save.checkpoint(this); checkpoint = idx; }
        enemies.clear(); spawnQueue.clear(); pBullets.clear(); eBullets.clear(); powerups.clear();
        particles.clear(); explosions.clear(); texts.clear(); decals.clear();
        boss = null;
        bossSpawned = false;
        bossWarning = 0;
        frame = 0;
        scrollY = 0;
        kills = spawned = 0;
        diedThisLevel = false;
        introTimer = 200;
        player.spawn();
        state = State.PLAYING;
        stateTimer = 0;
        paused = false;
        sound.music(level.song);
    }

    void gameOver() {
        state = State.GAME_OVER;
        stateTimer = 0;
        hiScore = Math.max(hiScore, score);
        Save.saveHiScore(hiScore);
        sound.music(Sound.SONG_NONE);
    }

    void addScore(long s) {
        score += s;
        if (score > hiScore) hiScore = score;
        while (score >= nextLife) {
            nextLife += EXTRA_LIFE_EVERY;
            if (lives < MAX_LIVES) {
                lives++;
                addText(player.x, player.y - 16, "EXTRA SHIP!", 0xB8F818);
                sound.play("powerup");
            }
        }
    }

    // ==== update =========================================================================
    void update() {
        globalTick++;
        stateTimer++;
        if (in.mute()) sound.toggleMute();
        switch (state) {
            case TITLE -> {
                boolean canContinue = checkpoint > 0;
                if (canContinue && (in.upPressed() || in.downPressed())) { titleSel = 1 - titleSel; sound.play("select"); }
                if (!canContinue) titleSel = 0;
                if (in.confirm() && stateTimer > 20) {
                    sound.play("buy");
                    if (titleSel == 1) continueGame();
                    else newGame();
                }
            }
            case PLAYING, BOSS_DEATH -> {
                if (in.pause()) paused = !paused;
                else if (in.back()) {
                    if (paused) { state = State.TITLE; stateTimer = 0; paused = false; sound.music(Sound.SONG_L1); return; }
                    paused = true;
                }
                if (paused) { stateTimer--; return; }
                updatePlay();
            }
            case LEVEL_CLEAR -> {
                updateAmbient();
                if (stateTimer > 60 && in.confirm()) {
                    if (levelIndex + 1 >= LEVEL_COUNT) {
                        state = State.VICTORY;
                        stateTimer = 0;
                        hiScore = Math.max(hiScore, score);
                        Save.saveHiScore(hiScore);
                        Save.clearCheckpoint();
                        checkpoint = -1;
                        sound.music(Sound.SONG_L1);
                    } else {
                        state = State.SHOP;
                        stateTimer = 0;
                        shop.open();
                    }
                }
            }
            case SHOP -> shop.update();
            case GAME_OVER, VICTORY -> {
                updateAmbient();
                if (stateTimer > 90 && in.confirm()) { state = State.TITLE; stateTimer = 0; sound.music(Sound.SONG_L1); }
            }
        }
    }

    /** Keeps the world animating behind overlay screens. */
    private void updateAmbient() {
        scrollY += level.scrollSpeed;
        frame++;
        for (Fx.Particle p : particles) p.update();
        for (Fx.Explosion e : explosions) e.update();
        particles.removeIf(p -> p.dead);
        explosions.removeIf(e -> e.dead);
        if (shake > 0) shake--;
        if (flash > 0) flash--;
    }

    private void updatePlay() {
        frame++;
        scrollY += level.scrollSpeed;
        if (introTimer > 0) introTimer--;

        if (state == State.PLAYING) {
            level.runScript(frame);
            if (!bossSpawned && frame >= level.bossTime) {
                bossSpawned = true;
                bossWarning = 220;
                sound.music(Sound.SONG_NONE);
                sound.play("alarm");
            }
            if (bossWarning > 0 && --bossWarning == 0) {
                boss = level.createBoss();
                sound.music(level.bossSong());
            }
        }

        player.update();
        for (Enemy e : enemies) e.update();
        if (boss != null && !boss.dead) boss.update();
        for (Bullet b : pBullets) b.update(this);
        for (Bullet b : eBullets) b.update(this);
        collisions();
        for (PowerUp p : powerups) {
            p.update(this);
            if (!p.dead && !player.dead && overlap(p.x, p.y, 6, 6, player.x, player.y, 7, 7)) {
                p.dead = true;
                p.apply(this);
            }
        }
        for (Fx.Particle p : particles) p.update();
        for (Fx.Explosion e : explosions) e.update();
        for (Fx.Text t : texts) t.update();
        for (Fx.Decal d : decals) d.update(level.scrollSpeed);

        enemies.addAll(spawnQueue);
        spawnQueue.clear();
        enemies.removeIf(e -> e.dead);
        pBullets.removeIf(b -> b.dead);
        eBullets.removeIf(b -> b.dead);
        powerups.removeIf(p -> p.dead);
        particles.removeIf(p -> p.dead);
        explosions.removeIf(e -> e.dead);
        texts.removeIf(t -> t.dead);
        decals.removeIf(d -> d.dead);
        if (shake > 0) shake--;
        if (flash > 0) flash--;

        if (state == State.PLAYING && boss != null && boss.dead) {
            state = State.BOSS_DEATH;
            stateTimer = 0;
            eBullets.clear();
            sound.music(Sound.SONG_NONE);
            for (Enemy e : enemies) if (!e.ground) { e.dead = true; explode(e.x, e.y, 0); }
        }
        if (state == State.BOSS_DEATH) updateBossDeath();
    }

    private void updateBossDeath() {
        int hw = boss.halfWidth(), hh = boss.halfHeight();
        if (stateTimer < 150) {
            if (stateTimer % 5 == 0) {
                double ex = boss.x + (rng.nextDouble() * 2 - 1) * hw, ey = boss.y + (rng.nextDouble() * 2 - 1) * hh;
                explosions.add(new Fx.Explosion(ex, ey, rng.nextBoolean() ? Sprites.EXPLO_M : Sprites.EXPLO_S, 3, 0));
                burst(ex, ey, 6, 2.0, FIRE);
                if (stateTimer % 15 == 0) sound.play("explode");
                shake = Math.max(shake, 4);
            }
        } else if (stateTimer == 150) {
            for (int i = 0; i < 6; i++)
                explosions.add(new Fx.Explosion(boss.x + (rng.nextDouble() * 2 - 1) * hw * 0.7, boss.y + (rng.nextDouble() * 2 - 1) * hh * 0.7, Sprites.EXPLO_L, 4, i * 4));
            burst(boss.x, boss.y, 80, 4.5, FIRE);
            flash = 24;
            shake = 40;
            sound.play("bigexplode");
            for (int i = 0; i < 8; i++) powerups.add(new PowerUp(boss.x + (rng.nextDouble() - 0.5) * 60, boss.y + (rng.nextDouble() - 0.5) * 30, PowerUp.Kind.COIN));
        } else if (stateTimer == 330) {
            clearBonus = 3000 + 2000 * (levelIndex + 1) + (diedThisLevel ? 0 : 5000);
            credits += clearBonus;
            addScore(clearBonus);
            state = State.LEVEL_CLEAR;
            stateTimer = 0;
            sound.music(Sound.SONG_L1);
        }
    }

    // ==== combat =========================================================================
    private void collisions() {
        for (Bullet b : pBullets) {
            if (b.dead) continue;
            for (Enemy e : enemies) {
                if (e.dead || e.y < -6) continue;
                if (b.pierce && b.hits.contains(e)) continue;
                if (overlap(b.x, b.y, b.hw, b.hh, e.x, e.y, e.hw, e.hh)) {
                    hitEnemy(e, b.dmg, b.x, b.y);
                    if (b.pierce) b.hits.add(e);
                    else { b.dead = true; break; }
                }
            }
            if (!b.dead && boss != null && !boss.dead) {
                Boss.Part p = boss.partAt(b.x, b.y, b.hw, b.hh);
                if (p != null && !(b.pierce && b.hits.contains(p))) {
                    if (boss.shielded(p)) {
                        burst(b.x, b.y, 2, 1.5, BLUE);
                        if (globalTick % 4 == 0) sound.play("deflect");
                    } else {
                        boss.damage(p, b.dmg);
                        burst(b.x, b.y, 1, 1.5, SPARK);
                        if (globalTick % 3 == 0) sound.play("hit");
                    }
                    if (b.pierce) b.hits.add(p);
                    else b.dead = true;
                }
            }
        }
        if (player.dead || state != State.PLAYING) return;
        for (Bullet b : eBullets) {
            if (!b.dead && overlap(b.x, b.y, b.hw, b.hh, player.x, player.y, Player.HIT, Player.HIT)) {
                b.dead = true;
                player.damage(b.dmg);
            }
        }
        for (Enemy e : enemies) {
            if (!e.dead && !e.ground && overlap(e.x, e.y, e.hw, e.hh, player.x, player.y, 5, 5)) {
                player.damage(6);
                hitEnemy(e, 10, player.x, player.y - 4);
            }
        }
        if (boss != null && !boss.dead && boss.bodyHits(player.x, player.y)) player.damage(4);
    }

    void hitEnemy(Enemy e, int dmg, double x, double y) {
        if (e.dead) return;
        e.hp -= dmg;
        e.flash = 3;
        burst(x, y, 1, 1.2, SPARK);
        if (e.hp <= 0) killEnemy(e);
        else if (globalTick % 3 == 0) sound.play("hit");
    }

    private void killEnemy(Enemy e) {
        e.dead = true;
        kills++;
        addScore(e.score);
        credits += e.score / 2;
        switch (e.type) {
            case GUNSHIP -> explode(e.x, e.y, 2);
            case TURRET, CARRIER, MINE, ROCK -> explode(e.x, e.y, 1);
            default -> explode(e.x, e.y, 0);
        }
        if (e.ground) decals.add(new Fx.Decal(e.x, e.y, Sprites.CRATER));
        if (e.type == Enemy.Type.MINE && state == State.PLAYING) ring(e.x, e.y, diff() > 0.3 ? 10 : 8, 1.4 + diff() * 0.5, rng.nextDouble(), false);
        if (e.type == Enemy.Type.ROCK)
            for (int i = -1; i <= 1; i += 2) spawn(new Enemy(this, Enemy.Type.ROCK_SMALL, e.x + i * 4, e.y).vel(i * 0.8, e.vy + 0.2));
        if (e.drop != null) powerups.add(new PowerUp(e.x, e.y, e.drop));
        else if (e.type == Enemy.Type.CARRIER) powerups.add(new PowerUp(e.x, e.y, PowerUp.Kind.POWER));
        else if (rng.nextDouble() < e.dropChance) powerups.add(new PowerUp(e.x, e.y, randomDrop()));
    }

    private PowerUp.Kind randomDrop() {
        double r = rng.nextDouble();
        if (r < 0.55) return PowerUp.Kind.COIN;
        if (r < 0.70) return PowerUp.Kind.SHIELD;
        if (r < 0.82) return PowerUp.Kind.ARMOR;
        if (r < 0.92) return PowerUp.Kind.POWER;
        return PowerUp.Kind.BOMB;
    }

    void megaBomb() {
        player.bombs--;
        sound.play("bomb");
        flash = 20;
        shake = 25;
        for (Bullet b : eBullets) { b.dead = true; burst(b.x, b.y, 1, 1, BLUE); }
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI * 2 / 48;
            Fx.Particle p = new Fx.Particle(player.x, player.y, Math.cos(a) * 5, Math.sin(a) * 5, 40, 2, BLUE);
            p.drag = 0.98;
            particles.add(p);
        }
        for (Enemy e : enemies) if (!e.dead && e.y > -4 && e.y < PH) hitEnemy(e, 40, e.x, e.y);
        if (boss != null && !boss.dead && !boss.entering)
            for (Boss.Part p : boss.parts) if (p.alive && !boss.shielded(p)) boss.damage(p, 35);
    }

    /** Nearest target for homing missiles. */
    double[] findTarget(double x, double y) {
        double best = Double.MAX_VALUE;
        double[] t = null;
        for (Enemy e : enemies) {
            if (e.dead || e.y < 0 || e.y > PH) continue;
            double d = Math.hypot(e.x - x, e.y - y);
            if (d < best) { best = d; t = new double[]{e.x, e.y}; }
        }
        if (boss != null && !boss.dead && !boss.entering)
            for (Boss.Part p : boss.parts) {
                if (!p.alive || boss.shielded(p)) continue;
                double d = Math.hypot(boss.px(p) - x, boss.py(p) - y);
                if (d < best) { best = d; t = new double[]{boss.px(p), boss.py(p)}; }
            }
        return t;
    }

    // ==== spawning helpers ===============================================================
    void spawn(Enemy e) {
        spawnQueue.add(e);
        spawned++;
    }

    double aimAngle(double x, double y) { return Math.atan2(player.y - y, player.x - x); }

    Bullet shot(double x, double y, double ang, double spd, boolean big) {
        Bullet b = big
                ? new Bullet(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd, 6, Sprites.ORB_BIG, 3, 3)
                : new Bullet(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd, 4, Sprites.ORB_SMALL, 2, 2);
        eBullets.add(b);
        return b;
    }

    void aimShot(double x, double y, double spd, double offset, boolean big) { shot(x, y, aimAngle(x, y) + offset, spd, big); }

    void fan(double x, double y, int n, double spread, double spd, boolean big) {
        double a = aimAngle(x, y);
        for (int i = 0; i < n; i++) shot(x, y, a + (i - (n - 1) / 2.0) * spread, spd, big);
    }

    void ring(double x, double y, int n, double spd, double offset, boolean big) {
        for (int i = 0; i < n; i++) shot(x, y, offset + i * Math.PI * 2 / n, spd, big);
    }

    void burst(double x, double y, int n, double spd, Color[] colors) {
        for (int i = 0; i < n; i++) {
            double a = rng.nextDouble() * Math.PI * 2, s = rng.nextDouble() * spd;
            particles.add(new Fx.Particle(x, y, Math.cos(a) * s, Math.sin(a) * s, 15 + rng.nextInt(20), rng.nextInt(3) == 0 ? 2 : 1, colors));
        }
    }

    /** size 0 = small, 1 = medium, 2 = large */
    void explode(double x, double y, int size) {
        Fx.Explosion ex = new Fx.Explosion(x, y, size == 0 ? Sprites.EXPLO_S : size == 1 ? Sprites.EXPLO_M : Sprites.EXPLO_L, 3, 0);
        explosions.add(ex);
        burst(x, y, 6 + size * 10, 1.5 + size, FIRE);
        sound.play(size == 2 ? "bigexplode" : "explode");
        if (size > 0) shake = Math.max(shake, 4 + size * 3);
    }

    void bigExplosion(double x, double y) {
        for (int i = 0; i < 5; i++)
            explosions.add(new Fx.Explosion(x + rng.nextInt(24) - 12, y + rng.nextInt(24) - 12, Sprites.EXPLO_M, 3, i * 5));
        burst(x, y, 50, 3.5, FIRE);
        shake = 25;
        sound.play("bigexplode");
    }

    void addText(double x, double y, String s, int rgb) { texts.add(new Fx.Text(x, y, s, rgb)); }

    // ==== rendering ======================================================================
    void render(Graphics2D g) {
        switch (state) {
            case TITLE -> renderTitle(g);
            case SHOP -> shop.render(g);
            default -> {
                renderPlay(g);
                renderHud(g);
                if (state == State.LEVEL_CLEAR) renderLevelClear(g);
                if (state == State.GAME_OVER) renderGameOver(g);
                if (state == State.VICTORY) renderVictory(g);
            }
        }
    }

    private void renderPlay(Graphics2D g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.clipRect(0, 0, PW, PH);
        if (shake > 0 && !paused) {
            int m = Math.min(3, 1 + shake / 8);
            g.translate(rng.nextInt(m * 2 + 1) - m, rng.nextInt(m * 2 + 1) - m);
        }
        level.renderBackground(g, scrollY, globalTick);
        for (Fx.Decal d : decals) d.render(g);
        for (Enemy e : enemies) if (e.ground) e.render(g);
        for (PowerUp p : powerups) p.render(g);
        for (Enemy e : enemies) if (!e.ground) e.render(g);
        boolean showBoss = boss != null && (!boss.dead || (state == State.BOSS_DEATH && stateTimer < 152));
        if (showBoss) {
            if (boss.dead && stateTimer % 6 < 3) {
                Composite c = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                boss.render(g);
                g.setComposite(c);
            } else boss.render(g);
        }
        for (Bullet b : pBullets) b.render(g);
        player.render(g);
        for (Bullet b : eBullets) b.render(g);
        for (Fx.Explosion e : explosions) e.render(g);
        for (Fx.Particle p : particles) p.render(g);
        for (Fx.Text t : texts) t.render(g);
        if (flash > 0) {
            g.setColor(new Color(255, 255, 255, Math.min(255, flash * 12)));
            g.fillRect(-4, -4, PW + 8, PH + 8);
        }
        g.dispose();

        g = (Graphics2D) g0.create();
        g.clipRect(0, 0, PW, PH);
        if (boss != null && !boss.dead && state == State.PLAYING) renderBossBar(g);
        if (introTimer > 0 && state == State.PLAYING) {
            if (introTimer > 20 || introTimer % 4 < 2) {
                PixelFont.center(g, "SECTOR " + level.number, PW / 2, 80, 0xF8B800, 2);
                PixelFont.center(g, level.name, PW / 2, 100, 0xFCFCFC, 1);
                if (introTimer < 140) PixelFont.center(g, level.tagline(), PW / 2, 120, (globalTick / 8) % 2 == 0 ? 0x3CBCFC : 0xFCFCFC, 1);
            }
        }
        if (bossWarning > 0) {
            if ((bossWarning / 12) % 2 == 0) {
                g.setColor(new Color(0xA81000));
                g.fillRect(0, 92, PW, 4);
                g.fillRect(0, 132, PW, 4);
                PixelFont.center(g, "WARNING", PW / 2, 100, 0xF83800, 2);
            }
            PixelFont.center(g, levelIndex == LEVEL_COUNT - 1 ? "THE OMEGA SOVEREIGN AWAITS" : "HUGE ENEMY APPROACHING", PW / 2, 120, 0xFCE0A8, 1);
        }
        if (paused) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, PW, PH);
            PixelFont.center(g, "PAUSED", PW / 2, 96, 0xFCFCFC, 2);
            PixelFont.center(g, "P - RESUME", PW / 2, 124, 0xBCBCBC, 1);
            PixelFont.center(g, "ESC - QUIT TO TITLE", PW / 2, 136, 0xBCBCBC, 1);
        }
        g.dispose();
    }

    private void renderBossBar(Graphics2D g) {
        PixelFont.shadow(g, boss.name, 6, 4, 0xF878F8, 1);
        int bw = PW - 12;
        double ratio = boss.entering ? Math.min(1, boss.t / 120.0) : boss.hp() / (double) boss.maxHp();
        g.setColor(Color.BLACK);
        g.fillRect(5, 13, bw + 2, 6);
        g.setColor(new Color(0x404040));
        g.fillRect(6, 14, bw, 4);
        g.setColor(new Color(ratio > 0.5 ? 0xD800CC : ratio > 0.25 ? 0xE45C10 : 0xF83800));
        g.fillRect(6, 14, (int) (bw * ratio), 4);
        g.setColor(new Color(0xF878F8));
        g.fillRect(6, 14, (int) (bw * ratio), 1);
    }

    private void bar(Graphics2D g, int x, int y, int w, double ratio, int fill, int hi) {
        g.setColor(Color.BLACK);
        g.fillRect(x - 1, y - 1, w + 2, 8);
        g.setColor(new Color(0x202030));
        g.fillRect(x, y, w, 6);
        int fw = (int) Math.round(w * Math.max(0, Math.min(1, ratio)));
        g.setColor(new Color(fill));
        g.fillRect(x, y, fw, 6);
        g.setColor(new Color(hi));
        g.fillRect(x, y, fw, 2);
        g.setColor(new Color(0x101018));
        for (int i = x + 4; i < x + w; i += 4) g.fillRect(i, y, 1, 6);
    }

    private void renderHud(Graphics2D g) {
        int x0 = PW;
        g.setColor(new Color(0x101828));
        g.fillRect(x0, 0, W - PW, H);
        g.setColor(new Color(0x405070));
        g.fillRect(x0, 0, 2, H);
        g.setColor(new Color(0x202838));
        g.fillRect(x0 + 2, 0, 1, H);
        int lx = x0 + 7;

        PixelFont.draw(g, "SCORE", lx, 5, 0x7C7C7C, 1);
        PixelFont.draw(g, String.format("%08d", score), lx, 14, 0xFCFCFC, 1);
        PixelFont.draw(g, "HI", lx, 25, 0x7C7C7C, 1);
        PixelFont.draw(g, String.format("%08d", hiScore), lx, 34, 0xBCBCBC, 1);
        PixelFont.draw(g, "CREDITS", lx, 47, 0x7C7C7C, 1);
        PixelFont.draw(g, String.valueOf(credits), lx, 56, 0xF8B800, 1);

        PixelFont.draw(g, "SHIELD", lx, 70, 0x7C7C7C, 1);
        bar(g, lx, 79, 66, player.shield / (double) player.shieldMax(), 0x0078F8, 0x3CBCFC);
        PixelFont.draw(g, "ARMOR", lx, 91, 0x7C7C7C, 1);
        double ar = player.armor / (double) player.armorMax();
        bar(g, lx, 100, 66, ar, ar > 0.5 ? 0x00B800 : ar > 0.25 ? 0xE45C10 : 0xF83800, ar > 0.5 ? 0xB8F818 : 0xF8B800);

        PixelFont.draw(g, "WEAPON", lx, 113, 0x7C7C7C, 1);
        PixelFont.draw(g, player.weapon == Player.Weapon.VULCAN ? "VULCAN" : "LASER", lx, 122, 0x3CBCFC, 1);
        for (int i = 0; i < Player.MAX_POWER; i++) {
            g.setColor(Color.BLACK);
            g.fillRect(lx + i * 13, 132, 12, 6);
            g.setColor(new Color(i < player.power ? (i < 2 ? 0xF83800 : i < 4 ? 0xE45C10 : 0xF8B800) : 0x202030));
            g.fillRect(lx + i * 13 + 1, 133, 10, 4);
        }

        PixelFont.draw(g, "BOMBS", lx, 145, 0x7C7C7C, 1);
        for (int i = 0; i < player.bombs; i++) {
            g.setColor(new Color(0xAC7C00));
            g.fillOval(lx + i * 10, 154, 7, 7);
            g.setColor(new Color(0xF8B800));
            g.fillOval(lx + i * 10 + 1, 155, 4, 4);
        }
        PixelFont.draw(g, "SHIPS", lx, 167, 0x7C7C7C, 1);
        for (int i = 0; i < lives; i++) g.drawImage(Sprites.SHIP_ICON, lx + i * 11, 176, null);
        PixelFont.draw(g, "DRONES " + player.sidekicks, lx, 188, 0x7C7C7C, 1);

        g.setColor(new Color(0x202838));
        g.fillRect(x0 + 4, 202, W - PW - 8, 1);
        PixelFont.draw(g, "SECTOR " + level.number, lx, 208, 0xF8B800, 1);
        String nm = level.name;
        int sp = nm.indexOf(' ');
        PixelFont.draw(g, sp > 0 ? nm.substring(0, sp) : nm, lx, 218, 0xBCBCBC, 1);
        if (sp > 0) PixelFont.draw(g, nm.substring(sp + 1), lx, 227, 0xBCBCBC, 1);
    }

    private void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(0x3CBCFC));
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(new Color(0x0078F8));
        g.drawRect(x + 2, y + 2, w - 5, h - 5);
    }

    private void renderLevelClear(Graphics2D g) {
        panel(g, 20, 60, 200, 116);
        PixelFont.center(g, "SECTOR " + level.number + " CLEAR!", PW / 2, 72, 0xF8B800, 1);
        PixelFont.center(g, level.name, PW / 2, 86, 0xBCBCBC, 1);
        PixelFont.shadow(g, "SCORE", 36, 104, 0x7C7C7C, 1);
        PixelFont.shadow(g, String.valueOf(score), 120, 104, 0xFCFCFC, 1);
        PixelFont.shadow(g, "KILLS", 36, 116, 0x7C7C7C, 1);
        PixelFont.shadow(g, kills + "/" + spawned, 120, 116, 0xFCFCFC, 1);
        PixelFont.shadow(g, "BONUS", 36, 128, 0x7C7C7C, 1);
        PixelFont.shadow(g, "+" + clearBonus, 120, 128, 0xB8F818, 1);
        if (!diedThisLevel) PixelFont.center(g, "NO-LOSS BONUS INCLUDED", PW / 2, 142, 0x3CBCFC, 1);
        if (stateTimer > 60 && (globalTick / 20) % 2 == 0)
            PixelFont.center(g, "PRESS ENTER", PW / 2, 160, 0xFCFCFC, 1);
    }

    private void renderGameOver(Graphics2D g) {
        panel(g, 30, 80, 180, 80);
        PixelFont.center(g, "GAME OVER", PW / 2, 92, 0xF83800, 2);
        PixelFont.center(g, "FINAL SCORE " + score, PW / 2, 118, 0xFCFCFC, 1);
        if (stateTimer > 90 && (globalTick / 20) % 2 == 0)
            PixelFont.center(g, "PRESS ENTER", PW / 2, 140, 0xBCBCBC, 1);
    }

    private void renderVictory(Graphics2D g) {
        panel(g, 10, 50, 220, 140);
        PixelFont.center(g, "MISSION", PW / 2, 62, 0xF8B800, 2);
        PixelFont.center(g, "ACCOMPLISHED", PW / 2, 80, 0xF8B800, 2);
        PixelFont.center(g, "THE OMEGA SOVEREIGN FALLS.", PW / 2, 108, 0xFCFCFC, 1);
        PixelFont.center(g, "ALL 30 SECTORS ARE FREE", PW / 2, 120, 0xFCFCFC, 1);
        PixelFont.center(g, "THE GALAXY IS SAFE.", PW / 2, 132, 0xBCBCBC, 1);
        PixelFont.center(g, "FINAL SCORE " + score, PW / 2, 152, 0x3CBCFC, 1);
        if (stateTimer > 90 && (globalTick / 20) % 2 == 0)
            PixelFont.center(g, "PRESS ENTER", PW / 2, 172, 0xBCBCBC, 1);
    }

    private void renderTitle(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, W, H);
        titleStars.render(g, globalTick * 1.5);
        int[] cyc = {0xF83800, 0xE45C10, 0xF8B800, 0xFCE0A8, 0xF8B800, 0xE45C10};
        String t1 = "NOVA";
        String t2 = "STRIKER";
        int x1 = W / 2 - PixelFont.width(t1, 4) / 2;
        for (int i = 0; i < t1.length(); i++)
            PixelFont.shadow(g, String.valueOf(t1.charAt(i)), x1 + i * 24, 26, cyc[(i + globalTick / 6) % cyc.length], 4);
        int x2 = W / 2 - PixelFont.width(t2, 4) / 2;
        for (int i = 0; i < t2.length(); i++)
            PixelFont.shadow(g, String.valueOf(t2.charAt(i)), x2 + i * 24, 60, cyc[(i + 2 + globalTick / 6) % cyc.length], 4);
        PixelFont.center(g, "AN 8-BIT VERTICAL SHOOTER", W / 2, 96, 0x3CBCFC, 1);

        double bob = Math.sin(globalTick * 0.05) * 3;
        g.drawImage(Sprites.FLAME[(globalTick / 3) % 2], W / 2 - 6, (int) (140 + bob), 12, 9, null);
        g.drawImage(Sprites.PLAYER, W / 2 - 24, (int) (110 + bob - 12), 48, 48, null);

        if (checkpoint > 0) {
            String[] opts = {"NEW GAME", "CONTINUE - SECTOR " + (checkpoint + 1)};
            for (int i = 0; i < 2; i++) {
                boolean sel = i == titleSel;
                String s = (sel && (globalTick / 15) % 2 == 0 ? "> " : "  ") + opts[i] + "  ";
                PixelFont.center(g, s, W / 2, 156 + i * 11, sel ? 0xFCFCFC : 0x7C7C7C, 1);
            }
        } else if ((globalTick / 25) % 2 == 0) PixelFont.center(g, "PRESS ENTER TO START", W / 2, 160, 0xFCFCFC, 1);
        PixelFont.center(g, "ARROWS/WASD MOVE   Z/SPACE FIRE", W / 2, 184, 0x7C7C7C, 1);
        PixelFont.center(g, "X MEGA BOMB   P PAUSE   M MUTE", W / 2, 195, 0x7C7C7C, 1);
        PixelFont.center(g, "HI SCORE " + hiScore, W / 2, 214, 0xF8B800, 1);
    }
}
