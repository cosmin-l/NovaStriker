package novastriker;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntFunction;

/** A level: a scrolling background, a timed spawn script and a boss. */
abstract class Level {
    private record Event(int t, Runnable r) {}

    final Game g;
    final String name;
    final int number;
    final double scrollSpeed;
    final int bossTime;
    final int song;
    /** Enemy colour scheme (see Sprites.SCHEMES). */
    int scheme;
    /** Whether ground units (turrets, tanks) belong in this level. */
    boolean ground = true;
    private final List<Event> events = new ArrayList<>();
    private int idx;

    Level(Game g, int number, String name, double scrollSpeed, int bossTime, int song) {
        this.g = g;
        this.number = number;
        this.name = name;
        this.scrollSpeed = scrollSpeed;
        this.bossTime = bossTime;
        this.song = song;
    }

    abstract void renderBackground(Graphics2D g2, double scroll, int tick);
    abstract Boss createBoss();

    int bossSong() { return Sound.SONG_BOSS; }

    /** Text shown under the sector name when the level starts. */
    String tagline() { return "GET READY!"; }
    protected abstract void script();

    final void buildScript() {
        script();
        events.sort(Comparator.comparingInt(Event::t));
    }

    final void runScript(int frame) {
        while (idx < events.size() && events.get(idx).t <= frame) events.get(idx++).r.run();
    }

    // ---- script helpers -----------------------------------------------------------------
    protected void at(int t, Runnable r) { events.add(new Event(t, r)); }

    /** Spawns {@code count} enemies, one every {@code interval} frames, created by {@code maker}. */
    protected void wave(int t, int count, int interval, IntFunction<Enemy> maker) {
        for (int i = 0; i < count; i++) {
            final int k = i;
            at(t + i * interval, () -> g.spawn(maker.apply(k)));
        }
    }

    protected Enemy e(Enemy.Type type, double x, double y) { return new Enemy(g, type, x, y); }

    protected void turret(int t, double x) { at(t, () -> g.spawn(e(Enemy.Type.TURRET, x, -10))); }

    protected void gunship(int t, double x, double stopY) { at(t, () -> g.spawn(e(Enemy.Type.GUNSHIP, x, -14).stop(stopY, 260))); }

    protected void carrier(int t, double x, PowerUp.Kind drop) {
        at(t, () -> g.spawn(e(Enemy.Type.CARRIER, x, -12).sine(30, 0.02, 0).drops(drop)));
    }

    /** V formation flying straight down. */
    protected void vee(int t, double cx, Enemy.Type type, int n) {
        at(t, () -> {
            for (int i = 0; i < n; i++) {
                int off = i - n / 2;
                g.spawn(e(type, cx + off * 18, -10 - Math.abs(off) * 14));
            }
        });
    }
}
