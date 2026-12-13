package dev.qiyu.client;

import java.util.List;
import net.minecraft.client.particle.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import org.lwjgl.input.*;
import org.lwjgl.opengl.Display;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition$MovingObjectType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import java.awt.image.BufferedImage;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayer$EnumChatVisibility;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Session;
import dev.qiyu.auth.Accounts;
import dev.qiyu.input.*;
import dev.qiyu.render.*;
import dev.qiyu.ui.*;
import static dev.qiyu.client.Option.*;

public final class Hooks {
    public static final Clicks clicks=new Clicks();
    public static int fps;
    private static Option scope=MENU;
    private static boolean started,chatHidden;
    private static EntityPlayer$EnumChatVisibility savedChat;
    private static Minecraft game() { return Minecraft.getMinecraft(); }
    public static Session session(Session base) { return Accounts.current==null ? base : Accounts.current; }

    private static void init() {
        if (!started) {
            Option.load(game().mcDataDir); Hotkeys.reload(); Theme.load();
            Bindings.refresh(game().gameSettings.keyBindings);
            started=true;
        }
    }
    private static final int LOGIN=741710;
    public static void pauseButton(List<GuiButton> buttons){
        GuiButton back=null;
        for(GuiButton b:buttons)if(b.id==4){back=b;break;}
        // The empty vanilla row is two button pitches below Back to Game.
        if(back!=null)buttons.add(new GuiButton(LOGIN+1,back.xPosition,back.yPosition+48,
            back.getButtonWidth(),20,"Client Settings"));
    }
    public static boolean pauseSettings(GuiButton b){
        if(b.id!=LOGIN+1)return false;
        game().displayGuiScreen(new Panel(game().currentScreen));
        return true;
    }
    public static void menuButtons(List<GuiButton> buttons) {
        buttons.add(new GuiButton(LOGIN,6,6,90,20,"Access Token"));
    }
    public static boolean login(GuiButton button) {
        Minecraft mc=game();
        if (button.id!=LOGIN || mc.theWorld!=null) return false;
        mc.displayGuiScreen(new AccountScreen(mc.currentScreen));
        return true;
    }
    public static boolean fastFullscreen() {
        Minecraft mc=game();
        return !mc.isFullScreen() && RawMouse.fullscreen(mc,true);
    }

    public static KeyBinding resolve(KeyBinding main,int code) { return Bindings.resolve(main,code); }
    public static boolean held(boolean pressed,int code,KeyBinding key) { return Bindings.held(pressed,code,key); }
    public static void clearKeys() { Bindings.clear(); }
    public static void reindex() { if (started) Bindings.refresh(game().gameSettings.keyBindings); }
    public static boolean polled(boolean pressed,KeyBinding key) { return Bindings.polled(pressed,key); }
    public static int matchingKey(KeyBinding key) { return Bindings.matchingKey(key); }

    public static int chatColor(int color) { return CHAT_KEY.on() && CLEAR_CHAT.on() ? 0 : color; }
    public static boolean noEffects(boolean empty) { return empty || !EFFECTS.on(); }
    public static void scoreStart(int sw,int sh,int width,int rows,FontRenderer font) {
        Hud.SCORE.begin(sw,sh,width,rows,font.FONT_HEIGHT);
    }
    public static void scoreEnd() { State.end(); }
    public static void scoreRect(int left,int top,int right,int bottom,int color) {
        if (SCORE_STYLE.v==0) Gui.drawRect(left,top,right,bottom,color);
    }
    public static boolean scoreNumbers() { return SCORE_NUMBERS.on(); }
    private static boolean drawingScore;
    public static int scoreText(FontRenderer font,String text,int x,int y,int color) {
        drawingScore=true;
        try { return font.drawString(text,x,y,SCORE_STYLE.v==0?color:color|0xff000000,SCORE_SHADOW.on()); }
        finally { drawingScore=false; }
    }

    public static boolean hideGlass(Block block) {
        return HIDE_GLASS.on() && (block==Blocks.glass || block==Blocks.glass_pane);
    }
    public static boolean hideOutline(MovingObjectPosition hit) {
        return HIDE_GLASS.on() && hit!=null && hit.typeOfHit==MovingObjectPosition$MovingObjectType.BLOCK
            && hideGlass(game().theWorld.getBlock(hit.blockX,hit.blockY,hit.blockZ));
    }

