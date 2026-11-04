package novastriker;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Tiny chiptune synthesizer: square / triangle / noise channels, generated at start-up.
 * A single mixer thread streams music + sound effects to one audio line.
 * If no audio device is available the game simply runs silent.
 */
final class Sound implements Runnable {
    static final int RATE = 22050;
    static final int SONG_L1 = 0, SONG_L2 = 1, SONG_BOSS = 2, SONG_BOSS2 = 3, SONG_FINAL = 4, SONG_NONE = -1;

    static int songForSector(int sector) { return 100 + sector; }

    private final Map<String, short[]> sfx = new HashMap<>();
    private final Map<Integer, short[]> songs = new HashMap<>();
    private final List<Voice> voices = new ArrayList<>();
    private volatile boolean ready;
    private volatile boolean muted;
    private volatile int requestedSong = SONG_NONE;
    private int currentSong = -2;
    private short[] music;
    private int musicPos;

    private static final class Voice {
        final short[] data;
        int pos;
        Voice(short[] d) { data = d; }
    }

    Sound() {
        Thread t = new Thread(this, "audio");
        t.setDaemon(true);
        t.start();
    }

    void play(String name) {
        if (!ready || muted) return;
        short[] d = sfx.get(name);
        if (d == null) return;
        synchronized (voices) {
            int same = 0;
            Voice oldest = null;
            for (Voice v : voices)
                if (v.data == d) {
                    same++;
                    if (oldest == null) oldest = v;
                }
            if (same >= 3) voices.remove(oldest);
            if (voices.size() >= 20) voices.remove(0);
            voices.add(new Voice(d));
        }
    }

    void music(int song) { requestedSong = song; }

    boolean toggleMute() {
        muted = !muted;
        if (muted) synchronized (voices) { voices.clear(); }
        return muted;
    }

