package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;

/** The player's fighter: movement, weapons, shield/armor and sidekick drones. */
final class Player {
    enum Weapon { VULCAN, LASER }

    static final int MAX_POWER = 5, MAX_BOMBS = 5, HIT = 3;

    final Game g;
    double x, y;
    int shield, armor;
    int shieldLvl, armorLvl;
    int power = 1;
    Weapon weapon = Weapon.VULCAN;
    int sidekicks;
    int bombs = 2;
    int overdrive; // 0..3, faster fire rate
    static final int MAX_OVERDRIVE = 3;
    private static final int[] VULCAN_CD = {6, 5, 4, 3}, LASER_CD = {10, 8, 7, 6}, MISSILE_CD = {34, 30, 26, 22};

    int invuln, regenDelay, fireCd, missileCd, shieldFx, hurtFx;
    boolean dead;
    int respawn;
    final double[] skx = new double[2], sky = new double[2];

    Player(Game g) { this.g = g; }

    int shieldMax() { return 20 + 6 * shieldLvl; }
    int armorMax() { return 20 + 6 * armorLvl; }

    void resetLoadout() {
        shieldLvl = armorLvl = 0;
        power = 1;
        weapon = Weapon.VULCAN;
        sidekicks = 0;
        bombs = 2;
        overdrive = 0;
    }

    void spawn() {
        x = Game.PW / 2.0;
        y = Game.PH - 28;
        shield = shieldMax();
        armor = armorMax();
        invuln = 120;
        dead = false;
        regenDelay = 0;
        for (int i = 0; i < 2; i++) { skx[i] = x; sky[i] = y + 10; }
    }

    void update() {
        Input in = g.in;
        if (dead) {
            if (--respawn <= 0) {
                if (g.lives > 0) spawn();
                else g.gameOver();
            }
            return;
        }
        double dx = 0, dy = 0;
        if (in.left()) dx -= 1;
        if (in.right()) dx += 1;
        if (in.up()) dy -= 1;
        if (in.downK()) dy += 1;
        if (dx != 0 && dy != 0) { dx *= 0.7071; dy *= 0.7071; }
        double speed = 2.1;
        x = Math.max(8, Math.min(Game.PW - 8, x + dx * speed));
        y = Math.max(22, Math.min(Game.PH - 9, y + dy * speed));

        if (invuln > 0) invuln--;
        if (shieldFx > 0) shieldFx--;
        if (hurtFx > 0) hurtFx--;
        if (regenDelay > 0) regenDelay--;
        else if (shield < shieldMax() && g.globalTick % (25 - shieldLvl * 4) == 0) shield++;

        for (int i = 0; i < sidekicks; i++) {
            double tx = x + (i == 0 ? -17 : 17), ty = y + 6;
            skx[i] += (tx - skx[i]) * 0.22;
            sky[i] += (ty - sky[i]) * 0.22;
        }

        if (fireCd > 0) fireCd--;
        if (missileCd > 0) missileCd--;
        if (in.fire()) {
            if (fireCd == 0) fire();
            if (sidekicks > 0 && missileCd == 0) {
                missileCd = MISSILE_CD[overdrive];
                for (int i = 0; i < sidekicks; i++)
                    g.pBullets.add(new Bullet(skx[i], sky[i] - 4, (i == 0 ? -1 : 1) * 0.8, -2.5, 3, Sprites.MISSILE, 2, 2).homing());
                g.sound.play("missile");
            }
        }
        if (in.bomb() && bombs > 0) g.megaBomb();
    }

    private void shot(double dx, double angDeg, double speed, int dmg) {
        double a = Math.toRadians(angDeg);
        Bullet b = new Bullet(x + dx, y - 7, Math.sin(a) * speed, -Math.cos(a) * speed, dmg, Sprites.VULCAN, 2, 3);
        g.pBullets.add(b);
    }

    private void beam(double dx, double angDeg, int dmg, boolean big) {
        double a = Math.toRadians(angDeg);
        Bullet b = new Bullet(x + dx, y - 10, Math.sin(a) * 8.5, -Math.cos(a) * 8.5, dmg,
                big ? Sprites.LASER_BIG : Sprites.LASER, big ? 3 : 2, big ? 7 : 5).piercing();
        g.pBullets.add(b);
    }

