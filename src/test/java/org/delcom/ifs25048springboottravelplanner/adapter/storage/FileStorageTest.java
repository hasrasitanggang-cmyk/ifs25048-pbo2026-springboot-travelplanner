package org.delcom.ifs25048springboottravelplanner.adapter.storage;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {
    @TempDir Path dir;
    private byte[] image(String format) throws IOException {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), format, out);
        return out.toByteArray();
    }
    @Test void pngRoundTrip() throws Exception {
        var storage = new FileStorage(dir);
        String key = storage.save("cover.PNG", image("png"));
        assertTrue(key.endsWith(".png"));
        assertEquals("image/png", storage.contentType(key));
        assertTrue(storage.read(key).length > 0);
        assertTrue(storage.delete(key));
        assertFalse(storage.delete(key));
        assertThrows(DomainException.class, () -> storage.read(key));
    }
    @Test void jpegAndUniqueNames() throws Exception {
        var storage = new FileStorage(dir.toString());
        var data = image("jpeg");
        String key = storage.save("photo.jpeg", data);
        assertEquals("image/jpeg", storage.contentType(key));
        assertNotEquals(key, storage.save("photo.jpeg", data));
    }
    @Test void rejectsBadExtensionAndContent() throws Exception {
        var storage = new FileStorage(dir);
        assertThrows(ValidationException.class, () -> storage.save("file.exe", image("png")));
        assertThrows(ValidationException.class, () -> storage.save("file.png", new byte[]{1,2,3}));
        assertThrows(ValidationException.class, () -> storage.save("file.jpg", image("png")));
    }
    @Test void rejectsMissingAndOversize() {
        var storage = new FileStorage(dir);
        assertThrows(ValidationException.class, () -> storage.save(null, new byte[]{1}));
        assertThrows(ValidationException.class, () -> storage.save("x.png", null));
        assertThrows(ValidationException.class, () -> storage.save("x.png", new byte[0]));
        assertThrows(ValidationException.class, () -> storage.save("x.png", new byte[FileStorage.MAX_BYTES + 1]));
    }
    @Test void rejectsTraversal() {
        var storage = new FileStorage(dir);
        assertThrows(ValidationException.class, () -> storage.read("../secret.png"));
        assertThrows(ValidationException.class, () -> storage.delete("../secret.png"));
        assertThrows(ValidationException.class, () -> storage.contentType("C:/secret.png"));
        assertFalse(assertDoesNotThrow(() -> storage.delete(null)));
    }
}
