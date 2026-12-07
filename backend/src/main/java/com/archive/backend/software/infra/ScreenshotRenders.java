package com.archive.backend.software.infra;

import com.archive.backend.software.domain.ScreenshotFormat;
import com.archive.backend.software.infra.screen.NativeScreens;
import com.archive.backend.software.infra.screen.Raster;
import com.luciad.imageio.webp.CompressionType;
import com.luciad.imageio.webp.WebPWriteParam;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * The drawings of native screenshots (docs/features/screenshots.md#native-screenshots): a cache in a folder of its own,
 * each drawing a lossless WebP under the code of its format and the id of its screenshot, served by Caddy as it is. A
 * drawing is made once, from the screenshot, and kept while the version of the renderers that drew it stays; any other
 * version drops them all, so a better drawing replaces them.
 */
public class ScreenshotRenders {

    /** The version of {@link NativeScreens}: raised with every change of how a screenshot is drawn. */
    public static final int VERSION = 1;

    private static final String VERSION_FILE = "VERSION";

    private final Path folder;
    private final int version;

    public ScreenshotRenders(Path folder, int version) {
        this.folder = folder;
        this.version = version;
    }

    /** Drops every drawing of another version of the renderers and marks the folder with this one. */
    public void clearOutdated() {
        try {
            Files.createDirectories(folder);
            Path marker = folder.resolve(VERSION_FILE);
            String current = String.valueOf(version);
            if (Files.isRegularFile(marker)
                    && Files.readString(marker, StandardCharsets.US_ASCII)
                            .strip()
                            .equals(current)) {
                return;
            }
            try (Stream<Path> drawings = Files.list(folder)) {
                for (Path format : drawings.filter(Files::isDirectory).toList()) {
                    delete(format);
                }
            }
            Files.writeString(marker, current, StandardCharsets.US_ASCII);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not clear the drawings of native screenshots in " + folder, e);
        }
    }

    /** Where the drawing of the screenshot is kept. */
    public Path of(String format, UUID screenshotId) {
        return folder.resolve(format).resolve(screenshotId + ".webp");
    }

    /**
     * The drawing of the screenshot whose bytes are the dump, drawn now when it is not there yet. Written aside and moved
     * in, so a drawing is either whole or absent, also when two requests draw it at once.
     */
    public Path drawing(ScreenshotFormat format, UUID screenshotId, byte[] dump) {
        Path drawing = of(format.code(), screenshotId);
        if (Files.isRegularFile(drawing)) {
            return drawing;
        }
        try {
            Files.createDirectories(drawing.getParent());
            Path part = Files.createTempFile(drawing.getParent(), screenshotId.toString(), ".part");
            try {
                write(NativeScreens.render(format, dump), part);
                Files.move(part, drawing, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(part);
            }
            return drawing;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not draw native screenshot " + screenshotId, e);
        }
    }

    private static void write(Raster raster, Path file) throws IOException {
        BufferedImage image = new BufferedImage(raster.width(), raster.height(), BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < raster.height(); y++) {
            for (int x = 0; x < raster.width(); x++) {
                image.setRGB(x, y, raster.rgb(x, y));
            }
        }
        ImageWriter writer = ImageIO.getImageWritersByMIMEType("image/webp").next();
        WebPWriteParam param = new WebPWriteParam(Locale.ROOT);
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionType(CompressionType.Lossless);
        try (ImageOutputStream out = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
    }

    private static void delete(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(file);
            }
        }
    }
}
