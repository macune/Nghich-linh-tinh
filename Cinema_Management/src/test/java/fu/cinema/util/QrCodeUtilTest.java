package fu.cinema.util;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class QrCodeUtilTest {

    @Test
    void generateLockedPlaceholderShouldFollowExpectedFormat() {
        String code = QrCodeUtil.generateLockedPlaceholder(10L, 20L, 30L);

        assertTrue(code.startsWith("LOCK-B10-S20-SEAT30-"));
        assertEquals("LOCK-B10-S20-SEAT30-".length() + 8, code.length());
    }

    @Test
    void generateOfficialQrCodeShouldBeUniqueAndWellFormatted() {
        String code1 = QrCodeUtil.generateOfficialQrCode(1L, 2L, 3L);
        String code2 = QrCodeUtil.generateOfficialQrCode(1L, 2L, 3L);

        assertTrue(code1.matches("^CF-TKT-B1-S2-G3-[0-9A-F]{24}$"));
        assertNotEquals(code1, code2);
    }

    @Test
    void generateQrCodeBase64ShouldReturnNullForBlankAndValidPngDataUriForText() {
        assertNull(QrCodeUtil.generateQrCodeBase64(null, 150, 150));
        assertNull(QrCodeUtil.generateQrCodeBase64("   ", 150, 150));

        String dataUri = QrCodeUtil.generateQrCodeBase64("CF-TKT-B1-S2-G3-TEST", 150, 150);
        assertNotNull(dataUri);
        assertTrue(dataUri.startsWith("data:image/png;base64,"));

        byte[] pngBytes = Base64.getDecoder().decode(dataUri.substring("data:image/png;base64,".length()));
        assertTrue(pngBytes.length > 100);
        // PNG magic header: 0x89 'P' 'N' 'G'
        assertEquals((byte) 0x89, pngBytes[0]);
        assertEquals((byte) 'P', pngBytes[1]);
        assertEquals((byte) 'N', pngBytes[2]);
        assertEquals((byte) 'G', pngBytes[3]);
    }
}
