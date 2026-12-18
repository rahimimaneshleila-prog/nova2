package ir.nova.ranks.data;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import ir.nova.ranks.Catalog;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** All persistent state (world/novaranks/ranks.json + players.json). */
public class NovaData {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String DEFAULT = "default", ADMIN = "admin";

    public static Path dir;
    public static final Map<String, Rank> ranks = new LinkedHashMap<>();
    public static final Map<UUID, PlayerData> players = new HashMap<>();

    public static synchronized void load(Path worldDir) {
        dir = worldDir.resolve("novaranks");
        ranks.clear(); players.clear();
        try {
            Files.createDirectories(dir);
            Path rp = dir.resolve("ranks.json"), pp = dir.resolve("players.json");
            if (Files.exists(rp)) {
                Map<String, Rank> m = GSON.fromJson(Files.readString(rp), new TypeToken<LinkedHashMap<String, Rank>>(){}.getType());
                if (m != null) ranks.putAll(m);
            }
            if (Files.exists(pp)) {
                Map<String, PlayerData> m = GSON.fromJson(Files.readString(pp), new TypeToken<HashMap<String, PlayerData>>(){}.getType());
                if (m != null) m.forEach((k, v) -> players.put(UUID.fromString(k), v));
            }
        } catch (Exception e) { e.printStackTrace(); }
        if (!ranks.containsKey(DEFAULT)) {
            Rank d = new Rank(DEFAULT, "Default"); d.color = 0xAAAAAA; d.prefix = ""; ranks.put(DEFAULT, d);
        }
        if (!ranks.containsKey(ADMIN)) {
            Rank a = new Rank(ADMIN, "Admin"); a.color = 0xFF5555; a.prefix = "[Admin]"; a.all = true; a.priority = 1000; ranks.put(ADMIN, a);
        }
        save();
    }

    public static synchronized void save() {
        if (dir == null) return;
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("ranks.json"), GSON.toJson(ranks));
            Map<String, PlayerData> out = new LinkedHashMap<>();
            players.forEach((k, v) -> out.put(k.toString(), v));
            Files.writeString(dir.resolve("players.json"), GSON.toJson(out));
        } catch (IOException e) { e.printStackTrace(); }
    }

    public static PlayerData data(UUID id, String name) {
        PlayerData d = players.computeIfAbsent(id, k -> new PlayerData());
        if (name != null && !name.isEmpty()) d.name = name;
        return d;
    }

    public static Rank rankOf(PlayerData d) {
        Rank r = ranks.get(d.rank);
        return r != null ? r : ranks.get(DEFAULT);
    }

    // ---- rank id helpers ----
    public static String cleanId(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", ""); }

    /** Creates or updates a rank sent from the GUI. Returns error message or null. */
    public static synchronized String saveRank(Rank in) {
        in.id = cleanId(in.id);
        if (in.id.isEmpty()) return "Invalid rank id";
        if (in.name == null || in.name.isBlank()) in.name = in.id;
        in.color &= 0xFFFFFF;
        if (in.effects == null) in.effects = new LinkedHashMap<>();
        if (in.particles == null) in.particles = new LinkedHashSet<>();
        in.effects.keySet().removeIf(k -> !Arrays.asList(Catalog.EFFECTS).contains(k));
        in.particles.removeIf(k -> !Catalog.COSMETICS.containsKey(k));
        in.effects.values().forEach(e -> {
            e.maxLevel = Math.max(1, Math.min(255, e.maxLevel));
            e.usesPerHour = Math.max(0, e.usesPerHour);
            e.minutesPerUse = Math.max(0, e.minutesPerUse);
        });
        if (in.id.equals(ADMIN)) in.all = true;
        ranks.put(in.id, in);
        save();
        return null;
    }

    public static synchronized void deleteRank(String id) {
        if (id.equals(DEFAULT) || id.equals(ADMIN)) return;
        ranks.remove(id);
        for (PlayerData d : players.values()) if (d.rank.equals(id)) { d.rank = DEFAULT; d.expiry = 0; d.active.clear(); }
        save();
    }

    // ---- duration ----
    private static final Pattern DUR = Pattern.compile("^(\\d+)(mo|w|d|h|m)?$");

    /** "30", "30d", "1mo", "3mo", "12h", "2w", "perm" -> millis; 0 = permanent; -1 = invalid */
    public static long parseDuration(String s) {
        if (s == null) return -1;
        s = s.toLowerCase(Locale.ROOT).trim();
        if (s.equals("perm") || s.equals("permanent") || s.equals("0") || s.equals("forever")) return 0;
        Matcher m = DUR.matcher(s);
        if (!m.matches()) return -1;
        long n = Long.parseLong(m.group(1));
        String u = m.group(2) == null ? "d" : m.group(2);
        long day = 86_400_000L;
        return switch (u) {
            case "mo" -> n * 30 * day;
            case "w" -> n * 7 * day;
            case "h" -> n * 3_600_000L;
            case "m" -> n * 60_000L;
            default -> n * day;
        };
    }

    /** Give rank; same rank again extends the time (renewal). */
    public static synchronized void give(UUID id, String name, String rankId, long durationMs) {
        PlayerData d = data(id, name);
        long now = System.currentTimeMillis();
        boolean same = d.rank.equals(rankId);
        if (durationMs == 0) d.expiry = 0;
        else if (same && d.expiry != 0 && d.expiry > now) d.expiry += durationMs;
        else if (same && d.expiry == 0 && !rankId.equals(DEFAULT)) { /* already permanent, keep */ }
        else d.expiry = now + durationMs;
        d.rank = rankId;
        save();
    }

    public static synchronized void remove(UUID id) {
        PlayerData d = players.get(id);
        if (d == null) return;
        d.rank = DEFAULT; d.expiry = 0; d.active.clear(); d.particle = "";
        save();
    }

    // ---- effect usage limits ----
    public static int usesLastHour(PlayerData d, String fx, long now) {
        List<Long> l = d.uses.computeIfAbsent(fx, k -> new ArrayList<>());
        l.removeIf(t -> now - t > 3_600_000L);
        return l.size();
    }
}
