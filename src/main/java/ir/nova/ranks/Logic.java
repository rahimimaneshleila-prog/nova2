package ir.nova.ranks;

import com.google.gson.*;
import com.mojang.authlib.GameProfile;
import ir.nova.ranks.Catalog.Cosmetic;
import ir.nova.ranks.data.*;
import ir.nova.ranks.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Abilities;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.*;

/** Server-side logic: actions from the GUI, ticking, particles, expiry. */
public class Logic {
    private static final Gson G = NovaData.GSON;
    private static final Random RND = new Random();
    private static int tick = 0;

    // ------------------------------------------------------------ helpers
    public static boolean isOp(ServerPlayer p) { return p.hasPermissions(2); }

    public static Optional<GameProfile> resolve(MinecraftServer s, String name) {
        ServerPlayer p = s.getPlayerList().getPlayerByName(name);
        if (p != null) return Optional.of(p.getGameProfile());
        if (s.getProfileCache() == null) return Optional.empty();
        return s.getProfileCache().get(name);
    }

    /** effective limit of an effect for this rank, or null if not allowed */
    public static EffectLimit limit(Rank r, String fx) {
        if (r.all) return new EffectLimit(10, 0, 0);
        return r.effects.get(fx);
    }

    public static String remaining(long ms) {
        long m = ms / 60000, d = m / 1440, h = (m % 1440) / 60, mm = m % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + mm + "m";
        return mm + "m";
    }

