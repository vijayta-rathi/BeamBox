package beambox.util;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Draws the BeamBox logo with Java 2D, so the logo is part of the code
 * and no picture file has to be shipped with the program.
 * Running main() saves the logo as a PNG (used to make the .ico for the installer).
 */
public class AppIcon {

    /** Returns the logo as a square image of the given size in pixels. */
    public static BufferedImage create(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        try (java.io.InputStream stream = AppIcon.class.getResourceAsStream("/beambox-logo.png")) {
            if (stream == null) throw new IllegalStateException("BeamBox logo missing");
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(ImageIO.read(stream), 0, 0, size, size, null);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Cannot load BeamBox logo", ex);
        }

        g.dispose();
        return image;
    }

    public static void main(String[] args) throws Exception {
        String path = (args.length > 0) ? args[0] : "beambox-logo.png";
        ImageIO.write(create(256), "png", new File(path));
        System.out.println("Logo saved to " + path);
    }
}
