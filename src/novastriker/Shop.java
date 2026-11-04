package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;

/** Between-level upgrade bay where credits are spent on ship improvements. */
final class Shop {
    private static final String[] NAMES = {"GUN POWER", "WEAPON SWAP", "OVERDRIVE", "SHIELD GEN", "ARMOR PLATE", "DRONE", "MEGA BOMB", "EXTRA SHIP", "LAUNCH"};
    private static final int POWER = 0, SWAP = 1, OVERDRIVE = 2, SHIELD = 3, ARMOR = 4, DRONE = 5, BOMB = 6, SHIP = 7;
    private final Game g;
    private int sel;
    private int msgTimer;
    private String msg = "";

    Shop(Game g) { this.g = g; }

    void open() {
        sel = 0;
        msgTimer = 0;
    }

    private Player p() { return g.player; }

    /** Price of an item, or -1 if it's maxed out. */
    private int price(int i) {
        Player p = p();
        return switch (i) {
            case POWER -> p.power >= Player.MAX_POWER ? -1 : 2500 * p.power;
            case SWAP -> 2000;
            case OVERDRIVE -> p.overdrive >= Player.MAX_OVERDRIVE ? -1 : 6000 * (p.overdrive + 1);
            case SHIELD -> p.shieldLvl >= 3 ? -1 : 3500 * (p.shieldLvl + 1);
            case ARMOR -> p.armorLvl >= 3 ? -1 : 3000 * (p.armorLvl + 1);
            case DRONE -> p.sidekicks >= 2 ? -1 : 5000 + 3000 * p.sidekicks;
            case BOMB -> p.bombs >= Player.MAX_BOMBS ? -1 : 1000;
            case SHIP -> g.lives >= Game.MAX_LIVES ? -1 : 8000;
            default -> 0;
        };
    }

    private String level(int i) {
        Player p = p();
        return switch (i) {
            case POWER -> p.power + "/" + Player.MAX_POWER;
            case SWAP -> p.weapon == Player.Weapon.VULCAN ? "VULCAN" : "LASER";
            case OVERDRIVE -> p.overdrive + "/" + Player.MAX_OVERDRIVE;
            case SHIELD -> p.shieldLvl + "/3";
            case ARMOR -> p.armorLvl + "/3";
            case DRONE -> p.sidekicks + "/2";
            case BOMB -> p.bombs + "/" + Player.MAX_BOMBS;
            case SHIP -> g.lives + "/" + Game.MAX_LIVES;
            default -> "";
        };
    }

    private String describe(int i) {
        return switch (i) {
            case POWER -> "MORE GUNS, WIDER SPREAD.";
            case SWAP -> p().weapon == Player.Weapon.VULCAN ? "PIERCING LASER, NARROW." : "WIDE VULCAN SPREAD.";
            case OVERDRIVE -> "FASTER FIRE RATE, ALL GUNS.";
            case SHIELD -> "BIGGER, FASTER SHIELD.";
            case ARMOR -> "MORE HULL ARMOR.";
            case DRONE -> "DRONE WITH HOMING MISSILES.";
            case BOMB -> "CLEARS SHOTS, HITS ALL. (X)";
            case SHIP -> "ONE MORE SHIP IN RESERVE.";
            default -> "NEXT: " + Game.sectorName(g.levelIndex + 1);
        };
    }

    void update() {
        if (msgTimer > 0) msgTimer--;
        if (g.in.upPressed()) { sel = (sel + NAMES.length - 1) % NAMES.length; g.sound.play("select"); }
        if (g.in.downPressed()) { sel = (sel + 1) % NAMES.length; g.sound.play("select"); }
        if (!g.in.confirm()) return;
        if (sel == NAMES.length - 1) {
            g.sound.play("buy");
            g.startLevel(g.levelIndex + 1);
            return;
        }
        int cost = price(sel);
        if (cost < 0) { flash("ALREADY MAXED"); g.sound.play("error"); return; }
        if (g.credits < cost) { flash("NOT ENOUGH CREDITS"); g.sound.play("error"); return; }
        g.credits -= cost;
        Player p = p();
        switch (sel) {
            case POWER -> p.power++;
            case SWAP -> p.weapon = p.weapon == Player.Weapon.VULCAN ? Player.Weapon.LASER : Player.Weapon.VULCAN;
            case OVERDRIVE -> p.overdrive++;
            case SHIELD -> p.shieldLvl++;
            case ARMOR -> p.armorLvl++;
            case DRONE -> p.sidekicks++;
            case BOMB -> p.bombs++;
            case SHIP -> g.lives++;
            default -> { }
        }
        g.sound.play("buy");
        flash("INSTALLED!");
    }

