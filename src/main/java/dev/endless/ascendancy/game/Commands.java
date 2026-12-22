package dev.endless.ascendancy.game;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.core.*;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import static net.minecraft.commands.Commands.*;

final class Commands {
    static void register(CommandDispatcher<CommandSourceStack> dispatcher){
        LiteralArgumentBuilder<CommandSourceStack> root=literal("ea")
            .executes(c->help(c.getSource().getPlayerOrException()))
            .then(literal("profile").executes(c->profile(c.getSource().getPlayerOrException())))
            .then(literal("stats").executes(c->stats(c.getSource().getPlayerOrException())))
            .then(literal("infuse").executes(c->infuse(c.getSource().getPlayerOrException())))
            .then(literal("cast").executes(c->SkillCaster.cast(c.getSource().getPlayerOrException())))
            .then(literal("challenge")
                .executes(c->challenge(c.getSource().getPlayerOrException(),false))
                .then(literal("start").executes(c->challenge(c.getSource().getPlayerOrException(),true)))
                .then(literal("pause").executes(c->{var p=c.getSource().getPlayerOrException();new PlayerProfile(p).setContractActive(false);return tell(p,"Contract paused. Progress retained.");})))
            .then(literal("skill")
                .executes(c->skillInfo(c.getSource().getPlayerOrException()))
                .then(literal("set")
                    .then(argument("form",StringArgumentType.word()).suggests((c,b)->suggest(b,Skills.Form.values()))
                        .then(argument("element",StringArgumentType.word()).suggests((c,b)->suggest(b,Skills.Element.values()))
                            .then(argument("tempo",StringArgumentType.word()).suggests((c,b)->suggest(b,Skills.Tempo.values()))
                                .then(argument("rune",StringArgumentType.word()).suggests((c,b)->suggest(b,Skills.Rune.values()))
                                    .executes(c->{
                                        var player=c.getSource().getPlayerOrException();
                                        try{
                                            var pattern=Skills.Pattern.parse(StringArgumentType.getString(c,"form"),StringArgumentType.getString(c,"element"),StringArgumentType.getString(c,"tempo"),StringArgumentType.getString(c,"rune"));
                                            new PlayerProfile(player).setSkill(pattern);
                                            return tell(player,"Equipped "+pattern.id());
                                        }catch(IllegalArgumentException e){return tell(player,"Invalid skill components. Use tab completion or /ea skill.");}
                                    })))))));
        dispatcher.register(root);
    }
    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(com.mojang.brigadier.suggestion.SuggestionsBuilder b,Enum<?>[] values){
        for(var value:values){String name=value.name().toLowerCase(Locale.ROOT);if(name.startsWith(b.getRemainingLowerCase()))b.suggest(name);}
        return b.buildFuture();
    }
    private static int tell(ServerPlayer p,String message){p.sendSystemMessage(Component.literal(message));return 1;}
    private static int help(ServerPlayer p){
        return tell(p,"Endless Ascendancy: /ea profile | /ea stats | /ea infuse | /ea skill | /ea cast | /ea challenge start");
    }
    private static int profile(ServerPlayer p){
        var profile=new PlayerProfile(p);
        return tell(p,"Ascendancy level "+profile.level()+" | XP "+profile.xp()+"/"+Progression.threshold(profile.level())
            +" | Essence "+profile.essence()+" | Rank "+profile.rank()+" | Mana "+(int)profile.mana()+"/100");
    }
    private static int stats(ServerPlayer p){
        var stats=GameHooks.totals(p);StringBuilder message=new StringBuilder("Active equipment bonuses:");
        for(var s:Affixes.Stat.values())if(stats.get(s)>0)message.append("\n").append(s.label).append(": ").append(String.format(Locale.ROOT,"%.1f%%",stats.get(s)*100));
        return tell(p,message.toString());
    }
    private static int infuse(ServerPlayer p){
        if(!EndlessAscendancy.ENABLE_AFFIXES.get())return tell(p,"Affixes are disabled.");
        var item=p.getMainHandItem();
        if(!GearData.eligible(item))return tell(p,"Hold a single damageable equipment item.");
        var profile=new PlayerProfile(p);
        // Reforging always costs essence. No free generation loop or operator permissions needed.
        if(!profile.spendEssence(8))return tell(p,"Infusion costs 8 essence, earned from hostile kills and contracts.");
        int rank=(int)Math.min(Progression.MAX_LEVEL,(long)profile.level()+profile.rank()-1);
        var gear=Affixes.generate(rank,new java.util.SplittableRandom(p.getRandom().nextLong()));
        GearData.write(item,gear);
        return tell(p,"Infused "+gear.rarity()+" gear, rank "+gear.rank()+".");
    }
    private static int challenge(ServerPlayer p,boolean start){
        if(!EndlessAscendancy.ENABLE_CONTRACTS.get())return tell(p,"Contracts are disabled.");
        var profile=new PlayerProfile(p);var spec=profile.contract();
        if(start)profile.setContractActive(true);
        String objective=switch(spec.objective()){
            case HOSTILES -> "Kill hostile mobs";case UNDERGROUND -> "Kill hostiles below Y=32";
            case NIGHT -> "Kill hostiles at night";case SKILL_KILLS -> "Kill hostiles with a direct skill hit";
        };
        return tell(p,"Contract "+spec.rank()+" ["+(profile.contractActive()?"active":"paused")+"] "+objective+": "+profile.kills()+"/"+spec.target()+" | Rewards "+spec.rewardXp()+" XP, "+spec.rewardEssence()+" essence");
    }
    private static int skillInfo(ServerPlayer p){
        var pattern=new PlayerProfile(p).skill();
        tell(p,"Current skill: "+pattern.id()+" | Range "+pattern.range()+" | Mana "+pattern.mana()+" | Cooldown "+pattern.cooldown()+" ticks");
        tell(p,"/ea skill set <bolt|fan|nova> <force|ember|frost|venom|drain> <rapid|balanced|heavy> <amplify|economize|reach|execute>");
        return tell(p,"Craft an Invocation Focus and right click in the air to cast; /ea cast is an alternative.");
    }
}
