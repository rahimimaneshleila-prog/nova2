package ir.nova.ranks.client;

import com.google.gson.JsonElement;
import ir.nova.ranks.data.EffectLimit;
import ir.nova.ranks.data.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

import java.util.ArrayList;
import java.util.List;

public class RankEditScreen extends NovaScreen {
    private static final int ROWS = 7, RH = 22;
    private final Rank m;           // local working copy
    private final boolean isNew;
    private int page = 0;
    private String colorText;

    public RankEditScreen(Rank src, boolean isNew) {
        super(isNew ? "New Rank" : "Edit Rank");
        this.m = ClientHooks.G.fromJson(ClientHooks.G.toJson(src), Rank.class);
        this.isNew = isNew;
        this.colorText = String.format("%06X", m.color);
    }

    private List<String> effects() { List<String> l = new ArrayList<>(); for (JsonElement e : ClientHooks.state.getAsJsonArray("effects")) l.add(e.getAsString()); return l; }
    private List<String[]> cosmetics() { List<String[]> l = new ArrayList<>(); for (JsonElement e : ClientHooks.state.getAsJsonArray("cosmetics")) { var o = e.getAsJsonObject(); l.add(new String[]{o.get("id").getAsString(), o.get("label").getAsString()}); } return l; }

    @Override protected int maxScroll() {
        if (page == 1) return Math.max(0, effects().size() - ROWS);
        if (page == 2) return Math.max(0, (cosmetics().size() + 1) / 2 - ROWS);
        return 0;
    }
    private void tab(int p) { page = p; scroll = 0; rebuildWidgets(); }

    @Override public void stateChanged() { /* keep local edits; don't rebuild from server state */ }

    @Override protected void build() {
        String[] names = {"General", "Effects", "Cosmetics"};
        for (int i = 0; i < 3; i++) { final int k = i; var b = btn(names[i], px + 10 + i * 112, py + 22, 108, () -> tab(k)); b.active = page != i; }
        if (page == 0) buildGeneral(); else if (page == 1) buildEffects(); else buildCosmetics();
        btn("Save", px + 10, py + H - 34, 80, this::save);
        btn("Cancel", px + 95, py + H - 34, 70, () -> Minecraft.getInstance().setScreen(new AdminScreen()));
    }

    private void buildGeneral() {
        int y = py + 52;
        EditBox id = box(px + 70, y, 105, m.id, 24, s -> m.id = s.toLowerCase());
        id.setEditable(isNew);
        box(px + 70, y + 24, 105, m.name, 24, s -> m.name = s);
        box(px + 70, y + 48, 105, m.prefix, 20, s -> m.prefix = s);
        EditBox c = box(px + 70, y + 72, 60, colorText, 6, s -> { colorText = s; try { m.color = Integer.parseInt(s, 16); } catch (Exception ignored) {} });
        EditBox pr = box(px + 70, y + 96, 60, String.valueOf(m.priority), 5, s -> { try { m.priority = Integer.parseInt(s); } catch (Exception ignored) {} });
        pr.setFilter(s -> s.matches("-?\\d*"));
        c.setFilter(s -> s.matches("[0-9a-fA-F]*"));
        toggle(px + 190, y, "Fly in survival", m.fly, v -> m.fly = v);
        toggle(px + 190, y + 24, "No hunger", m.noHunger, v -> m.noHunger = v);
        toggle(px + 190, y + 48, "No fall damage", m.noFall, v -> m.noFall = v);
        toggle(px + 190, y + 72, "ALL access (admin)", m.all, v -> m.all = v);
        btn("Copy ID", px + 190, y + 96, 155, () -> copy(m.id));
    }
    private void toggle(int x, int y, String name, boolean val, java.util.function.Consumer<Boolean> set) {
        btn((val ? "[ON]  " : "[OFF] ") + name, x, y, 155, () -> { set.accept(!val); rebuildWidgets(); });
    }

    private void buildEffects() {
        List<String> all = effects();
        for (int i = 0; i < ROWS && i + scroll < all.size(); i++) {
            String fx = all.get(i + scroll);
            int y = py + 62 + i * RH;
            EffectLimit l = m.effects.get(fx);
            btn((l != null ? "[ON]  " : "[OFF] ") + ClientHooks.pretty(fx), px + 10, y, 120, () -> {
                if (m.effects.containsKey(fx)) m.effects.remove(fx); else m.effects.put(fx, new EffectLimit(1, 0, 0));
                rebuildWidgets();
            });
            if (l != null) {
                num(px + 138, y, l.maxLevel, v -> l.maxLevel = Math.max(1, v));
                num(px + 206, y, l.usesPerHour, v -> l.usesPerHour = v);
                num(px + 274, y, l.minutesPerUse, v -> l.minutesPerUse = v);
            }
        }
    }
    private void num(int x, int y, int val, java.util.function.IntConsumer set) {
        EditBox e = box(x, y, 62, String.valueOf(val), 4, s -> { try { set.accept(Integer.parseInt(s)); } catch (Exception ignored) {} });
        e.setFilter(s -> s.matches("\\d*"));
    }

    private void buildCosmetics() {
        List<String[]> cs = cosmetics();
        for (int i = 0; i < ROWS * 2; i++) {
            int idx = scroll * 2 + i;
            if (idx >= cs.size()) break;
            String[] c = cs.get(idx);
            int x = px + 10 + (i % 2) * 175, y = py + 52 + (i / 2) * RH;
            boolean on = m.particles.contains(c[0]);
            btn((on ? "[ON]  " : "[OFF] ") + c[1], x, y, 168, () -> { if (!m.particles.remove(c[0])) m.particles.add(c[0]); rebuildWidgets(); });
        }
        btn("All on", px + 175, py + H - 34, 55, () -> { for (String[] c : cs) m.particles.add(c[0]); rebuildWidgets(); });
        btn("All off", px + 235, py + H - 34, 55, () -> { m.particles.clear(); rebuildWidgets(); });
    }

    private void save() {
        if (m.id == null || m.id.isBlank()) { status = "Rank ID is required"; return; }
        if (isNew) for (Rank r : ClientHooks.ranks()) if (r.id.equals(m.id)) { status = "This ID already exists"; return; }
        if (m.name == null || m.name.isBlank()) m.name = m.id;
        ClientHooks.send("rank_save", ClientHooks.G.toJson(m));
        Minecraft.getInstance().setScreen(new AdminScreen());
    }

    @Override protected void renderExtra(GuiGraphics g, int mx, int my) {
        if (page == 0) {
            int y = py + 52;
            label(g, "ID", px + 12, y + 5); label(g, "Name", px + 12, y + 29); label(g, "Prefix", px + 12, y + 53);
            label(g, "Color #", px + 12, y + 77); label(g, "Priority", px + 12, y + 101);
            g.fill(px + 134, y + 72, px + 152, y + 90, 0xFF000000 | m.color);
            String pv = (m.prefix == null || m.prefix.isBlank() ? "" : m.prefix + " ") + "PlayerName";
            g.drawString(font, "Preview: " + pv, px + 12, y + 126, 0xFF000000 | m.color, false);
        } else if (page == 1) {
            label(g, "Effect", px + 12, py + 48); label(g, "Max level", px + 138, py + 48);
            label(g, "Uses / hour", px + 206, py + 48); label(g, "Minutes / use", px + 274, py + 48);
            g.drawString(font, "0 = unlimited / until switched off", px + 12, py + H - 12 - 12, 0xFF777788, false);
        }
    }
}
