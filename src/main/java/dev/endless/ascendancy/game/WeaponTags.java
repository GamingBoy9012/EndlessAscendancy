package dev.endless.ascendancy.game;

import dev.endless.ascendancy.core.Classes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

final class WeaponTags {
    private WeaponTags(){}
    static TagKey<Item> of(Classes.WeaponTag weapon){
        return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("endless_ascendancy",weapon.path()));
    }
}
