package ir.nova.ranks.client;

import com.google.gson.JsonObject;
import ir.nova.ranks.data.EffectLimit;
import ir.nova.ranks.data.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** /rank : every player controls what his rank gives him. */
public class PlayerScreen extends NovaScreen {
    private static final int ROWS = 6, RH = 22;
    private int page = 0;
    private final Map<String, Integer> levels = new HashMap<>();
    private Rank rank;
    private JsonObject me;

    public PlayerScreen() { super("My Rank"); }

    private List<String> fxIds() {
        List<String> l = new ArrayList<>();
        for (String id : ClientHooks.G.fromJson(ClientHooks.state.get("effects"), String[].class)) if (limit(id) != null) l.add(id);
        return l;
    }
    private EffectLimit limit(String id) { return rank.all ? new EffectLimit(10, 0, 0) : rank.effects.get(id); }
    private List<String[]> cos() {
        List<String[]> l = new ArrayList<>();
        ClientHooks.state.getAsJsonArray("cosmetics").forEach(e -> { var o = e.getAsJsonObject(); String id = o.get("id").getAsString();
            if (rank.all || rank.particles.contains(id)) l.add(new String[]{id, o.get("label").getAsString()}); });
        return l;
    }
    @Override protected int maxScroll() {
        if (rank == null) rank = ClientHooks.myRank();
        return page == 1 ? Math.max(0, fxIds().size() - ROWS) : page == 2 ? Math.max(0, (cos().size() + 1) / 2 - ROWS) : 0;
    }
    private void tab(int p) { page = p; scroll = 0; rebuildWidgets(); }

    @Override protected void build() {
        rank = ClientHooks.myRank(); me = ClientHooks.me();
        String[] names = {"Abilities", "Effects", "Cosmetics"};
        for (int i = 0; i < 3; i++) { final int k = i; var b = btn(names[i], px + 10 + i * 112, py + 44, 108, () -> tab(k)); b.active = page != i; }
        btn("Copy ID", px + W - 70, py + 22, 62, () -> copy(rank.id));
        int y = py + 70;
        if (page == 0) {
            ab(y, "Fly", rank.canFly(), me.get("flyOn").getAsBoolean(), "fly");
            ab(y + 24, "No hunger", rank.canNoHunger(), me.get("hungerOn").getAsBoolean(), "hunger");
            ab(y + 48, "No fall damage", rank.canNoFall(), me.get("fallOn").getAsBoolean(), "fall");
            ab(y + 72, "Cosmetic particles", true, me.get("particlesOn").getAsBoolean(), "particles");
        } else if (page == 1) {
            List<String> ids = fxIds();
            for (int i = 0; i < ROWS && i + scroll < ids.size(); i++) {
                String fx = ids.get(i + scroll);
                EffectLimit l = limit(fx);
                var act = me.getAsJsonObject("active");
                boolean on = act.has(fx);
                int lv = levels.computeIfAbsent(fx, k -> on ? act.getAsJsonObject(k).get("level").getAsInt() : l.maxLevel);
                lv = Math.min(lv, l.maxLevel);
                int yy = y + i * RH;
                final int curLv = lv;
                btn((on ? "[ON]  " : "[OFF] ") + ClientHooks.pretty(fx), px + 10, yy, 130, () -> sendFx(fx, !on, curLv));
                btn("Lv " + lv, px + 145, yy, 45, () -> { int n = curLv % l.maxLevel + 1; levels.put(fx, n); if (on) sendFx(fx, true, n); else rebuildWidgets(); });
            }
        } else {
            List<String[]> cs = cos();
            String cur = me.get("particle").getAsString();
            for (int i = 0; i < ROWS * 2; i++) {
                int idx = scroll * 2 + i;
                if (idx >= cs.size()) break;
                String[] c = cs.get(idx);
                btn((c[0].equals(cur) ? "> " : "") + c[1], px + 10 + (i % 2) * 175, y + (i / 2) * RH, 168, () -> ClientHooks.send("particle", c[0].equals(cur) ? "" : c[0]));
            }
            btn("Turn off", px + W - 80, py + H - 34, 70, () -> ClientHooks.send("particle", ""));
        }
        btn("Close", px + 10, py + H - 34, 60, this::onClose);
    }

    private void ab(int y, String name, boolean allowed, boolean on, String key) {
        var b = btn(allowed ? (on ? "[ON]  " : "[OFF] ") + name : name + "  (locked)", px + 10, y, 180, () -> ClientHooks.send("toggle", key));
        b.active = allowed;
    }
    private void sendFx(String id, boolean on, int level) {
        JsonObject j = new JsonObject(); j.addProperty("id", id); j.addProperty("on", on); j.addProperty("level", level);
        ClientHooks.send("fx", j.toString());
    }

    @Override protected void renderExtra(GuiGraphics g, int mx, int my) {
        g.drawString(font, rank.name, px + 10, py + 24, 0xFF000000 | rank.color, false);
        long exp = me.get("expiry").getAsLong();
        String t = exp == 0 ? "permanent" : "expires in " + ClientHooks.remaining(exp - ClientHooks.now());
        g.drawString(font, "ID: " + rank.id + "  |  " + t, px + 10, py + 34, 0xFF9A9AB0, false);
        if (page == 1) {
            List<String> ids = fxIds();
            var left = me.getAsJsonObject("usesLeft");
            for (int i = 0; i < ROWS && i + scroll < ids.size(); i++) {
                String fx = ids.get(i + scroll); EffectLimit l = limit(fx);
                String info = (l.usesPerHour > 0 ? (left.has(fx) ? left.get(fx).getAsInt() : l.usesPerHour) + "/" + l.usesPerHour + " uses/h" : "unlimited uses")
                    + (l.minutesPerUse > 0 ? "  " + l.minutesPerUse + " min each" : "");
                g.drawString(font, info, px + 196, py + 70 + i * RH + 5, 0xFF9A9AB0, false);
            }
            if (ids.isEmpty()) g.drawString(font, "Your rank has no effects.", px + 12, py + 74, 0xFF9A9AB0, false);
        }
        if (page == 2 && cos().isEmpty()) g.drawString(font, "Your rank has no cosmetic effects.", px + 12, py + 74, 0xFF9A9AB0, false);
    }
}