    @Override
    public void run() {
        SourceDataLine line;
        try {
            buildSfx();
            buildSongs();
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, 4096);
            line.start();
        } catch (Throwable e) {
            System.err.println("Audio disabled: " + e);
            return;
        }
        ready = true;
        final int n = 256;
        int[] mix = new int[n];
        byte[] buf = new byte[n * 2];
        while (true) {
            int req = requestedSong;
            if (req != currentSong) {
                currentSong = req;
                music = req >= 0 ? songById(req) : null;
                musicPos = 0;
            }
            java.util.Arrays.fill(mix, 0);
            if (music != null && !muted) {
                for (int i = 0; i < n; i++) {
                    mix[i] = music[musicPos++];
                    if (musicPos >= music.length) musicPos = 0;
                }
            }
            synchronized (voices) {
                Iterator<Voice> it = voices.iterator();
                while (it.hasNext()) {
                    Voice v = it.next();
                    for (int i = 0; i < n && v.pos < v.data.length; i++) mix[i] += v.data[v.pos++];
                    if (v.pos >= v.data.length) it.remove();
                }
            }
            for (int i = 0; i < n; i++) {
                int s = Math.max(-32768, Math.min(32767, mix[i]));
                buf[i * 2] = (byte) s;
                buf[i * 2 + 1] = (byte) (s >> 8);
            }
            line.write(buf, 0, buf.length);
        }
    }

    // ---- synthesis helpers ---------------------------------------------------------------
    private static double sq(double ph, double duty) { return (ph - Math.floor(ph)) < duty ? 1 : -1; }

    private static double tri(double ph) {
        double p = ph - Math.floor(ph);
        return p < 0.5 ? 4 * p - 1 : 3 - 4 * p;
    }

    private static final int SQ50 = 0, SQ25 = 1, TRI = 2, NOISE = 3, SQ12 = 4;

    /** A tone sweeping exponentially from f0 to f1 with a power-law decay envelope. */
    private static float[] sweep(double dur, double f0, double f1, int wave, double decayPow) {
        int n = (int) (dur * RATE);
        float[] o = new float[n];
        double ph = 0, nv = 0;
        Random r = new Random(1234);
        for (int i = 0; i < n; i++) {
            double p = i / (double) n;
            double f = f0 * Math.pow(f1 / f0, p);
            ph += f / RATE;
            double v;
            switch (wave) {
                case SQ50 -> v = sq(ph, 0.5);
                case SQ25 -> v = sq(ph, 0.25);
                case SQ12 -> v = sq(ph, 0.125);
                case TRI -> v = tri(ph);
                default -> {
                    if (ph >= 1) { ph -= Math.floor(ph); nv = r.nextDouble() * 2 - 1; }
                    v = nv;
                }
            }
            double env = Math.pow(1 - p, decayPow) * Math.min(1, i / (0.002 * RATE));
            o[i] = (float) (v * env);
        }
        return o;
    }

    private static float[] mixF(float[]... parts) {
        int n = 0;
        for (float[] p : parts) n = Math.max(n, p.length);
        float[] o = new float[n];
        for (float[] p : parts) for (int i = 0; i < p.length; i++) o[i] += p[i];
        return o;
    }

    private static float[] concat(float[]... parts) {
        int n = 0;
        for (float[] p : parts) n += p.length;
        float[] o = new float[n];
        int at = 0;
        for (float[] p : parts) { System.arraycopy(p, 0, o, at, p.length); at += p.length; }
        return o;
    }

    private static short[] pcm(float[] f, double vol) {
        short[] s = new short[f.length];
        for (int i = 0; i < f.length; i++) s[i] = (short) Math.max(-32767, Math.min(32767, f[i] * vol * 32767));
        return s;
    }

    private void buildSfx() {
        sfx.put("shoot", pcm(sweep(0.06, 1400, 500, SQ25, 1.0), 0.07));
        sfx.put("laser", pcm(sweep(0.10, 2200, 400, SQ50, 1.0), 0.06));
        sfx.put("missile", pcm(mixF(sweep(0.08, 3000, 1500, NOISE, 1), sweep(0.08, 600, 300, SQ25, 1)), 0.05));
        sfx.put("hit", pcm(sweep(0.04, 6000, 3000, NOISE, 1.5), 0.08));
        sfx.put("deflect", pcm(sweep(0.05, 2400, 3200, TRI, 1.2), 0.08));
        sfx.put("explode", pcm(sweep(0.40, 2500, 300, NOISE, 1.5), 0.30));
        sfx.put("bigexplode", pcm(mixF(sweep(1.2, 1500, 80, NOISE, 1.2), sweep(0.5, 120, 40, TRI, 1)), 0.45));
        sfx.put("powerup", pcm(concat(sweep(0.06, 523, 523, SQ25, 0.3), sweep(0.06, 659, 659, SQ25, 0.3),
                sweep(0.06, 784, 784, SQ25, 0.3), sweep(0.14, 1047, 1047, SQ25, 1)), 0.13));
        sfx.put("coin", pcm(concat(sweep(0.05, 988, 988, SQ25, 0.2), sweep(0.18, 1319, 1319, SQ25, 1)), 0.10));
        sfx.put("playerhit", pcm(mixF(sweep(0.25, 400, 60, SQ50, 1), sweep(0.25, 3000, 500, NOISE, 1)), 0.22));
        sfx.put("shieldhit", pcm(sweep(0.12, 1200, 2400, TRI, 1), 0.20));
        float[] siren = concat(sweep(0.25, 700, 700, SQ50, 0.1), sweep(0.25, 500, 500, SQ50, 0.1));
        sfx.put("alarm", pcm(concat(siren, siren, siren, siren), 0.09));
        sfx.put("bomb", pcm(mixF(sweep(1.4, 4000, 60, NOISE, 0.8), sweep(1.0, 800, 40, SQ50, 1)), 0.35));
        sfx.put("enemyshot", pcm(sweep(0.05, 900, 600, SQ25, 1), 0.04));
        sfx.put("select",pcm(sweep(0.04, 880, 880, SQ25, 0.5), 0.09));
        sfx.put("buy", pcm(concat(sweep(0.06, 660, 660, SQ25, 0.3), sweep(0.06, 880, 880, SQ25, 0.3), sweep(0.12, 1320, 1320, SQ25, 1)), 0.11));
        sfx.put("error", pcm(sweep(0.15, 150, 150, SQ50, 0.5), 0.10));
        sfx.put("coreopen", pcm(sweep(0.8, 200, 1200, SQ50, 0.5), 0.12));
        sfx.put("charge", pcm(sweep(0.9, 300, 2000, SQ25, 0.2), 0.08));
        sfx.put("beam", pcm(mixF(sweep(0.9, 120, 90, SQ50, 0.4), sweep(0.9, 5000, 3000, NOISE, 0.4)), 0.14));
    }

    // ---- music --------------------------------------------------------------------------
    private static double midi(int n) { return 440.0 * Math.pow(2, (n - 69) / 12.0); }

    private static void note(float[] o, int start, int len, double f, int wave, double vol, double decay, boolean vibrato) {
        double ph = 0;
        int rel = (int) (0.012 * RATE);
        for (int i = 0; i < len && start + i < o.length; i++) {
            double t = i / (double) RATE;
            double ff = vibrato && t > 0.15 ? f * (1 + 0.006 * Math.sin(2 * Math.PI * 5.5 * t)) : f;
            ph += ff / RATE;
            double v = switch (wave) {
                case TRI -> tri(ph);
                case SQ25 -> sq(ph, 0.25);
                case SQ12 -> sq(ph, 0.125);
                default -> sq(ph, 0.5);
            };
            double env = Math.min(1, i / (0.004 * RATE)) * Math.exp(-t * decay);
            if (len - i < rel) env *= (len - i) / (double) rel;
            o[start + i] += (float) (v * env * vol);
        }
    }

    private static void kick(float[] o, int at) {
        int n = (int) (0.09 * RATE);
        double ph = 0;
        for (int i = 0; i < n && at + i < o.length; i++) {
            double p = i / (double) n;
            ph += (150 * Math.pow(45.0 / 150, p)) / RATE;
            o[at + i] += (float) (tri(ph) * (1 - p) * 0.40);
        }
    }

    private static void snare(float[] o, int at, Random r) {
        int n = (int) (0.12 * RATE);
        for (int i = 0; i < n && at + i < o.length; i++) {
            double p = i / (double) n;
            o[at + i] += (float) ((r.nextDouble() * 2 - 1) * Math.pow(1 - p, 2) * 0.14);
        }
    }

    private static void hat(float[] o, int at, Random r) {
        int n = (int) (0.025 * RATE);
        for (int i = 0; i < n && at + i < o.length; i++) {
            double p = i / (double) n;
            o[at + i] += (float) ((r.nextDouble() * 2 - 1) * (1 - p) * 0.045);
        }
    }

    /**
     * @param chords per bar: {root midi note, 1 = minor / 0 = major}
     * @param mel    lead melody in eighth notes: midi note, 0 = hold previous, -1 = rest
     */
    private static short[] song(int bpm, int[][] chords, int[] mel) {
        int step = (int) (RATE * 60.0 / bpm / 4);
        int bars = chords.length;
        float[] o = new float[bars * 16 * step];
        Random r = new Random(7);
        int[] bassPat = {0, 0, 12, 0, 0, 12, 7, 12};
        for (int bar = 0; bar < bars; bar++) {
            int root = chords[bar][0];
            int[] tones = chords[bar][1] == 1 ? new int[]{0, 3, 7, 12} : new int[]{0, 4, 7, 12};
            int base = bar * 16 * step;
            for (int e = 0; e < 8; e++)
                note(o, base + e * 2 * step, (int) (step * 1.8), midi(root - 12 + bassPat[e]), TRI, 0.30, 3.0, false);
            for (int s = 0; s < 16; s++)
                note(o, base + s * step, (int) (step * 0.7), midi(root + 12 + tones[s % 4]), SQ12, 0.06, 6.0, false);
            for (int s = 0; s < 16; s++) {
                int at = base + s * step;
                if (s % 8 == 0) kick(o, at);
                if (s % 8 == 4) snare(o, at, r);
                if (s % 2 == 0) hat(o, at, r);
            }
        }
        for (int i = 0; i < mel.length; i++) {
            if (mel[i] <= 0) continue;
            int len = 1;
            while (i + len < mel.length && mel[i + len] == 0) len++;
            note(o, i * 2 * step, (int) (len * 2 * step * 0.92), midi(mel[i]), SQ50, 0.15, 1.3, true);
        }
        return pcm(o, 0.55);
    }

    private void buildSongs() {
        // Sector 1 - heroic A minor
        songs.put(SONG_L1, song(140,
                new int[][]{{57, 1}, {53, 0}, {60, 0}, {55, 0}, {57, 1}, {53, 0}, {55, 0}, {52, 0}},
                new int[]{
                        76, 0, 72, 76, 81, 0, 79, 76,
                        77, 0, 76, 72, 69, 0, 72, 0,
                        79, 0, 76, 72, 67, 72, 76, 79,
                        74, 0, 0, 71, 74, 0, 79, 0,
                        81, 0, 79, 76, 72, 0, 76, 0,
                        77, 76, 77, 81, 84, 0, 81, 0,
                        79, 0, 74, 71, 74, 0, 79, 0,
                        80, 0, 0, 0, 76, 0, 71, 0}));
        // Sector 2 - tense E minor
        songs.put(SONG_L2, song(132,
                new int[][]{{52, 1}, {48, 0}, {50, 0}, {47, 1}, {52, 1}, {48, 0}, {45, 1}, {47, 0}},
                new int[]{
                        71, 0, 76, 0, 79, 78, 76, 0,
                        72, 0, 76, 79, 84, 0, 83, 79,
                        78, 0, 74, 0, 81, 0, 78, 74,
                        71, 0, 0, 74, 78, 0, 83, 0,
                        76, 79, 83, 0, 88, 0, 83, 79,
                        84, 0, 79, 76, 72, 0, 76, 79,
                        81, 0, 76, 72, 69, 72, 76, 81,
                        78, 0, 75, 0, 71, 0, 75, 78}));
        // Boss - driving D minor
        songs.put(SONG_BOSS, song(168,
                new int[][]{{50, 1}, {50, 1}, {46, 0}, {48, 0}, {50, 1}, {50, 1}, {46, 0}, {45, 0}},
                new int[]{
                        74, 74, 77, 74, 81, 74, 79, 77,
                        74, 74, 77, 74, 82, 81, 79, 77,
                        70, 0, 74, 77, 82, 0, 81, 77,
                        72, 0, 76, 79, 84, 0, 79, 76,
                        86, 0, 84, 81, 77, 0, 81, 84,
                        86, 0, 84, 81, 89, 0, 86, 84,
                        82, 0, 77, 74, 82, 0, 86, 0,
                        85, 0, 81, 76, 73, 76, 81, 85}));
    }

    /** Returns a song, synthesising generated ones on first use (runs on the audio thread). */
    private short[] songById(int id) {
        short[] s = songs.get(id);
        if (s != null) return s;
        if (id == SONG_BOSS2) s = genSong(777, 176, 50, 2);
        else if (id == SONG_FINAL) s = finalSong();
        else if (id >= 100) {
            Theme th = Theme.forSector(id - 100);
            s = genSong(id * 31L, th.tempo, 45 + th.key, th.prog);
        }
        if (s != null) songs.put(id, s);
        return s;
    }

    /** Chord progressions as {semitone offset from key, 1 = minor}. Index 6 is in a major key. */
    private static final int[][][] PROGS = {
            {{0, 1}, {8, 0}, {3, 0}, {10, 0}},
            {{0, 1}, {5, 1}, {10, 0}, {3, 0}},
            {{0, 1}, {10, 0}, {8, 0}, {10, 0}},
            {{0, 1}, {7, 1}, {8, 0}, {5, 1}},
            {{0, 1}, {3, 0}, {10, 0}, {5, 1}},
            {{0, 1}, {0, 1}, {8, 0}, {10, 0}},
            {{0, 0}, {7, 0}, {9, 1}, {5, 0}},
            {{0, 1}, {5, 1}, {7, 1}, {0, 1}},
    };
    private static final int[][] RHYTHMS = {
            {1, 0, 1, 1, 1, 0, 1, 0}, {1, 1, 1, 0, 1, 1, 1, 0}, {1, 0, 0, 1, 1, 0, 1, 1},
            {1, 1, 0, 1, 0, 1, 1, 0}, {1, 0, 1, 0, 1, 1, 1, 1}, {1, 0, 0, 0, 1, 0, 1, 0}};

    /** Procedurally composed 8-bar loop: chord-tone melody over the standard band arrangement. */
    private static short[] genSong(long seed, int bpm, int key, int prog) {
        Random r = new Random(seed);
        int[][] p = PROGS[prog];
        boolean major = prog == 6;
        int[] scale = major ? new int[]{0, 2, 4, 5, 7, 9, 11} : new int[]{0, 2, 3, 5, 7, 8, 10};
        int[][] chords = new int[8][];
        for (int b = 0; b < 8; b++) {
            int[] c = b == 7 && !major ? new int[]{7, 0} : p[b % 4];
            int root = key + c[0];
            while (root > 56) root -= 12;
            chords[b] = new int[]{root, c[1]};
        }
        int[] ra = RHYTHMS[r.nextInt(RHYTHMS.length)], rb = RHYTHMS[r.nextInt(RHYTHMS.length)];
        int[] mel = new int[64];
        int cur = key + 24 + 7;
        for (int b = 0; b < 8; b++) {
            if (b == 4 || b == 5) { System.arraycopy(mel, (b - 4) * 8, mel, b * 8, 8); continue; }
            int[] rh = (b % 2 == 0) ? ra : rb;
            int root = chords[b][0];
            int[] tones = chords[b][1] == 1 ? new int[]{0, 3, 7} : new int[]{0, 4, 7};
            for (int i = 0; i < 8; i++) {
                if (rh[i] == 0) { mel[b * 8 + i] = 0; continue; }
                int n;
                if (i % 2 == 0 || r.nextInt(3) == 0) { // chord tone near current pitch
                    int best = cur, bd = 99;
                    for (int oct = 60; oct <= 96; oct += 12)
                        for (int tn : tones) {
                            int cand = (root % 12) + oct - 12 + tn;
                            int dd = Math.abs(cand - cur) + (r.nextInt(3) == 0 ? r.nextInt(6) : 0);
                            if (dd < bd && cand >= 67 && cand <= 88) { bd = dd; best = cand; }
                        }
                    n = best;
                } else { // scale step
                    int step = r.nextBoolean() ? 1 : -1;
                    n = cur;
                    for (int k = 0; k < 1 + r.nextInt(2); k++) {
                        n += step;
                        while (!inScale(n, key, scale)) n += step;
                    }
                }
                n = Math.max(67, Math.min(88, n));
                mel[b * 8 + i] = n;
                cur = n;
            }
        }
        // resolve the final bar onto the key's root
        mel[56] = Math.max(67, key % 12 + 72 > 88 ? key % 12 + 60 : key % 12 + 72);
        return song(bpm, chords, mel);
    }

    private static boolean inScale(int n, int key, int[] scale) {
        int deg = Math.floorMod(n - key, 12);
        for (int s : scale) if (s == deg) return true;
        return false;
    }

    /** Hand-written theme for the final boss - C minor, fast. */
    private static short[] finalSong() {
        return song(184,
                new int[][]{{48, 1}, {44, 0}, {46, 0}, {43, 0}, {48, 1}, {44, 0}, {53, 1}, {43, 0}},
                new int[]{
                        72, 75, 79, 84, 0, 82, 79, 75,
                        80, 0, 79, 75, 72, 75, 80, 84,
                        82, 0, 77, 74, 70, 74, 77, 82,
                        83, 0, 79, 74, 71, 0, 74, 79,
                        84, 0, 87, 84, 79, 0, 84, 87,
                        80, 84, 87, 84, 80, 0, 79, 80,
                        77, 80, 84, 89, 0, 87, 84, 80,
                        83, 0, 86, 0, 89, 0, 86, 83});
    }
}
