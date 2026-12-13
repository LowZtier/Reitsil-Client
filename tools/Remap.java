import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

/** Offline two-way class/member remapper. No vanilla bytecode goes into the mod jar. */
public final class Remap extends Remapper {
    private final Map<String,String> classes = new HashMap<>(), members = new HashMap<>(),
        names = new HashMap<>(), parents = new HashMap<>();
    private final boolean reverse;

    private static List<String> lines(String file, String entry) throws IOException {
        List<String> data = new ArrayList<>();
        try (ZipFile zip = new ZipFile(file);
             BufferedReader in = new BufferedReader(new InputStreamReader(
                 zip.getInputStream(zip.getEntry(entry)), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null;) data.add(line);
        }
        return data;
    }

    private Remap(boolean reverse) throws IOException {
        this.reverse = reverse;
        for (String file : new String[]{"methods.csv", "fields.csv"}) {
            for (String line : lines(".deps/names.zip", file)) {
                String[] row = line.split(",", 3);
                names.put(row[0], row[1]);
            }
        }
        int from = reverse ? 2 : 1, to = 3 - from;
        for (String line : lines(".deps/mappings.zip", "joined.srg")) {
            String[] t = line.split(" ");
            if (line.startsWith("CL:")) classes.put(t[from], t[to]);
            if (line.startsWith("FD:") || line.startsWith("MD:")) {
                boolean method = line.startsWith("MD:");
                String readable = t[method ? 3 : 2];
                int cut = readable.lastIndexOf('/') + 1;
                String srg = readable.substring(cut);
                String mcp = readable.substring(0, cut) + names.getOrDefault(srg, srg);
                String target = reverse ? t[1] : mcp;
                members.put((reverse ? mcp : t[1]) + (method ? t[reverse ? 4 : 2] : ""),
                    target.substring(target.lastIndexOf('/') + 1));
            }
        }
    }

    private void index(String file) throws IOException {
        try (JarFile jar = new JarFile(file)) {
            for (JarEntry e : Collections.list(jar.entries())) if (e.getName().endsWith(".class")) {
                ClassReader cr = new ClassReader(jar.getInputStream(e));
                parents.put(cr.getClassName(), cr.getSuperName());
            }
        }
    }

    @Override public String map(String name) { return classes.getOrDefault(name, name); }
    private String member(String owner, String name, String desc) {
        for (String c = owner; c != null; c = parents.get(c)) {
            String result = members.get(c + "/" + name + desc);
            if (result != null) return result;
        }
        return name;
    }
    @Override public String mapMethodName(String owner, String name, String desc) {
        return member(owner, name, desc);
    }
    @Override public String mapFieldName(String owner, String name, String desc) {
        return member(owner, name, "");
    }

    private void write(String input, String output) throws IOException {
        try (JarFile jar = new JarFile(input);
             JarOutputStream out = new JarOutputStream(new FileOutputStream(output))) {
            for (JarEntry e : Collections.list(jar.entries())) {
                String path = e.getName();
                if (e.isDirectory() || (!reverse && !path.endsWith(".class"))) continue;
                try (InputStream in = jar.getInputStream(e)) {
                    byte[] data;
                    if (path.endsWith(".class")) {
                        ClassReader cr = new ClassReader(in);
                        ClassWriter cw = new ClassWriter(0);
                        cr.accept(new ClassRemapper(cw, this), 0);
                        path = map(cr.getClassName()) + ".class";
                        data = cw.toByteArray();
                    } else {
                        ByteArrayOutputStream buf = new ByteArrayOutputStream();
                        byte[] chunk = new byte[8192];
                        for (int n; (n = in.read(chunk)) != -1;) buf.write(chunk, 0, n);
                        data = buf.toByteArray();
                    }
                    JarEntry dest = new JarEntry(path);
                    dest.setTime(0);
                    out.putNextEntry(dest);
                    out.write(data);
                    out.closeEntry();
                }
            }
        }
    }
    public static void main(String[] args) throws IOException {
        Remap tool = new Remap(args.length == 3);
        // Both jars reference inherited members through subclasses, while SRG
        // may list the member only on the declaring superclass.
        if (tool.reverse) tool.index(args[2]);
        tool.index(args[0]);
        tool.write(args[0], args[1]);
    }
}
