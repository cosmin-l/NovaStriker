package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Lightweight visual effects: particles, sprite explosions, floating text, ground decals. */
final class Fx {
    private Fx() {}

    static final class Particle {
        double x, y, vx, vy, drag = 0.95, gravity;
        int life, max, size;
        Color[] colors;
        boolean dead;

        Particle(double x, double y, double vx, double vy, int life, int size, Color[] colors) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
            this.life = this.max = life; this.size = size; this.colors = colors;
        }

        void update() {
            x += vx; y += vy;
            vx *= drag; vy = vy * drag + gravity;
            if (--life <= 0) dead = true;
        }

        void render(Graphics2D g) {
            int idx = (int) ((1 - life / (double) max) * colors.length);
            g.setColor(colors[Math.max(0, Math.min(colors.length - 1, idx))]);
            g.fillRect((int) x, (int) y, size, size);
        }
    }

    static final class Explosion {
        double x, y, vy;
        final BufferedImage[] frames;
        int idx, tick, delay, wait;
        boolean dead;

        Explosion(double x, double y, BufferedImage[] frames, int delay, int wait) {
            this.x = x; this.y = y; this.frames = frames; this.delay = delay; this.wait = wait;
        }

        void update() {
            y += vy;
            if (wait > 0) { wait--; return; }
            if (++tick >= delay) {
                tick = 0;
                if (++idx >= frames.length) dead = true;
            }
        }

        void render(Graphics2D g) {
            if (wait > 0 || dead) return;
            Sprites.draw(g, frames[idx], x, y);
        }
    }

    static final class Text {
        double x, y;
        final String text;
        final int rgb;
        int life = 70;
        boolean dead;

        Text(double x, double y, String text, int rgb) { this.x = x; this.y = y; this.text = text; this.rgb = rgb; }

        void update() {
            y -= 0.4;
            if (--life <= 0) dead = true;
        }

        void render(Graphics2D g) {
            if (life < 20 && life % 4 < 2) return;
            int w = PixelFont.width(text, 1);
            int tx = (int) Math.max(1, Math.min(Game.PW - w - 1, x - w / 2.0));
            PixelFont.shadow(g, text, tx, (int) y, rgb, 1);
        }
    }

    /** Something painted onto the scrolling ground (craters). */
    static final class Decal {
        double x, y;
        final BufferedImage img;
        boolean dead;

        Decal(double x, double y, BufferedImage img) { this.x = x; this.y = y; this.img = img; }

        void update(double scroll) {
            y += scroll;
            if (y > Game.PH + 30) dead = true;
        }

        void render(Graphics2D g) { Sprites.draw(g, img, x, y); }
    }
}
