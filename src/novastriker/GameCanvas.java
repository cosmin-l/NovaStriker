package novastriker;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;

/** Fixed 60 Hz game loop rendering a 320x240 low-res frame scaled up with nearest-neighbour. */
final class GameCanvas extends Canvas implements Runnable {
    static final int SCALE = 3;

    private final BufferedImage screen = new BufferedImage(Game.W, Game.H, BufferedImage.TYPE_INT_RGB);
    private final Input input = new Input();
    private final Game game = new Game(input);
    private volatile boolean running;

    GameCanvas() {
        setPreferredSize(new Dimension(Game.W * SCALE, Game.H * SCALE));
        setBackground(Color.BLACK);
        setIgnoreRepaint(true);
        setFocusable(true);
        addKeyListener(input);
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { input.clear(); }
        });
    }

    void start() {
        createBufferStrategy(2);
        requestFocus();
        running = true;
        Thread t = new Thread(this, "game-loop");
        t.start();
    }

    @Override
    public void run() {
        final double step = 1_000_000_000.0 / 60.0;
        long last = System.nanoTime();
        double acc = 0;
        while (running) {
            long now = System.nanoTime();
            acc += now - last;
            last = now;
            if (acc > step * 5) acc = step * 5; // avoid spiral of death after a stall
            boolean updated = false;
            while (acc >= step) {
                input.poll();
                game.update();
                acc -= step;
                updated = true;
            }
            if (updated) render();
            else {
                try { Thread.sleep(1); } catch (InterruptedException e) { return; }
            }
        }
    }

    private void render() {
        Graphics2D g = screen.createGraphics();
        game.render(g);
        g.dispose();
        BufferStrategy bs = getBufferStrategy();
        if (bs == null) return;
        do {
            do {
                Graphics2D sg = (Graphics2D) bs.getDrawGraphics();
                sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                sg.drawImage(screen, 0, 0, Game.W * SCALE, Game.H * SCALE, null);
                sg.dispose();
            } while (bs.contentsRestored());
            bs.show();
        } while (bs.contentsLost());
        Toolkit.getDefaultToolkit().sync();
    }
}
