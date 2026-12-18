package ir.nova.ranks.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ir.nova.ranks.data.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public class PlayersScreen extends NovaScreen {
    private static final int ROWS = 4, RH = 20;
    private String name = "", dur = "30d";
    private int rankIdx = 0;
    private List<Rank> ranks;

    public PlayersScreen() { super("Players"); }
    @Override protected int maxScroll() { return Math.max(0, ClientHooks.state.getAsJsonArray("players").size() - ROWS); }

    @Override protected void build() {
        ranks = ClientHooks.ranks();
        if (rankIdx >= ranks.size()) rankIdx = 0;
        box(px + 60, py + 28, 130, name, 16, s -> name = s);
        btn("Rank: " + ranks.get(rankIdx).id, px + 195, py + 28, 150, () -> { rankIdx = (rankIdx + 1) % ranks.size(); rebuildWidgets(); });
        box(px + 60, py + 52, 70, dur, 8, s -> dur = s);
        btn("1 month", px + 135, py + 52, 55, () -> { dur = "1mo"; rebuildWidgets(); });
        btn("3 months", px + 193, py + 52, 60, () -> { dur = "3mo"; rebuildWidgets(); });
        btn("Permanent", px + 256, py + 52, 89, () -> { dur = "perm"; rebuildWidgets(); });
        btn("Give rank", px + 10, py + 76, 100, () -> {
            JsonObject j = new JsonObject();
            j.addProperty("player", name); j.addProperty("rank", ranks.get(rankIdx).id); j.addProperty("duration", dur);
            ClientHooks.send("give", j.toString());
        });
        btn("Reset to default", px + 115, py + 76, 110, () -> ClientHooks.send("remove", name));
        var arr = ClientHooks.state.getAsJsonArray("players");
        for (int i = 0; i < ROWS && i + scroll < arr.size(); i++) {
            JsonObject p = arr.get(i + scroll).getAsJsonObject();
            String left = p.get("expiry").getAsLong() == 0 ? "-" : ClientHooks.remaining(p.get("expiry").getAsLong() - ClientHooks.now());
            btn(p.get("name").getAsString() + "  |  " + p.get("rank").getAsString() + "  |  " + left, px + 10, py + 118 + i * RH, W - 20, () -> { name = p.get("name").getAsString(); rebuildWidgets(); });
        }
        btn("Back", px + 10, py + H - 34, 70, () -> Minecraft.getInstance().setScreen(new AdminScreen()));
    }

    @Override protected void renderExtra(GuiGraphics g, int mx, int my) {
        label(g, "Player", px + 12, py + 33); label(g, "Time", px + 12, py + 57);
        label(g, "Examples: 30d  1mo  3mo  12h  perm", px + 12, py + 97);
        label(g, "Online players (click to select):", px + 12, py + 108 - 0);
    }
}
