package ir.nova.ranks.net;

import ir.nova.ranks.NovaRanks;
import ir.nova.ranks.Logic;
import ir.nova.ranks.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class Net {
    private static final String V = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(NovaRanks.MODID, "main"), () -> V, V::equals, V::equals);
    private static final int MAX = 1 << 19;

    public static void init() {
        CH.registerMessage(0, S2CState.class, S2CState::enc, S2CState::dec, S2CState::handle);
        CH.registerMessage(1, C2SAction.class, C2SAction::enc, C2SAction::dec, C2SAction::handle);
    }

    /** server -> client : state json + which screen to open ("", "admin", "player") */
    public static class S2CState {
        final String json, open;
        public S2CState(String json, String open) { this.json = json; this.open = open; }
        static void enc(S2CState m, FriendlyByteBuf b) { b.writeUtf(m.json, MAX); b.writeUtf(m.open, 16); }
        static S2CState dec(FriendlyByteBuf b) { return new S2CState(b.readUtf(MAX), b.readUtf(16)); }
        static void handle(S2CState m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.onState(m.json, m.open)));
            c.get().setPacketHandled(true);
        }
    }

    /** client -> server */
    public static class C2SAction {
        final String action, arg;
        public C2SAction(String action, String arg) { this.action = action; this.arg = arg; }
        static void enc(C2SAction m, FriendlyByteBuf b) { b.writeUtf(m.action, 32); b.writeUtf(m.arg, 8000); }
        static C2SAction dec(FriendlyByteBuf b) { return new C2SAction(b.readUtf(32), b.readUtf(8000)); }
        static void handle(C2SAction m, Supplier<NetworkEvent.Context> c) {
            ServerPlayer p = c.get().getSender();
            c.get().enqueueWork(() -> { if (p != null) Logic.handleAction(p, m.action, m.arg); });
            c.get().setPacketHandled(true);
        }
    }
}