    public static void glass(TextureAtlasSprite sprite,BufferedImage[] images) {
        String name=sprite.getIconName();
        if (name.startsWith("minecraft:")) name=name.substring(10);
        if (!"glass".equals(name) && !defaultGlassTile(name)) return;
        init();
        if (!GLASS.on()) return;
        // Preserve borders and pane edges, including OptiFine's default connected glass.
        for (int i=0;i<images.length;i++) {
            BufferedImage src=images[i];
            if (src==null) continue;
            int w=src.getWidth(),h=src.getHeight(),edge=Math.max(1,w/16);
            if (w!=h || 2*edge>=w) continue;
            BufferedImage clean=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
            for (int y=0;y<h;y++) for (int x=0;x<w;x++)
                if (x<edge || x>=w-edge || y<edge || y>=h-edge)
                    clean.setRGB(x,y,src.getRGB(x,y));
            images[i]=clean;
        }
    }
    private static boolean defaultGlassTile(String name) {
        String dir="mcpatcher/ctm/default/";
        if (!name.startsWith(dir)) return false;
        try {
            int n=Integer.parseInt(name.substring(dir.length()));
            return n>=0 && n<=58 && n%16<12;
        } catch (NumberFormatException ex) { return false; }
    }
    public static GuiScreen screenChanging(GuiScreen screen){
        if(screen instanceof GuiMainMenu){init();return new Home();}
        // Vanilla clears input on GUI entry. Check the physical keys only on return to play.
        if(screen==null && SPRINT.on() && SPRINT_INV.on()){
            Minecraft mc=game();
            if((mc.currentScreen instanceof GuiInventory || mc.currentScreen instanceof GuiContainerCreative)
                    && mc.theWorld!=null && mc.thePlayer!=null && mc.thePlayer.isEntityAlive() && Display.isActive())
                Bindings.restoreHeld(mc.gameSettings.keyBindForward,Hooks::held);
        }
        return screen;
    }
    public static void arms(net.minecraft.client.model.ModelBiped model,EntityPlayer player){
        Wardrobe.model(model,player==game().thePlayer);
    }
    public static void capeRotate(float angle,float x,float y,float z,AbstractClientPlayer player){
        org.lwjgl.opengl.GL11.glRotatef(player==game().thePlayer?Wardrobe.angle(angle,x):angle,x,y,z);
    }
    public static ResourceLocation skin(ResourceLocation base,AbstractClientPlayer player){
        return player==game().thePlayer?Wardrobe.texture(base,false):base;
    }
    public static ResourceLocation cape(ResourceLocation base,AbstractClientPlayer player){
        return player==game().thePlayer?Wardrobe.texture(base,true):base;
    }
    public static boolean hasCape(boolean base,AbstractClientPlayer player){return base || cape(null,player)!=null;}
    public static void cross(Gui g,int x,int y,int u,int v,int w,int h){
        if(!CROSS.on())g.drawTexturedModalRect(x,y,u,v,w,h);
        else Reticle.draw(x+7,y+7,CROSS_SIZE.v);
    }
    public static boolean noScore(){return !SHOW_SCORE.on() || game().currentScreen instanceof HudEditor;}
    public static boolean nametag(boolean base,EntityLivingBase e){
        if(!NAMES.on() || !(e instanceof EntityPlayer))return base;
        if(e==game().thePlayer)return SELF.on() && game().gameSettings.thirdPersonView!=0 && !game().gameSettings.hideGUI;
        return base && OTHERS.on();
    }
    public static int tagText(FontRenderer f,String s,int x,int y,int color){
        return f.drawString(s,x,y,color,NAMES.on() && NAME_SHADOW.on());
    }
    private static Entity pending;
    private static long sent,lastHit;
    public static int combo,reach;
    public static void attack(Entity e){
        Minecraft mc=game();
        if(!(e instanceof EntityLivingBase) || mc.thePlayer==null)return;
        sent=System.nanoTime(); pending=e;
        if(mc.objectMouseOver!=null && mc.objectMouseOver.hitVec!=null)
            reach=(int)Math.round(mc.thePlayer.getPosition(1f).distanceTo(mc.objectMouseOver.hitVec)*100);
    }
    public static void damage(S19PacketEntityStatus packet){
        Minecraft mc=game();
        if(packet.func_149160_c()!=2 || mc.theWorld==null)return;
        Entity e=packet.func_149161_a(mc.theWorld);
        if(e==null)return;
        if(e==mc.thePlayer){combo=0;pending=null;}
        else if(e==pending && System.nanoTime()-sent<800000000L){
            pending=null;combo++;lastHit=System.nanoTime();
        }
    }
    private static void expire(){
        long now=System.nanoTime();
        if(now-lastHit>3000000000L)combo=0;
        if(now-sent>3000000000L){pending=null;reach=0;}
    }
    private static GameSettings pendingSettings;
    private static long writeAfter,nextResize;
    private static boolean needsResize;
    public static boolean resized(){
        needsResize|=Display.wasResized();
        if(!needsResize)return false;
        long now=System.nanoTime();
        if(now-nextResize<0 && nextResize!=0)return false;
        needsResize=false;
        nextResize=now+80000000L;
        return true;
    }
    public static void saveSetting(GameSettings settings,Enum<?> option){
        String key=option.name();
        if("GUI_SCALE".equals(key)||"FULLSCREEN_MODE".equals(key)){
            pendingSettings=settings;
            writeAfter=System.nanoTime()+250000000L;
        }else{
            pendingSettings=null;
            settings.saveOptions();
        }
    }
    private static void flushSettings(){
        GameSettings settings=pendingSettings;
        pendingSettings=null;
        if(settings!=null)settings.saveOptions();
    }
    public static void tick() {
        init();expire();Performance.particles=0;
        if(pendingSettings!=null&&(game().currentScreen==null||System.nanoTime()-writeAfter>=0))flushSettings();
    }
    public static void worldChanged() {
        Minecraft mc=game();
        Camera.stop(mc);
        clicks.clear(); pending=null;combo=reach=0;
        resetChat();
        Blur.reset();
        if (mc.theWorld!=null) return;
        if (mc.renderGlobal!=null) {
            mc.renderGlobal.setWorldAndLoadRenderers(null);
            mc.renderGlobal.tileEntities.clear();
        }
        if (mc.effectRenderer!=null) mc.effectRenderer.clearEffects(null);
        mc.pointedEntity=null;
        mc.objectMouseOver=null;
        RenderManager rm=RenderManager.instance;
        rm.worldObj=null;
        rm.livingPlayer=null;
        rm.field_147941_i=null;
        TileEntityRendererDispatcher tr=TileEntityRendererDispatcher.instance;
        tr.worldObj=null;
        tr.field_147551_g=null;
    }
    public static void shutdown() {
        flushSettings();
        RawMouse.disable();
        if (Display.isCreated()) Blur.reset();
        Accounts.current=null;
    }
    public static void fps(int value) { fps=value; }
    public static boolean nextMouse() {
        if (!Mouse.next()) return false;
        if(game().currentScreen==null && Mouse.getEventButton()>=0)Hotkeys.press(Mouse.getEventButton()-100,Mouse.getEventButtonState());
        clicks.event(Mouse.getEventButton(),Mouse.getEventButtonState(),Mouse.getEventNanoseconds(),System.nanoTime());
        return true;
    }
    public static boolean nextKey() {
        Minecraft mc=game();
        while (Keyboard.next()) {
            if (mc.currentScreen!=null || Keyboard.isRepeatEvent()) return true;
            int k=Keyboard.getEventKey();
            boolean down=Keyboard.getEventKeyState();
            if (k==Keyboard.KEY_RSHIFT && down) {
                Camera.stop(mc);
                mc.displayGuiScreen(new Panel(null));
                return false;
            }
            Hotkeys.press(k,down);
            return true;
        }
        return false;
    }
    static void control(Option o,boolean down){
        Minecraft mc=game();
        if(o==LOOK)Camera.key(mc,down);
        if(o==CHAT_KEY && CHAT_KEY.on() && down){
            if(!CHAT.on())chatHidden=!chatHidden;
            else if(savedChat==null && mc.gameSettings.chatVisibility!=EntityPlayer$EnumChatVisibility.HIDDEN){
                savedChat=mc.gameSettings.chatVisibility;
                mc.gameSettings.chatVisibility=EntityPlayer$EnumChatVisibility.HIDDEN;
            }else{
                mc.gameSettings.chatVisibility=savedChat==null?EntityPlayer$EnumChatVisibility.FULL:savedChat;
                savedChat=null;
            }
        }
    }
    public static void titleKey(int key) {
        Minecraft mc=game();
        if (key==Keyboard.KEY_RSHIFT && mc.currentScreen instanceof GuiMainMenu) mc.displayGuiScreen(new Panel(mc.currentScreen));
    }
    public static boolean centerInventory(){return CENTER_INV.on();}
    private static boolean held(int key){
        return key>0 && key<256?Keyboard.isKeyDown(key):key>=-100 && key<0 && key+100<Mouse.getButtonCount() && Mouse.isButtonDown(key+100);
    }
    public static boolean sprint(boolean key) { return key || SPRINT.on(); }
    public static boolean frame() {
        init();
        Minecraft mc=game();
        boolean world=mc.theWorld!=null;
        scope=world?WORLD:MENU;
        Performance.remaining=PERF.on()?CHUNKS.v:0;
        boolean play=world && mc.currentScreen==null && mc.inGameHasFocus && Display.isActive();
        if (!play || mc.gameSettings.thirdPersonView!=1 || (LOOK.v==1 && !Hotkeys.held(LOOK))) Camera.stop(mc);
        RawMouse.update(mc,play && RAW.on());
        if (!world || !BLUR.on()) Blur.reset();
        Names.target(NICK.on() ? mc.getSession().getUsername() : null);
        Names.alias(NICK_MODE.on()?null:extra.getProperty("alias","You"));
        return !world;
    }
    public static void turn(Entity entity,float x,float y) { Camera.turn(entity,x,y); }
    public static float yaw(float value) { return Camera.active?Camera.yaw:value; }
    public static float pitch(float value) { return Camera.active?Camera.pitch:value; }
    public static void raw() { RawMouse.read(game().mouseHelper); }
    public static void blur() {
        Minecraft mc=game();
        if (BLUR.on() && mc.theWorld!=null) Blur.apply(mc.displayWidth,mc.displayHeight,BLUR.v/100f);
        scope=MENU;
    }
    public static void overlay() { scope=HUD; Hud.SCORE.beginFrame(); }
    public static void hud() {
        Minecraft mc=game();
        if (!mc.gameSettings.hideGUI && !(mc.currentScreen instanceof HudEditor)) Hud.draw(mc);
        scope=MENU;
    }
    public static void chatStart() { scope=TEXT; }
    public static void chatEnd() { scope=HUD; }
    public static void resetChat() {
        chatHidden=false;
        if (savedChat!=null) game().gameSettings.chatVisibility=savedChat;
        savedChat=null;
    }
    public static boolean hideChat() { return chatHidden && !CHAT.on(); }
    public static boolean shadow(boolean requested) { return requested && (drawingScore || !SHADOW_CONFIG.on() || scope.v!=1); }
    public static int shadowX() { return SHADOW_CONFIG.on() && scope.v==2 ? DX.v : 1; }
    public static int shadowY() { return SHADOW_CONFIG.on() && scope.v==2 ? DY.v : 1; }
    public static String nickname(String text) {
        return (scope==WORLD?NICK_WORLD:scope==TEXT?NICK_CHAT:NICK_HUD).on()?Names.replace(text):text;
    }

