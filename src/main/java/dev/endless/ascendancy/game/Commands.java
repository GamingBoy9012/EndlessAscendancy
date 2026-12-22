package dev.endless.ascendancy.game;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.core.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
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
            .then(literal("class")
                .executes(c->classMenu(c.getSource().getPlayerOrException()))
                .then(literal("choose").then(argument("name",StringArgumentType.word()).suggests((c,b)->suggest(b,Classes.Archetype.values()))
                    .executes(c->chooseClass(c.getSource().getPlayerOrException(),StringArgumentType.getString(c,"name"))))))
            .then(literal("infuse").executes(c->infuse(c.getSource().getPlayerOrException())))
            .then(literal("cast").executes(c->SkillCaster.cast(c.getSource().getPlayerOrException())))
            .then(literal("challenge")
                .executes(c->challenge(c.getSource().getPlayerOrException(),false))
                .then(literal("start").executes(c->challenge(c.getSource().getPlayerOrException(),true)))
                .then(literal("pause").executes(c->{var p=c.getSource().getPlayerOrException();new PlayerProfile(p).setContractActive(false);return tell(p,"Contract paused. Progress retained.");})))
            .then(literal("skill")
                .executes(c->skillInfo(c.getSource().getPlayerOrException()))
                .then(literal("next").executes(c->nextSkill(c.getSource().getPlayerOrException())))
                .then(literal("select").then(argument("index",com.mojang.brigadier.arguments.IntegerArgumentType.integer(1,3))
                    .executes(c->selectSkill(c.getSource().getPlayerOrException(),com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c,"index"))))));
        dispatcher.register(root);
    }
    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(com.mojang.brigadier.suggestion.SuggestionsBuilder b,Enum<?>[] values){
        for(var value:values){String name=value.name().toLowerCase(Locale.ROOT);if(name.startsWith(b.getRemainingLowerCase()))b.suggest(name);}
        return b.buildFuture();
    }
    private static int tell(ServerPlayer p,String message){p.sendSystemMessage(Component.literal(message));return 1;}
    private static int help(ServerPlayer p){
        return tell(p,"Endless Ascendancy: /ea profile | /ea class | /ea skill next | /ea cast | /ea stats | /ea infuse | /ea challenge start");
    }
    private static int profile(ServerPlayer p){
        var profile=new PlayerProfile(p);
        return tell(p,"Ascendancy level "+profile.level()+" | XP "+profile.xp()+"/"+Progression.threshold(profile.level())
            +" | Essence "+profile.essence()+" | Rank "+profile.rank()+" | Mana "+(int)profile.mana()+"/100 | Mastery points "+Mastery.available(profile.level(),profile.masteryRanks()));
    }
    private static int stats(ServerPlayer p){
        var stats=GameHooks.totals(p);StringBuilder message=new StringBuilder("Active character bonuses:");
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
    private static int classMenu(ServerPlayer p){
        var profile=new PlayerProfile(p);
        p.sendSystemMessage(Component.literal("Choose your class — each class has a fixed three-skill kit:").withStyle(ChatFormatting.GOLD));
        for(var archetype:Classes.Archetype.values()){
            var line=Component.literal(archetype.title()+" — "+archetype.description()+" [Select]");
            line=line.withStyle(style->style.withColor(archetype==profile.archetype()?ChatFormatting.GREEN:ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/ea class choose "+archetype.name().toLowerCase(Locale.ROOT))));
            p.sendSystemMessage(line);
        }
        return skillInfo(p);
    }
    private static int chooseClass(ServerPlayer p,String name){
        try{
            var archetype=Classes.Archetype.parse(name);
            new PlayerProfile(p).selectClass(archetype);
            p.sendSystemMessage(Component.literal("Class selected: "+archetype.title()+". Your active skill is "+archetype.skill(0).name()+".").withStyle(ChatFormatting.GREEN));
            return classMenu(p);
        }catch(IllegalArgumentException e){return tell(p,"Unknown class. Use /ea class and click one of its choices.");}
    }
    private static int nextSkill(ServerPlayer p){
        var profile=new PlayerProfile(p);
        profile.selectSkill(profile.skillIndex()+1);
        var skill=profile.selectedSkill();
        return tell(p,"Active skill: "+skill.name()+" — requires #endless_ascendancy:"+skill.weapon().path());
    }
    private static int selectSkill(ServerPlayer p,int oneBased){
        var profile=new PlayerProfile(p);
        if(oneBased>profile.archetype().skills().size())return tell(p,"That skill slot is not in this class kit.");
        profile.selectSkill(oneBased-1);
        return skillInfo(p);
    }
    private static int skillInfo(ServerPlayer p){
        var profile=new PlayerProfile(p);
        var skill=profile.selectedSkill();
        p.sendSystemMessage(Component.literal("Class: "+profile.archetype().title()+" | active skill "+(profile.skillIndex()+1)+"/"+profile.archetype().skills().size()+": "+skill.name()).withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.literal(skill.description()+" | weapon tag #endless_ascendancy:"+skill.weapon().path()));
        for(int i=0;i<profile.archetype().skills().size();i++){
            final int slot=i;
            var option=profile.archetype().skill(slot);
            var line=Component.literal((i==profile.skillIndex()?"▶ ":"")+"["+(i+1)+"] "+option.name()+" — "+option.description());
            line=line.withStyle(style->style.withColor(slot==profile.skillIndex()?ChatFormatting.GREEN:ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/ea skill select "+(slot+1))));
            p.sendSystemMessage(line);
        }
        return tell(p,"Hold a matching tagged weapon and press Z, X or C, or use /ea cast. Press K for the RPG hub.");
    }
}
