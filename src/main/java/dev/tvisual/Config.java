package dev.tvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    private static Config instance = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("tvisuals.json");
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Config loaded = GSON.fromJson(Files.readString(p), Config.class);
                if (loaded != null) instance = loaded;
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(instance));
        } catch (Exception ignored) {
        }
    }

    // ---- hitbox ----
    public boolean hitboxEnabled = true;
    public int hitboxTargets = 0;            // 0 players, 1 living, 2 all
    public boolean hitboxOutline = true;
    public boolean hitboxFill = true;
    public float hitboxFillOpacity = 0.25f;
    public int hitboxColor = 0xFF4DA6FF;     // ARGB, alpha = outline opacity
    public int hitboxHitColor = 0xFFFF3B3B;
    public boolean hitboxFlash = true;
    public boolean hitboxRainbow = false;
    public float hitboxRange = 48f;

    // ---- target ESP ----
    public boolean espEnabled = true;
    public int espStyle = 1;                 // 0 ring, 1 scanner, 2 orbit, 3 halo, 4 box, 5 helix
    public int espColor = 0xFFB066FF;
    public int espColor2 = 0xFF4DD2FF;
    public boolean espRainbow = false;
    public float espSpeed = 1.2f;
    public float espSize = 1f;
    public float espTimeout = 4f;
    public boolean espCrosshair = true;

    // ---- target HUD ----
    public boolean hudEnabled = true;
    public int hudStyle = 0;                 // 0 panel, 1 hearts under crosshair
    public boolean hudSkin = true;
    public boolean hudItems = true;
    public int hudOffX = 0;
    public int hudOffY = 0;
    public int hudBg = 0xC0101018;
    public int hudAccent = 0xFFB066FF;

    // ---- visuals ----
    public boolean gammaEnabled = false;
    public float gammaValue = 5f;
    public boolean filterEnabled = false;
    public float saturation = 1f;
    public int tint = 0x00FF8800;            // alpha = strength

    // ---- optimization (backup of vanilla options) ----
    public boolean optimized = false;
    public int bView = 12;
    public int bSim = 12;
    public int bParticles = 0;
    public int bClouds = 2;
    public boolean bShadows = true;
    public int bBlend = 2;
    public int bGraphics = 1;
    public float bEntDist = 1f;
}
