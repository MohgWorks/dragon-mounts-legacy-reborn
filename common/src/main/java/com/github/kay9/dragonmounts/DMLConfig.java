package com.github.kay9.dragonmounts;

import com.github.kay9.dragonmounts.data.loot.DragonEggLoot;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import com.github.kay9.dragonmounts.platform.Platform;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.loot.LootTable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.github.kay9.dragonmounts.dragon.DragonBreed.BuiltIn.*;

/**
 * Plain JSON config, the same on both loaders.
 * <br>
 * config/dragonmounts-common.json and config/dragonmounts-client.json are written with defaults on first launch.
 * Missing keys are filled in with defaults; unknown keys are dropped.
 */
public class DMLConfig
{
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // ---------- common ----------
    private static boolean allowEggOverride = true;
    private static boolean replenishEggs = true;
    private static boolean useLootTables = false;
    private static boolean updateHabitats = true;
    private static final Map<String, Double> EGG_CHANCES = new LinkedHashMap<>();
    private static final Map<String, Integer> REPRO_LIMITS = new LinkedHashMap<>();

    // ---------- client ----------
    private static boolean cameraDrivenFlight = true;
    private static boolean thirdPersonOnMount = true;
    // [0][0..2] = Back third person  ; distance, vertical, horizontal
    // [1][0..2] = Front third person ; distance, vertical, horizontal
    private static final double[][] CAMERA_OFFSETS = {{6, 4, 0}, {6, 4, 0}};

    static
    {
        for (var target : DragonEggLoot.BUILT_IN_CHANCES)
            EGG_CHANCES.put(formatEggTargetAsPath(target.forBreed(), target.target()), target.chance());
        for (var type : new ResourceKey[]{AETHER, END, FIRE, FOREST, GHOST, ICE, NETHER, WATER})
            REPRO_LIMITS.put(type.identifier().getPath(), TameableDragon.BASE_REPRO_LIMIT);
    }

    public static boolean allowEggOverride() { return allowEggOverride; }

    public static boolean replenishEggs() { return replenishEggs; }

    public static boolean useLootTables() { return useLootTables; }

    public static boolean updateHabitats() { return updateHabitats; }

    public static float getEggChanceFor(String configTarget)
    {
        var chance = EGG_CHANCES.get(configTarget);
        if (chance == null) return -1f;
        return chance.floatValue();
    }

    public static int getReproLimitFor(String configTarget)
    {
        var limit = REPRO_LIMITS.get(configTarget.replace("config:", ""));
        if (limit == null) return -1;
        return limit;
    }

    public static boolean cameraDrivenFlight() { return cameraDrivenFlight; }

    public static void setCameraDrivenFlight(boolean value)
    {
        cameraDrivenFlight = value;
        saveClient();
    }

    public static boolean thirdPersonOnMount() { return thirdPersonOnMount; }

    /**
     * @return distance, vertical, horizontal
     */
    public static double[] getCameraPerspectiveOffset(boolean back)
    {
        return CAMERA_OFFSETS[back? 0 : 1];
    }

    public static String formatEggTargetAsPath(ResourceKey<DragonBreed> forBreed, ResourceKey<LootTable> forTarget)
    {
        return String.format("%s_in_%s_chance",
                forBreed.identifier().getPath(),
                forTarget.identifier().getPath().substring(forTarget.identifier().getPath().lastIndexOf('/') + 1));
    }

    // ========================
    //       Loading
    // ========================

    private static Path file(String side)
    {
        return Platform.get().configDir().resolve(DragonMountsLegacy.MOD_ID + "-" + side + ".json");
    }

