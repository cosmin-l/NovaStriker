package novastriker;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Entry point: NOVA STRIKER - an 8-bit style vertical scrolling shooter. */
public final class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Nova Striker");
            GameCanvas canvas = new GameCanvas();
            frame.setIconImages(java.util.List.of(Sprites.appIcon(16), Sprites.appIcon(32), Sprites.appIcon(64), Sprites.appIcon(128)));
            frame.add(canvas);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
            canvas.start();
        });
    }
}
