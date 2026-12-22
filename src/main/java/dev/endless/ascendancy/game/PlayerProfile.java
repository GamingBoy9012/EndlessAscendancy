package dev.endless.ascendancy.game;

import dev.endless.ascendancy.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

final class PlayerProfile {
    static final String KEY="endless_ascendancy_profile";
    private final CompoundTag data;
    private final ServerPlayer player;
    PlayerProfile(ServerPlayer player){
        this.player=player;
        CompoundTag root=player.getPersistentData();
        if(!root.contains(KEY)){
            CompoundTag fresh=new CompoundTag();
            fresh.putInt("schema",1); fresh.putInt("level",1); fresh.putInt("rank",1);
            fresh.putString("class","VANGUARD");fresh.putInt("skill_index",0);
            fresh.putLong("seed",player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits());
            fresh.putDouble("mana",100); fresh.putLong("mana_clock",clock());
            root.put(KEY,fresh);
        }
        data=root.getCompound(KEY);
    }
    static void copy(Player source,Player destination){
        if(source.getPersistentData().contains(KEY)) destination.getPersistentData().put(KEY,source.getPersistentData().getCompound(KEY).copy());
    }
    private long clock(){return player.getServer().overworld().getGameTime();}
    int level(){return Math.clamp(data.getInt("level"),1,Progression.MAX_LEVEL);}
    long xp(){return Math.max(0,data.getLong("xp"));}
    long essence(){return Math.max(0,data.getLong("essence"));}
    int rank(){return Math.clamp(data.getInt("rank"),1,Progression.MAX_LEVEL);}
    int kills(){return Math.max(0,data.getInt("contract_kills"));}
    boolean contractActive(){return data.getBoolean("contract_active");}
    void setContractActive(boolean active){data.putBoolean("contract_active",active);}
    Challenges.Spec contract(){return Challenges.generate(data.getLong("seed"),rank());}
    void advanceContract(){data.putInt("rank",Math.min(Progression.MAX_LEVEL,rank()+1)); data.putInt("contract_kills",0);setContractActive(false);}
    int incrementContract(){int k=Math.min(Integer.MAX_VALUE-1,kills())+1;data.putInt("contract_kills",k);return k;}
    void awardEssence(long amount){long old=essence();data.putLong("essence",amount>Long.MAX_VALUE-old?Long.MAX_VALUE:old+amount);}
    boolean spendEssence(long amount){if(essence()<amount)return false;data.putLong("essence",essence()-amount);return true;}
    int awardXp(long amount){var next=Progression.addXp(level(),xp(),amount);data.putInt("level",next.level());data.putLong("xp",next.xp());return next.levelsGained();}
    Classes.Archetype archetype(){
        try{return Classes.Archetype.parse(data.getString("class"));}
        catch(IllegalArgumentException ignored){return Classes.Archetype.VANGUARD;}
    }
    int skillIndex(){return Math.floorMod(data.getInt("skill_index"),archetype().skills().size());}
    Classes.Skill selectedSkill(){return archetype().skill(skillIndex());}
    void selectClass(Classes.Archetype archetype){data.putString("class",archetype.name());data.putInt("skill_index",0);}
    void selectSkill(int index){data.putInt("skill_index",Math.floorMod(index,archetype().skills().size()));}
    Skills.Pattern skill(){return selectedSkill().pattern();}
    double mana(){long now=clock(),last=data.getLong("mana_clock");
        double value=Math.clamp(data.getDouble("mana")+Math.max(0,now-last)*.16,0,100);
        data.putDouble("mana",value);data.putLong("mana_clock",now);return value;}
    private static final String MASTERY="mastery";
    int[] masteryRanks(){
        var nodes=Mastery.Node.values();
        int[] raw=new int[nodes.length];
        if(data.contains(MASTERY)){
            var ranks=data.getCompound(MASTERY);
            for(var node:nodes)raw[node.ordinal()]=ranks.getInt(node.id());
        }
        return Mastery.sanitize(level(),raw);
    }
    boolean allocateMastery(Mastery.Node node){
        int[] ranks=masteryRanks();
        if(!Mastery.canAllocate(level(),ranks,node))return false;
        ranks[node.ordinal()]++;
        CompoundTag saved=new CompoundTag();
        for(var n:Mastery.Node.values())if(ranks[n.ordinal()]>0)saved.putInt(n.id(),ranks[n.ordinal()]);
        data.put(MASTERY,saved);
        return true;
    }
    void refundMastery(){data.remove(MASTERY);}
    void addMastery(Affixes.Totals totals){
        if(data.contains(MASTERY))Mastery.contribute(totals,masteryRanks());
    }
    boolean allowNetworkInput(String name,int interval){
        long now=clock();
        if(data.contains(name)&&now>=data.getLong(name)&&now-data.getLong(name)<interval)return false;
        data.putLong(name,now);
        return true;
    }
    long cooldownLeft(){return Math.max(0,data.getLong("ready_at")-clock());}
    boolean payCast(int mana,int cooldown){
        if(cooldownLeft()>0 || mana()<mana)return false;
        data.putDouble("mana",Math.max(0,data.getDouble("mana")-mana));
        data.putLong("ready_at",clock()+Math.max(1,cooldown));return true;
    }
}
