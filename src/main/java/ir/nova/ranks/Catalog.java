package ir.nova.ranks;

import net.minecraft.core.particles.*;
import org.joml.Vector3f;
import java.util.*;

/** Fixed lists of effects and cosmetic particle effects. */
public class Catalog {
    public static final String[] EFFECTS = {
        "speed", "haste", "strength", "jump_boost", "regeneration", "resistance", "fire_resistance",
        "water_breathing", "night_vision", "invisibility", "slow_falling", "saturation",
        "dolphins_grace", "health_boost", "luck", "absorption", "conduit_power"
    };

    public enum Pattern { RING, HELIX, ORBIT, AURA, HALO, RAIN, FEET }

    public static class Cosmetic {
        public final String id, label; public final Pattern pattern; public final ParticleOptions type; public final boolean rainbow;
        Cosmetic(String id, String label, Pattern p, ParticleOptions t, boolean rainbow) {
            this.id = id; this.label = label; this.pattern = p; this.type = t; this.rainbow = rainbow;
        }
    }

    public static final LinkedHashMap<String, Cosmetic> COSMETICS = new LinkedHashMap<>();

    private static void add(String id, String label, Pattern p, ParticleOptions t) { COSMETICS.put(id, new Cosmetic(id, label, p, t, false)); }
    private static void dust(String id, String label, Pattern p, float r, float g, float b) {
        COSMETICS.put(id, new Cosmetic(id, label, p, new DustParticleOptions(new Vector3f(r, g, b), 1.1f), false));
    }

    static {
        add("fire_ring", "Fire Ring", Pattern.RING, ParticleTypes.FLAME);
        add("soul_fire_ring", "Soul Fire Ring", Pattern.RING, ParticleTypes.SOUL_FIRE_FLAME);
        add("fire_orbit", "Fire Orbit", Pattern.ORBIT, ParticleTypes.FLAME);
        add("soul_orbit", "Soul Orbit", Pattern.ORBIT, ParticleTypes.SOUL_FIRE_FLAME);
        add("hearts", "Hearts Aura", Pattern.AURA, ParticleTypes.HEART);
        add("portal_helix", "Portal Helix", Pattern.HELIX, ParticleTypes.PORTAL);
        add("enchant_helix", "Enchant Helix", Pattern.HELIX, ParticleTypes.ENCHANT);
        add("totem_aura", "Totem Aura", Pattern.AURA, ParticleTypes.TOTEM_OF_UNDYING);
        add("notes", "Music Notes", Pattern.AURA, ParticleTypes.NOTE);
        add("cloud_halo", "Cloud Halo", Pattern.HALO, ParticleTypes.CLOUD);
        add("snow", "Snow Fall", Pattern.RAIN, ParticleTypes.SNOWFLAKE);
        add("end_rod_ring", "End Rod Ring", Pattern.RING, ParticleTypes.END_ROD);
        add("dragon_orbit", "Dragon Breath", Pattern.ORBIT, ParticleTypes.DRAGON_BREATH);
        add("witch_aura", "Witch Magic", Pattern.AURA, ParticleTypes.WITCH);
        add("lava_rain", "Lava Rain", Pattern.RAIN, ParticleTypes.DRIPPING_LAVA);
        add("crit_halo", "Critical Halo", Pattern.HALO, ParticleTypes.CRIT);
        add("sharp_helix", "Sharpness Helix", Pattern.HELIX, ParticleTypes.ENCHANTED_HIT);
        add("electric", "Electric Sparks", Pattern.AURA, ParticleTypes.ELECTRIC_SPARK);
        add("glow", "Glow", Pattern.AURA, ParticleTypes.GLOW);
        add("villager", "Happy Villager", Pattern.AURA, ParticleTypes.HAPPY_VILLAGER);
        add("souls", "Soul Wisp", Pattern.FEET, ParticleTypes.SOUL);
        add("cherry", "Cherry Petals", Pattern.RAIN, ParticleTypes.CHERRY_LEAVES);
        add("spore", "Spore Blossom", Pattern.AURA, ParticleTypes.SPORE_BLOSSOM_AIR);
        add("wax", "Golden Wax", Pattern.ORBIT, ParticleTypes.WAX_ON);
        add("firework", "Firework Spark", Pattern.RING, ParticleTypes.FIREWORK);
        add("sculk_soul", "Sculk Souls", Pattern.HELIX, ParticleTypes.SCULK_SOUL);
        add("angry", "Angry Aura", Pattern.HALO, ParticleTypes.ANGRY_VILLAGER);
        add("glow_ink", "Glow Ink", Pattern.AURA, ParticleTypes.GLOW_SQUID_INK);
        add("ash", "Ashes", Pattern.RAIN, ParticleTypes.WHITE_ASH);
        add("dolphin", "Dolphin Trail", Pattern.FEET, ParticleTypes.DOLPHIN);
        dust("red_ring", "Red Ring", Pattern.RING, 1f, 0.05f, 0.05f);
        dust("blue_ring", "Blue Ring", Pattern.RING, 0.1f, 0.35f, 1f);
        dust("green_helix", "Green Helix", Pattern.HELIX, 0.1f, 1f, 0.2f);
        dust("gold_halo", "Gold Halo", Pattern.HALO, 1f, 0.8f, 0.1f);
        dust("purple_orbit", "Purple Orbit", Pattern.ORBIT, 0.6f, 0.1f, 1f);
        dust("pink_aura", "Pink Aura", Pattern.AURA, 1f, 0.4f, 0.75f);
        dust("cyan_helix", "Cyan Helix", Pattern.HELIX, 0.1f, 1f, 1f);
        dust("white_rain", "White Rain", Pattern.RAIN, 1f, 1f, 1f);
        COSMETICS.put("rainbow_ring", new Cosmetic("rainbow_ring", "Rainbow Ring", Pattern.RING, null, true));
        COSMETICS.put("rainbow_helix", new Cosmetic("rainbow_helix", "Rainbow Helix", Pattern.HELIX, null, true));
        COSMETICS.put("rainbow_orbit", new Cosmetic("rainbow_orbit", "Rainbow Orbit", Pattern.ORBIT, null, true));
    }

    public static List<String> cosmeticIds() { return new ArrayList<>(COSMETICS.keySet()); }
}
