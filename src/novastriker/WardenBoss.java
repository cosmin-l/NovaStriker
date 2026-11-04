package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Sector 1 boss: a heavy battle cruiser with two wing turrets guarding a reactor core. */
final class WardenBoss extends Boss {
    static final BufferedImage HULL = buildHull();
    static final BufferedImage TURRET = Sprites.quad(
            "....dddd",
            "..ddGGGG",
            ".dGGgggg",
            ".dGgnnnn",
            "dGgnyyyy",
            "dGnyyYYY",
            "dGnyYYww",
            "dGnyYYwY");
    private static final String[] CORE_Q = {
            "......dddd",
            "....ddGGGG",
            "...dGgRRRR",
            "..dGRRrrrr",
            ".dGRrrrooo",
            ".dgRrroooy",
            "dGRrrooyyy",
            "dGRroyyYYY",
            "dGRroyYYww",
            "dGRroyYwww"};
    static final BufferedImage[] CORE = {Sprites.quad(CORE_Q), Sprites.quad(Sprites.swap(CORE_Q, "royYw", "RroyY"))};
    static final BufferedImage WRECK = Sprites.quad(
            "..dddd",
            ".dkkdN",
            "dkNkkk",
            "dkkRkk",
            "dNkkRk",
            "dkkkkR");
    static final BufferedImage FLAME_UP = Sprites.flipV(Sprites.sym(".yy", "yYo", "yoo", ".or", ".r."));
    static final BufferedImage FLAME_UP2 = Sprites.flipV(Sprites.sym(".ww", "yYy", "yoo", ".o."));

    private final Part left, right;
    private boolean phase2;
    private int pt;

    WardenBoss(Game g) {
        super(g, "IRON WARDEN");
        left = new Part(-24, -6, 8, 8, 90, false, 1500);
        right = new Part(24, -6, 8, 8, 90, false, 1500);
        core = new Part(0, 4, 9, 9, 420, true, 6000);
        parts.add(left);
        parts.add(right);
        parts.add(core);
    }

    @Override int halfWidth() { return 38; }
    @Override int halfHeight() { return 28; }

    @Override
    void update() {
        tickParts();
        if (entering) {
            y += 0.5;
            if (y >= 62) { y = 62; entering = false; t = 0; }
            return;
        }
        x = Game.PW / 2.0 + 62 * Math.sin(t * 0.011);
        y = 62 + 8 * Math.sin(t * 0.025);
        double cx = px(core), cy = py(core) + 6;

        if (!phase2 && !coreShielded()) {
            phase2 = true;
            g.addText(x, y + 34, "CORE EXPOSED!", 0xF8B800);
            g.sound.play("coreopen");
        }
        if (!phase2) {
            Part[] ts = {left, right};
            for (int i = 0; i < 2; i++) {
                Part p = ts[i];
                if (p.alive && (t + i * 40) % 80 == 0) g.fan(px(p), py(p) + 6, 3, 0.28, 1.9, false);
            }
            if (t % 150 == 75)
                for (int k = 0; k < 7; k++) g.shot(cx, cy, Math.PI / 2 + (k - 3) * 0.2, 1.5, true);
        } else {
            pt++;
            int c = pt % 480;
            if (c < 200) {
                if (c % 5 == 0) {
                    double a = pt * 0.15;
                    g.shot(cx, cy, a, 1.7, false);
                    g.shot(cx, cy, a + Math.PI, 1.7, false);
                }
            } else if (c < 360) {
                if ((c - 200) % 40 == 0) g.ring(cx, cy, 14, 1.6, g.rng.nextDouble(), true);
            } else if (c % 10 == 0) g.aimShot(cx, cy, 2.6, 0, false);
            if (pt % 360 == 180) {
                g.spawn(new Enemy(g, Enemy.Type.SCOUT, x - 30, y + 10).sine(18, 0.05, 0));
                g.spawn(new Enemy(g, Enemy.Type.SCOUT, x + 30, y + 10).sine(18, 0.05, Math.PI));
            }
        }
        // smoke from destroyed turrets
        for (Part p : new Part[]{left, right})
            if (!p.alive && t % 6 == 0)
                g.particles.add(new Fx.Particle(px(p) + g.rng.nextInt(6) - 3, py(p), (g.rng.nextDouble() - 0.5) * 0.3, -0.6, 30, 2, Game.SMOKE));
    }

    @Override
    boolean bodyHits(double px, double py) {
        double dx = Math.abs(px - x), dy = py - y;
        if (dy < -28 || dy > 28) return false;
        double halfW = dy < 10 ? 38 : 38 - (dy - 10) * 1.4;
        return dx < halfW - 4;
    }

