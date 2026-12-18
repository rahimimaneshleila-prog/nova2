package ir.nova.ranks.client;

import ir.nova.ranks.data.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public class AdminScreen extends NovaScreen {
    private static final int ROWS = 7, RH = 22;
    private List<Rank> ranks;
    private String confirm = "";

    public AdminScreen() { super("Ranks"); }
    @Override protected int maxScroll() { return Math.max(0, ClientHooks.ranks().size() - ROWS); }

    @Override protected void build() {
        ranks = ClientHooks.ranks();
        if (scroll > maxScroll()) scroll = maxScroll();
        for (int i = 0; i < ROWS && i + scroll < ranks.size(); i++) {
            Rank r = ranks.get(i + scroll);
            int y = py + 26 + i * RH;
            btn("Copy ID", px + 218, y, 50, () -> copy(r.id));
            btn("Edit", px + 271, y, 38, () -> Minecraft.getInstance().setScreen(new RankEditScreen(r, false)));
            boolean locked = r.id.equals("default") || r.id.equals("admin");
            var del = btn(confirm.equals(r.id) ? "Sure?" : "Del", px + 312, y, 40, () -> {
                if (confirm.equals(r.id)) { ClientHooks.send("rank_delete", r.id); confirm = ""; }
                else { confirm = r.id; rebuildWidgets(); }
            });
            del.active = !locked;
        }
        btn("+ New Rank", px + 10, py + H - 34, 95, () -> {
            Rank n = new Rank("", ""); n.color = 0x55FFFF;
            Minecraft.getInstance().setScreen(new RankEditScreen(n, true));
        });
        btn("Players", px + 110, py + H - 34, 80, () -> Minecraft.getInstance().setScreen(new PlayersScreen()));
        btn("Close", px + W - 70, py + H - 34, 60, this::onClose);
    }

    @Override protected void renderExtra(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < ROWS && i + scroll < ranks.size(); i++) {
            Rank r = ranks.get(i + scroll);
            int y = py + 26 + i * RH;
            g.fill(px + 8, y - 2, px + W - 8, y + 20, 0x33FFFFFF);
            g.fill(px + 8, y - 2, px + 11, y + 20, 0xFF000000 | r.color);
            g.drawString(font, font.plainSubstrByWidth(r.name, 95), px + 16, y + 1, 0xFF000000 | r.color, false);
            g.drawString(font, r.all ? "ALL ACCESS" : "fx:" + r.effects.size() + " fx  cos:" + r.particles.size(), px + 16, y + 11, 0xFF888899, false);
            g.drawString(font, font.plainSubstrByWidth("ID: " + r.id, 100), px + 112, y + 6, 0xFFE0E0E0, false);
        }
        if (maxScroll() > 0) g.drawString(font, "scroll for more (" + ranks.size() + ")", px + 200, py + H - 29, 0xFF777788, false);
    }
}
