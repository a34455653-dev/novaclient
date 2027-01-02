package nova;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;

/** Resizing and checking pictures. No Minecraft code in here. */
final class Pictures {
    /** No wider than the given size. */
    static BufferedImage shrink(BufferedImage image, int width) {
        int w = Math.min(width, image.getWidth());
        int h = Math.max(1, image.getHeight() * w / image.getWidth());
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    static byte[] jpeg(File file, int width) throws IOException {
        BufferedImage image = ImageIO.read(file);
        if (image == null) throw new IOException("not a picture");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(shrink(image, width), "jpg", out);
        return out.toByteArray();
    }

    /** A JPEG of sensible size, judged from its header before it is decoded. */
    static boolean isSmallJpeg(byte[] data) {
        if (data == null || data.length < 4 || (data[0] & 255) != 0xFF || (data[1] & 255) != 0xD8) return false;
        try {
            ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data));
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) return false;
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                return reader.getWidth(0) <= 2048 && reader.getHeight(0) <= 2048;
            } finally {
                reader.dispose();
                in.close();
            }
        } catch (IOException e) {
            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
