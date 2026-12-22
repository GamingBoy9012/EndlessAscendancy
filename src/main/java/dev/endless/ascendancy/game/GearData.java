package dev.endless.ascendancy.game;

import dev.endless.ascendancy.core.Affixes;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;

final class GearData {
    private static final String KEY="endless_ascendancy_gear";
    static boolean eligible(ItemStack stack){return !stack.isEmpty() && stack.isDamageableItem() && stack.getCount()==1;}
    static Affixes.Gear read(ItemStack stack){
        CustomData custom=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY);
        if(!custom.contains(KEY))return null;
        CompoundTag root=custom.copyTag();
        if(!root.contains(KEY,Tag.TAG_COMPOUND))return null;
        CompoundTag tag=root.getCompound(KEY);
        if(tag.getInt("schema")!=1)return null;
        try{
            var rarity=Affixes.Rarity.valueOf(tag.getString("rarity"));
            ListTag entries=tag.getList("rolls",Tag.TAG_COMPOUND);
            if(entries.isEmpty()||entries.size()>rarity.slots)return null;
            var rolls=new ArrayList<Affixes.Roll>(entries.size());
            var used=EnumSet.noneOf(Affixes.Stat.class);
            for(int i=0;i<entries.size();i++){
                CompoundTag row=entries.getCompound(i);
                var stat=Affixes.Stat.valueOf(row.getString("stat"));
                if(!used.add(stat))return null;
                rolls.add(new Affixes.Roll(stat,Affixes.Condition.valueOf(row.getString("condition")),row.getInt("bp")));
            }
            return new Affixes.Gear(tag.getInt("rank"),rarity,rolls);
        }catch(IllegalArgumentException ex){return null;}
    }
    static void write(ItemStack stack,Affixes.Gear gear){
        // Preserve every custom data key owned by vanilla and other mods.
        CompoundTag root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        CompoundTag tag=new CompoundTag();tag.putInt("schema",1);tag.putInt("rank",gear.rank());tag.putString("rarity",gear.rarity().name());
        ListTag list=new ListTag();
        for(var roll:gear.rolls()){
            CompoundTag entry=new CompoundTag();entry.putString("stat",roll.stat().name());
            entry.putString("condition",roll.condition().name());entry.putInt("bp",roll.basisPoints());list.add(entry);
        }
        tag.put("rolls",list);root.put(KEY,tag);stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
    }
    static Affixes.Totals totals(Player player){
        var ctx=new Affixes.Context(player.getHealth()/Math.max(1,player.getMaxHealth()),player.isSprinting(),player.isCrouching(),!player.onGround());
        var stats=new Affixes.Totals();
        for(var item:player.getArmorSlots())add(stats,item,ctx);
        add(stats,player.getMainHandItem(),ctx); add(stats,player.getOffhandItem(),ctx);
        return stats;
    }
    private static void add(Affixes.Totals stats,ItemStack stack,Affixes.Context ctx){
        if(stack.isEmpty()||!stack.has(DataComponents.CUSTOM_DATA))return;
        var gear=read(stack);if(gear!=null)stats.add(gear,ctx);
    }
}
