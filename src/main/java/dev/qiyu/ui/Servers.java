package dev.qiyu.ui;

import dev.qiyu.client.Option;
import net.minecraft.client.gui.*;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.network.OldServerPinger;
import org.lwjgl.input.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
import static org.lwjgl.opengl.GL11.*;
import static dev.qiyu.client.Option.*;

final class Servers extends Screen {
    @Override boolean vanillaButtons(){return false;}
    static final String[] GROUPS={"All","Favorites","Recent","PotPvP","Soup","Other"};
    private static final class Result {
        final long time=System.nanoTime();
        final String status;
        Result(ServerData d){status=d.pingToServer<0?"Offline":(d.populationInfo==null?"":d.populationInfo+"  ")+d.pingToServer+" ms";}
    }
    private static final Map<String,Result> cache=new ConcurrentHashMap<>();
    private static final Set<String> busy=Collections.newSetFromMap(new ConcurrentHashMap<String,Boolean>());
    private static final ExecutorService workers=Executors.newFixedThreadPool(8,r->{
        Thread t=new Thread(r,"Reitsil server status");t.setDaemon(true);return t;
    });
    private volatile boolean closed;
    private final List<ServerData> rows=new ArrayList<>();
    private final Set<ServerData> selected=new LinkedHashSet<>();
    private ServerList list;
    private ServerData current,edit,drag,last;
    private String query="",msg="";
    private boolean search,menu,moved,confirm;
    private int group,action,startY,dragTarget=-1;
    private long start,lastClick,lastScroll;
    private float scroll,target,origin;
    private static final int TOP=56,HEIGHT=110,ROW=22;
    Servers(GuiScreen parent){super(parent);}
    public void initGui(){
        super.initGui();closed=false;
        if(list==null)list=new ServerList(mc);
        filter();
        cache.entrySet().removeIf(e->expired(e.getValue()));
    }
    public void onGuiClosed(){closed=true;drag=null;Option.save();}
    private static boolean expired(Result r){return r==null||System.nanoTime()-r.time>30000000000L;}
    private void ping(String ip){
        if(busy.size()>=8||!expired(cache.get(ip))||!busy.add(ip))return;
        workers.submit(()->{
            OldServerPinger p=new OldServerPinger();
            ServerData d=new ServerData("",ip);d.pingToServer=-1;
            try{
                if(closed)return;
                p.ping(d);
                long end=System.nanoTime()+4500000000L;
                while(!closed&&System.nanoTime()<end&&d.pingToServer<0){
                    p.pingPendingNetworks();Thread.sleep(35);
                }
            }catch(Exception ignored){}
            finally{
                if(!closed)cache.put(ip,new Result(d));
                busy.remove(ip);
                try{p.clearPendingNetworks();}catch(Exception ignored){}
            }
        });
    }
    public void updateScreen(){
        int first=(int)scroll/ROW,n=rows.size();
        for(int i=first;i<Math.min(n,first+6);i++)ping(rows.get(i).serverIP);
        for(int k=1;k<=5&&busy.size()<8;k++){
            if(first>=k)ping(rows.get(first-k).serverIP);
            if(first+5+k<n)ping(rows.get(first+5+k).serverIP);
        }
    }
    private static String key(ServerData d,String sub){
        return "server."+UUID.nameUUIDFromBytes(d.serverIP.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8))+"."+sub;
    }
    private static int get(ServerData d,String sub){return number(key(d,sub),0);}
    private void set(ServerData d,String sub,int i){extra.setProperty(key(d,sub),""+i);}
    private int max(){return Math.max(0,ROW*rows.size()-HEIGHT);}
    private void filter(){
        rows.clear();
        for(int i=0;i<list.countServers();i++){
            ServerData d=list.getServerData(i);
            if(group==1&&get(d,"star")==0||group==2&&get(d,"time")==0||group>=3&&get(d,"group")!=group)continue;
            if((d.serverName+" "+d.serverIP).toLowerCase(Locale.ROOT).contains(query))rows.add(d);
        }
        rows.sort((a,b)->Integer.compare(get(b,group==2?"time":"star"),get(a,group==2?"time":"star")));
        scroll=target=origin=Math.min(scroll,max());
    }
    private void reset(){selected.clear();current=null;scroll=0;filter();}
    private void join(ServerData d){
        if(d==null)return;
        set(d,"time",(int)(System.currentTimeMillis()/1000));
        int p=get(d,"profile");
        if(p>0)Option.select(p-1);
        mc.displayGuiScreen(new GuiConnecting(this,mc,d));
    }
    private String profileName(){int p=get(current,"profile");return p<=0||p>profiles.length?"Keep":profiles[p-1];}
    private String groupName(){int g=get(current,"group");return g<3||g>=GROUPS.length?"None":GROUPS[g];}
    private void manage(int x,int y){
        round(8,54,294,112,0xff201931);
        text(trim(current.serverName,144),15,61,LIGHT);right(selected.size()+" selected",293,61,GRAY);
        String[] labels={"Connect","Copy IP","Edit","Favorite","Group: "+groupName(),"Profile: "+profileName(),
            "Export",confirm?"Confirm delete":"Delete","Close"};
        for(int i=0;i<9;i++)button(labels[i],14+i%3*96,77+i/3*28,90,i==0||i==7&&confirm,x,y);
    }
    void paint(int x,int y){
        heading("Multiplayer",msg.isEmpty()?rows.size()+" servers":trim(msg,135));
        button(GROUPS[group]+"  >",10,28,69,group!=0,x,y);
        button(query.isEmpty()&&!search?"Search name or IP":trim(query+(search?"_":""),137),83,28,150,search,x,y);
        button("Refresh",237,28,63,false,x,y);
        float f=SMOOTH.on()&&UI_ANIM.on()?Math.min(1,(System.nanoTime()-start)/(EASE.v*1000000f)):1;
        scroll=origin+(target-origin)*(1-(1-f)*(1-f)*(1-f));
        int first=(int)scroll/ROW;
        if(rows.isEmpty())center("No servers here. Add one below.",155,102,GRAY);
        glPushAttrib(GL_SCISSOR_BIT|GL_ENABLE_BIT);
        try{
            glEnable(GL_SCISSOR_TEST);
            int scale=new ScaledResolution(mc,mc.displayWidth,mc.displayHeight).getScaleFactor();
            glScissor((panelLeft+9)*scale,mc.displayHeight-(panelTop+TOP+HEIGHT)*scale,292*scale,HEIGHT*scale);
            for(int i=first;i<Math.min(rows.size(),first+6);i++){
                ServerData d=rows.get(i);
                int v=TOP+i*ROW-(int)scroll;
                surface(10,v,286,21,3,selected.contains(d)?0x88735fab:over(x,y,10,v,286,21)?0x55595470:0x4a080812,selected.contains(d)?GREEN:0x90bcb5d9);
                text(trim((get(d,"star")==1?"* ":"")+d.serverName,166),15,v+2,LIGHT);
                text(trim(d.serverIP,235),15,v+12,GRAY);
                Result r=cache.get(d.serverIP);right(r==null?"...":trim(r.status,102),290,v+3,GREEN);
                if(moved&&i==dragTarget)box(10,v,286,2,GREEN);
            }
        }finally{glPopAttrib();}
        if(max()>0){int h=Math.max(6,HEIGHT*HEIGHT/(max()+HEIGHT));box(298,TOP+(int)(scroll*(HEIGHT-h)/max()),2,h,GREEN);}
        if(menu)manage(x,y);
        else center("Double click to join   /   Right click to manage   /   Ctrl multi",155,174,GRAY);
        String[] foot={"Back","Add","Direct","Import","Export","LAN"};
        for(int i=0;i<6;i++)button(foot[i],9+49*i,195,46,i==1,x,y);
    }
    public void handleMouseInput(){
        super.handleMouseInput();int w=Mouse.getEventDWheel();
        if(w==0||menu)return;
        long now=System.nanoTime();
        boolean reverse=(target-scroll)*w>0;
        float factor=now-lastScroll<90000000L&&!reverse?1.45f:1;
        lastScroll=start=now;origin=scroll;
        target=Math.min(max(),Math.max(0,(reverse?scroll:target)-Integer.signum(w)*ROW*SPEED.v*factor));
    }
    private void export(boolean marked){
        StringBuilder out=new StringBuilder();
        for(ServerData d:marked?selected:rows)out.append(d.serverName.replace('\t',' ')).append('\t').append(d.serverIP).append('\n');
        if(out.length()>0)setClipboardString(out.toString());
        msg="Copied as TSV";menu=false;
    }
    private void paste(){
        Set<String> known=new HashSet<>();int n=0;
        for(int i=0;i<list.countServers();i++)known.add(list.getServerData(i).serverIP);
        for(String row:getClipboardString().split("\\r?\\n",501)){
            String[] fields=row.trim().split("\\t",2);String ip=fields[fields.length-1].trim();
            if(ip.length()>253||!ip.matches("[a-zA-Z0-9._:-]+")||!known.add(ip))continue;
            list.addServerData(new ServerData(fields[0].substring(0,Math.min(64,fields[0].length())),ip));n++;
        }
        if(n>0)list.saveServerList();
        group=0;query="";reset();msg=n+" added from clipboard";
    }
    private void command(int i){
        if(i==0){join(current);return;}
        if(i==1){setClipboardString(current.serverIP);msg="Address copied";}
        if(i==2){edit=new ServerData(current.serverName,current.serverIP);edit.copyFrom(current);action=2;mc.displayGuiScreen(new GuiScreenAddServer(this,edit));}
        if(i>=3&&i<=5){
            String field=i==3?"star":i==4?"group":"profile";
            int v=get(current,field);
            v=i==3?1-v:i==4?(v<3?3:v==5?0:v+1):(v+1)%(profiles.length+1);
            for(ServerData d:selected)set(d,field,v);
            if(i==5){Option.save();return;}
        }
        if(i==6)export(true);
        if(i==7){
            if(!confirm){confirm=true;return;}
            for(int j=list.countServers()-1;j>=0;j--)if(selected.contains(list.getServerData(j)))list.removeServerData(j);
            list.saveServerList();reset();
        }
        menu=false;filter();selected.retainAll(rows);Option.save();
    }
    protected void mouseClicked(int a,int b,int k){
        int x=a-panelLeft,y=b-panelTop;
        msg="";search=false;
        if(menu){
            for(int i=0;i<9;i++)if(over(x,y,14+i%3*96,77+i/3*28,90,20)){command(i);return;}
            menu=false;return;
        }
        if(over(x,y,10,28,69,20)){group=(group+(k==1?5:1))%6;reset();}
        if(over(x,y,83,28,150,20)){search=true;if(k==1){query="";reset();}}
        if(over(x,y,237,28,63,20))cache.clear();
        if(over(x,y,10,TOP,286,HEIGHT)){
            int i=(y-TOP+(int)scroll)/ROW;
            if(i>=rows.size())return;
            current=rows.get(i);
            if(k==1){
                if(!selected.contains(current)){selected.clear();selected.add(current);}
                menu=true;confirm=false;return;
            }
            if(isCtrlKeyDown()){if(!selected.add(current))selected.remove(current);return;}
            selected.clear();selected.add(current);
            long now=System.nanoTime();
            if(last==current&&now-lastClick<320000000L){join(current);return;}
            last=current;lastClick=now;drag=current;startY=y;moved=false;
        }
        for(int i=0;i<6;i++)if(over(x,y,9+49*i,195,46,20)){
            if(i==0)mc.displayGuiScreen(parent);
            if(i==1||i==2){action=i==1?1:3;edit=new ServerData("Server","");
                mc.displayGuiScreen(i==1?new GuiScreenAddServer(this,edit):new GuiScreenServerList(this,edit));}
            if(i==3)paste();
            if(i==4)export(false);
            if(i==5)mc.displayGuiScreen(new GuiMultiplayer(parent));
        }
    }
    public void confirmClicked(boolean yes,int id){
        if(yes&&action==3){join(edit);return;}
        if(yes){
            if(action==1)list.addServerData(edit);else current.copyFrom(edit);
            list.saveServerList();group=0;query="";reset();
        }
        mc.displayGuiScreen(this);
    }
    protected void mouseClickMove(int x,int y,int b,long t){
        if(drag==null||group==2)return;
        int my=y-panelTop;
        if(Math.abs(my-startY)>3)moved=true;
        dragTarget=Math.min(rows.size()-1,Math.max(0,(my-TOP+(int)scroll)/ROW));
    }
    protected void mouseReleased(int x,int y,int b){
        if(moved&&drag!=null&&dragTarget>=0){
            ServerData to=rows.get(dragTarget);
            List<ServerData> all=new ArrayList<>();
            for(int j=0;j<list.countServers();j++)all.add(list.getServerData(j));
            int index=all.indexOf(to);all.remove(drag);all.add(index,drag);
            set(drag,"star",get(to,"star"));
            for(int j=0;j<all.size();j++)list.func_147413_a(j,all.get(j));
            list.saveServerList();filter();last=null;
        }
        moved=false;drag=null;
    }
    protected void keyTyped(char c,int k){
        if(k==Keyboard.KEY_ESCAPE&&(search||menu)){search=menu=false;return;}
        if(search){
            if(k==Keyboard.KEY_BACK&&!query.isEmpty())query=query.substring(0,query.length()-1);
            else if(k==Keyboard.KEY_RETURN)search=false;
            else if(c>=32&&c!=127&&query.length()<80)query+=Character.toLowerCase(c);
            reset();
        }else if(k==Keyboard.KEY_RETURN)join(current);
        else super.keyTyped(c,k);
    }
}
