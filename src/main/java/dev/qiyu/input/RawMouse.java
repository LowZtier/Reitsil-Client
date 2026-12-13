package dev.qiyu.input;

import java.io.*;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MouseHelper;

public final class RawMouse {
    private static final boolean SUPPORTED=System.getProperty("os.name","").startsWith("Windows")
        && "amd64".equalsIgnoreCase(System.getProperty("os.arch",""));
    private static boolean loaded,active,failed;
    private static final int[] axes=new int[2];
    private static native boolean attach();
    private static native void detach();
    private static native boolean poll(int[] result);

    private static native boolean setBorderless(boolean enter);
    private static boolean fullscreen;
    private static void load(Minecraft mc) throws IOException {
        if (!loaded) {
            Path dir=Files.createDirectories(mc.mcDataDir.toPath().resolve("qiyu"));
            byte[] bytes;
            try (InputStream in=RawMouse.class.getResourceAsStream("/assets/qiyu/raw-x64.dll")) {
                if (in==null) throw new FileNotFoundException();
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                byte[] block=new byte[8192];
                for (int n;(n=in.read(block))!=-1;) data.write(block,0,n);
                bytes=data.toByteArray();
            }
            Path dll=dir.resolve("raw-x64-"+java.util.UUID.nameUUIDFromBytes(bytes)+".dll");
            if (!Files.exists(dll)) Files.write(dll,bytes,StandardOpenOption.CREATE_NEW);
            if (Files.size(dll)!=bytes.length || !java.util.Arrays.equals(bytes,Files.readAllBytes(dll)))
                throw new IOException("Raw input library mismatch");
            System.load(dll.toAbsolutePath().toString());
            loaded=true;
        }
    }
    public static boolean fullscreen(Minecraft mc,boolean enabled) {
        if (!SUPPORTED || (!enabled && !fullscreen)) return false;
        try {
            load(mc);
            if (setBorderless(!fullscreen)) {
                fullscreen=!fullscreen;
                return true;
            }
        } catch (LinkageError | IOException | SecurityException ignored) {}
        // Do not start an exclusive switch over a still-active borderless window.
        return fullscreen;
    }
    public static boolean fallback() { return !SUPPORTED || failed; }
    public static void update(Minecraft mc,boolean requested) {
        if (!requested) { disable(); return; }
        if (active || fallback()) return;
        try {
            load(mc);
            active=attach();
            failed=!active;
        } catch (LinkageError | IOException | SecurityException ex) { failed=true; }
    }
    public static void read(MouseHelper helper) {
        if (!active) return;
        if (poll(axes)) { helper.deltaX=axes[0]; helper.deltaY=axes[1]; }
        else { failed=true; disable(); }
    }
    public static void disable() {
        if (active) { detach(); active=false; }
    }
}