    public static boolean cull(Entity e) {
        Entity eye=game().renderViewEntity;
        return PERF.on() && ENTITY.on() && eye!=null && e!=null && !(e instanceof EntityPlayer)
            && e.getDistanceSqToEntity(eye)>ENTITY.v*ENTITY.v;
    }
    public static boolean cullTile(TileEntity t) {
        Entity eye=game().renderViewEntity;
        return PERF.on() && TILE.on() && eye!=null && t!=null && eye.getDistanceSq(t.xCoord+0.5,t.yCoord+0.5,t.zCoord+0.5)>TILE.v*TILE.v;
    }
    public static int light(int color){return BRIGHT.on()?0xffffffff:color;}
    public static long dayTime(long original,net.minecraft.world.World w){
        if(!TIME.on()||!w.isRemote)return original;
        return CLOCK.v==4?(HOUR.v+18)%24*1000L:CLOCK.v*6000L;
    }
    private static boolean weather(){return WEATHER.on()&&SKY.on();}
    public static float rain(float orig,net.minecraft.world.World w){
        return !w.isRemote||!weather()?orig:SKY.v==1?0:STORM.v*.01f;
    }
    public static float thunder(float orig,net.minecraft.world.World w){
        return !w.isRemote||!weather()?orig:SKY.v==4?STORM.v*.01f:0;
    }
    public static boolean precipitation(boolean orig){return weather()?SKY.v>1:orig;}
    public static float temperature(float orig){return weather()?(SKY.v==3?0:1):orig;}
    public static boolean hideRainFx(){return WEATHER.on()&&!SHOW_RAIN_FX.on();}
    public static boolean shine(net.minecraft.item.ItemStack stack,boolean orig){
        return orig&&(!GLINT.on()||(stack.getItem() instanceof net.minecraft.item.ItemPotion?POT_SHINE:ITEM_SHINE).on());
    }
    public static boolean hideFire(){return FIRE.on()&&(!SHOW_FIRE.on()||FLAME.v==0);}
    public static void moveFire(){if(FIRE.on())org.lwjgl.opengl.GL11.glTranslatef(0,(FLAME.v-100)*.005f,0);}