    // ------------------------------------------------------------ state -> client
    public static void sendState(ServerPlayer p, String open, String msg) {
        long now = System.currentTimeMillis();
        PlayerData d = NovaData.data(p.getUUID(), p.getGameProfile().getName());
        Rank r = NovaData.rankOf(d);
        JsonObject o = new JsonObject();
        boolean op = isOp(p);
        o.addProperty("admin", op);
        o.addProperty("now", now);
        o.addProperty("msg", msg == null ? "" : msg);
        o.add("effects", G.toJsonTree(Catalog.EFFECTS));
        JsonArray cos = new JsonArray();
        for (Cosmetic c : Catalog.COSMETICS.values()) { JsonObject e = new JsonObject(); e.addProperty("id", c.id); e.addProperty("label", c.label); cos.add(e); }
        o.add("cosmetics", cos);
        o.add("myRank", G.toJsonTree(r));
        JsonObject me = new JsonObject();
        me.addProperty("expiry", d.expiry);
        me.addProperty("flyOn", d.flyOn); me.addProperty("hungerOn", d.hungerOn);
        me.addProperty("fallOn", d.fallOn); me.addProperty("particlesOn", d.particlesOn);
        me.addProperty("particle", d.particle);
        me.add("active", G.toJsonTree(d.active));
        JsonObject left = new JsonObject();
        for (String fx : Catalog.EFFECTS) {
            EffectLimit l = limit(r, fx);
            if (l != null && l.usesPerHour > 0) left.addProperty(fx, Math.max(0, l.usesPerHour - NovaData.usesLastHour(d, fx, now)));
        }
        me.add("usesLeft", left);
        o.add("me", me);
        if (op) {
            o.add("ranks", G.toJsonTree(new ArrayList<>(NovaData.ranks.values())));
            JsonArray pl = new JsonArray();
            for (ServerPlayer sp : p.server.getPlayerList().getPlayers()) {
                PlayerData pd = NovaData.data(sp.getUUID(), sp.getGameProfile().getName());
                JsonObject e = new JsonObject();
                e.addProperty("name", sp.getGameProfile().getName());
                e.addProperty("rank", pd.rank); e.addProperty("expiry", pd.expiry);
                pl.add(e);
            }
            o.add("players", pl);
        }
        Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new Net.S2CState(G.toJson(o), open == null ? "" : open));
    }

    // ------------------------------------------------------------ actions from GUI
    public static void handleAction(ServerPlayer p, String action, String arg) {
        String msg = "";
        try {
            PlayerData d = NovaData.data(p.getUUID(), p.getGameProfile().getName());
            Rank r = NovaData.rankOf(d);
            switch (action) {
                case "refresh" -> {}
                case "rank_save" -> {
                    if (!isOp(p)) return;
                    String err = NovaData.saveRank(G.fromJson(arg, Rank.class));
                    msg = err == null ? "Rank saved" : err;
                    for (ServerPlayer sp : p.server.getPlayerList().getPlayers()) refresh(sp);
                }
                case "rank_delete" -> {
                    if (!isOp(p)) return;
                    NovaData.deleteRank(NovaData.cleanId(arg));
                    msg = "Rank deleted";
                    for (ServerPlayer sp : p.server.getPlayerList().getPlayers()) refresh(sp);
                }
                case "give" -> {
                    if (!isOp(p)) return;
                    JsonObject j = JsonParser.parseString(arg).getAsJsonObject();
                    msg = giveByName(p.server, j.get("player").getAsString(), j.get("rank").getAsString(), j.get("duration").getAsString());
                }
                case "remove" -> {
                    if (!isOp(p)) return;
                    msg = removeByName(p.server, arg);
                }
                case "toggle" -> {
                    switch (arg) {
                        case "fly" -> d.flyOn = !d.flyOn;
                        case "hunger" -> d.hungerOn = !d.hungerOn;
                        case "fall" -> d.fallOn = !d.fallOn;
                        case "particles" -> d.particlesOn = !d.particlesOn;
                    }
                    refresh(p);
                }
                case "particle" -> {
                    if (arg.isEmpty()) d.particle = "";
                    else if (r.hasParticle(arg) && Catalog.COSMETICS.containsKey(arg)) { d.particle = arg; d.particlesOn = true; }
                }
                case "fx" -> {
                    JsonObject j = JsonParser.parseString(arg).getAsJsonObject();
                    msg = setEffect(p, d, r, j.get("id").getAsString(), j.get("on").getAsBoolean(), j.get("level").getAsInt());
                }
            }
            NovaData.save();
        } catch (Exception e) { msg = "Error: " + e.getMessage(); }
        sendState(p, "", msg);
    }

    private static String setEffect(ServerPlayer p, PlayerData d, Rank r, String fx, boolean on, int level) {
        EffectLimit lim = limit(r, fx);
        if (lim == null) return "Your rank does not include this effect";
        long now = System.currentTimeMillis();
        if (!on) {
            d.active.remove(fx);
            MobEffect me = effect(fx); if (me != null) p.removeEffect(me);
            return "";
        }
        level = Math.max(1, Math.min(lim.maxLevel, level));
        PlayerData.Active a = d.active.get(fx);
        if (a != null) { a.level = level; return ""; }  // changing level costs nothing
        if (lim.usesPerHour > 0 && NovaData.usesLastHour(d, fx, now) >= lim.usesPerHour)
            return "Hourly use limit reached for this effect";
        if (lim.usesPerHour > 0) d.uses.get(fx).add(now);
        a = new PlayerData.Active();
        a.level = level;
        a.until = lim.minutesPerUse > 0 ? now + lim.minutesPerUse * 60_000L : 0;
        d.active.put(fx, a);
        return "";
    }

    public static MobEffect effect(String id) { return ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("minecraft", id)); }

    // ------------------------------------------------------------ give / remove (GUI + commands + RCON)
    public static String giveByName(MinecraftServer s, String name, String rankId, String duration) {
        rankId = NovaData.cleanId(rankId);
        if (!NovaData.ranks.containsKey(rankId)) return "Unknown rank id: " + rankId;
        long dur = NovaData.parseDuration(duration);
        if (dur < 0) return "Invalid duration: " + duration;
        Optional<GameProfile> gp = resolve(s, name);
        if (gp.isEmpty()) return "Player not found: " + name;
        NovaData.give(gp.get().getId(), gp.get().getName(), rankId, dur);
        ServerPlayer sp = s.getPlayerList().getPlayer(gp.get().getId());
        if (sp != null) {
            refresh(sp);
            PlayerData d = NovaData.data(sp.getUUID(), null);
            sp.sendSystemMessage(Component.literal("Your rank is now " + NovaData.ranks.get(rankId).name
                + (d.expiry == 0 ? " (permanent)" : " (" + remaining(d.expiry - System.currentTimeMillis()) + " left)")).withStyle(ChatFormatting.GREEN));
        }
        PlayerData d = NovaData.data(gp.get().getId(), null);
        return "OK " + gp.get().getName() + " -> " + rankId + (d.expiry == 0 ? " permanent" : " expires " + d.expiry);
    }

    public static String removeByName(MinecraftServer s, String name) {
        Optional<GameProfile> gp = resolve(s, name);
        if (gp.isEmpty()) return "Player not found: " + name;
        clearEffects(s.getPlayerList().getPlayer(gp.get().getId()));
        NovaData.remove(gp.get().getId());
        ServerPlayer sp = s.getPlayerList().getPlayer(gp.get().getId());
        if (sp != null) refresh(sp);
        return "OK " + gp.get().getName() + " reset to default";
    }

    private static void clearEffects(ServerPlayer p) {
        if (p == null) return;
        PlayerData d = NovaData.data(p.getUUID(), null);
        for (String fx : new ArrayList<>(d.active.keySet())) { MobEffect me = effect(fx); if (me != null) p.removeEffect(me); }
    }

    /** re-apply everything that depends on the player's rank */
    public static void refresh(ServerPlayer p) {
        p.refreshDisplayName();
        p.refreshTabListName();
        applyFly(p);
    }

    // ------------------------------------------------------------ fly
    public static void applyFly(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        PlayerData d = NovaData.data(p.getUUID(), null);
        boolean want = NovaData.rankOf(d).canFly() && d.flyOn;
        Abilities ab = p.getAbilities();
        if (want && !ab.mayfly) { ab.mayfly = true; p.onUpdateAbilities(); }
        else if (!want && ab.mayfly) { ab.mayfly = false; ab.flying = false; p.onUpdateAbilities(); }
    }

    // ------------------------------------------------------------ server tick
    public static void serverTick(MinecraftServer s) {
        tick++;
        List<ServerPlayer> list = s.getPlayerList().getPlayers();
        if (tick % 2 == 0) for (ServerPlayer p : list) particles(p);
        if (tick % 10 == 0) for (ServerPlayer p : list) applyFly(p);
        if (tick % 20 != 0) return;
        long now = System.currentTimeMillis();
        boolean dirty = false;
        // expiry (also for offline players)
        for (Map.Entry<UUID, PlayerData> en : NovaData.players.entrySet()) {
            PlayerData d = en.getValue();
            if (d.expiry != 0 && now >= d.expiry) {
                String old = NovaData.ranks.containsKey(d.rank) ? NovaData.ranks.get(d.rank).name : d.rank;
                ServerPlayer sp = s.getPlayerList().getPlayer(en.getKey());
                clearEffects(sp);
                d.rank = NovaData.DEFAULT; d.expiry = 0; d.active.clear(); d.particle = "";
                dirty = true;
                if (sp != null) { refresh(sp); sp.sendSystemMessage(Component.literal("Your rank " + old + " has expired.").withStyle(ChatFormatting.RED)); }
            }
        }
        for (ServerPlayer p : list) dirty |= upkeep(p, now);
        if (dirty) NovaData.save();
    }

    private static boolean upkeep(ServerPlayer p, long now) {
        PlayerData d = NovaData.data(p.getUUID(), null);
        Rank r = NovaData.rankOf(d);
        boolean dirty = false;
        if (r.canNoHunger() && d.hungerOn && p.getFoodData().needsFood()) { p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(20f); }
        if (!d.particle.isEmpty() && !r.hasParticle(d.particle)) { d.particle = ""; dirty = true; }
        Iterator<Map.Entry<String, PlayerData.Active>> it = d.active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, PlayerData.Active> e = it.next();
            String fx = e.getKey(); PlayerData.Active a = e.getValue();
            EffectLimit lim = limit(r, fx);
            MobEffect me = effect(fx);
            boolean expired = a.until != 0 && now >= a.until;
            if (lim == null || me == null || expired) {
                if (me != null) p.removeEffect(me);
                it.remove(); dirty = true;
                if (expired) p.sendSystemMessage(Component.literal("Effect " + fx.replace('_', ' ') + " finished.").withStyle(ChatFormatting.YELLOW));
                continue;
            }
            int amp = Math.max(1, Math.min(a.level, lim.maxLevel)) - 1;
            // ambient + no particles => nothing in the player's face
            p.addEffect(new MobEffectInstance(me, 260, amp, true, false, true));
        }
        return dirty;
    }

    // ------------------------------------------------------------ cosmetic particles
    private static void particles(ServerPlayer p) {
        PlayerData d = NovaData.players.get(p.getUUID());
        if (d == null || !d.particlesOn || d.particle.isEmpty()) return;
        if (p.isSpectator() || p.isInvisible()) return;
        Rank r = NovaData.rankOf(d);
        Cosmetic c = Catalog.COSMETICS.get(d.particle);
        if (c == null || !r.hasParticle(c.id)) return;
        ServerLevel lvl = p.serverLevel();
        double x = p.getX(), y = p.getY(), z = p.getZ();
        double t = tick * 0.12;
        List<double[]> pts = new ArrayList<>();   // x,y,z, vx,vy,vz
        switch (c.pattern) {
            case RING -> { for (int i = 0; i < 6; i++) { double a = t * 2 + i * Math.PI / 3; pts.add(new double[]{x + Math.cos(a) * 0.95, y + 0.15, z + Math.sin(a) * 0.95, 0, 0, 0}); } }
            case HELIX -> { double h = ((tick % 40) / 40.0) * 1.9; for (int i = 0; i < 2; i++) { double a = t * 3 + i * Math.PI; pts.add(new double[]{x + Math.cos(a) * 0.8, y + h, z + Math.sin(a) * 0.8, 0, 0, 0}); } }
            case ORBIT -> { for (int i = 0; i < 3; i++) { double a = t * 2.2 + i * Math.PI * 2 / 3; pts.add(new double[]{x + Math.cos(a) * 1.15, y + 1.0 + Math.sin(t * 1.5 + i) * 0.45, z + Math.sin(a) * 1.15, 0, 0, 0}); } }
            case AURA -> { for (int i = 0; i < 3; i++) { double a = RND.nextDouble() * Math.PI * 2, rad = 0.7 + RND.nextDouble() * 0.5; pts.add(new double[]{x + Math.cos(a) * rad, y + RND.nextDouble() * 1.9, z + Math.sin(a) * rad, 0, 0.02, 0}); } }
            case HALO -> { for (int i = 0; i < 8; i++) { double a = t + i * Math.PI / 4; pts.add(new double[]{x + Math.cos(a) * 0.45, y + p.getBbHeight() + 0.45, z + Math.sin(a) * 0.45, 0, 0, 0}); } }
            case RAIN -> { for (int i = 0; i < 2; i++) { double a = RND.nextDouble() * Math.PI * 2, rad = RND.nextDouble() * 0.9; pts.add(new double[]{x + Math.cos(a) * rad, y + p.getBbHeight() + 0.7, z + Math.sin(a) * rad, 0, -1, 0}); } }
            case FEET -> { double a = RND.nextDouble() * Math.PI * 2; pts.add(new double[]{x + Math.cos(a) * 0.35, y + 0.1, z + Math.sin(a) * 0.35, 0, 0.05, 0}); }
        }
        ParticleOptions fixed = c.type;
        for (ServerPlayer viewer : lvl.players()) {
            // the owner never receives his own particles => nothing blocks first-person view
            if (viewer == p || viewer.distanceToSqr(p) > 48 * 48) continue;
            for (double[] q : pts) {
                ParticleOptions type = fixed;
                if (c.rainbow) { Color col = Color.getHSBColor(((tick + (int) (q[0] * 7 + q[2] * 7)) % 100) / 100f, 1f, 1f);
                    type = new DustParticleOptions(new Vector3f(col.getRed() / 255f, col.getGreen() / 255f, col.getBlue() / 255f), 1.1f); }
                boolean vel = q[3] != 0 || q[4] != 0 || q[5] != 0;
                if (vel && !(type instanceof DustParticleOptions)) lvl.sendParticles(viewer, type, false, q[0], q[1], q[2], 0, q[3], q[4], q[5], q[4] < -0.5 ? 0.12 : 0.05);
                else lvl.sendParticles(viewer, type, false, q[0], q[1], q[2], 1, 0, 0, 0, 0);
            }
        }
    }
}
