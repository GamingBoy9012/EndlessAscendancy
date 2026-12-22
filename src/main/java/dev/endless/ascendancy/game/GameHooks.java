package dev.endless.ascendancy.game;

import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.core.*;
import dev.endless.ascendancy.core.Affixes.Stat;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;

public final class GameHooks {
    static Affixes.Totals totals(ServerPlayer player){
        var total=EndlessAscendancy.ENABLE_AFFIXES.get()?GearData.totals(player):new Affixes.Totals();
        if(EndlessAscendancy.ENABLE_MASTERY.get())new PlayerProfile(player).addMastery(total);
        return total;
    }
    static boolean hostile(LivingEntity mob){return mob instanceof Enemy;}
    static final Item[] FALLBACK={Items.IRON_SWORD,Items.IRON_AXE,Items.BOW,Items.IRON_HELMET,Items.IRON_CHESTPLATE,Items.IRON_LEGGINGS,Items.IRON_BOOTS,Items.CROSSBOW};

    @SubscribeEvent public void clone(PlayerEvent.Clone event){PlayerProfile.copy(event.getOriginal(),event.getEntity());}
    @SubscribeEvent public void commands(RegisterCommandsEvent event){Commands.register(event.getDispatcher());}
    @SubscribeEvent public void rightClick(PlayerInteractEvent.RightClickItem event){
        if(event.getHand()==InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player){
            var profile=new PlayerProfile(player);
            // Normal bows, crossbows and tools retain their native right-click behavior.
            if(player.getMainHandItem().is(EndlessAscendancy.FOCUS.get())
                && player.getMainHandItem().is(WeaponTags.of(profile.selectedSkill().weapon()))){
                SkillCaster.cast(player);
                event.setCanceled(true);
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public void incoming(LivingIncomingDamageEvent event){
        if(!EndlessAscendancy.ENABLE_AFFIXES.get()&&!EndlessAscendancy.ENABLE_MASTERY.get())return;
        double amount=event.getAmount(), original=amount;
        if(amount<=0||!Double.isFinite(amount))return;
        if(event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof Enemy){
            amount*=1-totals(player).get(Stat.GUARD);
        }else if(hostile(event.getEntity()) && event.getSource().getEntity() instanceof ServerPlayer player && !SkillCaster.isCasting(player)){
            var stats=totals(player);amount*=1+stats.get(Stat.POWER);
            if(player.getRandom().nextDouble()<stats.get(Stat.CRITICAL))amount*=1.5;
        }
        if(amount!=original)event.setAmount((float)Math.min(Float.MAX_VALUE,amount));
    }
    @SubscribeEvent public void postDamage(LivingDamageEvent.Post event){
        if(!hostile(event.getEntity()) || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getNewDamage()<=0)return;
        double leech=totals(player).get(Stat.LEECH);
        if(leech>0)player.heal((float)Math.min(event.getNewDamage()*leech,player.getMaxHealth()*.08));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void death(LivingDeathEvent event){
        if(!hostile(event.getEntity()) || !(event.getSource().getEntity() instanceof ServerPlayer player))return;
        var profile=new PlayerProfile(player);
        var stats=totals(player);
        long xp=Math.round((8+Math.min(1000,event.getEntity().getMaxHealth()*.8))*(1+stats.get(Stat.EXPERIENCE)));
        int levelups=profile.awardXp(xp);
        profile.awardEssence(1);
        float heal=(float)(player.getMaxHealth()*stats.get(Stat.RECOVERY));
        if(heal>0)player.heal(heal);
        if(levelups>0)player.sendSystemMessage(Component.literal("Ascendancy level "+profile.level()+"! Mastery points available: "+Mastery.available(profile.level(),profile.masteryRanks())).withStyle(ChatFormatting.GOLD));
        if(EndlessAscendancy.ENABLE_CONTRACTS.get()&&profile.contractActive()){
            var contract=profile.contract();
            long time=Math.floorMod(player.serverLevel().getDayTime(),24000L);
            boolean match=switch(contract.objective()){
                case HOSTILES -> true;
                case UNDERGROUND -> event.getEntity().getY()<32;
                case NIGHT -> time>=13000 && time<23000;
                case SKILL_KILLS -> SkillCaster.isCasting(player);
            };
            if(match && profile.incrementContract()>=contract.target()){
                profile.awardXp(contract.rewardXp());profile.awardEssence(contract.rewardEssence());profile.advanceContract();
                player.sendSystemMessage(Component.literal("Contract completed! Rank "+profile.rank()+" unlocked. Use /ea challenge start for another.").withStyle(ChatFormatting.GREEN));
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void drops(LivingDropsEvent event){
        if(!EndlessAscendancy.ENABLE_AFFIXES.get()||!hostile(event.getEntity())||
           !(event.getSource().getEntity() instanceof ServerPlayer player)||
           !player.serverLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))return;
        var random=new SplittableRandom(player.getRandom().nextLong());
        if(random.nextDouble()>=Math.min(1,EndlessAscendancy.GEAR_CHANCE.get()+totals(player).get(Stat.LUCK)))return;
        var profile=new PlayerProfile(player);
        int gearRank=(int)Math.min(Progression.MAX_LEVEL,(long)profile.level()+profile.rank()-1);
        // Prefer existing drops, including third-party equipment, and never replace other custom components.
        for(var entity:event.getDrops()){
            var item=entity.getItem();
            if(GearData.eligible(item)&&GearData.read(item)==null){
                GearData.write(item,Affixes.generate(gearRank,random));return;
            }
        }
        if(EndlessAscendancy.FALLBACK_DROPS.get()){
            var item=new ItemStack(FALLBACK[random.nextInt(FALLBACK.length)]);
            GearData.write(item,Affixes.generate(gearRank,random));
            var mob=event.getEntity();
            ItemEntity drop=new ItemEntity(mob.level(),mob.getX(),mob.getY(),mob.getZ(),item);
            drop.setDefaultPickUpDelay();event.getDrops().add(drop);
        }
    }
    @SubscribeEvent public void tooltip(ItemTooltipEvent event){
        var gear=GearData.read(event.getItemStack());if(gear==null)return;
        var color=switch(gear.rarity()){
            case TEMPERED -> ChatFormatting.GREEN; case RARE -> ChatFormatting.AQUA;
            case EXALTED -> ChatFormatting.LIGHT_PURPLE; case MYTHIC -> ChatFormatting.GOLD;
        };
        event.getToolTip().add(Component.literal(gear.rarity()+" • Gear rank "+gear.rank()).withStyle(color));
        for(var roll:gear.rolls()){
            String prefix=switch(roll.stat()){
                case GUARD,HASTE,EFFICIENCY -> ""; default -> "+";
            };
            event.getToolTip().add(Component.literal(String.format(Locale.ROOT,"%s%.1f%% %s %s",prefix,roll.value()*100,roll.stat().label,roll.condition().label)).withStyle(ChatFormatting.GRAY));
        }
    }
}
