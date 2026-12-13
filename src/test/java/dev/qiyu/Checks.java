package dev.qiyu;

import dev.qiyu.auth.Accounts;
import dev.qiyu.client.Option;
import dev.qiyu.client.Hotkeys;
import dev.qiyu.input.Clicks;
import dev.qiyu.launch.Patches;
import dev.qiyu.render.Names;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.jar.*;
import java.nio.file.Files;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;


public final class Checks {
    private static final Map<String,ClassNode> classes=new HashMap<>();
    private static void check(boolean valid,String what) {
        if (!valid) throw new AssertionError(what);
    }
    private static void index(JarFile jar,boolean client) throws IOException {
        for (JarEntry e:Collections.list(jar.entries())) {
            if (!e.getName().endsWith(".class")) continue;
            try (InputStream in=jar.getInputStream(e)) {
                ClassNode c=new ClassNode();
                new ClassReader(in).accept(c,client?ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES:ClassReader.SKIP_CODE);
                if (client) check(c.version==Opcodes.V1_8 && c.name.startsWith("dev/qiyu/"),e.getName());
                classes.put(c.name,c);
            }
        }
    }
    private static boolean resolves(String owner,String name,String desc,boolean field) {
        ClassNode c=classes.get(owner);
        if (c==null) return false;
        if (field) {
            for (FieldNode f:c.fields) if (f.name.equals(name)&&f.desc.equals(desc)) return true;
        } else {
            for (MethodNode m:c.methods) if (m.name.equals(name)&&m.desc.equals(desc)) return true;
        }
        for (String it:c.interfaces) if (resolves(it,name,desc,field)) return true;
        return !name.equals("<init>") && resolves(c.superName,name,desc,field);
    }
    private static void ref(String owner,String name,String desc,boolean field) {
        if (owner.startsWith("net/minecraft/launchwrapper/")) return;
        check(!owner.startsWith("net/minecraft/") && !desc.contains("Lnet/minecraft/client/"),owner+"."+name+desc);
        if (!owner.startsWith("[") && (owner.indexOf('/')<0 || owner.startsWith("dev/qiyu/ui/") || owner.equals(Patches.HOOKS))) {
            check(resolves(owner,name,desc,field),"Unresolved "+owner+"."+name+desc);
        }
    }
    private static void verify(ClassNode c,boolean vanilla) {
        if (!vanilla) for (FieldNode f:c.fields)
            check(!resolves(c.superName,f.name,f.desc,true),"Field hides inherited member "+c.name+"."+f.name);
        for (MethodNode m:c.methods) {
            for (AbstractInsnNode i:m.instructions) {
                if (i instanceof FieldInsnNode) {
                    FieldInsnNode f=(FieldInsnNode)i;
                    if (!vanilla) ref(f.owner,f.name,f.desc,true);
                }
                if (i instanceof MethodInsnNode) {
                    MethodInsnNode call=(MethodInsnNode)i;
                    if (!vanilla||call.owner.equals(Patches.HOOKS)) ref(call.owner,call.name,call.desc,false);
                }
            }
        }
    }
    // Exercise the patched production KeyBinding, including vanilla's queued presses.
    private static void bindingTest(ClassLoader loader) throws Exception {
        Class<?> type=Class.forName("bal",true,loader);
        Class<?> inputs=Class.forName("dev.qiyu.input.Bindings",true,loader);
        Object key=type.getConstructor(String.class,int.class,String.class).newInstance("key.use",-99,"test");
        Object keys=java.lang.reflect.Array.newInstance(type,1);
        java.lang.reflect.Array.set(keys,0,key);
        java.lang.reflect.Method assign=inputs.getMethod("assign",keys.getClass(),type,boolean.class,int.class);
        java.lang.reflect.Method state=type.getMethod("a",int.class,boolean.class);
        java.lang.reflect.Method tick=type.getMethod("a",int.class);
        java.lang.reflect.Method clear=type.getMethod("a");
        java.lang.reflect.Method down=type.getMethod("d");
        java.lang.reflect.Method pressed=type.getMethod("f");
        check(!(Boolean)assign.invoke(null,keys,key,true,-99),"Primary duplicate");
        check((Boolean)assign.invoke(null,keys,key,true,58),"Assign Caps Lock");
        for (int first:new int[]{58,-99}) {
            int second=first==58?-99:58;
            state.invoke(null,first,true);
            tick.invoke(null,first);
            check((Boolean)down.invoke(key) && (Boolean)pressed.invoke(key) && !(Boolean)pressed.invoke(key),"Single press "+first);
            state.invoke(null,second,true);
            state.invoke(null,first,false);
            check((Boolean)down.invoke(key),"Other button still held");
            state.invoke(null,second,false);
            check(!(Boolean)down.invoke(key),"Release both");
        }
        state.invoke(null,58,true);
        tick.invoke(null,58);
        clear.invoke(null);
        state.invoke(null,-99,false);
        check(!(Boolean)down.invoke(key) && !(Boolean)pressed.invoke(key),"Reset on focus loss");
        java.lang.reflect.Method restore=inputs.getMethod("restoreHeld",type,java.util.function.IntPredicate.class);
        for (int mask=0;mask<4;mask++) {
            clear.invoke(null);
            boolean main=(mask&1)!=0,alt=(mask&2)!=0;
            java.util.function.IntPredicate physical=code -> code==-99 ? main : code==58 && alt;
            restore.invoke(null,key,physical);
            check((Boolean)down.invoke(key)==(main || alt),"Restore only held input "+mask);
            check(!(Boolean)pressed.invoke(key),"Resume must not enqueue a press");
            state.invoke(null,-99,false);
            check((Boolean)down.invoke(key)==alt,"Alternate remains held on resume");
            state.invoke(null,58,false);
            check(!(Boolean)down.invoke(key),"No sticky input after resume");
        }
        check((Boolean)assign.invoke(null,keys,key,true,0),"Remove alternate");
        state.invoke(null,58,true);
        tick.invoke(null,58);
        check(!(Boolean)down.invoke(key) && !(Boolean)pressed.invoke(key),"Alternate removed");
    }
    private static void writePack(File zip,File meta,File icon) throws IOException {
        try (java.util.zip.ZipOutputStream out=new java.util.zip.ZipOutputStream(new FileOutputStream(zip))) {
            for (File file:new File[]{meta,icon}) {
                out.putNextEntry(new java.util.zip.ZipEntry(file.getName()));
                Files.copy(file.toPath(),out);
                out.closeEntry();
            }
        }
    }
    private static void packTest(ClassLoader loader) throws Exception {
        File root=Files.createTempDirectory("reitsil-packs").toFile();
        File folder=new File(root,"Test"), meta=new File(folder,"pack.mcmeta"), icon=new File(folder,"pack.png");
        File zip=new File(root,"Test.zip"), broken=new File(root,"Broken.zip");
        try {
            Class<?> repo=loader.loadClass("brc"), serializer=loader.loadClass("brw");
            Object codec=serializer.newInstance();
            serializer.getMethod("a",loader.loadClass("brv"),Class.class)
                .invoke(codec,loader.loadClass("bsh").newInstance(),loader.loadClass("bsg"));
            Files.createDirectory(folder.toPath());
            String json="{\"pack\":{\"pack_format\":1,\"description\":\"Test\"}}";
            Files.write(meta.toPath(),json.getBytes("UTF-8"));
            ImageIO.write(new BufferedImage(512,512,BufferedImage.TYPE_INT_ARGB),"png",icon);
            Object packs=repo.getConstructors()[0].newInstance(root,root,null,codec,loader.loadClass("bbj").newInstance());
            java.lang.reflect.Method rescan=repo.getMethod("a"), all=repo.getMethod("b");
            List<?> entries=(List<?>)all.invoke(packs);
            check(entries.size()==1,"Discover folder at startup");
            Object first=entries.get(0);
            java.lang.reflect.Field preview=first.getClass().getDeclaredField("e");
            preview.setAccessible(true);
            check(((BufferedImage)preview.get(first)).getWidth()==128 && ImageIO.read(icon).getWidth()==512,"Thumbnail");
            writePack(zip,meta,icon);
            Files.write(broken.toPath(),new byte[]{0});
            rescan.invoke(packs);
            entries=(List<?>)all.invoke(packs);
            check(entries.size()==2,"New zip and invalid archive");
            check(entries.get(0)==first || entries.get(1)==first,"Reuse existing folder");
            Object archive=entries.get(0)==first?entries.get(1):entries.get(0);
            Files.write(meta.toPath(),json.replace("Test","Changed").getBytes("UTF-8"));
            rescan.invoke(packs);
            entries=(List<?>)all.invoke(packs);
            check(entries.size()==2 && entries.get(0)!=first && entries.get(1)!=first,"Rescan folder metadata");
            check(entries.get(0)==archive || entries.get(1)==archive,"Reuse existing archive");
            List<?> available=new ArrayList<>(entries);
            check((Boolean)loader.loadClass("dev.qiyu.client.PackIndex")
                    .getMethod("removeSelected",List.class,Collection.class)
                    .invoke(null,available,Collections.singletonList(first)) &&
                    available.size()==1 && available.get(0)==archive,"Exclude selected packs by name after refresh");
            Files.delete(meta.toPath());
            rescan.invoke(packs);
            entries=(List<?>)all.invoke(packs);
            check(entries.size()==1 && entries.get(0)==archive,"Remove incomplete folder");
            Files.write(meta.toPath(),json.getBytes("UTF-8"));
            ImageIO.write(new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB),"png",icon);
            writePack(zip,meta,icon);
            Files.delete(meta.toPath());
            rescan.invoke(packs);
            entries=(List<?>)all.invoke(packs);
            check(entries.size()==1 && entries.get(0)!=archive &&
                ((BufferedImage)preview.get(entries.get(0))).getWidth()==32,"Reload replaced archive");
            Files.delete(zip.toPath());
            rescan.invoke(packs);
            check(((List<?>)all.invoke(packs)).isEmpty(),"Remove deleted archive");
        } finally {
            for (File f:new File[]{meta,icon,folder,zip,broken,root}) Files.deleteIfExists(f.toPath());
        }
    }
    private static void bytecode(String game,String prod) throws Exception {
        try (JarFile vanilla=new JarFile(game); JarFile client=new JarFile(prod)) {
            index(vanilla,false); index(client,true);
            for (ClassNode c:classes.values()) if (c.name.startsWith("dev/qiyu/")) verify(c,false);
            Patches patches=new Patches();
            Map<String,byte[]> transformed=new HashMap<>();
            try (InputStream in=Checks.class.getResourceAsStream("/"+Patches.HTTP.replace('.','/')+".class")) {
                ClassWriter original=new ClassWriter(0);
                new ClassReader(in).accept(original,0);
                byte[] safe=patches.transform(Patches.HTTP,Patches.HTTP,original.toByteArray());
                transformed.put(Patches.HTTP,safe);
                ClassNode http=new ClassNode();
                new ClassReader(safe).accept(http,0);
                for (MethodNode m:http.methods) for (AbstractInsnNode i:m.instructions)
                    if (i instanceof MethodInsnNode)
                        check(!((MethodInsnNode)i).name.equals("debug"),"Authlib HTTP body logging");
            }
            for (String n:Patches.TARGETS) {
                try (InputStream in=vanilla.getInputStream(vanilla.getJarEntry(n+".class"))) {
                    byte[] raw=new byte[(int)vanilla.getJarEntry(n+".class").getSize()];
                    new DataInputStream(in).readFully(raw);
                    ClassNode c=new ClassNode();
                    transformed.put(n,patches.transform(n,n,raw));
                    new ClassReader(transformed.get(n)).accept(c,0);
                    verify(c,true);
                }
            }
            String optifine=System.getenv("OPTIFINE_JAR");
            if (optifine!=null && !optifine.isEmpty()) {
                String name=Patches.OPTIFINE_ITEM_RENDERER;
                try (JarFile opt=new JarFile(optifine)) {
                    JarEntry entry=opt.getJarEntry(name+".class");
                    check(entry!=null,"Missing OptiFine held-item renderer");
                    byte[] raw=new byte[(int)entry.getSize()];
                    try (DataInputStream in=new DataInputStream(opt.getInputStream(entry))) {
                        in.readFully(raw);
                    }
                    ClassNode renderer=new ClassNode();
                    new ClassReader(patches.transform(name,name,raw)).accept(renderer,0);
                    verify(renderer,true);
                    int hooks=0;
                    for (MethodNode m:renderer.methods) if (m.name.equals("a") && m.desc.equals("(Lsv;Ladd;I)V"))
                        for (AbstractInsnNode i:m.instructions) if (i instanceof MethodInsnNode) {
                            MethodInsnNode call=(MethodInsnNode)i;
                            if (call.owner.equals(Patches.HOOKS) && call.name.equals("shine")) hooks++;
                        }
                    check(hooks==1,"OptiFine held-item glint hook");
                }
            }
            // Resolve the actual Notch jar in isolation from the dev jar and ask the Java 8 VM
            // to verify bytecode, including exception handlers, without running game initializers.
            List<URL> urls=new ArrayList<>();
            urls.add(new File(prod).toURI().toURL());
            urls.add(new File(game).toURI().toURL());
            for (String item:System.getProperty("java.class.path").split(File.pathSeparator)) {
                File f=new File(item);
                if (f.isFile() && !f.getName().equals("vanilla-dev.jar")) urls.add(f.toURI().toURL());
            }
            try (URLClassLoader loader=new URLClassLoader(urls.toArray(new URL[0]),null) {
                @Override protected Class<?> findClass(String name) throws ClassNotFoundException {
                    byte[] bytes=transformed.get(name);
                    if (bytes==null && name.indexOf('.')<0) {
                        JarEntry entry=vanilla.getJarEntry(name+".class");
                        if (entry!=null) try (DataInputStream in=new DataInputStream(vanilla.getInputStream(entry))) {
                            bytes=new byte[(int)entry.getSize()];
                            in.readFully(bytes);
                        } catch (IOException e) { throw new ClassNotFoundException(name,e); }
                    }
                    return bytes==null ? super.findClass(name) : defineClass(name,bytes,0,bytes.length);
                }
            }) {
                Class.forName(Patches.HTTP,false,loader).getDeclaredMethods();
                bindingTest(loader);
                packTest(loader);
                for (String n:classes.keySet()) if (n.startsWith("dev/qiyu/")||transformed.containsKey(n)) {
                    Class<?> real=Class.forName(n.replace('/','.'),false,loader);
                    real.getDeclaredMethods();
                    real.getDeclaredFields();
                    real.getDeclaredConstructors();
                }
            }
        }
    }
    public static void main(String[] args) throws Exception {
        bytecode(args[0],args[1]);
        Clicks clicks=new Clicks();
        clicks.event(0,true,100,200);
        clicks.event(0,false,101,210);
        clicks.event(1,true,200,350);
        check(clicks.count(0,1000000199)==1 && clicks.count(0,1000000200)==0,"CPS expiry");
        check(clicks.count(1,1000000200)==1,"Independent buttons");
        for (int i=0;i<1100;i++) clicks.event(0,true,300+i,400+i);
        check(clicks.count(0,1600)==1024,"Ring buffer");
        clicks.event(0,true,1,1601);
        check(clicks.count(0,1602)==1,"Clock reset");
        String sample="abc abcx abc";
        Names.target("abc");
        check(Names.replace(sample).equals("*** ***x ***"),"Nick masking");
        Names.alias("Q");
        String shortName=Names.replace(sample);
        check(shortName.equals("Q Qx Q") && Names.replace(sample)==shortName,"No padding and cached");
        Names.alias("longer");
        check(Names.replace("abc!").equals("longer!"),"Alias cache invalidation");
        Names.target(null);
        check(Names.replace(sample)==sample,"Disabled masking");
        File dir=new File(args[2]);
        Option.load(dir);
        Option.DX.set(-88); Option.BLUR.set(123);
        Option.SX.set(580); Option.SY.set(-20); Option.SS.set(300);
        Option.POTION_STYLE.set(2); Option.SCORE_STYLE.set(2);
        Option.HIDE_GLASS.set(1); Option.GLASS.set(0);
        check(Option.save(),"Write settings");
        Option.SX.reset(); Option.SY.set(75); Option.SS.reset();
        Option.POTION_STYLE.reset(); Option.SCORE_STYLE.reset();
        Option.HIDE_GLASS.reset(); Option.GLASS.reset();
        Option.DX.set(0); Option.BLUR.set(0); Option.load(dir);
        check(Option.DX.v==-4 && Option.BLUR.v==90,"Clamp and reload");
        check(Option.SX.v==580 && Option.SY.v==-1 && Option.SS.v==250,"Scoreboard position and scale");
        check(Option.POTION_STYLE.v==2 && Option.SCORE_STYLE.v==1,"HUD display modes");
        check(Option.HIDE_GLASS.on() && !Option.GLASS.on(),"Independent glass settings");
        check(Accounts.offline("Alex").getUsername().equals("Alex"),"Offline session");
        check(Accounts.manual("Alex","00000000-0000-0000-0000-000000000001","example").getUsername().equals("Alex"),"Manual session");
        try {
            Accounts.manual("Alex","00000000000000000000000000000001","a\nb");
            throw new AssertionError("Invalid token");
        } catch (IllegalArgumentException expected) {}
        File fresh=java.nio.file.Files.createTempDirectory(dir.toPath(),"profile").toFile();
        Option.load(fresh);
        Option.select(1);
        check(Option.POT_COUNT.on() && !Option.SOUP.on(),"PotPvP preset");
        Option.CPS_SIDE.set(2);
        Option.select(2);
        check(Option.SOUP.on() && !Option.POT_COUNT.on() && Option.CPS_SIDE.v==0,"Soup preset");
        Hotkeys.reload();
        check(!Hotkeys.bind(Option.HIDE_GLASS,42) && !Hotkeys.bind(Option.GLASS,42),"Glass panel only");
        check(Hotkeys.bind(Option.CPS,-97) && !Hotkeys.bind(Option.FPS,-97),"Mouse shortcut conflict");
        check(!Hotkeys.bind(Option.FPS,54),"RSHIFT reserved");
        Option.select(1);
        Option.load(fresh);
        Hotkeys.reload();
        check(Option.profile==1 && Option.CPS_SIDE.v==2 && Hotkeys.get(Option.CPS)==-97,"Reopen profile");
        dev.qiyu.ui.WardrobeCheck.run();
        System.out.println("Verified "+Patches.TARGETS.size()+" patched vanilla classes, production references, dual bindings, CPS, masking, settings, profiles, hotkeys, PNGs and sessions.");
    }
}