    public static void loadCommon()
    {
        var json = read(file("common"));
        allowEggOverride = bool(json, "allow_egg_override", allowEggOverride);
        replenishEggs = bool(json, "replenish_eggs", replenishEggs);
        useLootTables = bool(json, "use_loot_tables", useLootTables);
        updateHabitats = bool(json, "update_habitats", updateHabitats);

        if (json.get("egg_loot_chances") instanceof JsonObject chances)
            for (var key : EGG_CHANCES.keySet())
                if (chances.get(key) instanceof JsonElement e && e.isJsonPrimitive())
                    EGG_CHANCES.put(key, Math.clamp(e.getAsDouble(), 0, 1));

        if (json.get("reproduction_limits") instanceof JsonObject limits)
            for (var key : REPRO_LIMITS.keySet())
                if (limits.get(key) instanceof JsonElement e && e.isJsonPrimitive())
                    REPRO_LIMITS.put(key, Math.max(-1, e.getAsInt()));

        saveCommon();
    }

    public static void loadClient()
    {
        var json = read(file("client"));
        cameraDrivenFlight = bool(json, "camera_driven_flight", cameraDrivenFlight);
        thirdPersonOnMount = bool(json, "third_person_on_mount", thirdPersonOnMount);
        if (json.get("camera_offsets") instanceof JsonObject offsets)
        {
            readOffsets(offsets, "third_person_back", CAMERA_OFFSETS[0]);
            readOffsets(offsets, "third_person_front", CAMERA_OFFSETS[1]);
        }
        saveClient();
    }

    private static void readOffsets(JsonObject json, String name, double[] into)
    {
        if (!(json.get(name) instanceof JsonObject o)) return;
        into[0] = Math.clamp(num(o, "distance", into[0]), -3, 1000);
        into[1] = Math.clamp(num(o, "vertical", into[1]), -3, 1000);
        into[2] = Math.clamp(num(o, "horizontal", into[2]), -1000, 1000);
    }

    private static void saveCommon()
    {
        var json = new JsonObject();
        json.addProperty("_comment", "Dragon Mounts: Legacy Reborn common config. Egg chances only apply when use_loot_tables is true. Reproduction limits: -1 = no limit, 0 = cannot breed.");
        json.addProperty("allow_egg_override", allowEggOverride);
        json.addProperty("replenish_eggs", replenishEggs);
        json.addProperty("use_loot_tables", useLootTables);
        json.addProperty("update_habitats", updateHabitats);
        var chances = new JsonObject();
        EGG_CHANCES.forEach(chances::addProperty);
        json.add("egg_loot_chances", chances);
        var limits = new JsonObject();
        REPRO_LIMITS.forEach(limits::addProperty);
        json.add("reproduction_limits", limits);
        write(file("common"), json);
    }

    private static void saveClient()
    {
        var json = new JsonObject();
        json.addProperty("camera_driven_flight", cameraDrivenFlight);
        json.addProperty("third_person_on_mount", thirdPersonOnMount);
        var offsets = new JsonObject();
        offsets.add("third_person_back", offsetJson(CAMERA_OFFSETS[0]));
        offsets.add("third_person_front", offsetJson(CAMERA_OFFSETS[1]));
        json.add("camera_offsets", offsets);
        write(file("client"), json);
    }

    private static JsonObject offsetJson(double[] values)
    {
        var o = new JsonObject();
        o.addProperty("distance", values[0]);
        o.addProperty("vertical", values[1]);
        o.addProperty("horizontal", values[2]);
        return o;
    }

    private static JsonObject read(Path path)
    {
        if (!Files.exists(path)) return new JsonObject();
        try
        {
            var parsed = JsonParser.parseString(Files.readString(path));
            return parsed instanceof JsonObject o? o : new JsonObject();
        }
        catch (Exception e)
        {
            DragonMountsLegacy.LOG.warn("Could not read config {}, using defaults", path, e);
            return new JsonObject();
        }
    }

    private static void write(Path path, JsonObject json)
    {
        try
        {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(json));
        }
        catch (IOException e)
        {
            DragonMountsLegacy.LOG.warn("Could not write config {}", path, e);
        }
    }

    private static boolean bool(JsonObject json, String key, boolean def)
    {
        var e = json.get(key);
        return e != null && e.isJsonPrimitive()? e.getAsBoolean() : def;
    }

    private static double num(JsonObject json, String key, double def)
    {
        var e = json.get(key);
        return e != null && e.isJsonPrimitive()? e.getAsDouble() : def;
    }
}
