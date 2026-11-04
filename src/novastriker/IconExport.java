package novastriker;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Packaging helper: writes the app icon as PNG (Linux), ICO (Windows) and ICNS (macOS).
 * Usage: {@code java -cp <classes> novastriker.IconExport packaging/icons}
 */
public final class IconExport {
    private IconExport() {}

    private static byte[] png(BufferedImage img) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        ImageIO.write(img, "png", b);
        return b.toByteArray();
    }

    public static void main(String[] args) throws IOException {
        Path dir = Paths.get(args.length > 0 ? args[0] : "packaging/icons");
        Files.createDirectories(dir);
        ImageIO.write(Sprites.appIcon(512), "png", dir.resolve("icon.png").toFile());

        // ICO with PNG-compressed entries (supported since Windows Vista)
        int[] sizes = {16, 32, 48, 64, 128, 256};
        byte[][] pngs = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) pngs[i] = png(Sprites.appIcon(sizes[i]));
        ByteBuffer h = ByteBuffer.allocate(6 + 16 * sizes.length).order(ByteOrder.LITTLE_ENDIAN);
        h.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        int off = 6 + 16 * sizes.length;
        for (int i = 0; i < sizes.length; i++) {
            byte dim = (byte) (sizes[i] == 256 ? 0 : sizes[i]);
            h.put(dim).put(dim).put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32)
                    .putInt(pngs[i].length).putInt(off);
            off += pngs[i].length;
        }
        ByteArrayOutputStream ico = new ByteArrayOutputStream();
        ico.write(h.array());
        for (byte[] p : pngs) ico.write(p);
        Files.write(dir.resolve("icon.ico"), ico.toByteArray());

        // ICNS with PNG entries: ic07=128, ic08=256, ic09=512, ic10=1024
        String[] types = {"ic07", "ic08", "ic09", "ic10"};
        int[] isz = {128, 256, 512, 1024};
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        for (int i = 0; i < types.length; i++) {
            byte[] p = png(Sprites.appIcon(isz[i]));
            body.write(types[i].getBytes(StandardCharsets.US_ASCII));
            body.write(ByteBuffer.allocate(4).putInt(p.length + 8).array());
            body.write(p);
        }
        ByteArrayOutputStream icns = new ByteArrayOutputStream();
        icns.write("icns".getBytes(StandardCharsets.US_ASCII));
        icns.write(ByteBuffer.allocate(4).putInt(body.size() + 8).array());
        icns.write(body.toByteArray());
        Files.write(dir.resolve("icon.icns"), icns.toByteArray());
        System.out.println("Icons written to " + dir.toAbsolutePath());
    }
}
