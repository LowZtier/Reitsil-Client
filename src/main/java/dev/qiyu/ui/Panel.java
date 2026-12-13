package dev.qiyu.ui;

import dev.qiyu.client.*;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.input.Keyboard;
import java.util.*;
import static org.lwjgl.opengl.GL11.*;
import static dev.qiyu.client.Option.*;

public final class Panel extends Screen {
    private static final int W=422,H=230;
    private static final class Card {
        final Option key;final String name;final Option[] fields;
        Card(Option key,String name,Option... fields){this.key=key;this.name=name;this.fields=fields;}
        String match(String q){
            if(name.toLowerCase(Locale.ROOT).contains(q))return name;
            for(Option o:fields)if(o.label.toLowerCase(Locale.ROOT).contains(q))return o.label;
            return null;
        }
    }
    private static final Card[] DEFAULT={
        new Card(SPRINT,"Toggle Sprint",SPRINT_INV),new Card(KEYS,"Keystrokes",KEY_MOUSE,KEY_SPACE,KEY_CPS,KEY_LAYOUT,KEY_ALPHA,KEY_SHADOW,KEY_STYLE,KEY_COLOR,KS),
        new Card(BLUR,"Motion Blur",BLUR),new Card(FPS,"FPS",FPS_STYLE,FS),new Card(CPS,"CPS",CPS_SIDE,CPS_STYLE,CS),
        new Card(SHOW_SCORE,"Scoreboard",SCORE_NUMBERS,SCORE_SHADOW,SCORE_STYLE,SS),
        new Card(POTION_HUD,"Potion Effects",POTION_STYLE,PS,EFFECTS,CENTER_INV),new Card(SATURATION,"Saturation",SAT_STYLE,AS),
        new Card(COMBO,"Combo Counter",COMBO_STYLE,CCS),new Card(REACH,"Reach Display",REACH_STYLE,RCS),
        new Card(POT_COUNT,"Potion Counter",POT_VIEW,POT_BG,PCS),new Card(SOUP,"Soup Counter",SOUP_VIEW,SOUP_BG,SCS),
        new Card(PEARL,"Pearl Timer",PEARL_VIEW,PEARL_BG,XP_MODE,TIMER,ECS),new Card(CROSS,"Crosshair",CROSS_SIZE,CROSS_INVERT,CROSS_COLOR,CROSS_ALPHA,CROSS_OUT),
        new Card(LOOK,"Freelook",LOOK),new Card(NICK,"Nick Hider",NICK_MODE,NICK_CHAT,NICK_HUD,NICK_WORLD),
        new Card(NAMES,"Nametags",SELF,OTHERS,NAME_SHADOW),new Card(CHAT_KEY,"Chat",CHAT,CLEAR_CHAT),
        new Card(SHADOW_CONFIG,"Text Shadow",WORLD,HUD,TEXT,MENU,DX,DY),
        new Card(HIDE_GLASS,"Clear Glass",GLASS),new Card(RAW,"Raw Input"),
        new Card(SMOOTH,"Smooth Scroll",SPEED,EASE),
        new Card(BRIGHT,"Full Bright"),new Card(TIME,"Time Changer",CLOCK,HOUR),
        new Card(WEATHER,"Weather Changer",SKY,STORM,SHOW_RAIN_FX),new Card(CUSTOM_FX,"Particles",KIND),
        new Card(GLINT,"Glint",ITEM_SHINE,POT_SHINE),new Card(FIRE,"Fire Overlay",SHOW_FIRE,FLAME),
        new Card(PERF,"Performance",ENTITY,TILE,PARTICLES,SHADOWS,ANIMATION,CHUNKS)};
    private final List<Card> cards=new ArrayList<>(),visible=new ArrayList<>();
    private boolean glass=GLASS.on(),hidden=HIDE_GLASS.on(),edit,search,listen,alias;
    private int from=-1,to=-1;
    private Card selected;
    private Option slider;
    private String query="",notice="";
    private float scale;
    public Panel(GuiScreen parent){super(parent);restore();}
    private void restore(){
        cards.clear();
        for(String s:extra.getProperty("order","").split(","))for(Card c:DEFAULT)
            if(c.key.name().equals(s)&&!cards.contains(c))cards.add(c);
        for(Card c:DEFAULT)if(!cards.contains(c))cards.add(c);
        filter();
    }
    private void filter(){scroll.reset();visible.clear();for(Card c:cards)if(c.match(query)!=null)visible.add(c);}
    private void commit(){
        StringBuilder s=new StringBuilder();
        for(Card c:cards)s.append(c.key.name()).append(',');
        extra.setProperty("order",s.toString());Option.save();edit=false;
    }
    private final Scroll scroll=new Scroll();
    private int panelHeight,foot,slideX,pitch;
    @Override boolean vanillaButtons(){return selected!=null;}
    private boolean overSwitch(int x,int y,int left,int top){
        return over(x,y,left+61,top+pitch-24,29,15);
    }
    public void initGui(){
        scale=Math.min(1f,Math.min((width-4)/(float)W,(height-4)/(float)H));
        panelHeight=Math.min(332,(int)((height-4)/scale));foot=panelHeight-28;
        pitch=(foot-37)/Math.max(1,(foot-37)/42);
        panelLeft=Math.round((width-W*scale)/2);panelTop=Math.round((height-panelHeight*scale)/2);
        from=-1;slider=null;scroll.release();
    }
    private int local(int n){return (int)Math.floor(n/scale);}
    private int slot(int x,int y){
        if(!over(x,y,9,36,400,foot-42))return -1;
        int v=y-36+scroll.offset(),i=(x-9)/100+v/pitch*4;
        return i<visible.size()&&(edit||((x-9)%100<95&&v%pitch<pitch-4))?i:-1;
    }
    public void handleMouseInput(){
        super.handleMouseInput();
        int w=org.lwjgl.input.Mouse.getEventDWheel();
        if(selected==null&&w!=0)scroll.move(-Math.signum(w)*67);
    }
    void paint(int mx,int my){
        int x=local(mx),y=local(my);
        glPushMatrix();
        try{
            glTranslatef(panelLeft,panelTop,0);glScalef(scale,scale,1);glTranslatef(-panelLeft,-panelTop,0);
            surface(0,0,W,panelHeight,10,Theme.bg,0xb8ded7ff);
            text("REITSIL",11,14,GREEN);
            if(selected!=null)detail(x,y);else list(x,y);
        }finally{glPopMatrix();}
    }
    private void list(int x,int y){
        text("Client Settings",59,14,LIGHT);
        if(edit)right("Drag to reorder  /  Esc to cancel",410,14,GRAY);
        else{
            button(profiles[profile],145,8,77,false,x,y);
            surface(230,7,181,22,5,search?0xff34294e:0xf518152c,search?0xffffffff:0xffc6acef);
            text(trim(query.isEmpty()&&!search?"Search features...":query+(search?"_":""),149),238,14,LIGHT);
            if(!query.isEmpty()){
                surface(391,10,16,16,4,0xff44385c,GREEN);
                center("x",399,14,LIGHT);
            }
        }
        int area=foot-42;
        scroll.layout(36,area,((visible.size()+3)/4)*pitch-4);
        float dt=scroll.update();
        if(from>=0){
            if(y<48)scroll.move(-210*dt);else if(y>foot-18)scroll.move(210*dt);
            to=slot(x,Math.max(36,Math.min(foot-7,y)));
        }
        int hover=slot(x,y);
        clip(6,36,401,area,scale);
        try{
            for(int i=0;i<visible.size();i++){
                int a=9+i%4*100,b=36+i/4*pitch-scroll.offset();
                if(b>=foot-6||b+pitch-4<=36)continue;
                Card c=visible.get(i);boolean on=c.key.on();
                surface(a,b,95,pitch-4,6,i==hover?0xe45d5084:on?0xce423565:0xa42b2840,
                    i==to||i==hover?LIGHT:on?0xd2b9a4f9:0x91b6aecf);
                String label=c.match(query);
                text(trim(label,87),a+5,b+6,i==from?GREEN:LIGHT);
                if(edit)text("Move  "+(i+1),a+6,b+pitch-21,GREEN);
                else{
                    text(label.equals(c.name)?"Settings":trim(c.name,55),a+5,b+pitch-21,GRAY);
                    int sy=b+pitch-24;
                    boolean focus=overSwitch(x,y,a,b);
                    surface(a+61,sy,29,15,4,on?0xff7452bb:0xff211f33,focus?LIGHT:on?GREEN:0xffa49dbb);
                    center(on?"ON":"OFF",a+75,sy+4,on?LIGHT:GRAY);
                }
            }
        }finally{glDisable(GL_SCISSOR_TEST);}
        scroll.paint(this,412);
        if(visible.isEmpty())center("No matches",211,panelHeight/2,GRAY);
        button(edit?"Done":"Edit Order",10,foot,92,edit,x,y);
        button(edit?"Reset Order":"Edit HUD",109,foot,96,false,x,y);
        if(!edit){button("Keybinds",212,foot,91,false,x,y);button("Done",320,foot,92,true,x,y);}
    }
    private Option[] fields(){
        if(selected.key!=CUSTOM_FX)return selected.fields;
        Option[] s=Hooks.STYLES[KIND.v];
        return new Option[]{KIND,s[0],s[1],s[2],s[3],s[4]};
    }
    private void detail(int x,int y){
        Option k=selected.key;
        text(selected.name,62,14,LIGHT);button(k.on()?"ON":"OFF",320,8,92,k.on(),x,y);
        int i=0;
        for(Option o:fields()){
            int a=10+i%2*204,b=35+i/2*26;i++;
            String v=o.display();
            if("On".equals(v)||"Off".equals(v))v=v.toUpperCase(Locale.ROOT);
            String suffix=": "+v;
            String label=trim(o.label,188-fontRendererObj.getStringWidth(suffix))+suffix;
            vanilla(label,a,b,198,"ON".equals(v),x,y,o.numeric()?o:null);
        }
        if(k==NICK)button("Alias  "+extra.getProperty("alias","You")+(alias?"_":""),10,137,198,alias,x,y);
        if(k==CROSS)button("Draw Crosshair",10,137,198,false,x,y);
        if(k==CUSTOM_FX){
            Option[] s=Hooks.STYLES[KIND.v];
            int r=Math.max(1,Math.min(9,s[2].v/35)),t=Hooks.fxTint(s[1].v);
            for(int j=0;j<Math.min(16,s[3].v/20);j++)
                round(18+j*24,149+(int)(Math.sin(j)*8),r,r,t==0?LIGHT:0xff000000|t);
        }
        if(selected.fields.length==0)center("Use the switch above or assign a hotkey.",211,panelHeight/2,GRAY);
        if(!notice.isEmpty())right(notice,411,foot-13,GRAY);
        button("Back",10,foot,92,false,x,y);button("Reset",320,foot,92,false,x,y);
        int bind=Hotkeys.get(k);
        if(bind!=Integer.MIN_VALUE)button(listen?"Press key / Del clears":"Hotkey  "+(bind==0?"Unbound":GameSettings.getKeyDisplayString(bind)),109,foot,203,listen,x,y);
    }
    private void bind(int code){listen=false;notice=Hotkeys.bind(selected.key,code)?"Binding saved":"Key already in use";}
    protected void mouseClicked(int mx,int my,int b){
        if(listen){bind(b-100);return;}
        int x=local(mx-panelLeft),y=local(my-panelTop);
        search=alias=false;notice="";
        if(selected!=null){
            Option k=selected.key;
            if(over(x,y,10,foot,92,20)){selected=null;return;}
            if(over(x,y,320,foot,92,20)){
                if(k==CUSTOM_FX)for(Option[] group:Hooks.STYLES)for(Option o:group)o.reset();
                for(Option o:selected.fields)o.reset();k.reset();if(k==CHAT_KEY)Hooks.resetChat();return;
            }
            if(over(x,y,320,8,92,20)){Hotkeys.toggle(k);return;}
            if(Hotkeys.get(k)!=Integer.MIN_VALUE&&over(x,y,109,foot,203,20)){listen=true;return;}
            if(over(x,y,10,137,198,20)){
                if(k==CROSS){mc.displayGuiScreen(new PixelEditor(this));return;}
                if(k==NICK){alias=true;return;}
            }
            int i=0;
            for(Option o:fields()){
                int a=10+i%2*204,d=35+i/2*26;i++;
                if(over(x,y,a,d,198,20)){
                    if(o==CHAT)Hooks.resetChat();
                    if(o.numeric()&&b==0){slider=o;slideX=a+4;o.slide((x-slideX)/190f);}
                    else o.cycle(b==1?-1:1);
                    return;
                }
            }
            return;
        }
        if(over(x,y,10,foot,92,20)){
            if(edit)commit();else{edit=true;query="";filter();}
            return;
        }
        if(x>=407&&x<=420&&scroll.press(y))return;
        int i=slot(x,y);
        if(edit){
            if(over(x,y,109,foot,96,20)){cards.clear();Collections.addAll(cards,DEFAULT);filter();}
            else if(i>=0)from=to=i;
            return;
        }
        if(over(x,y,230,7,181,22)){search=true;if(!query.isEmpty()&&over(x,y,391,10,16,16)){query="";filter();}}
        else if(over(x,y,145,8,77,20)){Hooks.resetChat();Option.select((profile+(b==1?4:1))%profiles.length);}
        else if(over(x,y,109,foot,96,20))mc.displayGuiScreen(new HudEditor(this));
        else if(over(x,y,212,foot,91,20))mc.displayGuiScreen(new BindingsScreen(this));
        else if(over(x,y,320,foot,92,20))mc.displayGuiScreen(parent);
        else if(i>=0){
            Card c=visible.get(i);
            if(overSwitch(x,y,9+i%4*100,36+i/4*pitch-scroll.offset()))Hotkeys.toggle(c.key);
            else selected=c;
        }
    }
    protected void mouseClickMove(int mx,int my,int b,long time){
        int x=local(mx-panelLeft),y=local(my-panelTop);
        if(slider!=null)slider.slide((x-slideX)/190f);
        scroll.drag(y);
    }
    protected void mouseReleased(int mx,int my,int b){
        slider=null;scroll.release();
        if(from>=0 && to>=0 && from!=to){
            Card c=cards.remove(from);cards.add(to,c);visible.clear();visible.addAll(cards);
        }
        from=to=-1;
    }
    protected void keyTyped(char c,int k){
        if(listen){if(k==Keyboard.KEY_ESCAPE)listen=false;else if(k!=0)bind(k==Keyboard.KEY_DELETE?0:k);return;}
        if(k==Keyboard.KEY_ESCAPE || k==Keyboard.KEY_RSHIFT){
            if(search||alias){search=alias=false;query="";filter();}
            else if(edit){edit=false;restore();}
            else if(selected!=null)selected=null;else super.keyTyped(c,k);
        }else if(search||alias){
            String s=alias?extra.getProperty("alias","You"):query;
            if(k==Keyboard.KEY_BACK&&!s.isEmpty())s=s.substring(0,s.length()-1);
            else if(k==Keyboard.KEY_RETURN)search=alias=false;
            else if(c>=32&&c<127&&s.length()<(alias?16:27))s+=c;
            if(alias)extra.setProperty("alias",s);
            if(search){query=s.toLowerCase(Locale.ROOT);filter();}
        }
    }
    public void onGuiClosed(){
        Option.save();
        if(glass!=GLASS.on())mc.scheduleResourcesRefresh();
        if(hidden!=HIDE_GLASS.on()&&mc.theWorld!=null)mc.renderGlobal.loadRenderers();
        glass=GLASS.on();hidden=HIDE_GLASS.on();
    }
}
