package dev.qiyu.input;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import static dev.qiyu.client.Option.*;

public final class Camera {
    public static boolean active;
    public static float yaw,pitch;
    private static int previous;
    public static void key(Minecraft mc,boolean down) {
        if (!down) {
            if (LOOK.v==1) stop(mc);
        } else if (active) stop(mc);
        else if (LOOK.on() && mc.thePlayer!=null && mc.inGameHasFocus) {
            previous=mc.gameSettings.thirdPersonView;
            yaw=mc.thePlayer.rotationYaw;
            pitch=mc.thePlayer.rotationPitch;
            mc.gameSettings.thirdPersonView=1;
            active=true;
        }
    }
    public static void stop(Minecraft mc) {
        if (!active) return;
        mc.gameSettings.thirdPersonView=previous;
        active=false;
    }
    public static void turn(Entity player,float x,float y) {
        if (!active) player.setAngles(x,y);
        else {
            yaw+=x*0.15f;
            pitch=Math.max(-90,Math.min(90,pitch-y*0.15f));
        }
    }
}
