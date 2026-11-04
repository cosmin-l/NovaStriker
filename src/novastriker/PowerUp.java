package novastriker;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Collectible items dropped by enemies. */
final class PowerUp {
    enum Kind {
        POWER('P', 0xF83800, 0xA81000, "POWER UP"),
        VULCAN('V', 0xE45C10, 0xA81000, "VULCAN"),
        LASER('L', 0x3CBCFC, 0x0000BC, "LASER"),
        SHIELD('S', 0x0078F8, 0x0000BC, "SHIELD FULL"),
        ARMOR('A', 0x00B800, 0x006800, "ARMOR +10"),
        BOMB('B', 0xF8B800, 0xAC7C00, "MEGA BOMB"),
        SIDEKICK('D', 0xD800CC, 0x4428BC, "DRONE"),
        COIN('$', 0, 0, "+250");

        final char letter;
        final String label;
        final BufferedImage img;

        Kind(char letter, int fill, int dark, String label) {
            this.letter = letter;
            this.label = label;
            this.img = fill == 0 ? null : Sprites.capsule(fill, dark);
        }
    }

    double x, y;
    final Kind kind;
    int t;
    boolean dead;

    PowerUp(double x, double y, Kind kind) { this.x = x; this.y = y; this.kind = kind; }

    void update(Game g) {
        t++;
        y += 0.55;
        x += Math.sin(t * 0.05) * 0.3;
        Player p = g.player;
        if (!p.dead) {
            double dx = p.x - x, dy = p.y - y, d = Math.hypot(dx, dy);
            if (d < 36 && d > 0.1) { x += dx / d * 1.2; y += dy / d * 1.2; }
        }
        if (y > Game.PH + 10) dead = true;
    }

    void render(Graphics2D g) {
        if (kind == Kind.COIN) {
            Sprites.draw(g, Sprites.COIN[(t / 6) % Sprites.COIN.length], x, y);
            return;
        }
        Sprites.draw(g, kind.img, x, y);
        int rgb = (t / 8) % 2 == 0 ? 0xFCFCFC : 0xFCE0A8;
        PixelFont.draw(g, String.valueOf(kind.letter), (int) Math.round(x) - 2, (int) Math.round(y) - 3, rgb, 1);
    }

    void apply(Game g) {
        Player p = g.player;
        String msg = kind.label;
        int col = 0xFCE0A8;
        switch (kind) {
            case POWER -> {
                if (p.power < Player.MAX_POWER) p.power++;
                else { g.addScore(1000); msg = "MAX POWER +1000"; }
            }
            case VULCAN, LASER -> {
                Player.Weapon w = kind == Kind.VULCAN ? Player.Weapon.VULCAN : Player.Weapon.LASER;
                if (p.weapon == w) {
                    if (p.power < Player.MAX_POWER) { p.power++; msg = "POWER UP"; }
                    else { g.addScore(1000); msg = "+1000"; }
                } else p.weapon = w;
                col = 0x3CBCFC;
            }
            case SHIELD -> { p.shield = p.shieldMax(); col = 0x3CBCFC; }
            case ARMOR -> { p.armor = Math.min(p.armorMax(), p.armor + 10); col = 0xB8F818; }
            case BOMB -> {
                if (p.bombs < Player.MAX_BOMBS) p.bombs++;
                else { g.addScore(500); msg = "+500"; }
            }
            case SIDEKICK -> {
                if (p.sidekicks < 2) p.sidekicks++;
                else { g.credits += 1000; msg = "+1000 CREDITS"; }
                col = 0xF878F8;
            }
            case COIN -> { g.credits += 250; g.addScore(250); col = 0xF8B800; }
        }
        g.sound.play(kind == Kind.COIN ? "coin" : "powerup");
        g.addText(x, y - 8, msg, col);
    }
}
