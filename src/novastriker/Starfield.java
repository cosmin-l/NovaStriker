package novastriker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/** Three-layer parallax starfield. */
final class Starfield {
    private static final Color[] COLS = {new Color(0x404040), new Color(0x7C7C7C), new Color(0xFCFCFC)};
    private final double[] x, y;
    private final int[] layer;
    private final int width;

    Starfield(int n, long seed, int width) {
        this.width = width;
        Random r = new Random(seed);
        x = new double[n];
        y = new double[n];
        layer = new int[n];
        for (int i = 0; i < n; i++) {
            x[i] = r.nextInt(width);
            y[i] = r.nextInt(Game.PH);
            layer[i] = r.nextInt(10) < 5 ? 0 : r.nextInt(10) < 7 ? 1 : 2;
        }
    }

    void render(Graphics2D g, double scroll) {
        for (int i = 0; i < x.length; i++) {
            double sp = layer[i] == 0 ? 0.35 : layer[i] == 1 ? 0.8 : 1.8;
            int yy = (int) ((y[i] + scroll * sp) % Game.PH);
            g.setColor(COLS[layer[i]]);
            g.fillRect((int) x[i], yy, 1, layer[i] == 2 ? 2 : 1);
        }
    }

    int width() { return width; }
}
