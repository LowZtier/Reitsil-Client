package dev.qiyu.client;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
// The vanilla jar omits InnerClasses, so javac needs the binary name.
import net.minecraft.client.resources.ResourcePackRepository$Entry;

/** A repository's current entries, indexed without invoking vanilla ResourcePackRepository$Entry.equals/hashCode. */
public final class PackIndex extends ArrayList<ResourcePackRepository$Entry> {
    public interface Factory {
        ResourcePackRepository$Entry reitsilEntry(File file);
    }

    private final Map<File,Pack> byFile = new HashMap<>();

    private static final class Pack {
        final BasicFileAttributes source, metadata, icon;
        ResourcePackRepository$Entry entry;

        Pack(File file) throws IOException {
            source = Files.readAttributes(file.toPath(), BasicFileAttributes.class);
            metadata = source.isDirectory() ? attributes(file,"pack.mcmeta") : null;
            icon = source.isDirectory() ? attributes(file,"pack.png") : null;
        }

        private static BasicFileAttributes attributes(File folder, String name) {
            try {
                return Files.readAttributes(folder.toPath().resolve(name), BasicFileAttributes.class);
            } catch (IOException missing) {
                return null;
            }
        }

        private static boolean same(BasicFileAttributes a, BasicFileAttributes b) {
            return a == b || a != null && b != null && a.isDirectory() == b.isDirectory()
                && a.size() == b.size() && a.lastModifiedTime().equals(b.lastModifiedTime())
                && Objects.equals(a.fileKey(), b.fileKey());
        }

        boolean matches(Pack old) {
            return old != null && same(source,old.source) && same(metadata,old.metadata) && same(icon,old.icon);
        }
    }

    public static List<ResourcePackRepository$Entry> refresh(Factory factory, List<File> files, List<ResourcePackRepository$Entry> previous) {
        PackIndex next = new PackIndex();
        PackIndex old = previous instanceof PackIndex ? (PackIndex)previous : null;
        for (File file : files) {
            Pack cached = old == null ? null : old.byFile.get(file);
            Pack pack = null;
            try {
                pack = new Pack(file);
                if (pack.matches(cached)) pack = cached;
                else {
                    pack.entry = factory.reitsilEntry(file);
                    pack.entry.updateResourcePack();
                }
                next.byFile.put(file,pack);
                next.add(pack.entry);
            } catch (Exception invalid) {
                // Skip a broken or concurrently removed pack. Retry it on the next scan.
                if (pack != null && pack.entry != null) pack.entry.closeResourcePack();
            }
        }
        if (old != null) {
            for (Map.Entry<File,Pack> item : old.byFile.entrySet())
                if (next.byFile.get(item.getKey()) != item.getValue()) item.getValue().entry.closeResourcePack();
        } else {
            for (ResourcePackRepository$Entry entry : previous) entry.closeResourcePack();
        }
        return next;
    }

    // Saved selections are keyed by pack filename. Entry.equals re-reads file metadata for each pair.
    public static boolean removeSelected(List<ResourcePackRepository$Entry> available,
                                         Collection<ResourcePackRepository$Entry> selected) {
        if (selected.isEmpty()) return false;
        Set<String> names = new HashSet<>();
        for (ResourcePackRepository$Entry entry : selected) names.add(entry.getResourcePackName());
        return available.removeIf(entry -> names.contains(entry.getResourcePackName()));
    }

    // Pack icons occupy 32 GUI pixels. Keep a 4x preview, never a full-size texture per row.
    public static BufferedImage thumbnail(BufferedImage image) {
        if (image == null || image.getWidth() <= 128 && image.getHeight() <= 128) return image;
        BufferedImage preview = new BufferedImage(Math.min(128,image.getWidth()),
            Math.min(128,image.getHeight()), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preview.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(image,0,0,preview.getWidth(),preview.getHeight(),null);
        } finally {
            g.dispose();
        }
        return preview;
    }
}
