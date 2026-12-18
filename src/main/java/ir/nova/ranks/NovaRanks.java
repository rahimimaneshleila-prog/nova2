package ir.nova.ranks;

import ir.nova.ranks.net.Net;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(NovaRanks.MODID)
public class NovaRanks {
    public static final String MODID = "novaranks";

    public NovaRanks() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Net::init));
        MinecraftForge.EVENT_BUS.register(new Events());
    }
}
