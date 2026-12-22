package dev.endless.ascendancy.game;

import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.core.Affixes.Stat;
import dev.endless.ascendancy.core.Skills;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

final class SkillCaster {
    private static final ThreadLocal<ServerPlayer> CASTING=new ThreadLocal<>();
    static boolean isCasting(ServerPlayer player){return CASTING.get()==player;}
    static int cast(ServerPlayer player){
        if(!EndlessAscendancy.ENABLE_SKILLS.get())return fail(player,"Skills are disabled.");
        if(!player.isAlive()||player.isSpectator())return 0;
        var profile=new PlayerProfile(player);
        var skill=profile.skill();
        var required=profile.selectedSkill().weapon();
        if(!player.getMainHandItem().is(WeaponTags.of(required)))
            return fail(player,"This skill requires a "+required.display()+" weapon in your main hand.");
        var totals=GameHooks.totals(player);
        int mana=Math.max(1,(int)Math.ceil(skill.mana()*(1-totals.get(Stat.EFFICIENCY))));
        int cooldown=Math.max(1,(int)Math.ceil(skill.cooldown()*(1-totals.get(Stat.HASTE))));
        if(profile.cooldownLeft()>0)return fail(player,"Skill is recharging.");
        if(profile.mana()<mana)return fail(player,"Not enough mana.");
        double range=skill.range(), rangeSq=range*range;
        Vec3 eye=player.getEyePosition(),look=player.getLookAngle();
        var candidates=player.serverLevel().getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(range),
            mob->mob instanceof Enemy && mob.isAlive() && mob.distanceToSqr(player)<=rangeSq
                && (skill.form()==Skills.Form.NOVA ||
                    mob.getEyePosition().subtract(eye).normalize().dot(look)>=skill.form().dot));
        // Only a short-range query per successful input, no world scans or background tick.
        candidates.sort(Comparator.comparingDouble(mob->mob.distanceToSqr(player)));
        var targets=candidates.stream().limit(48).filter(player::hasLineOfSight).limit(skill.form().targets).toList();
        if(targets.isEmpty())return fail(player,"No hostile target in range.");
        if(!profile.payCast(mana,cooldown))return 0;
        int hits=0;float drain=0;
        ServerPlayer previous=CASTING.get();
        CASTING.set(player);
        try{
            for(var target:targets){
                float damage=(float)(skill.damage(profile.level(),target.getHealth()<target.getMaxHealth()*.5f)
                    *(1+totals.get(Stat.SPELL_POWER)));
                if(!target.hurt(player.damageSources().playerAttack(player),damage))continue;
                hits++;
                switch(skill.element()){
                    case FORCE -> {}
                    case EMBER -> target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(),100));
                    case FROST -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,80,1),player);
                    case VENOM -> target.addEffect(new MobEffectInstance(MobEffects.POISON,100,0),player);
                    case DRAIN -> drain+=damage*.12f;
                }
            }
        }finally{if(previous==null)CASTING.remove();else CASTING.set(previous);}
        if(drain>0)player.heal(Math.min(drain,player.getMaxHealth()*.12f));
        player.displayClientMessage(Component.literal("Skill: "+profile.selectedSkill().name()+" | hit "+hits+" | Mana "+(int)profile.mana()+"/100"),true);
        return hits;
    }
    private static int fail(ServerPlayer player,String message){player.displayClientMessage(Component.literal(message),true);return 0;}
}
