package dev.qiyu.ui;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

public final class WardrobeCheck {
    private static byte[] png(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }
    public static void run() throws IOException {
        for (int h : new int[]{32,64}) {
            if (Wardrobe.decode(png(64,h),0).getHeight()!=h) throw new AssertionError("Skin");
        }
        if (Wardrobe.decode(png(128,192),1).getHeight()!=192) throw new AssertionError("Cape strip");
        for (byte[] b : new byte[][]{png(48,32), png(64,33), new byte[0]}) {
            for (int page=0;page<2;page++) {
                try {
                    Wardrobe.decode(b,page);
                    throw new AssertionError("Invalid PNG accepted");
                } catch (IOException expected) {}
            }
        }
    }
}