    @Override
    void render(Graphics2D g2) {
        BufferedImage fl = (g.globalTick / 3) % 2 == 0 ? FLAME_UP : FLAME_UP2;
        Sprites.draw(g2, fl, x - 17, y - 32);
        Sprites.draw(g2, fl, x + 17, y - 32);
        Sprites.draw(g2, HULL, x, y);
        for (Part p : new Part[]{left, right}) {
            if (p.alive) {
                drawPart(g2, TURRET, p);
                double a = g.aimAngle(px(p), py(p));
                for (int i = 4; i <= 10; i++) {
                    g2.setColor(new Color(i >= 9 ? 0xBCBCBC : 0x404040));
                    g2.fillRect((int) Math.round(px(p) + Math.cos(a) * i) - 1, (int) Math.round(py(p) + Math.sin(a) * i) - 1, 3, 3);
                }
            } else Sprites.draw(g2, WRECK, px(p), py(p));
        }
        boolean sh = shielded(core);
        drawPart(g2, sh ? CORE[1] : CORE[(t / 6) % 2], core);
        if (sh && !entering) {
            g2.setColor(new Color((t / 4) % 2 == 0 ? 0x3CBCFC : 0x0078F8));
            g2.drawOval((int) px(core) - 12, (int) py(core) - 12, 24, 24);
        }
    }

    private static BufferedImage buildHull() {
        BufferedImage img = new BufferedImage(80, 60, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        // engine blocks (top = rear of ship, it flies nose-down)
        g.setColor(new Color(0x404040));
        g.fillRect(17, 0, 12, 9);
        g.fillRect(51, 0, 12, 9);
        g.setColor(new Color(0x7C7C7C));
        g.fillRect(19, 1, 8, 6);
        g.fillRect(53, 1, 8, 6);
        // main hull
        g.setColor(new Color(0x202020));
        g.fillPolygon(new int[]{9, 71, 80, 68, 51, 29, 12, 0}, new int[]{5, 5, 24, 43, 59, 59, 43, 24}, 8);
        g.setColor(new Color(0x404040));
        g.fillPolygon(new int[]{11, 69, 78, 66, 50, 30, 14, 2}, new int[]{7, 7, 24, 42, 57, 57, 42, 24}, 8);
        g.setColor(new Color(0x7C7C7C));
        g.fillPolygon(new int[]{13, 67, 75, 64, 49, 31, 16, 5}, new int[]{9, 9, 24, 40, 55, 55, 40, 24}, 8);
        g.setColor(new Color(0xBCBCBC));
        g.fillPolygon(new int[]{14, 66, 72, 8}, new int[]{10, 10, 19, 19}, 4);
        // dorsal spine
        g.setColor(new Color(0x404040));
        g.fillRect(33, 8, 14, 48);
        g.setColor(new Color(0x585858));
        g.fillRect(35, 10, 10, 44);
        for (int yy = 12; yy < 54; yy += 6) {
            g.setColor(new Color(0x303030));
            g.fillRect(35, yy, 10, 1);
        }
        // red hazard stripes
        g.setColor(new Color(0xA81000));
        g.fillRect(8, 30, 22, 3);
        g.fillRect(50, 30, 22, 3);
        g.setColor(new Color(0xF83800));
        g.fillRect(8, 30, 22, 1);
        g.fillRect(50, 30, 22, 1);
        // turret sockets & core socket
        g.setColor(new Color(0x202020));
        g.fillOval(6, 14, 20, 20);
        g.fillOval(54, 14, 20, 20);
        g.fillOval(28, 22, 24, 24);
        // nose cannons
        g.setColor(new Color(0x404040));
        g.fillRect(30, 50, 4, 10);
        g.fillRect(46, 50, 4, 10);
        g.setColor(new Color(0xBCBCBC));
        g.fillRect(31, 57, 2, 3);
        g.fillRect(47, 57, 2, 3);
        g.dispose();
        // rivets & dithered shading on the lower hull
        for (int y = 0; y < 60; y++)
            for (int x = 0; x < 80; x++) {
                int a = img.getRGB(x, y);
                if ((a >>> 24) == 0) continue;
                int c = a & 0xFFFFFF;
                if (c == 0x7C7C7C && y > 36 && Sprites.bayer(x, y) < (y - 36) / 30.0) img.setRGB(x, y, 0xFF585858);
                if ((c == 0x7C7C7C || c == 0xBCBCBC) && (x % 7 == 3) && (y % 7 == 3)) img.setRGB(x, y, 0xFFFCFCFC);
            }
        return img;
    }
}