    private void fire() {
        if (weapon == Weapon.VULCAN) {
            fireCd = VULCAN_CD[overdrive];
            g.sound.play("shoot");
            switch (power) {
                case 1 -> { shot(-4, 0, 7, 1); shot(4, 0, 7, 1); }
                case 2 -> { shot(-5, 0, 7, 1); shot(0, 0, 7, 1); shot(5, 0, 7, 1); }
                case 3 -> { shot(-4, 0, 7, 1); shot(4, 0, 7, 1); shot(0, 0, 7, 1); shot(-6, -10, 7, 1); shot(6, 10, 7, 1); }
                case 4 -> {
                    shot(-4, 0, 7, 1); shot(4, 0, 7, 1); shot(0, 0, 7, 1);
                    shot(-6, -10, 7, 1); shot(6, 10, 7, 1); shot(-8, -22, 7, 1); shot(8, 22, 7, 1);
                }
                default -> {
                    shot(-6, 0, 7, 1); shot(-2, 0, 7, 1); shot(2, 0, 7, 1); shot(6, 0, 7, 1);
                    shot(-6, -8, 7, 1); shot(6, 8, 7, 1); shot(-8, -18, 7, 1); shot(8, 18, 7, 1);
                    shot(-8, -30, 7, 1); shot(8, 30, 7, 1);
                }
            }
        } else {
            fireCd = LASER_CD[overdrive];
            g.sound.play("laser");
            switch (power) {
                case 1 -> beam(0, 0, 3, false);
                case 2 -> { beam(-4, 0, 3, false); beam(4, 0, 3, false); }
                case 3 -> { beam(-6, 0, 3, false); beam(0, 0, 3, false); beam(6, 0, 3, false); }
                case 4 -> { beam(-6, 0, 3, false); beam(0, 0, 4, false); beam(6, 0, 3, false); beam(-8, -12, 3, false); beam(8, 12, 3, false); }
                default -> { beam(0, 0, 6, true); beam(-8, 0, 3, false); beam(8, 0, 3, false); beam(-10, -12, 3, false); beam(10, 12, 3, false); }
            }
        }
    }

    void damage(int d) {
        if (dead || invuln > 0 || g.state != Game.State.PLAYING) return;
        regenDelay = 150;
        if (shield >= d) {
            shield -= d;
            shieldFx = 12;
            invuln = 18;
            g.sound.play("shieldhit");
        } else {
            armor -= d - shield;
            shield = 0;
            shieldFx = 0;
            hurtFx = 20;
            invuln = 45;
            g.shake = Math.max(g.shake, 10);
            g.sound.play("playerhit");
            if (armor <= 0) die();
        }
    }

    private void die() {
        dead = true;
        armor = 0;
        respawn = 150;
        g.lives--;
        g.diedThisLevel = true;
        power = Math.max(1, power - 1);
        g.bigExplosion(x, y);
        for (Bullet b : g.eBullets) b.dead = true; // removed at end of frame (we may be mid-iteration)
    }

    void render(Graphics2D g2) {
        if (dead) return;
        if (invuln > 0 && hurtFx == 0 && shieldFx == 0 && (invuln / 3) % 2 == 0) return; // spawn blink
        for (int i = 0; i < sidekicks; i++) {
            Sprites.draw(g2, Sprites.DRONE, skx[i], sky[i]);
            if ((g.globalTick / 3) % 2 == 0) g2.setColor(new Color(0xF8B800));
            else g2.setColor(new Color(0xE45C10));
            g2.fillRect((int) skx[i] - 1, (int) sky[i] + 4, 2, 2);
        }
        Sprites.draw(g2, Sprites.FLAME[(g.globalTick / 3) % 2], x, y + 9);
        Sprites.draw(g2, hurtFx > 0 && hurtFx % 4 < 2 ? Sprites.white(Sprites.PLAYER) : Sprites.PLAYER, x, y);
        if (shieldFx > 0) {
            g2.setColor(new Color(shieldFx % 4 < 2 ? 0xA4E4FC : 0x3CBCFC));
            g2.drawOval((int) x - 11, (int) y - 11, 22, 22);
        }
    }
}
