package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Sector 2 boss: a bio-mechanical hive with four spore pods and a giant eye that fires a laser. */
final class HiveBoss extends Boss {
    static final int BW = 120, BH = 76, CX = 60, CY = 34;
    static final BufferedImage BODY = buildBody();
    private static final String[] POD_Q = {
            "....EEEE",
            "..EEeeee",
            ".Eeeelle",
            ".Eeellll",
            "Eeellwll",
            "Eeelllll",
            "EeeellEe",
            "Eeeeeeee"};
    static final BufferedImage[] POD = {Sprites.quad(POD_Q), Sprites.quad(Sprites.swap(POD_Q, "lw", "yY"))};
    static final BufferedImage POD_DEAD = Sprites.quad(
            "....NNNN",
            "..NNkkkk",
            ".NkkkNkk",
            ".NkNkkkk",
            "NkkkkRkk",
            "Nkkkkkkk",
            "NkNkkkNk",
            "Nkkkkkkk");

    private final Part[] pods = new Part[4];
    private double tx = Game.PW / 2.0;
    private int pt;
    private boolean phase2;
    private double beamX;
    private int beamState; // 0 none, 1 telegraph, 2 firing

    HiveBoss(Game g) {
        super(g, "HIVE MOTHER");
        double[][] pos = {{-40, -8}, {40, -8}, {-22, 18}, {22, 18}};
        for (int i = 0; i < 4; i++) {
            pods[i] = new Part(pos[i][0], pos[i][1], 8, 8, 75, false, 1500);
            parts.add(pods[i]);
        }
        core = new Part(0, 2, 11, 8, 700, true, 10000);
        parts.add(core);
    }

    @Override int halfWidth() { return 56; }
    @Override int halfHeight() { return 32; }

    private boolean rage() { return phase2 && core.hp < core.max * 0.4; }

    @Override
    void update() {
        tickParts();
        if (entering) {
            y += 0.45;
            if (y >= 66) { y = 66; entering = false; t = 0; }
            return;
        }
        double ex = px(core), ey = py(core) + 4;
        if (!phase2 && !coreShielded()) {
            phase2 = true;
            pt = 0;
            g.addText(x, y + 40, "THE EYE OPENS!", 0xF878F8);
            g.sound.play("coreopen");
        }

        if (!phase2) {
            if (t % 180 == 0) tx = 60 + g.rng.nextDouble() * 120;
            x += (tx - x) * 0.02;
            y = 66 + 8 * Math.sin(t * 0.02);
            for (int i = 0; i < 4; i++) {
                Part p = pods[i];
                if (!p.alive) continue;
                if ((t + i * 25) % 100 == 0) {
                    g.aimShot(px(p), py(p) + 4, 1.8, 0, true);
                    g.aimShot(px(p), py(p) + 4, 1.6, -0.35, false);
                    g.aimShot(px(p), py(p) + 4, 1.6, 0.35, false);
                }
            }
            if (t % 300 < 120 && t % 6 == 0)
                for (int k = 0; k < 4; k++) g.shot(ex, ey, t * 0.07 + k * Math.PI / 2, 1.5, false);
            if (t % 420 == 210) {
                for (int i = 0; i < 2; i++) {
                    Part p = pods[g.rng.nextInt(4)];
                    g.spawn(new Enemy(g, Enemy.Type.DIVER, px(p), py(p)).dive(py(p) + 20));
                }
            }
        } else {
            pt++;
            boolean rage = rage();
            int c = pt % 540;
            y = 66 + 8 * Math.sin(pt * 0.02);
            if (c < 40) {
                beamState = 0;
                tx = g.player.x;
                x += (tx - x) * 0.08;
                if (c == 0) g.sound.play("charge");
            } else if (c < 100) {
                beamState = 1;
                beamX = x;
            } else if (c < 155) {
                if (beamState != 2) { g.sound.play("beam"); g.shake = Math.max(g.shake, 50); }
                beamState = 2;
                beamX = x;
                if (rage && c % 10 == 0) {
                    g.shot(ex - 14, ey, Math.PI / 2 + 0.6, 1.8, false);
                    g.shot(ex + 14, ey, Math.PI / 2 - 0.6, 1.8, false);
                }
                Player p = g.player;
                if (!p.dead && Math.abs(p.x - beamX) < 6 + Player.HIT && p.y > ey) p.damage(5);
            } else {
                beamState = 0;
                if (pt % 200 == 0) tx = 50 + g.rng.nextDouble() * 140;
                x += (tx - x) * (rage ? 0.03 : 0.015);
                if (c < 340) {
                    if (c % (rage ? 3 : 4) == 0) {
                        double a = pt * 0.09;
                        g.shot(ex, ey, a, 1.6, false);
                        g.shot(ex, ey, -a + 0.4, 1.6, false);
                    }
                } else {
                    if (c % 45 == 0) {
                        g.ring(ex, ey, rage ? 20 : 16, 1.5, g.rng.nextDouble(), true);
                        g.fan(ex, ey, 3, 0.18, 2.4, false);
                    }
                    if (c % 120 == 60) g.spawn(new Enemy(g, Enemy.Type.MINE, ex, ey + 8).vel((g.rng.nextDouble() - 0.5) * 1.2, 0.8));
                }
            }
        }
        x = Math.max(60, Math.min(Game.PW - 60, x));
        for (Part p : pods)
            if (!p.alive && t % 8 == 0)
                g.particles.add(new Fx.Particle(px(p) + g.rng.nextInt(8) - 4, py(p), 0, 0.5, 30, 2, new Color[]{new Color(0xB8F818), new Color(0x00B800), new Color(0x006800)}));
    }

