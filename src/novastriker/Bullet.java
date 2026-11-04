package novastriker;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

/** Projectile, used for both player and enemy fire. */
final class Bullet {
    double x, y, vx, vy;
    final int dmg;
    final BufferedImage[] frames;
    final int hw, hh;
    boolean pierce, homing, dead;
    int t;
    double turn; // radians per frame, for curving enemy shots
    Set<Object> hits; // things a piercing shot already damaged

    Bullet(double x, double y, double vx, double vy, int dmg, BufferedImage[] frames, int hw, int hh) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        this.dmg = dmg; this.frames = frames; this.hw = hw; this.hh = hh;
    }

    Bullet piercing() {
        pierce = true;
        hits = new HashSet<>();
        return this;
    }

    Bullet homing() {
        homing = true;
        return this;
    }

    void update(Game g) {
        t++;
        if (homing) {
            double[] target = g.findTarget(x, y);
            double speed = Math.min(4.8, Math.hypot(vx, vy) + 0.15);
            double ang = Math.atan2(vy, vx);
            if (target != null) {
                double want = Math.atan2(target[1] - y, target[0] - x);
                double diff = Math.atan2(Math.sin(want - ang), Math.cos(want - ang));
                ang += Math.max(-0.14, Math.min(0.14, diff));
            }
            vx = Math.cos(ang) * speed;
            vy = Math.sin(ang) * speed;
            if (t % 2 == 0) g.particles.add(new Fx.Particle(x, y, 0, 0, 12, 1, Game.SMOKE));
            if (t > 200) dead = true;
        }
        else if (turn != 0) {
            double c = Math.cos(turn), s = Math.sin(turn);
            double nvx = vx * c - vy * s;
            vy = vx * s + vy * c;
            vx = nvx;
            if (t > 160) turn = 0;
        }
        x += vx;
        y += vy;
        if (x < -16 || x > Game.PW + 16 || y < -24 || y > Game.PH + 16) dead = true;
    }

    void render(Graphics2D g) {
        Sprites.draw(g, frames[(t / 4) % frames.length], x, y);
    }
}
