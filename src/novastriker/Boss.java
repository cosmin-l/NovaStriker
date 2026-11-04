package novastriker;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** A multi-part boss. The core is shielded while any other part survives. */
abstract class Boss {
    static final class Part {
        final double ox, oy;
        final int hw, hh, max, score;
        int hp, flash;
        boolean alive = true;
        final boolean core;

        Part(double ox, double oy, int hw, int hh, int hp, boolean core, int score) {
            this.ox = ox; this.oy = oy; this.hw = hw; this.hh = hh;
            this.hp = this.max = hp; this.core = core; this.score = score;
        }
    }

    final Game g;
    final String name;
    double x, y;
    int t;
    boolean dead, entering = true;
    final List<Part> parts = new ArrayList<>();
    Part core;

    Boss(Game g, String name) {
        this.g = g;
        this.name = name;
        x = Game.PW / 2.0;
        y = -50;
    }

    double px(Part p) { return x + p.ox; }
    double py(Part p) { return y + p.oy; }

    boolean coreShielded() {
        for (Part p : parts) if (!p.core && p.alive) return true;
        return false;
    }

    boolean shielded(Part p) { return entering || (p.core && coreShielded()); }

    int hp() {
        int s = 0;
        for (Part p : parts) if (p.alive) s += p.hp;
        return s;
    }

    int maxHp() {
        int s = 0;
        for (Part p : parts) s += p.max;
        return s;
    }

    /** Returns the part hit by a box, preferring non-core parts. */
    Part partAt(double bx, double by, double bhw, double bhh) {
        Part found = null;
        for (Part p : parts) {
            if (p.alive && Game.overlap(bx, by, bhw, bhh, px(p), py(p), p.hw, p.hh)) {
                if (!p.core) return p;
                found = p;
            }
        }
        return found;
    }

    void damage(Part p, int d) {
        if (!p.alive || dead || shielded(p)) return;
        p.hp -= d;
        p.flash = 3;
        if (p.hp <= 0) {
            p.hp = 0;
            p.alive = false;
            g.addScore(p.score);
            g.credits += p.score / 2;
            g.explode(px(p), py(p), 2);
            g.shake = Math.max(g.shake, 12);
            if (p.core) dead = true;
            else onPartDestroyed(p);
        }
    }

    void onPartDestroyed(Part p) { }

    void tickParts() {
        t++;
        for (Part p : parts) if (p.flash > 0) p.flash--;
    }

    void drawPart(Graphics2D g2, BufferedImage img, Part p) {
        Sprites.draw(g2, p.flash > 0 ? Sprites.white(img) : img, px(p), py(p));
    }

    /** Approximate extents used for death explosions. */
    abstract int halfWidth();
    abstract int halfHeight();
    abstract void update();
    abstract void render(Graphics2D g2);
    abstract boolean bodyHits(double px, double py);
}
