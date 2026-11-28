package org.delcom.ifs25048springboottravelplanner.adapter.storage;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class FileStorageCoverageTest {
    @TempDir Path dir;
    private static final String KEY="00000000-0000-0000-0000-000000000001.png";
    private byte[] image(String format) throws IOException { var o=new ByteArrayOutputStream(); assertTrue(ImageIO.write(new BufferedImage(10,10,BufferedImage.TYPE_INT_RGB),format,o)); return o.toByteArray(); }
    @Test void storageFailuresAndInvalidKeys() throws Exception {
        var s=new FileStorage(dir); assertFalse(s.delete("  ")); assertThrows(ValidationException.class,()->s.read(null));
        Files.write(dir.resolve(KEY),new byte[FileStorage.MAX_BYTES+1]);
        assertEquals("Stored image exceeds size limit.",assertThrows(ValidationException.class,()->s.read(KEY)).getMessage());
        Files.delete(dir.resolve(KEY)); Files.createDirectory(dir.resolve(KEY)); Files.writeString(dir.resolve(KEY).resolve("child"),"x");
        assertEquals("Unable to delete image.",assertThrows(DomainException.class,()->s.delete(KEY)).getMessage());
        Path blocked=Files.writeString(dir.resolve("blocked"),"x"); byte[] png=image("png");
        assertEquals("Unable to save image.",assertThrows(DomainException.class,()->new FileStorage(blocked).save("x.png",png)).getMessage());
    }
    @Test void rejectsJpegDisguisedAsPng() throws Exception {
        byte[] jpeg=image("jpeg"); assertThrows(ValidationException.class,()->new FileStorage(dir).save("x.png",jpeg));
    }
    @Test void rejectsUnavailableImageStream() throws Exception {
        try(var io=mockStatic(ImageIO.class)) {
            io.when(()->ImageIO.createImageInputStream(any())).thenReturn(null);
            assertEquals("Invalid image.",assertThrows(ValidationException.class,()->new FileStorage(dir).save("x.png",new byte[]{1})).getMessage());
        }
    }
    private void withReader(String format,int w,int h,BufferedImage decoded,boolean writeOk,boolean oversized,String expected) throws Exception {
        var stream=mock(ImageInputStream.class); var reader=mock(ImageReader.class);
        when(reader.getFormatName()).thenReturn(format); when(reader.getWidth(0)).thenReturn(w); when(reader.getHeight(0)).thenReturn(h); when(reader.read(0)).thenReturn(decoded);
        try(var io=mockStatic(ImageIO.class)) {
            io.when(()->ImageIO.createImageInputStream(any())).thenReturn(stream);
            io.when(()->ImageIO.getImageReaders(stream)).thenReturn(List.of(reader).iterator());
            io.when(()->ImageIO.write(any(RenderedImage.class),anyString(),any(OutputStream.class))).thenAnswer(inv->{if(oversized) ((OutputStream)inv.getArgument(2)).write(new byte[FileStorage.MAX_BYTES+1]); return writeOk;});
            var s=new FileStorage(dir); String name=format.equals("png")?"x.png":"x.jpg";
            if(expected==null) assertNotNull(s.save(name,new byte[]{1}));
            else assertEquals(expected,assertThrows(ValidationException.class,()->s.save(name,new byte[]{1})).getMessage());
        }
        verify(reader).dispose();
    }
    @Test void checksAllDimensionLimits() throws Exception {
        for(int[] wh:new int[][]{{0,10},{10,0},{8193,10},{10,8193},{5000,4000}}) withReader("png",wh[0],wh[1],null,true,false,"Image dimensions are too large.");
    }
    @Test void handlesReaderAliasesAndWriterFailures() throws Exception {
        var img=new BufferedImage(10,10,BufferedImage.TYPE_INT_RGB);
        withReader("jpg",10,10,img,true,false,null);
        withReader("gif",10,10,img,true,false,"Image content does not match the file extension.");
        withReader("png",10,10,null,true,false,"Invalid image content.");
        withReader("png",10,10,img,false,false,"Unsupported image.");
        withReader("png",10,10,img,true,true,"Processed image exceeds 2 MB. Please resize it.");
    }
    @Test void wrapsDecoderException() throws Exception {
        var cause=new IOException("decoder unavailable");
        try(var io=mockStatic(ImageIO.class)) {
            io.when(()->ImageIO.createImageInputStream(any())).thenThrow(cause);
            assertSame(cause,assertThrows(ValidationException.class,()->new FileStorage(dir).save("x.png",new byte[]{1})).getCause());
        }
    }
}
