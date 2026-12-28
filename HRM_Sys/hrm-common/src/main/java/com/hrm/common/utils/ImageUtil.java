package com.hrm.common.utils;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

/**
 * 图片压缩工具：头像等要存成 base64 data URL 的图片先按最大边缩放再编码，
 * 避免原图几百 KB 直接入库，进而在登录/列表接口里把响应体撑到几百 KB。
 */
public final class ImageUtil {

    private ImageUtil() {
    }

    public static String compressToDataUrl(byte[] bytes, String contentType, int maxSide, float quality) {
        String fallback = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(bytes);
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
            if (src == null) return fallback;
            int w = src.getWidth();
            int h = src.getHeight();
            double scale = Math.min(1.0, (double) maxSide / Math.max(w, h));
            int nw = Math.max(1, (int) Math.round(w * scale));
            int nh = Math.max(1, (int) Math.round(h * scale));
            boolean alpha = src.getColorModel().hasAlpha() && hasTransparency(src);
            BufferedImage dst = new BufferedImage(nw, nh, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
            Graphics2D g = dst.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (!alpha) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, nw, nh);
            }
            g.drawImage(src, 0, 0, nw, nh, null);
            g.dispose();

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            if (alpha) {
                ImageIO.write(dst, "png", bos);
                String out = "data:image/png;base64," + Base64.getEncoder().encodeToString(bos.toByteArray());
                return out.length() < fallback.length() ? out : fallback;
            }
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(bos)) {
                writer.setOutput(ios);
                writer.write(null, new IIOImage(dst, null, null), param);
            } finally {
                writer.dispose();
            }
            String out = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bos.toByteArray());
            return out.length() < fallback.length() ? out : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static boolean hasTransparency(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                int argb = img.getRGB(x, y);
                if (((argb >>> 24) & 0xFF) < 250) return true;
            }
        }
        return false;
    }
}