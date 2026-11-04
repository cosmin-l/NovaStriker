package novastriker;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Hand-made 5x7 bitmap font, rendered from cached per-colour glyph images. */
final class PixelFont {
    private PixelFont() {}

    private static final Map<Character, String[]> G = new HashMap<>();
    private static final Map<Long, BufferedImage> CACHE = new HashMap<>();

    private static void d(char c, String... rows) { G.put(c, rows); }

    static {
        d('A', " XXX ", "X   X", "X   X", "XXXXX", "X   X", "X   X", "X   X");
        d('B', "XXXX ", "X   X", "X   X", "XXXX ", "X   X", "X   X", "XXXX ");
        d('C', " XXX ", "X   X", "X    ", "X    ", "X    ", "X   X", " XXX ");
        d('D', "XXXX ", "X   X", "X   X", "X   X", "X   X", "X   X", "XXXX ");
        d('E', "XXXXX", "X    ", "X    ", "XXXX ", "X    ", "X    ", "XXXXX");
        d('F', "XXXXX", "X    ", "X    ", "XXXX ", "X    ", "X    ", "X    ");
        d('G', " XXX ", "X   X", "X    ", "X XXX", "X   X", "X   X", " XXXX");
        d('H', "X   X", "X   X", "X   X", "XXXXX", "X   X", "X   X", "X   X");
        d('I', " XXX ", "  X  ", "  X  ", "  X  ", "  X  ", "  X  ", " XXX ");
        d('J', "  XXX", "   X ", "   X ", "   X ", "   X ", "X  X ", " XX  ");
        d('K', "X   X", "X  X ", "X X  ", "XX   ", "X X  ", "X  X ", "X   X");
        d('L', "X    ", "X    ", "X    ", "X    ", "X    ", "X    ", "XXXXX");
        d('M', "X   X", "XX XX", "X X X", "X X X", "X   X", "X   X", "X   X");
        d('N', "X   X", "X   X", "XX  X", "X X X", "X  XX", "X   X", "X   X");
        d('O', " XXX ", "X   X", "X   X", "X   X", "X   X", "X   X", " XXX ");
        d('P', "XXXX ", "X   X", "X   X", "XXXX ", "X    ", "X    ", "X    ");
        d('Q', " XXX ", "X   X", "X   X", "X   X", "X X X", "X  X ", " XX X");
        d('R', "XXXX ", "X   X", "X   X", "XXXX ", "X X  ", "X  X ", "X   X");
        d('S', " XXXX", "X    ", "X    ", " XXX ", "    X", "    X", "XXXX ");
        d('T', "XXXXX", "  X  ", "  X  ", "  X  ", "  X  ", "  X  ", "  X  ");
        d('U', "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", " XXX ");
        d('V', "X   X", "X   X", "X   X", "X   X", "X   X", " X X ", "  X  ");
        d('W', "X   X", "X   X", "X   X", "X X X", "X X X", "X X X", " X X ");
        d('X', "X   X", "X   X", " X X ", "  X  ", " X X ", "X   X", "X   X");
        d('Y', "X   X", "X   X", " X X ", "  X  ", "  X  ", "  X  ", "  X  ");
        d('Z', "XXXXX", "    X", "   X ", "  X  ", " X   ", "X    ", "XXXXX");
        d('0', " XXX ", "X   X", "X  XX", "X X X", "XX  X", "X   X", " XXX ");
        d('1', "  X  ", " XX  ", "  X  ", "  X  ", "  X  ", "  X  ", " XXX ");
        d('2', " XXX ", "X   X", "    X", "   X ", "  X  ", " X   ", "XXXXX");
        d('3', "XXXXX", "   X ", "  X  ", "   X ", "    X", "X   X", " XXX ");
        d('4', "   X ", "  XX ", " X X ", "X  X ", "XXXXX", "   X ", "   X ");
        d('5', "XXXXX", "X    ", "XXXX ", "    X", "    X", "X   X", " XXX ");
        d('6', "  XX ", " X   ", "X    ", "XXXX ", "X   X", "X   X", " XXX ");
        d('7', "XXXXX", "    X", "   X ", "  X  ", " X   ", " X   ", " X   ");
        d('8', " XXX ", "X   X", "X   X", " XXX ", "X   X", "X   X", " XXX ");
        d('9', " XXX ", "X   X", "X   X", " XXXX", "    X", "   X ", " XX  ");
        d(':', "     ", "  X  ", "  X  ", "     ", "  X  ", "  X  ", "     ");
        d('.', "     ", "     ", "     ", "     ", "     ", " XX  ", " XX  ");
        d(',', "     ", "     ", "     ", "     ", " XX  ", "  X  ", " X   ");
        d('!', "  X  ", "  X  ", "  X  ", "  X  ", "  X  ", "     ", "  X  ");
        d('?', " XXX ", "X   X", "    X", "   X ", "  X  ", "     ", "  X  ");
        d('-', "     ", "     ", "     ", "XXXXX", "     ", "     ", "     ");
        d('+', "     ", "  X  ", "  X  ", "XXXXX", "  X  ", "  X  ", "     ");
        d('/', "    X", "    X", "   X ", "  X  ", " X   ", "X    ", "X    ");
        d('>', " X   ", "  X  ", "   X ", "    X", "   X ", "  X  ", " X   ");
        d('<', "   X ", "  X  ", " X   ", "X    ", " X   ", "  X  ", "   X ");
        d('\'', "  X  ", "  X  ", " X   ", "     ", "     ", "     ", "     ");
        d('(', "   X ", "  X  ", " X   ", " X   ", " X   ", "  X  ", "   X ");
        d(')', " X   ", "  X  ", "   X ", "   X ", "   X ", "  X  ", " X   ");
        d('$', "  X  ", " XXXX", "X X  ", " XXX ", "  X X", "XXXX ", "  X  ");
        d('%', "XX   ", "XX  X", "   X ", "  X  ", " X   ", "X  XX", "   XX");
        d('=', "     ", "     ", "XXXXX", "     ", "XXXXX", "     ", "     ");
    }

    private static BufferedImage glyph(char c, int rgb) {
        String[] rows = G.get(c);
        if (rows == null) return null;
        long key = ((long) c << 32) | (rgb & 0xFFFFFFL);
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            img = new BufferedImage(5, 7, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 7; y++)
                for (int x = 0; x < 5; x++)
                    if (rows[y].charAt(x) == 'X') img.setRGB(x, y, 0xFF000000 | rgb);
            CACHE.put(key, img);
        }
        return img;
    }

    static int width(String s, int scale) { return s.isEmpty() ? 0 : s.length() * 6 * scale - scale; }

    static void draw(Graphics2D g, String s, int x, int y, int rgb, int scale) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            BufferedImage img = glyph(Character.toUpperCase(s.charAt(i)), rgb);
            if (img != null) g.drawImage(img, cx, y, 5 * scale, 7 * scale, null);
            cx += 6 * scale;
        }
    }

    static void shadow(Graphics2D g, String s, int x, int y, int rgb, int scale) {
        draw(g, s, x + scale, y + scale, 0x000000, scale);
        draw(g, s, x, y, rgb, scale);
    }

    static void center(Graphics2D g, String s, int cx, int y, int rgb, int scale) {
        shadow(g, s, cx - width(s, scale) / 2, y, rgb, scale);
    }
}