    public static final Option[][] STYLES={
        {CRIT_ON,CRIT_COLOR,CRIT_SIZE,CRIT_COUNT,CRIT_LIFE},
        {MAGIC_ON,MAGIC_COLOR,MAGIC_SIZE,MAGIC_COUNT,MAGIC_LIFE},
        {SPELL_ON,SPELL_COLOR,SPELL_SIZE,SPELL_COUNT,SPELL_LIFE},
        {PORTAL_ON,PORTAL_COLOR,PORTAL_SIZE,PORTAL_COUNT,PORTAL_LIFE},
        {BLOCK_ON,BLOCK_COLOR,BLOCK_SIZE,BLOCK_COUNT,BLOCK_LIFE}
    };
    private static Option[] style(EntityFX p,int texture){
        if(!CUSTOM_FX.on())return null;
        if(p instanceof EntityCritFX)return STYLES[texture==1?1:0];
        if(p instanceof EntitySpellParticleFX)return STYLES[2];
        if(p instanceof EntityPortalFX)return STYLES[3];
        if(p instanceof EntityDiggingFX)return STYLES[4];
        return null;
    }
    public static int prepareParticle(EntityFX p,int texture,int life){
        Option[] s=style(p,texture);
        return s==null?life:!s[0].on()?-1:Math.max(1,Math.round(life*(s[4].v*.01f)));
    }
    private static float fxScale=1;
    private static int tint=-1;
    public static int fxTint(int v){
        switch(v){
            case 1:return dev.qiyu.ui.Theme.accent()&0xffffff;
            case 2:return 0xffffff;
            case 3:return 0xff7895;
            case 4:return 0x70e8ff;
            case 5:return 0x80ff9a;
            default:return -1;
        }
    }
    public static void drawParticle(EntityFX p,int texture,net.minecraft.client.renderer.Tessellator t,float a,float b,float c,float d,float e,float f){
        Option[] s=style(p,texture);
        if(s==null){p.renderParticle(t,a,b,c,d,e,f);return;}
        if(!s[0].on())return;
        double x=EntityFX.interpPosX,y=EntityFX.interpPosY;
        try{
            fxScale=s[2].v*.01f;
            tint=fxTint(s[1].v);
            for(int n=0;n<s[3].v;n++){
                EntityFX.interpPosX=x+(n==1?.12:n==2?-.12:0);
                EntityFX.interpPosY=y+(n==3?.14:n==0?0:-.06);
                p.renderParticle(t,a,b,c,d,e,f);
            }
        }finally{EntityFX.interpPosX=x;EntityFX.interpPosY=y;fxScale=1;tint=-1;}
    }
    public static float fxSize(float value){return fxScale*value;}
    public static float fxRed(float value){return tint<0?value:(tint>>16&255)/255f;}
    public static float fxGreen(float value){return tint<0?value:(tint>>8&255)/255f;}
    public static float fxBlue(float value){return tint<0?value:(tint&255)/255f;}
    public static boolean skipParticle() { return PERF.on() && PARTICLES.on() && Performance.particles++>=PARTICLES.v; }
    public static boolean skipShadow() { return PERF.on() && !SHADOWS.on(); }
    public static boolean skipAnimation() { return PERF.on() && !ANIMATION.on(); }
    public static boolean limited() { return PERF.on() && CHUNKS.on(); }
    public static int chunkBudget(int base) { return PERF.on() && CHUNKS.on() ? Math.min(base, CHUNKS.v) : base; }
    public static void rebuild(List<WorldRenderer> q,EntityLivingBase eye,boolean visible) {
        Performance.rebuild(q,eye,visible);
    }
}
