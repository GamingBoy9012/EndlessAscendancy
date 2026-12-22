package dev.endless.ascendancy;

import dev.endless.ascendancy.game.GameHooks;
import dev.endless.ascendancy.game.RpgNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.*;

@Mod(EndlessAscendancy.ID)
public final class EndlessAscendancy {
    public static final String ID="endless_ascendancy";
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    public static final DeferredItem<Item> FOCUS=ITEMS.registerSimpleItem("invocation_focus",new Item.Properties().stacksTo(1));
    public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> TAB=TABS.register("main",()->CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.endless_ascendancy")).icon(()->FOCUS.get().getDefaultInstance())
        .displayItems((p,o)->o.accept(FOCUS.get())).build());
    public static final ModConfigSpec CONFIG;
    public static final ModConfigSpec.DoubleValue GEAR_CHANCE;
    public static final ModConfigSpec.BooleanValue FALLBACK_DROPS, ENABLE_SKILLS, ENABLE_AFFIXES, ENABLE_CONTRACTS, ENABLE_MASTERY;
    static{
        var b=new ModConfigSpec.Builder();
        GEAR_CHANCE=b.comment("Chance for an eligible hostile kill to produce one affixed item.").defineInRange("gearDropChance",.12,0.,1.);
        FALLBACK_DROPS=b.comment("Inject one vanilla gear piece if no existing eligible equipment dropped.").define("fallbackGearDrops",true);
        ENABLE_SKILLS=b.define("enableSkills",true);
        ENABLE_AFFIXES=b.define("enableAffixes",true);
        ENABLE_CONTRACTS=b.define("enableContracts",true);
        ENABLE_MASTERY=b.define("enableMastery",true);
        CONFIG=b.build();
    }
    public EndlessAscendancy(IEventBus bus,ModContainer mod){
        ITEMS.register(bus);TABS.register(bus);mod.registerConfig(ModConfig.Type.COMMON,CONFIG);
        bus.addListener(RpgNetwork::register);
        NeoForge.EVENT_BUS.register(new GameHooks());
    }
}
