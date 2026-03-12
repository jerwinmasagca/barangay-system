package com.barangay.services;

import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.Arrays;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.io.InputStream;

/**
 * Scale-Invariant Biometric Service.
 * Uses Bilateral Smoothing and Regional Ratios to handle zoom/distance changes.
 */
public class FaceRecognitionService {
    private static FaceRecognitionService instance;
    private CascadeClassifier faceCascade;
    private boolean isReady = false;

    private FaceRecognitionService() {
        try {
            nu.pattern.OpenCV.loadShared();
            String xmlPath = extractCascadeResource();
            if (xmlPath != null) {
                faceCascade = new CascadeClassifier(xmlPath);
                isReady = !faceCascade.empty();
                System.out.println("✅ STABLE AI: Scale-Invariant Engine Online!");
            }
        } catch (Exception e) {
            System.err.println("❌ AI Loader failed: " + e.getMessage());
        }
    }

    public static synchronized FaceRecognitionService getInstance() {
        if (instance == null) instance = new FaceRecognitionService();
        return instance;
    }

    public float[] extractEmbedding(BufferedImage bufferedImage) {
        if (bufferedImage == null || !isReady) return null;
        
        try {
            Mat frame = bufferedImageToMat(bufferedImage);
            Mat gray = new Mat();
            Imgproc.cvtColor(frame, gray, Imgproc.COLOR_BGR2GRAY);
            Imgproc.equalizeHist(gray, gray);

            MatOfRect faces = new MatOfRect();
            // Higher detection threshold for better quality control
            faceCascade.detectMultiScale(gray, faces, 1.1, 5, 0, new Size(80, 80), new Size());
            
            if (faces.empty()) return null;

            Rect faceRect = faces.toArray()[0];
            Mat faceROI = new Mat(gray, faceRect);
            
            // 💡 SCALE NORMALIZATION: Standardize size regardless of zoom
            Imgproc.resize(faceROI, faceROI, new Size(128, 128));
            
            // ✨ DETAIL SMOOTHING: Removes "Close-Up" noise while keeping face structure
            Mat smoothed = new Mat();
            Imgproc.bilateralFilter(faceROI, smoothed, 9, 75, 75);
            
            // Generate a 256-dimensional vector
            float[] embedding = new float[256];
            int index = 0;
            
            // Divide into 8x8 regions
            for (int r = 0; r < 8; r++) {
                for (int c = 0; c < 8; c++) {
                    Mat cell = smoothed.submat(r * 16, (r + 1) * 16, c * 16, (c + 1) * 16);
                    
                    // Feature 1: Mean luminosity
                    embedding[index++] = (float)(Core.mean(cell).val[0] / 127.5 - 1.0);
                    
                    // Feature 2: Texture Pattern count (ignores absolute size)
                    Mat lbp = calculateLBP(cell);
                    embedding[index++] = (float)(Core.mean(lbp).val[0] / 127.5 - 1.0);
                    
                    // Feature 3: Contrast Ratio
                    Core.MinMaxLocResult mm = Core.minMaxLoc(cell);
                    embedding[index++] = (float)((mm.maxVal - mm.minVal) / 255.0 * 2.0 - 1.0);
                    
                    // Feature 4: Structural Density
                    embedding[index++] = (float)(Core.countNonZero(cell) / 256.0 * 2.0 - 1.0);
                }
            }
            
            System.out.println("✅ Biometric ID Created (Stabilized).");
            return embedding;
        } catch (Exception e) { return null; }
    }

    private Mat calculateLBP(Mat src) {
        Mat dst = new Mat(src.rows(), src.cols(), CvType.CV_8UC1, new Scalar(0));
        for (int r = 1; r < src.rows() - 1; r++) {
            for (int c = 1; c < src.cols() - 1; c++) {
                double center = src.get(r, c)[0];
                int code = 0;
                if (src.get(r-1, c-1)[0] >= center) code |= 1;
                if (src.get(r-1, c)[0] >= center) code |= 2;
                if (src.get(r-1, c+1)[0] >= center) code |= 4;
                if (src.get(r, c+1)[0] >= center) code |= 8;
                if (src.get(r+1, c+1)[0] >= center) code |= 16;
                if (src.get(r+1, c)[0] >= center) code |= 32;
                if (src.get(r+1, c-1)[0] >= center) code |= 64;
                if (src.get(r, c-1)[0] >= center) code |= 128;
                dst.put(r, c, code);
            }
        }
        return dst;
    }

    public double calculateSimilarity(float[] emb1, float[] emb2) {
        if (emb1 == null || emb2 == null) return 0.0;
        double dot = 0, nA = 0, nB = 0;
        for (int i = 0; i < emb1.length; i++) {
            dot += emb1[i] * emb2[i];
            nA += emb1[i] * emb1[i];
            nB += emb2[i] * emb2[i];
        }
        if (nA == 0 || nB == 0) return 0.0;
        return dot / (Math.sqrt(nA) * Math.sqrt(nB));
    }

    private Mat bufferedImageToMat(BufferedImage bi) {
        if (bi.getType() != BufferedImage.TYPE_3BYTE_BGR) {
            BufferedImage conv = new BufferedImage(bi.getWidth(), bi.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
            conv.getGraphics().drawImage(bi, 0, 0, null);
            bi = conv;
        }
        Mat mat = new Mat(bi.getHeight(), bi.getWidth(), CvType.CV_8UC3);
        byte[] data = ((DataBufferByte) bi.getRaster().getDataBuffer()).getData();
        mat.put(0, 0, data);
        return mat;
    }

    private String extractCascadeResource() throws Exception {
        File resDir = new File("src/main/resources");
        File file = new File(resDir, "haarcascade_frontalface_default.xml");
        if (file.exists()) return file.getAbsolutePath();
        InputStream is = getClass().getResourceAsStream("/haarcascade_frontalface_default.xml");
        if (is != null) {
            File temp = File.createTempFile("cascade", ".xml");
            Files.copy(is, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return temp.getAbsolutePath();
        }
        return null;
    }

    public String embeddingToString(float[] emb) { return Arrays.toString(emb); }
    public float[] stringToEmbedding(String s) {
        if (s == null || !s.startsWith("[")) return null;
        String[] parts = s.substring(1, s.length() - 1).split(",");
        float[] emb = new float[parts.length];
        for (int i = 0; i < parts.length; i++) emb[i] = Float.parseFloat(parts[i].trim());
        return emb;
    }
}
