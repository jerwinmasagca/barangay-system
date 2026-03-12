package com.barangay.utils;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

public class QRCodeReader {

    public static String readQRCode(File qrCodeFile) throws IOException, NotFoundException {
        BufferedImage bufferedImage = ImageIO.read(qrCodeFile);
        return readQRCode(bufferedImage);
    }

    public static String readQRCode(BufferedImage bufferedImage) throws NotFoundException {
        // High-contrast preprocessing for better screen scanning
        LuminanceSource source = new BufferedImageLuminanceSource(bufferedImage);
        
        // Use GlobalHistogramBinarizer which is often better for screens with varying brightness
        BinaryBitmap bitmap = new BinaryBitmap(new com.google.zxing.common.GlobalHistogramBinarizer(source));

        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        // Look for multiple formats just in case, though we expect QR
        hints.put(DecodeHintType.POSSIBLE_FORMATS, java.util.EnumSet.of(BarcodeFormat.QR_CODE));

        try {
            Result result = new MultiFormatReader().decode(bitmap, hints);
            return result.getText();
        } catch (NotFoundException e) {
            // Fallback: try HybridBinarizer if Global fails (better for complex backgrounds)
            BinaryBitmap hybridBitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result result = new MultiFormatReader().decode(hybridBitmap, hints);
            return result.getText();
        }
    }
}
