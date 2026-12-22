package dev.endless.ascendancy.game;

import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.core.Affixes;
import dev.endless.ascendancy.core.Classes;
import dev.endless.ascendancy.core.Progression;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Small, fixed-size protocol. The server owns all character values and cast decisions. */
public final class RpgNetwork {
    public static final int INSPECT=0, CHOOSE_CLASS=1, SELECT_SKILL=2, CAST_SLOT=3;
    private RpgNetwork(){}
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name){
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(EndlessAscendancy.ID,name));
    }
    public record Action(int operation,int value) implements CustomPacketPayload {
        public static final Type<Action> TYPE=RpgNetwork.type("rpg_action");
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=new StreamCodec<>(){
            @Override public Action decode(RegistryFriendlyByteBuf b){return new Action(b.readVarInt(),b.readVarInt());}
            @Override public void encode(RegistryFriendlyByteBuf b,Action a){b.writeVarInt(a.operation);b.writeVarInt(a.value);}
        };
        @Override public Type<Action> type(){return TYPE;}
    }
    public record Snapshot(int archetype,int slot,int level,long xp,long nextXp,long essence,int rank,
        int mana,long cooldown,boolean weaponReady,int contractKills,int contractTarget,boolean contractActive,
        double[] bonuses) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE=RpgNetwork.type("rpg_snapshot");
        public static final StreamCodec<RegistryFriendlyByteBuf,Snapshot> CODEC=new StreamCodec<>(){
            @Override public Snapshot decode(RegistryFriendlyByteBuf b){
                int c=b.readVarInt(),s=b.readVarInt(),l=b.readVarInt();
                long xp=b.readVarLong(),next=b.readVarLong(),essence=b.readVarLong();
                int rank=b.readVarInt(),mana=b.readVarInt();long cooldown=b.readVarLong();
                boolean ready=b.readBoolean();int kills=b.readVarInt(),target=b.readVarInt();boolean active=b.readBoolean();
                double[] bonuses=new double[Affixes.Stat.values().length];
                for(int i=0;i<bonuses.length;i++)bonuses[i]=b.readDouble();
                return new Snapshot(c,s,l,xp,next,essence,rank,mana,cooldown,ready,kills,target,active,bonuses);
            }
            @Override public void encode(RegistryFriendlyByteBuf b,Snapshot s){
                b.writeVarInt(s.archetype);b.writeVarInt(s.slot);b.writeVarInt(s.level);
                b.writeVarLong(s.xp);b.writeVarLong(s.nextXp);b.writeVarLong(s.essence);
                b.writeVarInt(s.rank);b.writeVarInt(s.mana);b.writeVarLong(s.cooldown);
                b.writeBoolean(s.weaponReady);b.writeVarInt(s.contractKills);b.writeVarInt(s.contractTarget);b.writeBoolean(s.contractActive);
                for(double bonus:s.bonuses)b.writeDouble(bonus);
            }
        };
        @Override public Type<Snapshot> type(){return TYPE;}
        public Classes.Archetype characterClass(){return Classes.Archetype.values()[Math.clamp(archetype,0,Classes.Archetype.values().length-1)];}
        public double bonus(Affixes.Stat stat){return bonuses[stat.ordinal()];}
    }
    // This cache contains only the client's last server response, never authoritative state.
    // It lives in a common class so the dedicated server need not load Minecraft client types.
    private static volatile Snapshot view;
    public static Snapshot view(){return view;}
    public static void clearView(){view=null;}
    public static void register(RegisterPayloadHandlersEvent event){
        var registrar=event.registrar("3");
        registrar.playToServer(Action.TYPE,Action.CODEC,(message,context)->{
            if(!(context.player() instanceof ServerPlayer player))return;
            handle(player,message);
        });
        registrar.playToClient(Snapshot.TYPE,Snapshot.CODEC,(message,context)->view=message);
    }
    private static void handle(ServerPlayer player,Action a){
        if(!player.isAlive()||player.isSpectator())return;
        var profile=new PlayerProfile(player);
        if(a.operation==INSPECT){
            if(profile.allowNetworkInput("snapshot_tick",5))send(player,profile);
            return;
        }
        if(!profile.allowNetworkInput("action_tick",2))return;
        switch(a.operation){
            case CHOOSE_CLASS -> {
                var classes=Classes.Archetype.values();
                if(a.value<0||a.value>=classes.length)return;
                profile.selectClass(classes[a.value]);
            }
            case SELECT_SKILL,CAST_SLOT -> {
                if(a.value<0||a.value>=profile.archetype().skills().size())return;
                profile.selectSkill(a.value);
                if(a.operation==CAST_SLOT){SkillCaster.cast(player);return;}
            }
            default -> {return;}
        }
        send(player,profile);
    }
    private static void send(ServerPlayer player,PlayerProfile profile){
        var total=GameHooks.totals(player);
        var values=Affixes.Stat.values();
        double[] bonuses=new double[values.length];
        for(var stat:values)bonuses[stat.ordinal()]=total.get(stat);
        PacketDistributor.sendToPlayer(player,new Snapshot(profile.archetype().ordinal(),profile.skillIndex(),profile.level(),
            profile.xp(),Progression.threshold(profile.level()),profile.essence(),profile.rank(),(int)profile.mana(),
            profile.cooldownLeft(),player.getMainHandItem().is(WeaponTags.of(profile.selectedSkill().weapon())),
            profile.kills(),profile.contract().target(),profile.contractActive(),bonuses));
    }
}
