package dev.qiyu.render;

import java.util.Arrays;
import java.util.Objects;

/** Shared by measurement and drawing on the render thread. No padding or regex. */
public final class Names {
    private static String name,alias,mask;
    private static final String[] keys=new String[128],values=new String[128];
    private static void invalidate(){
        Arrays.fill(keys,null); Arrays.fill(values,null);
        if(name==null || alias!=null){mask=alias;return;}
        char[] stars=new char[name.length()];
        Arrays.fill(stars,'*'); mask=new String(stars);
    }
    public static void alias(String value){
        if(!Objects.equals(value,alias)){alias=value;invalidate();}
    }
    public static void target(String value){
        if(value!=null && value.isEmpty())value=null;
        if(!Objects.equals(value,name)){name=value;invalidate();}
    }
    public static String replace(String text){
        if(text==null || name==null)return text;
        int slot=text.hashCode()&(keys.length-1);
        if(text.equals(keys[slot]))return values[slot];
        int start=text.indexOf(name);
        if(start<0)return text;
        StringBuilder out=new StringBuilder(text.length());
        int from=0;
        do{
            out.append(text,from,start).append(mask);
            from=start+name.length();
            start=text.indexOf(name,from);
        }while(start>=0);
        keys[slot]=text;
        return values[slot]=out.append(text,from,text.length()).toString();
    }
}