    @Override
    boolean bodyHits(double px, double py) {
        double nx = (px - x) / 52.0, ny = (py - (y - 2)) / 28.0;
        return nx * nx + ny * ny < 1;
    }

    @Override
    void render(Graphics2D g2) {
        // laser telegraph (behind the body)
        double ex = px(core), ey = py(core);
        if (beamState == 1 && (t / 3) % 2 == 0) {
            g2.setColor(new Color(0xF83800));
            g2.fillRect((int) beamX, (int) ey, 1, Game.PH);
        }
        if (beamState == 2) {
            int w = 12 + (t % 4 < 2 ? 2 : 0);
            g2.setColor(new Color(0xD800CC));
            g2.fillRect((int) beamX - w / 2, (int) ey, w, Game.PH);
            g2.setColor(new Color(0xF878F8));
            g2.fillRect((int) beamX - w / 2 + 2, (int) ey, w - 4, Game.PH);
            g2.setColor(new Color(0xFCFCFC));
            g2.fillRect((int) beamX - 2, (int) ey, 4, Game.PH);
        }
        g2.drawImage(BODY, (int) Math.round(x) - CX, (int) Math.round(y) - CY, null);
        for (Part p : pods) {
            if (p.alive) drawPart(g2, POD[(t / 10 + (int) p.ox) % 2 == 0 ? 0 : 1], p);
            else Sprites.draw(g2, POD_DEAD, px(p), py(p));
        }
        drawEye(g2, ex, ey);
    }

    private void drawEye(Graphics2D g2, double ex, double ey) {
        int cx = (int) Math.round(ex), cy = (int) Math.round(ey);
        boolean flash = core.flash > 0;
        g2.setColor(new Color(0x200820));
        g2.fillOval(cx - 14, cy - 10, 28, 20);
        if (shielded(core)) {
            // closed armoured eyelid
            g2.setColor(new Color(0x6A2080));
            g2.fillOval(cx - 13, cy - 9, 26, 18);
            g2.setColor(new Color(0x9A40B0));
            g2.fillOval(cx - 11, cy - 8, 22, 9);
            g2.setColor(new Color(0x200820));
            g2.fillRect(cx - 12, cy, 24, 1);
            if ((t / 4) % 2 == 0) {
                g2.setColor(new Color(0x3CBCFC));
                g2.drawOval(cx - 16, cy - 12, 32, 24);
            }
            return;
        }
        g2.setColor(new Color(flash ? 0xFCFCFC : 0xFCE0A8));
        g2.fillOval(cx - 12, cy - 8, 24, 16);
        double a = g.aimAngle(ex, ey);
        int ix = cx + (int) Math.round(Math.cos(a) * 5), iy = cy + (int) Math.round(Math.sin(a) * 3);
        g2.setColor(new Color(flash ? 0xFCFCFC : 0xA81000));
        g2.fillOval(ix - 6, iy - 6, 12, 12);
        g2.setColor(new Color(flash ? 0xFCFCFC : (beamState > 0 ? 0xF878F8 : 0xF83800)));
        g2.fillOval(ix - 4, iy - 4, 8, 8);
        g2.setColor(Color.BLACK);
        g2.fillRect(ix - 1, iy - 3, 2, 6);
        g2.setColor(Color.WHITE);
        g2.fillRect(ix - 3, iy - 3, 1, 1);
    }

    private static BufferedImage buildBody() {
        BufferedImage img = new BufferedImage(BW, BH, BufferedImage.TYPE_INT_ARGB);
        int[] tones = {0x200820, 0x3A1050, 0x6A2080, 0x9A40B0, 0xC870D8};
        // mandibles / spikes hanging below
        int[][] spikes = {{22, 50, 6, 24}, {42, 56, 5, 18}, {78, 56, 5, 18}, {98, 50, 6, 24}};
        for (int[] s : spikes)
            for (int yy = 0; yy < s[3]; yy++) {
                int hw = Math.max(0, (int) Math.round(s[2] * (1 - yy / (double) s[3])));
                for (int xx = -hw; xx <= hw; xx++) {
                    int col = Math.abs(xx) == hw ? 0x503000 : (xx < 0 ? 0xFCE0A8 : 0xAC7C00);
                    img.setRGB(s[0] + xx, s[1] + yy, 0xFF000000 | col);
                }
            }
        for (int y = 0; y < BH; y++)
            for (int x = 0; x < BW; x++) {
                double nx = (x - CX) / 56.0, ny = (y - (CY - 2)) / 30.0;
                double d = nx * nx + ny * ny;
                if (d > 1) continue;
                double light = 0.85 - d * 0.55 - (nx * 0.25 + ny * 0.45);
                // carapace ribs
                double ang = Math.atan2(ny, nx);
                if (Math.abs(Math.sin(ang * 7)) < 0.12 && d > 0.25) light -= 0.35;
                if (d > 0.4 && d < 0.47) light -= 0.3;
                int idx = (int) Math.floor(light * 4 + Sprites.bayer(x, y) * 0.9);
                if (d > 0.92) idx = 0;
                idx = Math.max(0, Math.min(tones.length - 1, idx));
                img.setRGB(x, y, 0xFF000000 | tones[idx]);
            }
        // dark sockets for pods and eye
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x200820));
        int[][] sockets = {{-40, -8}, {40, -8}, {-22, 18}, {22, 18}};
        for (int[] s : sockets) g.fillOval(CX + s[0] - 10, CY + s[1] - 10, 20, 20);
        g.dispose();
        return img;
    }
}
