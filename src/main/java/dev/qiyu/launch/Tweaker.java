package dev.qiyu.launch;

import java.io.File;
import java.util.*;
import net.minecraft.launchwrapper.*;

public final class Tweaker implements ITweaker {
    private final List<String> options = new ArrayList<>();

    @Override public void acceptOptions(List<String> args, File game, File assets, String version) {
        options.addAll(args);
        if (game != null) Collections.addAll(options, "--gameDir", game.getAbsolutePath());
        if (assets != null) Collections.addAll(options, "--assetsDir", assets.getAbsolutePath());
        if (version != null) Collections.addAll(options, "--version", version);
    }
    @Override public void injectIntoClassLoader(LaunchClassLoader loader) {
        loader.addClassLoaderExclusion("org.objectweb.asm.");
        // E7 replaces vanilla classes. Patch the replacements and forward launch arguments once.
        if (loader.getResource("optifine/OptiFineClassTransformer.class") != null) {
            loader.addClassLoaderExclusion("optifine.");
            loader.registerTransformer("optifine.OptiFineClassTransformer");
        }
        loader.registerTransformer("dev.qiyu.launch.Patches");
    }
    @Override public String getLaunchTarget() { return "net.minecraft.client.main.Main"; }
    @Override public String[] getLaunchArguments() {
        String[] args = options.toArray(new String[0]);
        options.clear();
        return args;
    }
}
