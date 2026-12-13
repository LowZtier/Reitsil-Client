package dev.qiyu.auth;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.net.ssl.HttpsURLConnection;
import com.google.gson.*;
import net.minecraft.util.Session;

public final class Accounts {
    public static volatile Session current;
    private static final String PROFILE="https://api.minecraftservices.com/minecraft/profile";
    private static void name(String name) {
        if (!name.matches("[a-zA-Z0-9_]{1,16}")) throw new IllegalArgumentException();
    }
    private static void token(String value) {
        if (value.isEmpty() || value.length()>16384 || !value.matches("[a-zA-Z0-9._~+/=-]+"))
            throw new IllegalArgumentException();
    }
    public static Session offline(String user) {
        name(user);
        UUID id=UUID.nameUUIDFromBytes(("OfflinePlayer:"+user).getBytes(StandardCharsets.UTF_8));
        return new Session(user,id.toString().replace("-",""),"0","legacy");
    }
    public static Session manual(String user,String id,String secret) {
        name(user);
        token(secret);
        if (!id.matches("(?i)[0-9a-f]{32}|[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"))
            throw new IllegalArgumentException();
        return new Session(user,id.replace("-",""),secret,"mojang");
    }
    public static Session lookup(String secret) throws IOException {
        token(secret);
        HttpsURLConnection c=(HttpsURLConnection)new URL(PROFILE).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(6000);
        c.setReadTimeout(8000);
        c.setUseCaches(false);
        c.setRequestProperty("Authorization","Bearer "+secret);
        try {
            if (c.getResponseCode()!=200) throw new IOException();
            try (Reader r=new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8)) {
                JsonObject result=new JsonParser().parse(r).getAsJsonObject();
                return manual(result.get("name").getAsString(),result.get("id").getAsString(),secret);
            }
        } finally { c.disconnect(); }
    }
}
