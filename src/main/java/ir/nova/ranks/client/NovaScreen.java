package ir.nova.ranks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public abstract class NovaScreen extends Screen {
    protected static final int W = 360, H = 232;
    protected int px, py, scroll = 0;
    protected String status = "";

    protected NovaScreen(String title) { super(Component.literal(title)); }

    @Override protected void init() { px = (width - W) / 2; py = (height - H) / 2; build(); }
    protected abstract void build();
    public void stateChanged() { rebuildWidgets(); }
    protected int maxScroll() { return 0; }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        int ns = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(delta)));
        if (ns != scroll) { scroll = ns; rebuildWidgets(); }
        return true;
    }

    protected Button btn(String label, int x, int y, int w, Runnable r) {
        Button b = Button.builder(Component.literal(label), bb -> r.run()).bounds(x, y, w, 18).build();
        addRenderableWidget(b);
        return b;
    }
    protected EditBox box(int x, int y, int w, String val, int max, Consumer<String> on) {
        EditBox e = new EditBox(font, x, y, w, 18, Component.empty());
        e.setMaxLength(max);
        e.setValue(val == null ? "" : val);
        e.setResponder(on);
        addRenderableWidget(e);
        return e;
    }
    protected void label(GuiGraphics g, String s, int x, int y) { g.drawString(font, s, x, y, 0xFFB0B0C0, false); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(px - 2, py - 2, px + W + 2, py + H + 2, 0xFF6C5CE7);
        g.fill(px, py, px + W, py + H, 0xF0101018);
        g.fill(px, py, px + W, py + 18, 0xFF1B1B2B);
        g.drawString(font, "NOVA  |  " + title.getString(), px + 8, py + 5, 0xFFFFFFFF, false);
        String s = !status.isEmpty() ? status : ClientHooks.msg();
        if (!s.isEmpty()) g.drawCenteredString(font, s, px + W / 2, py + H - 12, 0xFFFFD166);
        renderExtra(g, mx, my);
        super.render(g, mx, my, pt);
    }
    protected void renderExtra(GuiGraphics g, int mx, int my) {}
    @Override public boolean isPauseScreen() { return false; }

    protected void copy(String s) { Minecraft.getInstance().keyboardHandler.setClipboard(s); status = "Copied: " + s; }
}
