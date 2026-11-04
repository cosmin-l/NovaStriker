package novastriker;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** Persists progress (checkpoint at the start of each sector) and the high score. */
final class Save {
    private Save() {}

    private static final Path FILE = Paths.get(System.getProperty("novastriker.save",
            Paths.get(System.getProperty("user.home"), ".novastriker.properties").toString()));

    static Properties load() {
        Properties p = new Properties();
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) { p.load(r); }
            catch (IOException | IllegalArgumentException e) { System.err.println("Could not read save: " + e); }
        }
        return p;
    }

    private static void store(Properties p) {
        try (Writer w = Files.newBufferedWriter(FILE)) { p.store(w, "Nova Striker save"); }
        catch (IOException e) { System.err.println("Could not write save: " + e); }
    }

    static long hiScore() { return getLong(load(), "hi", 20000); }

    static void saveHiScore(long hi) {
        Properties p = load();
        if (hi > getLong(p, "hi", 0)) { p.setProperty("hi", String.valueOf(hi)); store(p); }
    }

    /** Sector index (0-based) of the checkpoint, or -1 when there is none. */
    static int checkpointSector() { return (int) getLong(load(), "sector", -1); }

    static void checkpoint(Game g) {
        Properties p = load();
        Player pl = g.player;
        p.setProperty("sector", String.valueOf(g.levelIndex));
        p.setProperty("score", String.valueOf(g.score));
        p.setProperty("credits", String.valueOf(g.credits));
        p.setProperty("lives", String.valueOf(g.lives));
        p.setProperty("power", String.valueOf(pl.power));
        p.setProperty("weapon", pl.weapon.name());
        p.setProperty("shieldLvl", String.valueOf(pl.shieldLvl));
        p.setProperty("armorLvl", String.valueOf(pl.armorLvl));
        p.setProperty("sidekicks", String.valueOf(pl.sidekicks));
        p.setProperty("bombs", String.valueOf(pl.bombs));
        p.setProperty("overdrive", String.valueOf(pl.overdrive));
        p.setProperty("hi", String.valueOf(Math.max(g.hiScore, getLong(p, "hi", 0))));
        store(p);
    }

    /** Restores the checkpoint into the game; returns the sector index to start. */
    static int restore(Game g) {
        Properties p = load();
        Player pl = g.player;
        pl.resetLoadout();
        g.score = getLong(p, "score", 0);
        g.credits = (int) getLong(p, "credits", 0);
        g.lives = Math.max(3, (int) getLong(p, "lives", 3));
        pl.power = clamp(getLong(p, "power", 1), 1, Player.MAX_POWER);
        try { pl.weapon = Player.Weapon.valueOf(p.getProperty("weapon", "VULCAN")); } catch (IllegalArgumentException e) { pl.weapon = Player.Weapon.VULCAN; }
        pl.shieldLvl = clamp(getLong(p, "shieldLvl", 0), 0, 3);
        pl.armorLvl = clamp(getLong(p, "armorLvl", 0), 0, 3);
        pl.sidekicks = clamp(getLong(p, "sidekicks", 0), 0, 2);
        pl.bombs = clamp(getLong(p, "bombs", 2), 0, Player.MAX_BOMBS);
        pl.overdrive = clamp(getLong(p, "overdrive", 0), 0, Player.MAX_OVERDRIVE);
        return clamp(getLong(p, "sector", 0), 0, Game.LEVEL_COUNT - 1);
    }

    static void clearCheckpoint() {
        Properties p = load();
        p.remove("sector");
        store(p);
    }

    private static long getLong(Properties p, String k, long def) {
        try { return Long.parseLong(p.getProperty(k, String.valueOf(def)).trim()); }
        catch (NumberFormatException e) { return def; }
    }

    private static int clamp(long v, int lo, int hi) { return (int) Math.max(lo, Math.min(hi, v)); }
}
