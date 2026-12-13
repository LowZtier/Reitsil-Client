package dev.qiyu.auth;

import com.google.gson.*;
import java.io.*;
import java.net.URL;
import java.util.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import net.minecraft.util.Session;

public final class Skins {
    private static final String API="https://api.minecraftservices.com/";
    private static HttpsURLConnection request(String url)throws IOException{
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(5000); c.setReadTimeout(6000); c.setUseCaches(false);
        c.setInstanceFollowRedirects(false); return c;
    }
    private static byte[] get(String url)throws IOException{
        HttpsURLConnection c=request(url);
        try{
            if(c.getResponseCode()!=200)throw new IOException();
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096]; int n;
                while((n=in.read(buf))!=-1){
                    if(out.size()+n>524288)throw new IOException();
                    out.write(buf,0,n);
                }
                return out.toByteArray();
            }
        }finally{c.disconnect();}
    }
    private static JsonObject json(byte[] bytes){
        return new JsonParser().parse(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
    }
    public static byte[] download(String user)throws IOException{
        if(!user.matches("[a-zA-Z0-9_]{1,16}"))throw new IOException();
        String id=json(get(API+"minecraft/profile/lookup/name/"+user)).get("id").getAsString();
        if(!id.matches("[a-fA-F0-9]{32}"))throw new IOException();
        JsonObject data=json(get("https://sessionserver.mojang.com/session/minecraft/profile/"+id));
        for(JsonElement element:data.getAsJsonArray("properties")){
            JsonObject property=element.getAsJsonObject();
            if(!property.get("name").getAsString().equals("textures"))continue;
            JsonObject textures=json(Base64.getDecoder().decode(property.get("value").getAsString()));
            String url=textures.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
            String hash=url.substring(url.lastIndexOf('/')+1);
            if(hash.matches("[a-fA-F0-9]{32,64}"))return get("https://textures.minecraft.net/texture/"+hash);
        }
        throw new IOException();
    }
    public static void upload(Session session,boolean slim,byte[] png)throws IOException{
        String token=session.getToken();
        if(!Accounts.lookup(token).getPlayerID().equalsIgnoreCase(session.getPlayerID().replace("-","")))throw new IOException();
        HttpsURLConnection c=request(API+"minecraft/profile/skins");
        String b=UUID.randomUUID().toString();
        try{
            c.setDoOutput(true);c.setRequestMethod("POST");
            c.setRequestProperty("Authorization","Bearer "+token);
            c.setRequestProperty("Content-Type","multipart/form-data; boundary="+b);
            try(DataOutputStream out=new DataOutputStream(c.getOutputStream())){
                out.writeBytes("--"+b+"\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n"+(slim?"slim":"classic"));
                out.writeBytes("\r\n--"+b+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n");
                out.write(png); out.writeBytes("\r\n--"+b+"--\r\n");
            }
            if(c.getResponseCode()/100!=2)throw new IOException();
        }finally{c.disconnect();}
    }
}
