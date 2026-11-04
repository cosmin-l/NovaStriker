package novastriker;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;

/** Keyboard state with per-frame "just pressed" edge detection. */
final class Input extends KeyAdapter {
    private final boolean[] down = new boolean[256];
    private final boolean[] pending = new boolean[256];
    private final boolean[] pressed = new boolean[256];

    @Override
    public synchronized void keyPressed(KeyEvent e) {
        int c = e.getKeyCode();
        if (c >= 0 && c < 256) {
            if (!down[c]) pending[c] = true;
            down[c] = true;
        }
    }

    @Override
    public synchronized void keyReleased(KeyEvent e) {
        int c = e.getKeyCode();
        if (c >= 0 && c < 256) down[c] = false;
    }

    synchronized void clear() {
        Arrays.fill(down, false);
        Arrays.fill(pending, false);
    }

    /** Called once per update tick, before the game logic runs. */
    synchronized void poll() {
        System.arraycopy(pending, 0, pressed, 0, 256);
        Arrays.fill(pending, false);
    }

    boolean down(int c) { return down[c]; }
    boolean pressed(int c) { return pressed[c]; }

    boolean left()  { return down(KeyEvent.VK_LEFT) || down(KeyEvent.VK_A); }
    boolean right() { return down(KeyEvent.VK_RIGHT) || down(KeyEvent.VK_D); }
    boolean up()    { return down(KeyEvent.VK_UP) || down(KeyEvent.VK_W); }
    boolean downK() { return down(KeyEvent.VK_DOWN) || down(KeyEvent.VK_S); }
    boolean fire()  { return down(KeyEvent.VK_SPACE) || down(KeyEvent.VK_Z) || down(KeyEvent.VK_J); }
    boolean bomb()  { return pressed(KeyEvent.VK_X) || pressed(KeyEvent.VK_K) || pressed(KeyEvent.VK_B); }
    boolean upPressed()   { return pressed(KeyEvent.VK_UP) || pressed(KeyEvent.VK_W); }
    boolean downPressed() { return pressed(KeyEvent.VK_DOWN) || pressed(KeyEvent.VK_S); }
    boolean confirm() { return pressed(KeyEvent.VK_ENTER) || pressed(KeyEvent.VK_SPACE) || pressed(KeyEvent.VK_Z); }
    boolean back()    { return pressed(KeyEvent.VK_ESCAPE); }
    boolean pause()   { return pressed(KeyEvent.VK_P); }
    boolean mute()    { return pressed(KeyEvent.VK_M); }
}
