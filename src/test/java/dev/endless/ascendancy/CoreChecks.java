package dev.endless.ascendancy;

import dev.endless.ascendancy.core.*;
import java.util.*;

public final class CoreChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        var random=new SplittableRandom(1234567);
        int count=0;
        Set<String> identities=new HashSet<>();
        for(int i=0;i<100000;i++){
            var gear=Affixes.generate(1+i%10000,random);
            check(gear.rolls().size()==gear.rarity().slots,"rarity budget");
            var unique=new HashSet<Affixes.Stat>();
            for(var roll:gear.rolls()){
                check(unique.add(roll.stat()),"duplicate stat");
                check(roll.value()>0&&roll.value()<=roll.stat().cap,"magnitude bounds");
                identities.add(roll.id());count++;
            }
        }
        check(identities.size()==Affixes.identityCount(),"all affix identities generated");
        var wounded=new Affixes.Context(.3f,false,false,false);
        var healthy=new Affixes.Context(.9f,false,false,false);
        var gear=new Affixes.Gear(1,Affixes.Rarity.TEMPERED,List.of(new Affixes.Roll(Affixes.Stat.POWER,Affixes.Condition.WOUNDED,1000)));
        var totals=new Affixes.Totals();totals.add(gear,wounded);
        check(Math.abs(totals.get(Affixes.Stat.POWER)-.1)<.0001,"condition applied");
        totals=new Affixes.Totals();totals.add(gear,healthy);
        check(totals.get(Affixes.Stat.POWER)==0,"condition inactive");
        Set<String> patterns=new HashSet<>();
        for(var form:Skills.Form.values())for(var element:Skills.Element.values())for(var tempo:Skills.Tempo.values())for(var rune:Skills.Rune.values()){
            var pattern=new Skills.Pattern(form,element,tempo,rune);
            check(patterns.add(pattern.id()),"duplicate skill id");
            var split=pattern.id().split(" ");
            check(pattern.equals(Skills.Pattern.parse(split[0],split[1],split[2],split[3])),"skill round trip");
            check(pattern.mana()>0&&pattern.cooldown()>0&&pattern.damage(1,false)>0,"valid skill");
        }
        check(patterns.size()==Skills.combinationCount(),"skill catalog count");
        check(Classes.Archetype.values().length==4,"four unique classes");
        check(Classes.skillCount()==12,"three fixed skills per class");
        var classWeapons=EnumSet.noneOf(Classes.WeaponTag.class);
        for(var archetype:Classes.Archetype.values()){
            check(classWeapons.add(archetype.weapon()),"class weapon identity");
            check(archetype.skills().size()==3,"fixed class skill count");
            for(var skill:archetype.skills()){
                check(skill.weapon()==archetype.weapon(),"skill weapon tag matches class");
                check(skill.name()!=null&&!skill.name().isBlank(),"skill has a name");
            }
        }
        int[] raw=new int[Mastery.Node.values().length];
        check(!Mastery.canAllocate(1,raw,Mastery.Node.SHARPENED_EDGE),"no starting points");
        check(Mastery.canAllocate(2,raw,Mastery.Node.SHARPENED_EDGE),"level earns point");
        check(!Mastery.canAllocate(100,raw,Mastery.Node.KEEN_FOCUS),"prerequisite gate");
        raw[Mastery.Node.SHARPENED_EDGE.ordinal()]=3;
        check(Mastery.canAllocate(5,raw,Mastery.Node.KEEN_FOCUS),"branch unlock");
        check(!Mastery.canAllocate(100,raw,Mastery.Node.WAR_RHYTHM),"capstone gate");
        raw[Mastery.Node.KEEN_FOCUS.ordinal()]=4;
        raw[Mastery.Node.HEAVY_HAND.ordinal()]=1;
        check(Mastery.canAllocate(10,raw,Mastery.Node.WAR_RHYTHM),"capstone unlock");
        raw[Mastery.Node.WAR_RHYTHM.ordinal()]=Integer.MAX_VALUE;
        int[] normalized=Mastery.sanitize(10,raw);
        check(Mastery.spent(normalized)==9&&Mastery.rank(normalized,Mastery.Node.WAR_RHYTHM)==1,"budget and rank normalization");
        check(Mastery.available(10,normalized)==0,"spent budget");
        var masteryTotals=new Affixes.Totals();Mastery.contribute(masteryTotals,normalized);
        check(Math.abs(masteryTotals.get(Affixes.Stat.POWER)-.079)<.00001,"mastery stat integration");
        check(Mastery.spent(new int[Mastery.Node.values().length])==0,"full refund");
        var level=Progression.addXp(1,0,70);check(level.level()==2&&level.xp()==0,"level boundary");
        level=Progression.addXp(1,0,159);check(level.level()==2&&level.xp()==89,"carry XP");
        level=Progression.addXp(1,0,160);check(level.level()==3&&level.xp()==0,"multiple level gain");
        level=Progression.addXp(1,0,Long.MAX_VALUE);check(level.level()>10000000&&level.xp()<Progression.threshold(level.level()),"overflow safe XP");
        for(int i=1;i<=10000;i++){
            var challenge=Challenges.generate(5,i);
            check(challenge.equals(Challenges.generate(5,i)),"deterministic challenge");
            check(challenge.target()>0&&challenge.rewardEssence()>0,"challenge values");
        }
        System.out.println("PASS: 100,000 gear generations ("+count+" rolls), "+identities.size()+" affix identities, "+patterns.size()+" skill patterns, "+Classes.skillCount()+" fixed class skills, 10,000 challenge ranks, mastery prerequisites, point budget and contribution math, XP overflow and affix predicates.");
    }
}
