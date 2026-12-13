package dev.qiyu.launch;

import java.util.*;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Exact Notch names from the pinned 1.7.10 client. No game classes in the tweaker class loader. */
public final class Patches implements IClassTransformer {
    public static final String HOOKS = "dev/qiyu/client/Hooks";
    public static final String OPTIFINE_ITEM_RENDERER = "ItemRendererOF";
    private static final String PACK_INDEX = "dev/qiyu/client/PackIndex";
    public static final String HTTP = "com.mojang.authlib.HttpAuthenticationService";
    public static final List<String> TARGETS = Collections.unmodifiableList(Arrays.asList(
        "bop","bdp","boh","bje","bjb","blg","bao","blk","blt","bee","bbv","bcc","bbu","bkn","bno","bpz","bnn","bmk","bma","blm","bct","bfo","bal","bqd","bbj","bex","ahb","bny","bly","bkm","bld","brc","brf","bgf"));

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null) return null;
        if (HTTP.equals(name)) return privateRequests(bytes);
        if (!TARGETS.contains(name) && !OPTIFINE_ITEM_RENDERER.equals(name)) return bytes;
        ClassNode c = new ClassNode();
        new ClassReader(bytes).accept(c, ClassReader.SKIP_FRAMES);
        // Mojang ships v50 bytecode. Java 8 can infer frames for these classes.
        if (c.version != V1_6) throw new IllegalStateException("Expected vanilla 1.7.10: " + name);
        switch (name) {
            case "bao": minecraft(c); break;
            case "blk":
                MethodNode tick = method(c, "e", "()V");
                int keys = 0;
                for (AbstractInsnNode i : tick.instructions.toArray()) {
                    if (field(i,"bbj","af") && call(i.getNext(),"bal","d","()Z")) {
                        tick.instructions.insert(i.getNext(), hook("sprint","(Z)Z"));
                        keys++;
                    }
                }
                expect("sprint keys",keys,2);
                break;
            case "blt": camera(c); environment(c); break;
            case "ahb":
                MethodNode day=method(c,"c","(F)F");
                for(AbstractInsnNode i:day.instructions.toArray())if(call(i,"ays","g","()J"))
                    day.instructions.insert(i,sequence(new VarInsnNode(ALOAD,0),hook("dayTime","(JLahb;)J")));
                withObject(method(c,"j","(F)F"),FRETURN,0,"rain","(FLahb;)F");
                withObject(method(c,"h","(F)F"),FRETURN,0,"thunder","(FLahb;)F");
                break;
            case "brc": resourcePacks(c); break;
            case "bgf":
                MethodNode packs=method(c,"b","()V");
                int filters=0;
                for(AbstractInsnNode i:packs.instructions.toArray())
                    if(call(i,"java/util/ArrayList","removeAll","(Ljava/util/Collection;)Z")){
                        packs.instructions.set(i,new MethodInsnNode(INVOKESTATIC,PACK_INDEX,"removeSelected",
                            "(Ljava/util/List;Ljava/util/Collection;)Z",false));
                        filters++;
                    }
                expect("resource pack selection",filters,1);
                break;
            case "brf":
                MethodNode load=method(c,"a","()V");
                for(AbstractInsnNode i:load.instructions.toArray())
                    if(i.getOpcode()==PUTFIELD && field(i,"brf","e"))
                        load.instructions.insertBefore(i,new MethodInsnNode(INVOKESTATIC,PACK_INDEX,"thumbnail",
                            "(Ljava/awt/image/BufferedImage;)Ljava/awt/image/BufferedImage;",false));
                break;
            // OptiFine E7 replaces the held item draw routine instead of calling bly.
            case OPTIFINE_ITEM_RENDERER: case "bny": glint(c); break;
            case "bly":
                glint(c);
                MethodNode fire=method(c,"d","(F)V");
                guard(fire,"hideFire","()Z");
                for(AbstractInsnNode i:fire.instructions.toArray())if(call(i,"org/lwjgl/opengl/GL11","glPushMatrix","()V"))
                    fire.instructions.insert(i,hook("moveFire","()V"));
                break;
            case "bkm": case "bld":
                if(c.name.equals("bkm"))for(FieldNode f:c.fields)if(f.name.equals("b")||f.name.equals("g"))
                    f.access=(f.access&~ACC_PROTECTED)|ACC_PUBLIC;
                MethodNode draw=method(c,"a","(Lbmh;FFFFFF)V");
                for(AbstractInsnNode i:draw.instructions.toArray())if(i.getOpcode()==GETFIELD){
                    FieldInsnNode f=(FieldInsnNode)i;
                    if(!f.desc.equals("F")||!(f.owner.equals("bkm")||f.owner.equals("bld")))continue;
                    String n=f.name.equals("h")?"fxSize":f.name.equals("at")?"fxRed":f.name.equals("au")?"fxGreen":f.name.equals("av")?"fxBlue":null;
                    if(n!=null)draw.instructions.insert(i,hook(n,"(F)F"));
                }
                break;
            case "bdp":
                MethodNode pause=method(c,"b","()V");
                for(AbstractInsnNode i:pause.instructions.toArray())if(i.getOpcode()==RETURN)
                    pause.instructions.insertBefore(i,sequence(new VarInsnNode(ALOAD,0),
                        new FieldInsnNode(GETFIELD,"bdp","n","Ljava/util/List;"),
                        hook("pauseButton","(Ljava/util/List;)V")));
                guard(method(c,"a","(Lbcb;)V"),"pauseSettings","(Lbcb;)Z");
                break;
            case "bee":
                MethodNode menu=method(c,"b","()V");
                for (AbstractInsnNode i:menu.instructions.toArray()) if (i.getOpcode()==RETURN)
                    menu.instructions.insertBefore(i,sequence(new VarInsnNode(ALOAD,0),
                        new FieldInsnNode(GETFIELD,"bee","n","Ljava/util/List;"),
                        hook("menuButtons","(Ljava/util/List;)V")));
                guard(method(c,"a","(Lbcb;)V"),"login","(Lbcb;)Z");
                method(c,"a","(CI)V").instructions.insert(sequence(
                    new VarInsnNode(ILOAD,2), hook("titleKey","(I)V")));
                break;
            case "bje":
                method(c,"a","(Lyz;Lsa;)V").instructions.insert(sequence(new VarInsnNode(ALOAD,2),hook("attack","(Lsa;)V")));
                break;
            case "bjb":
                method(c,"a","(Lgt;)V").instructions.insert(sequence(new VarInsnNode(ALOAD,1),hook("damage","(Lgt;)V")));
                break;
            case "bop": glint(c);
                for(MethodNode renderer:Arrays.asList(method(c,"a","(Lblg;DDDFF)V"),method(c,"a","(Lyz;)V")))
                    renderer.instructions.insert(sequence(new VarInsnNode(ALOAD,0),
                        new FieldInsnNode(GETFIELD,"bop","f","Lbhm;"),new VarInsnNode(ALOAD,1),
                        hook("arms","(Lbhm;Lyz;)V")));
                MethodNode equipment=method(c,"a","(Lblg;F)V");
                int rotations=-1;
                for(AbstractInsnNode i:equipment.instructions.toArray()){
                    if(call(i,"blg","s","()Lbqx;"))rotations=0;
                    if(rotations>=0&&rotations<3&&call(i,"org/lwjgl/opengl/GL11","glRotatef","(FFFF)V")){
                        equipment.instructions.insertBefore(i,new VarInsnNode(ALOAD,1));
                        equipment.instructions.set(i,hook("capeRotate","(FFFFLblg;)V")); rotations++;
                    }
                }
                expect("cape swing",rotations,3);
                break;
            case "blg":
                withObject(method(c,"r","()Lbqx;"),ARETURN,0,"skin","(Lbqx;Lblg;)Lbqx;");
                withObject(method(c,"s","()Lbqx;"),ARETURN,0,"cape","(Lbqx;Lblg;)Lbqx;");
                withObject(method(c,"n","()Z"),IRETURN,0,"hasCape","(ZLblg;)Z");
                break;
            case "boh":
                withObject(method(c,"b","(Lsv;)Z"),IRETURN,1,"nametag","(ZLsv;)Z");
                tag(method(c,"b","(Lsv;DDD)V"),1);
                break;
            case "bbv":
                crosshair(method(c,"a","(FZII)V"));
                scope(method(c,"a","(FZII)V"),"overlay","hud");
                scoreboard(method(c,"a","(Lazx;IILbbu;)V"));
                guard(method(c,"a","(Lazx;IILbbu;)V"),"noScore","()Z");
                break;
            case "bal": keyBinding(c); break;
            case "bbj":
                MethodNode setting=method(c,"a","(Lbbm;I)V");
                for(AbstractInsnNode i:setting.instructions.toArray())if(call(i,"bbj","b","()V")){
                    setting.instructions.insertBefore(i,new VarInsnNode(ALOAD,1));
                    setting.instructions.set(i,hook("saveSetting","(Lbbj;Ljava/lang/Enum;)V"));
                }
                MethodNode poll=method(c,"a","(Lbal;)Z");
                for (AbstractInsnNode i:poll.instructions.toArray()) if (i.getOpcode()==IRETURN)
                    poll.instructions.insertBefore(i,sequence(new VarInsnNode(ALOAD,0),hook("polled","(ZLbal;)Z")));
                break;
            case "bex":
                matchKeys(method(c,"a","(CI)V"),3);
                matchKeys(method(c,"b","(I)Z"),1);
                break;
            case "bfo":
                MethodNode inv=method(c,"b","()V");
                inv.instructions.insert(sequence(new VarInsnNode(ALOAD,0),new InsnNode(ICONST_0),
                    new FieldInsnNode(PUTFIELD,"bfo","u","Z")));
                int effects=0;
                for (AbstractInsnNode i:inv.instructions.toArray()) if (call(i,"java/util/Collection","isEmpty","()Z")) {
                    inv.instructions.insert(i,hook("noEffects","(Z)Z"));
                    effects++;
                }
                expect("inventory effects",effects,1);
                for(AbstractInsnNode i:inv.instructions.toArray())if(i.getOpcode()==RETURN){
                    LabelNode skip=new LabelNode();
                    inv.instructions.insertBefore(i,sequence(hook("centerInventory","()Z"),new JumpInsnNode(IFEQ,skip),
                        new VarInsnNode(ALOAD,0),new VarInsnNode(ALOAD,0),new FieldInsnNode(GETFIELD,"bfo","l","I"),
                        new VarInsnNode(ALOAD,0),new FieldInsnNode(GETFIELD,"bfo","f","I"),new InsnNode(ISUB),
                        new InsnNode(ICONST_2),new InsnNode(IDIV),new FieldInsnNode(PUTFIELD,"bfo","i","I"),skip));
                }
                break;
            case "bqd":
                method(c,"a","([Ljava/awt/image/BufferedImage;Lbsa;Z)V").instructions.insert(sequence(
                    new VarInsnNode(ALOAD,0),new VarInsnNode(ALOAD,1),
                    hook("glass","(Lbqd;[Ljava/awt/image/BufferedImage;)V")));
                break;
            case "bct": chatBackground(c,method(c,"a","(IIF)V")); break;
            case "bcc":
                MethodNode chat = method(c,"a","(I)V");
                chatBackground(c,chat);
                scope(chat,"chatStart","chatEnd");
                guard(chat,"hideChat","()Z");
                break;
            case "bbu": font(c); break;
            case "bkn": particles(c); guard(method(c,"a","(Lbkm;)V"),"skipParticle","()Z"); break;
            case "bno": tag(method(c,"a","(Lsa;Ljava/lang/String;DDDI)V"),2); guard(method(c,"c","(Lsa;DDDFF)V"),"skipShadow","()Z"); break;
            case "bpz": guard(method(c,"d","()V"),"skipAnimation","()Z"); break;
            case "bnn": guard(method(c,"a","(Lsa;F)Z"),"cull","(Lsa;)Z"); break;
            case "bmk": guard(method(c,"a","(Laor;F)V"),"cullTile","(Laor;)Z"); break;
            case "blm":
                // Skip world geometry only. Do not change collision, ray tracing or item rendering.
                LabelNode render=new LabelNode();
                method(c,"b","(Laji;III)Z").instructions.insert(sequence(new VarInsnNode(ALOAD,1),
                    hook("hideGlass","(Laji;)Z"),new JumpInsnNode(IFEQ,render),
                    new InsnNode(ICONST_0),new InsnNode(IRETURN),render));
                break;
            case "bma": renderGlobal(c); break;
            default: throw new AssertionError(name);
        }
        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        c.accept(out);
        return out.toByteArray();
    }

    // Authlib 1.5.21 logs the entire join-server POST body at DEBUG, including accessToken.
    // Discard just the diagnostic calls. The HTTP request and response are untouched.
    private static byte[] privateRequests(byte[] bytes) {
        ClassNode c=new ClassNode();
        new ClassReader(bytes).accept(c,0);
        for (MethodNode m:c.methods) {
            for (AbstractInsnNode i:m.instructions.toArray()) {
                if (call(i,"org/apache/logging/log4j/Logger","debug","(Ljava/lang/String;)V"))
                    m.instructions.set(i,new InsnNode(POP2));
                else if (call(i,"org/apache/logging/log4j/Logger","debug","(Ljava/lang/String;Ljava/lang/Throwable;)V")) {
                    m.instructions.insertBefore(i,new InsnNode(POP));
                    m.instructions.set(i,new InsnNode(POP2));
                }
            }
        }
        ClassWriter out=new ClassWriter(0);
        c.accept(out);
        return out.toByteArray();
    }

    private static void matchKeys(MethodNode m,int count) {
        replace(m,"bal","i","()I","matchingKey","(Lbal;)I",count);
    }
    private static void keyBinding(ClassNode c) {
        method(c,"a","()V").instructions.insert(hook("clearKeys","()V"));
        beforeReturn(method(c,"b","()V"),RETURN,"reindex","()V");
        for (String desc:new String[]{"(I)V","(IZ)V"}) {
            MethodNode m=method(c,"a",desc);
            int lookups=0,holds=0;
            for (AbstractInsnNode i:m.instructions.toArray()) {
                if (i.getOpcode()==CHECKCAST && "bal".equals(((TypeInsnNode)i).desc)) {
                    m.instructions.insert(i,sequence(new VarInsnNode(ILOAD,0),hook("resolve","(Lbal;I)Lbal;")));
                    lookups++;
                }
                if (i.getOpcode()==PUTFIELD && field(i,"bal","h")) {
                    m.instructions.insertBefore(i,sequence(new VarInsnNode(ILOAD,0),new VarInsnNode(ALOAD,2),
                        hook("held","(ZILbal;)Z")));
                    holds++;
                }
            }
            expect("key lookup",lookups,1);
            expect("key state",holds,desc.equals("(IZ)V")?1:0);
        }
    }
    private static void chatBackground(ClassNode c,MethodNode m) {
        for (AbstractInsnNode i:m.instructions.toArray()) if (call(i,c.name,"a","(IIIII)V")) {
            m.instructions.insertBefore(i,hook("chatColor","(I)I"));
            return;
        }
        throw new IllegalStateException("Missing chat background in "+c.name);
    }
    private static void scoreboard(MethodNode m) {
        replace(m,"bbu","b","(Ljava/lang/String;III)I","scoreText","(Lbbu;Ljava/lang/String;III)I",3);
        replace(m,"bbv","a","(IIIII)V","scoreRect","(IIIII)V",3);
        // Omit the suffix both when measuring rows and when drawing the right column.
        LabelNode widthEnd=new LabelNode(),digitsEnd=new LabelNode();
        int builders=0,strings=0,prefixes=0,iterators=0;
        AbstractInsnNode draw=null,exit=null;
        for (AbstractInsnNode i:m.instructions.toArray()) {
            if (call(i,"java/util/Collection","iterator","()Ljava/util/Iterator;") && ++iterators==2)
                draw=i;
            if (draw!=null && i.getOpcode()==RETURN) {
                if (exit!=null) throw new IllegalStateException("Multiple scoreboard exits");
                exit=i;
            }
            if (call(i,"java/lang/StringBuilder","<init>","()V") && ++builders==2)
                m.instructions.insert(i,sequence(hook("scoreNumbers","()Z"),new JumpInsnNode(IFEQ,digitsEnd)));
            if (i instanceof LdcInsnNode && ": ".equals(((LdcInsnNode)i).cst)) {
                m.instructions.insertBefore(i,sequence(hook("scoreNumbers","()Z"),new JumpInsnNode(IFEQ,widthEnd)));
                prefixes++;
            }
            if (call(i,"java/lang/StringBuilder","toString","()Ljava/lang/String;"))
                m.instructions.insertBefore(i,++strings==1?widthEnd:digitsEnd);
        }
        expect("score separator",prefixes,1);
        expect("score builders",builders,2);
        expect("score rows",strings,2);
        expect("score iterators",iterators,2);
        if (exit==null) throw new IllegalStateException("Missing scoreboard exit");

        // The second loop draws the measured sidebar. Slots 7/8 hold text width and row height.
        // Preserve the early return for large objectives and unwind even if a font throws.
        LabelNode start=new LabelNode(),end=new LabelNode(),failed=new LabelNode();
        m.instructions.insertBefore(draw,sequence(new VarInsnNode(ILOAD,3),new VarInsnNode(ILOAD,2),
            new VarInsnNode(ILOAD,7),new VarInsnNode(ILOAD,8),new VarInsnNode(ALOAD,4),
            hook("scoreStart","(IIIILbbu;)V"),start));
        m.instructions.insertBefore(exit,sequence(end,hook("scoreEnd","()V")));
        m.instructions.add(sequence(failed,hook("scoreEnd","()V"),new InsnNode(ATHROW)));
        m.tryCatchBlocks.add(new TryCatchBlockNode(start,end,failed,null));
    }
    private static void resourcePacks(ClassNode c){
        // Keep the game's file filter and private Entry constructor in the repository.
        String factory=PACK_INDEX+"$Factory";
        c.interfaces.add(factory);
        MethodNode create=new MethodNode(ACC_PUBLIC|ACC_SYNTHETIC,"reitsilEntry","(Ljava/io/File;)Lbrf;",null,null);
        create.instructions.add(sequence(new TypeInsnNode(NEW,"brf"),new InsnNode(DUP),
            new VarInsnNode(ALOAD,0),new VarInsnNode(ALOAD,1),new InsnNode(ACONST_NULL),
            new MethodInsnNode(INVOKESPECIAL,"brf","<init>","(Lbrc;Ljava/io/File;Lbrd;)V",false),new InsnNode(ARETURN)));
        c.methods.add(create);
        MethodNode scan=method(c,"a","()V");
        scan.instructions.clear();
        scan.tryCatchBlocks.clear();
        if(scan.localVariables!=null)scan.localVariables.clear();
        scan.instructions.add(sequence(new VarInsnNode(ALOAD,0),new VarInsnNode(ALOAD,0),
            new VarInsnNode(ALOAD,0),new MethodInsnNode(INVOKESPECIAL,"brc","h","()Ljava/util/List;",false),
            new VarInsnNode(ALOAD,0),new FieldInsnNode(GETFIELD,"brc","h","Ljava/util/List;"),
            new MethodInsnNode(INVOKESTATIC,PACK_INDEX,"refresh",
                "(L"+factory+";Ljava/util/List;Ljava/util/List;)Ljava/util/List;",false),
            new FieldInsnNode(PUTFIELD,"brc","h","Ljava/util/List;"),new InsnNode(RETURN)));
    }
    private static void glint(ClassNode c){
        for(MethodNode m:c.methods)for(AbstractInsnNode i:m.instructions.toArray())
            if(call(i,"add","v","()Z")||call(i,"add","y","()Z")){
                m.instructions.insertBefore(i,new InsnNode(DUP));
                m.instructions.insert(i,hook("shine","(Ladd;Z)Z"));
            }
    }
    private static void environment(ClassNode c){
        MethodNode light=method(c,"i","(F)V");
        for(AbstractInsnNode i:light.instructions.toArray())if(i.getOpcode()==IASTORE)
            light.instructions.insertBefore(i,hook("light","(I)I"));
        MethodNode splashes=method(c,"l","()V");
        guard(splashes,"hideRainFx","()Z");
        for(MethodNode m:new MethodNode[]{method(c,"e","(F)V"),splashes})
            for(AbstractInsnNode i:m.instructions.toArray()){
                if(call(i,"ahu","e","()Z"))m.instructions.insert(i,hook("precipitation","(Z)Z"));
                if(call(i,"ahu","a","(III)F"))m.instructions.insert(i,hook("temperature","(F)F"));
            }
    }
    private static void particles(ClassNode c){
        MethodNode add=method(c,"a","(Lbkm;)V");
        LabelNode pass=new LabelNode();
        add.instructions.insert(sequence(new VarInsnNode(ALOAD,1),new InsnNode(DUP),new InsnNode(DUP),
            new FieldInsnNode(GETFIELD,"bkm","b","I"),new VarInsnNode(ALOAD,1),new FieldInsnNode(GETFIELD,"bkm","g","I"),
            hook("prepareParticle","(Lbkm;II)I"),new FieldInsnNode(PUTFIELD,"bkm","g","I"),
            new VarInsnNode(ALOAD,1),new FieldInsnNode(GETFIELD,"bkm","g","I"),new JumpInsnNode(IFGE,pass),new InsnNode(RETURN),pass));
        int count=0;
        for(MethodNode m:c.methods)for(AbstractInsnNode i:m.instructions.toArray())if(call(i,"bkm","a","(Lbmh;FFFFFF)V")){
            AbstractInsnNode rx=i;
            for(int j=0;j<8;j++)rx=rx.getPrevious();
            if(rx.getOpcode()!=ALOAD)throw new IllegalStateException("Particle renderer layout");
            m.instructions.insert(rx,sequence(new InsnNode(DUP),new FieldInsnNode(GETFIELD,"bkm","b","I")));
            m.instructions.set(i,hook("drawParticle","(Lbkm;ILbmh;FFFFFF)V"));
            count++;
        }
        expect("particles",count,2);
    }
    private static void withObject(MethodNode m,int opcode,int local,String name,String desc){
        for(AbstractInsnNode i:m.instructions.toArray())if(i.getOpcode()==opcode)
            m.instructions.insertBefore(i,sequence(new VarInsnNode(ALOAD,local),hook(name,desc)));
    }
    private static void tag(MethodNode m,int count){
        for(AbstractInsnNode i:m.instructions.toArray())if(field(i,"bnn","j") || field(i,"bnn","k"))
            m.instructions.insert(i,hook(field(i,"bnn","j")?"yaw":"pitch","(F)F"));
        replace(m,"bbu","b","(Ljava/lang/String;III)I","tagText","(Lbbu;Ljava/lang/String;III)I",count);
    }
    private static void crosshair(MethodNode m){
        boolean invert=false;
        for(AbstractInsnNode i:m.instructions.toArray()){
            if(i instanceof IntInsnNode && ((IntInsnNode)i).operand==775) invert=true;
            if(invert && call(i,"bbv","b","(IIIIII)V")){
                m.instructions.set(i,hook("cross","(Lbbw;IIIIII)V"));
                return;
            }
        }
        throw new IllegalStateException("crosshair");
    }
    private static void minecraft(ClassNode c) {
        replace(method(c,"g","()V"),"org/lwjgl/opengl/Display","wasResized","()Z","resized","()Z",1);
        MethodNode open=method(c,"a","(Lbdw;)V");
        for(AbstractInsnNode i:open.instructions.toArray()) if(field(i,"bao","n")&&i.getOpcode()==PUTFIELD)
            open.instructions.insertBefore(i,sequence(hook("screenChanging","(Lbdw;)Lbdw;"),new InsnNode(DUP),new VarInsnNode(ASTORE,1)));
        guard(method(c,"o","()V"),"fastFullscreen","()Z");
        matchKeys(method(c,"aa","()V"),7);
        int logs = 0;
        for (MethodNode m : c.methods) if ("<init>".equals(m.name)) {
            for (AbstractInsnNode i : m.instructions.toArray()) if (call(i,"bbs","a","()Ljava/lang/String;")) {
                m.instructions.insertBefore(i,sequence(new InsnNode(POP),new LdcInsnNode("[redacted]")));
                m.instructions.remove(i);
                logs++;
            }
        }
        expect("session log",logs,1);
        beforeReturn(method(c,"M","()Lbbs;"), ARETURN,"session","(Lbbs;)Lbbs;");
        beforeReturn(method(c,"a","(Lbjf;Ljava/lang/String;)V"),RETURN,"worldChanged","()V");
        method(c,"e","()V").instructions.insert(hook("shutdown","()V"));
        MethodNode tick = method(c,"p","()V");
        tick.instructions.insert(hook("tick","()V"));
        replace(tick,"org/lwjgl/input/Mouse","next","()Z","nextMouse","()Z",1);
        replace(tick,"org/lwjgl/input/Keyboard","next","()Z","nextKey","()Z",1);
        MethodNode loop = method(c,"ak","()V");
        int count = 0;
        for (AbstractInsnNode i : loop.instructions.toArray()) if (field(i,"bao","ac") && i.getOpcode()==PUTSTATIC) {
            loop.instructions.insertBefore(i,sequence(new InsnNode(DUP),hook("fps","(I)V")));
            count++;
        }
        expect("fps",count,1);
    }

    private static void camera(ClassNode c) {
        MethodNode frame = method(c,"b","(F)V");
        LabelNode ready = new LabelNode();
        frame.instructions.insert(sequence(hook("frame","()Z"),new JumpInsnNode(IFEQ,ready),
            new VarInsnNode(ALOAD,0),new InsnNode(ACONST_NULL),new FieldInsnNode(PUTFIELD,"blt","x","Lsa;"),ready));
        replace(frame,"bjk","c","(FF)V","turn","(Lsa;FF)V",2);
        int raw = 0, blur = 0, rotations = 0;
        for (AbstractInsnNode i : frame.instructions.toArray()) {
            if (call(i,"bbg","c","()V")) {
                frame.instructions.insert(i,hook("raw","()V"));
                raw++;
            }
            if (i instanceof LdcInsnNode && "gui".equals(((LdcInsnNode)i).cst)) {
                frame.instructions.insertBefore(i,hook("blur","()V"));
                blur++;
            }
        }
        MethodNode view = method(c,"h","(F)V");
        for (AbstractInsnNode i : view.instructions.toArray()) {
            boolean yaw = field(i,"sv","y") || field(i,"sv","A");
            if (yaw || field(i,"sv","z") || field(i,"sv","B")) {
                view.instructions.insert(i,hook(yaw ? "yaw" : "pitch","(F)F"));
                rotations++;
            }
        }
        expect("raw delta",raw,1);
        expect("blur pass",blur,1);
        expect("rotations",rotations,18);
    }

    private static void font(ClassNode c) {
        MethodNode draw = method(c,"a","(Ljava/lang/String;IIIZ)I");
        draw.instructions.insert(sequence(new VarInsnNode(ILOAD,5),hook("shadow","(Z)Z"),new VarInsnNode(ISTORE,5)));
        int offset = 0;
        for (AbstractInsnNode i : draw.instructions.toArray()) {
            if (i.getOpcode()==ICONST_1 && i.getNext().getOpcode()==IADD)
                draw.instructions.set(i,hook(offset++ == 0 ? "shadowX" : "shadowY","()I"));
        }
        expect("shadow offsets",offset,2);
        for (String desc : new String[]{"(Ljava/lang/String;Z)V","(Ljava/lang/String;)I"}) {
            MethodNode m = method(c,"a",desc);
            m.instructions.insert(sequence(new VarInsnNode(ALOAD,1),
                hook("nickname","(Ljava/lang/String;)Ljava/lang/String;"),new VarInsnNode(ASTORE,1)));
        }
    }

    private static void renderGlobal(ClassNode c) {
        LabelNode outline=new LabelNode();
        method(c,"a","(Lyz;Lazu;IF)V").instructions.insert(sequence(new VarInsnNode(ALOAD,2),
            hook("hideOutline","(Lazu;)Z"),new JumpInsnNode(IFEQ,outline),new InsnNode(RETURN),outline));
        MethodNode update = method(c,"a","(Lsv;Z)Z");
        boolean compact = c.fields.stream().anyMatch(f -> f.name.equals("t") && f.desc.equals("LCompactArrayList;"));
        if (compact) {
            // Keep E7's scheduler and its sparse queue. Limit the normal scheduler's base budget.
            int calls = 0;
            for (AbstractInsnNode i : update.instructions.toArray()) if (call(i,"Config","getUpdatesPerFrame","()I")) {
                update.instructions.insert(i,hook("chunkBudget","(I)I"));
                calls++;
            }
            expect("OptiFine chunk updates",calls,1);
        } else {
            LabelNode vanilla = new LabelNode();
            update.instructions.insert(sequence(hook("limited","()Z"),new JumpInsnNode(IFEQ,vanilla),
                new VarInsnNode(ALOAD,0),new FieldInsnNode(GETFIELD,"bma","t","Ljava/util/List;"),
                new VarInsnNode(ALOAD,1),new VarInsnNode(ILOAD,2),hook("rebuild","(Ljava/util/List;Lsv;Z)V"),
                new InsnNode(ICONST_1),new InsnNode(IRETURN),vanilla));
        }
        String queue = compact ? "CompactArrayList" : "java/util/List";
        MethodNode set = method(c,"a","(Lbjf;)V");
        LabelNode keep = new LabelNode();
        set.instructions.insert(sequence(new VarInsnNode(ALOAD,1),new JumpInsnNode(IFNONNULL,keep),
            new VarInsnNode(ALOAD,0),new FieldInsnNode(GETFIELD,"bma","t","L"+queue+";"),
            new MethodInsnNode(compact ? INVOKEVIRTUAL : INVOKEINTERFACE,queue,"clear","()V",!compact),
            new VarInsnNode(ALOAD,0),new InsnNode(ACONST_NULL),new FieldInsnNode(PUTFIELD,"bma","u","[Lblo;"),
            new VarInsnNode(ALOAD,0),new InsnNode(ACONST_NULL),new FieldInsnNode(PUTFIELD,"bma","v","[Lblo;"),keep));
    }

    private static void guard(MethodNode m,String name,String desc) {
        LabelNode pass = new LabelNode();
        InsnList head = new InsnList();
        if (!desc.startsWith("()")) head.add(new VarInsnNode(ALOAD,1));
        head.add(hook(name,desc));
        head.add(new JumpInsnNode(IFEQ,pass));
        if (m.desc.endsWith("Z")) head.add(new InsnNode(ICONST_1));
        head.add(new InsnNode(m.desc.endsWith("Z") ? IRETURN : RETURN));
        head.add(pass);
        m.instructions.insert(head);
    }
    private static void scope(MethodNode m,String start,String end) {
        m.instructions.insert(hook(start,"()V"));
        beforeReturn(m,RETURN,end,"()V");
    }
    private static void beforeReturn(MethodNode m,int opcode,String name,String desc) {
        int n = 0;
        for (AbstractInsnNode i : m.instructions.toArray()) if (i.getOpcode()==opcode) {
            m.instructions.insertBefore(i,hook(name,desc));
            n++;
        }
        if (n==0) throw new IllegalStateException(name);
    }
    private static void replace(MethodNode m,String owner,String name,String desc,String h,String hd,int count) {
        int n = 0;
        for (AbstractInsnNode i : m.instructions.toArray()) if (call(i,owner,name,desc)) {
            m.instructions.set(i,hook(h,hd));
            n++;
        }
        expect(h,n,count);
    }
    private static MethodNode method(ClassNode c,String name,String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        throw new IllegalStateException("Missing " + c.name + "." + name + desc);
    }
    private static boolean call(AbstractInsnNode i,String owner,String name,String desc) {
        if (!(i instanceof MethodInsnNode)) return false;
        MethodInsnNode m = (MethodInsnNode)i;
        return m.owner.equals(owner) && m.name.equals(name) && m.desc.equals(desc);
    }
    private static boolean field(AbstractInsnNode i,String owner,String name) {
        return i instanceof FieldInsnNode && owner.equals(((FieldInsnNode)i).owner) && name.equals(((FieldInsnNode)i).name);
    }
    private static MethodInsnNode hook(String name,String desc) {
        return new MethodInsnNode(INVOKESTATIC,HOOKS,name,desc,false);
    }
    private static InsnList sequence(AbstractInsnNode... nodes) {
        InsnList seq = new InsnList();
        for (AbstractInsnNode i : nodes) seq.add(i);
        return seq;
    }
    private static void expect(String label,int actual,int expected) {
        if (actual != expected) throw new IllegalStateException(label + " matched " + actual + " instead of " + expected);
    }
}