    private void flash(String m) {
        msg = m;
        msgTimer = 90;
    }

    void render(Graphics2D g2) {
        g2.setColor(new Color(0x080818));
        g2.fillRect(0, 0, Game.W, Game.H);
        g2.setColor(new Color(0x101830));
        for (int x = 0; x < Game.W; x += 16) g2.fillRect(x, 0, 1, Game.H);
        for (int y = 0; y < Game.H; y += 16) g2.fillRect(0, y, Game.W, 1);

        PixelFont.center(g2, "UPGRADE BAY", Game.W / 2, 8, 0xF8B800, 2);
        PixelFont.shadow(g2, "CREDITS: " + g.credits, 16, 30, 0xFCE0A8, 1);
        PixelFont.shadow(g2, "SCORE: " + g.score, 180, 30, 0xBCBCBC, 1);

        int y0 = 48;
        for (int i = 0; i < NAMES.length; i++) {
            int y = y0 + i * 16;
            boolean s = i == sel;
            if (s) {
                g2.setColor(new Color(0x203060));
                g2.fillRect(10, y - 4, 200, 15);
                g2.setColor(new Color(0x3CBCFC));
                g2.drawRect(10, y - 4, 199, 14);
                if ((g.globalTick / 15) % 2 == 0) PixelFont.draw(g2, ">", 14, y, 0xFCFCFC, 1);
            }
            int col = s ? 0xFCFCFC : 0x7C7C7C;
            PixelFont.shadow(g2, NAMES[i], 24, y, col, 1);
            if (i < NAMES.length - 1) {
                PixelFont.shadow(g2, level(i), 100, y, s ? 0x3CBCFC : 0x0078F8, 1);
                int pr = price(i);
                String ps = pr < 0 ? "MAX" : String.valueOf(pr);
                int pc = pr < 0 ? 0x7C7C7C : (g.credits >= pr ? 0xB8F818 : 0xF83800);
                PixelFont.shadow(g2, ps, 205 - PixelFont.width(ps, 1), y, pc, 1);
            }
        }

        int sx = 266, sy = 104;
        g2.setColor(new Color(0x000000));
        g2.fillRect(222, 48, 88, 100);
        g2.setColor(new Color(0x405070));
        g2.drawRect(222, 48, 87, 99);
        g2.drawImage(Sprites.PLAYER, sx - 16, sy - 16, 32, 32, null);
        g2.drawImage(Sprites.FLAME[(g.globalTick / 3) % 2], sx - 4, sy + 16, 8, 6, null);
        Player p = p();
        if (p.sidekicks > 0) g2.drawImage(Sprites.DRONE, sx - 36, sy, 16, 16, null);
        if (p.sidekicks > 1) g2.drawImage(Sprites.DRONE, sx + 20, sy, 16, 16, null);
        PixelFont.center(g2, p.weapon == Player.Weapon.VULCAN ? "VULCAN" : "LASER", sx, 56, 0x3CBCFC, 1);
        PixelFont.center(g2, "SH " + p.shieldMax() + " AR " + p.armorMax(), sx, 134, 0xBCBCBC, 1);
        PixelFont.center(g2, "SECTOR " + (g.levelIndex + 2) + "/" + Game.LEVEL_COUNT, sx, 160, 0xF8B800, 1);

        g2.setColor(new Color(0x101830));
        g2.fillRect(10, 200, 300, 28);
        g2.setColor(new Color(0x405070));
        g2.drawRect(10, 200, 299, 27);
        if (msgTimer > 0) PixelFont.center(g2, msg, Game.W / 2, 210, msg.startsWith("INST") ? 0xB8F818 : 0xF83800, 1);
        else PixelFont.center(g2, describe(sel), Game.W / 2, 210, 0xFCE0A8, 1);
        PixelFont.center(g2, "UP/DOWN SELECT  ENTER BUY", Game.W / 2, 231, 0x404040, 1);
    }
}
