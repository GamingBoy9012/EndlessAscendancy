package dev.endless.ascendancy.client;

import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.game.RpgNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ClientKeys {
    private ClientKeys(){}
    private static final String CATEGORY="key.categories.endless_ascendancy";
    private static final KeyMapping MENU=new KeyMapping("key.endless_ascendancy.menu",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_K,CATEGORY);
    private static final KeyMapping[] CAST={
        new KeyMapping("key.endless_ascendancy.skill_1",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_Z,CATEGORY),
        new KeyMapping("key.endless_ascendancy.skill_2",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_X,CATEGORY),
        new KeyMapping("key.endless_ascendancy.skill_3",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_C,CATEGORY)
    };
    @EventBusSubscriber(modid=EndlessAscendancy.ID,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){
            event.register(MENU);
            for(var mapping:CAST)event.register(mapping);
        }
    }
    @EventBusSubscriber(modid=EndlessAscendancy.ID,value=Dist.CLIENT)
    public static final class Input {
        @SubscribeEvent public static void tick(ClientTickEvent.Post event){
            var mc=Minecraft.getInstance();
            if(mc.player==null||mc.getConnection()==null){RpgNetwork.clearView();return;}
            while(MENU.consumeClick()){
                if(mc.screen==null){
                    RpgNetwork.clearView();
                    mc.setScreen(new AscendancyScreen());
                }
            }
            for(int i=0;i<CAST.length;i++)while(CAST[i].consumeClick()){
                if(mc.screen==null)PacketDistributor.sendToServer(new RpgNetwork.Action(RpgNetwork.CAST_SLOT,i));
            }
        }
    }
    static String skillKey(int index){return CAST[index].getTranslatedKeyMessage().getString();}
}
