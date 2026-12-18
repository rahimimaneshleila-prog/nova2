package ir.nova.ranks.client;

import com.google.gson.*;
import ir.nova.ranks.data.Rank;
import ir.nova.ranks.net.Net;
import net.minecraft.client.Minecraft;

import java.util.*;

public class ClientHooks {
    public static final Gson G = new Gson();
    public static JsonObject state = new JsonObject();

    public static void onState(String json, String open) {
        state = JsonParser.parseString(json).getAsJsonObject();
        Minecraft mc = Minecraft.getInstance();
        if (open.equals("admin") && state.get("admin").getAsBoolean()) mc.setScreen(new AdminScreen());
        else if (open.equals("player")) mc.setScreen(new PlayerScreen());
        else if (mc.screen instanceof NovaScreen n) n.stateChanged();
    }

    public static void send(String action, String arg) { Net.CH.sendToServer(new Net.C2SAction(action, arg)); }

    public static List<Rank> ranks() {
        List<Rank> out = new ArrayList<>();
        if (state.has("ranks")) for (JsonElement e : state.getAsJsonArray("ranks")) out.add(G.fromJson(e, Rank.class));
        return out;
    }
    public static Rank myRank() { return G.fromJson(state.get("myRank"), Rank.class); }
    public static JsonObject me() { return state.getAsJsonObject("me"); }
    public static long now() { return state.get("now").getAsLong(); }
    public static String msg() { return state.has("msg") ? state.get("msg").getAsString() : ""; }

    public static String pretty(String id) {
        StringBuilder sb = new StringBuilder();
        for (String w : id.split("_")) if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        return sb.toString().trim();
    }
    public static String remaining(long ms) {
        if (ms <= 0) return "0m";
        long m = ms / 60000, d = m / 1440, h = (m % 1440) / 60, mm = m % 60;
        return d > 0 ? d + "d " + h + "h" : h > 0 ? h + "h " + mm + "m" : mm + "m";
    }
}
