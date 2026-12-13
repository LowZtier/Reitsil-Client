package dev.qiyu.input;

/** LWJGL timestamps can have a different epoch from System.nanoTime(). */
public final class Clicks {
    private final long[][] events=new long[2][1024];
    private final int[] head=new int[2],size=new int[2];
    private long offset=Long.MAX_VALUE,last;
    public void clear() { size[0]=size[1]=0; last=0; offset=Long.MAX_VALUE; }
    public void event(int button, boolean down,long time,long now) {
        if (time<last) clear();
        last=time;
        offset=Math.min(offset,now-time);
        if (button<0 || button>1 || !down) return;
        int n=size[button];
        events[button][(head[button]+n)&1023]=time;
        if (n==1024) head[button]=(head[button]+1)&1023;
        else size[button]++;
    }
    public int count(int b,long now) {
        while (size[b]>0 && now-offset-events[b][head[b]]>=1000000000L) {
            head[b]=(head[b]+1)&1023;
            size[b]--;
        }
        return size[b];
    }
}
