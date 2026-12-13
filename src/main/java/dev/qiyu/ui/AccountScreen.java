package dev.qiyu.ui;

import java.util.Arrays;
import java.util.concurrent.FutureTask;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.Session;
import org.lwjgl.input.Keyboard;
import dev.qiyu.auth.Accounts;

public final class AccountScreen extends Screen {
    private static final String[] MODES={"Access Token","Manual","Offline"};
    private int mode;
    private final char[] secret=new char[16384];
    private int count;
    private boolean focused;
    private GuiTextField user,id;
    private String status="Session stays in memory";
    private FutureTask<Session> task;
    public AccountScreen(net.minecraft.client.gui.GuiScreen parent) { super(parent); }
    @Override public void initGui() {
        super.initGui();
        user=new GuiTextField(fontRendererObj,panelLeft+10,panelTop+72,290,16);
        id=new GuiTextField(fontRendererObj,panelLeft+10,panelTop+106,290,16);
        user.setMaxStringLength(16);
        id.setMaxStringLength(36);
        focused=mode==0;
        user.setFocused(!focused);
    }
    @Override void paint(int mx,int my) {
        heading("Account",mc.getSession().getUsername());
        for (int i=0;i<3;i++) button(MODES[i],9+i*98,31,96,mode==i,mx,my);
        if (mode!=0) { text("Player name",10,59,GRAY); user.drawTextBox(); }
        if (mode==1) { text("UUID",10,93,GRAY); id.drawTextBox(); }
        if (mode!=2) {
            text("Minecraft access token   /   Ctrl+V to paste",10,127,GRAY);
            box(9,139,292,18,focused?GREEN:GRAY);
            box(10,140,290,16,0xff0c171f);
            text(count==0?(focused?"_":""):"********",14,144,LIGHT);
        }
        text(status,10,170,GREEN);
        button("Back",9,193,96,false,mx,my);
        button("Use launcher",107,193,96,false,mx,my);
        button(task==null?"Apply":"Loading...",205,193,96,true,mx,my);
    }
    private void wipe() { Arrays.fill(secret,'\0'); count=0; }
    @Override protected void keyTyped(char c,int k) {
        if (k==Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(parent); return; }
        if (task!=null) return;
        if (k==Keyboard.KEY_RETURN) { apply(); return; }
        if (focused) {
            if (k==Keyboard.KEY_V && isCtrlKeyDown()) {
                String text=getClipboardString().trim();
                wipe();
                if (text.length()>secret.length) { status="Token too long"; return; }
                text.getChars(0,text.length(),secret,0);
                count=text.length();
            } else if (k==Keyboard.KEY_BACK && count>0) secret[--count]=0;
            else if (k==Keyboard.KEY_DELETE) wipe();
            else if (c>32 && c<127 && count<secret.length) secret[count++]=c;
            return;
        }
        if (mode!=0) user.textboxKeyTyped(c,k);
        if (mode==1) id.textboxKeyTyped(c,k);
    }
    @Override protected void mouseClicked(int x,int y,int b) {
        int mx=x-panelLeft,my=y-panelTop;
        if (over(mx,my,9,193,96,20)) { mc.displayGuiScreen(parent); return; }
        if (task!=null) return;
        for (int i=0;i<3;i++) if (over(mx,my,9+i*98,31,96,20)) {
            wipe(); mode=i; initGui(); status="Session stays in memory"; return;
        }
        user.mouseClicked(x,y,b);
        id.mouseClicked(x,y,b);
        focused=mode!=2 && over(mx,my,9,139,292,18);
        if (over(mx,my,107,193,96,20)) use(null);
        if (over(mx,my,205,193,96,20)) apply();
    }
    private void apply() {
        if (mc.theWorld!=null || task!=null) return;
        String token=new String(secret,0,count);
        wipe();
        try {
            if (mode==2) use(Accounts.offline(user.getText()));
            else if (mode==1) use(Accounts.manual(user.getText(),id.getText(),token));
            else {
                status="Fetching profile...";
                task=new FutureTask<>(()->Accounts.lookup(token));
                Thread worker=new Thread(task,"Qiyu profile");
                worker.setDaemon(true);
                worker.start();
            }
        } catch (IllegalArgumentException ex) { status="Check name, UUID and token"; }
    }
    @Override public void updateScreen() {
        if (task==null || !task.isDone()) return;
        try { use(task.get()); }
        catch (Exception ex) { status="Profile unavailable or invalid token"; }
        finally { task=null; }
    }
    private void use(Session session) {
        if (mc.currentScreen!=this || mc.theWorld!=null) return;
        Accounts.current=session;
        wipe();
        status="Active: "+mc.getSession().getUsername();
    }
    @Override public void onGuiClosed() {
        wipe();
        if (task!=null) task.cancel(true);
        task=null;
    }
}
