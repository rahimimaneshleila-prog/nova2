package ir.nova.ranks;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import ir.nova.ranks.data.*;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class Events {
    @SubscribeEvent public void onStart(ServerStartingEvent e) { NovaData.load(e.getServer().getWorldPath(LevelResource.ROOT)); }
    @SubscribeEvent public void onStop(ServerStoppingEvent e) { NovaData.save(); }

    @SubscribeEvent public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.getServer() != null && NovaData.dir != null) Logic.serverTick(e.getServer());
    }

    @SubscribeEvent public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { NovaData.data(p.getUUID(), p.getGameProfile().getName()); Logic.refresh(p); }
    }
    @SubscribeEvent public void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) Logic.refresh(p); }
    @SubscribeEvent public void onDim(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) Logic.applyFly(p); }

    @SubscribeEvent public void onFall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            PlayerData d = NovaData.players.get(p.getUUID());
            if (d != null && d.fallOn && NovaData.rankOf(d).canNoFall()) e.setCanceled(true);
        }
    }

    // ---- coloured name + prefix in chat and tab list
    private static Component styled(ServerPlayer p, Component base) {
        PlayerData d = NovaData.players.get(p.getUUID());
        if (d == null) return base;
        Rank r = NovaData.rankOf(d);
        Style st = Style.EMPTY.withColor(r.color);
        MutableComponent out = Component.empty();
        if (r.prefix != null && !r.prefix.isBlank()) out.append(Component.literal(r.prefix + " ").withStyle(st));
        return out.append(base.copy().withStyle(st));
    }
    @SubscribeEvent public void onName(PlayerEvent.NameFormat e) { if (e.getEntity() instanceof ServerPlayer p) e.setDisplayname(styled(p, e.getDisplayname())); }
    @SubscribeEvent public void onTab(PlayerEvent.TabListNameFormat e) {
        if (e.getEntity() instanceof ServerPlayer p) e.setDisplayName(styled(p, e.getDisplayName() != null ? e.getDisplayName() : p.getName()));
    }

    // ---- commands
    @SubscribeEvent public void onCommands(RegisterCommandsEvent e) {
        var d = e.getDispatcher();
        d.register(Commands.literal("rank").executes(c -> { Logic.sendState(c.getSource().getPlayerOrException(), "player", ""); return 1; }));

        LiteralArgumentBuilder<CommandSourceStack> nova = Commands.literal("nova").requires(s -> s.hasPermission(2));
        nova.executes(c -> { Logic.sendState(c.getSource().getPlayerOrException(), "admin", ""); return 1; });

        // /nova give <player> <rankId> [duration]   duration: 30 | 30d | 1mo | 3mo | 12h | perm
        nova.then(Commands.literal("give").then(Commands.argument("player", StringArgumentType.word())
            .then(Commands.argument("rank", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(NovaData.ranks.keySet(), b))
                .executes(c -> give(c.getSource(), StringArgumentType.getString(c, "player"), StringArgumentType.getString(c, "rank"), "perm"))
                .then(Commands.argument("duration", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"1mo", "3mo", "30d", "perm"}, b))
                    .executes(c -> give(c.getSource(), StringArgumentType.getString(c, "player"), StringArgumentType.getString(c, "rank"), StringArgumentType.getString(c, "duration")))))));
        nova.then(Commands.literal("remove").then(Commands.argument("player", StringArgumentType.word())
            .executes(c -> reply(c.getSource(), Logic.removeByName(c.getSource().getServer(), StringArgumentType.getString(c, "player"))))));
        nova.then(Commands.literal("info").then(Commands.argument("player", StringArgumentType.word()).executes(c -> {
            var gp = Logic.resolve(c.getSource().getServer(), StringArgumentType.getString(c, "player"));
            if (gp.isEmpty()) return reply(c.getSource(), "Player not found");
            PlayerData pd = NovaData.data(gp.get().getId(), null);
            return reply(c.getSource(), gp.get().getName() + ": rank=" + pd.rank + (pd.expiry == 0 ? " (permanent)" : " left=" + Logic.remaining(pd.expiry - System.currentTimeMillis())));
        })));
        nova.then(Commands.literal("list").executes(c -> {
            StringBuilder sb = new StringBuilder("Ranks: ");
            NovaData.ranks.values().forEach(r -> sb.append(r.id).append(" (").append(r.name).append(")  "));
            return reply(c.getSource(), sb.toString());
        }));
        nova.then(Commands.literal("reload").executes(c -> { NovaData.load(c.getSource().getServer().getWorldPath(LevelResource.ROOT)); return reply(c.getSource(), "Reloaded"); }));
        d.register(nova);
    }

    private static int give(CommandSourceStack s, String player, String rank, String dur) {
        return reply(s, Logic.giveByName(s.getServer(), player, rank, dur));
    }
    private static int reply(CommandSourceStack s, String msg) {
        s.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }
}
