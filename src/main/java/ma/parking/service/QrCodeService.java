package ma.parking.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/** Génération d'images QR Code (réservations, tickets). */
public final class QrCodeService {

    private static final int DEFAULT_SIZE = 320;

    private QrCodeService() {
    }

    public static byte[] png(String content) throws WriterException, java.io.IOException {
        return png(content, DEFAULT_SIZE);
    }

    public static byte[] png(String content, int size) throws WriterException, java.io.IOException {
        QRCodeWriter writer = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints);

        // Rendu PNG sans dépendance externe (matrice → BufferedImage → ImageIO)
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
                matrix.getWidth(), matrix.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "PNG", out);
        return out.toByteArray();
    }

    /** Contenu encodé dans le QR : code + identifiant de réservation. */
    public static String contenuReservation(String codeQr) {
        return "PARKING:" + codeQr;
    }
}
