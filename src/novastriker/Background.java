package novastriker;

import java.awt.Graphics2D;

/** Scrolling background renderer. */
interface Background {
    void render(Graphics2D g, double scroll, int tick);
}
