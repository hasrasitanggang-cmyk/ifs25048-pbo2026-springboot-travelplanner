package org.delcom.ifs25048springboottravelplanner.adapter.storage;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Stores opaque filenames, not public URLs. Authorization belongs to the caller. */
public final class FileStorage {
    public static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000L;
    private static final Pattern KEY = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(png|jpg)");
    private final Path root;

    public FileStorage(String directory) { this(Path.of(directory)); }
    public FileStorage(Path directory) { root = Objects.requireNonNull(directory).toAbsolutePath().normalize(); }

    public String save(String originalFilename, byte[] bytes) throws DomainException {
        if (originalFilename == null || bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES)
            throw new ValidationException("Select a JPEG or PNG image up to 2 MB.");
        String name = originalFilename.toLowerCase(Locale.ROOT);
        String format = name.endsWith(".png") ? "png" : (name.endsWith(".jpg") || name.endsWith(".jpeg")) ? "jpg" : "";
        if (format.isEmpty()) throw new ValidationException("Only JPEG and PNG images are accepted.");
        byte[] clean = decodeAndEncode(bytes, format);
        String key = UUID.randomUUID() + "." + format;
        Path output = resolve(key);
        try {
            Files.createDirectories(root);
            Files.write(output, clean, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return key;
        } catch (IOException ex) { throw new DomainException("Unable to save image.", ex); }
    }

    public byte[] read(String key) throws DomainException {
        Path file = resolve(key);
        try (var stream = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            byte[] data = stream.readNBytes(MAX_BYTES + 1);
            if (data.length > MAX_BYTES) throw new ValidationException("Stored image exceeds size limit.");
            return data;
        } catch (IOException ex) { throw new DomainException("Unable to read image.", ex); }
    }

    public boolean delete(String key) throws DomainException {
        if (key == null || key.isBlank()) return false;
        try { return Files.deleteIfExists(resolve(key)); }
        catch (IOException ex) { throw new DomainException("Unable to delete image.", ex); }
    }

    public String contentType(String key) throws ValidationException {
        resolve(key);
        return key.endsWith(".png") ? "image/png" : "image/jpeg";
    }

    private Path resolve(String key) throws ValidationException {
        if (key == null || !KEY.matcher(key).matches()) throw new ValidationException("Invalid image key.");
        return root.resolve(key);
    }

    private byte[] decodeAndEncode(byte[] bytes, String format) throws ValidationException {
        try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (stream == null) throw new ValidationException("Invalid image.");
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new ValidationException("Invalid image content.");
            ImageReader reader = readers.next();
            try {
                String actual = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!(format.equals("png") && actual.equals("png")) && !(format.equals("jpg") && (actual.equals("jpeg") || actual.equals("jpg"))))
                    throw new ValidationException("Image content does not match the file extension.");
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w <= 0 || h <= 0 || w > 8192 || h > 8192 || (long) w * h > MAX_PIXELS)
                    throw new ValidationException("Image dimensions are too large.");
                BufferedImage image = reader.read(0);
                if (image == null) throw new ValidationException("Invalid image content.");
                if (format.equals("jpg")) {
                    BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                    var g = rgb.createGraphics();
                    try { g.drawImage(image, 0, 0, null); } finally { g.dispose(); }
                    image = rgb;
                }
                var out = new ByteArrayOutputStream();
                if (!ImageIO.write(image, format, out)) throw new ValidationException("Unsupported image.");
                if (out.size() > MAX_BYTES) throw new ValidationException("Processed image exceeds 2 MB. Please resize it.");
                return out.toByteArray();
            } finally { reader.dispose(); }
        } catch (IOException | RuntimeException ex) { throw new ValidationException("Invalid image content.", ex); }
    }
}
