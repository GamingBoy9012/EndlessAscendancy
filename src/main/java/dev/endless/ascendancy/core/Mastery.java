package dev.endless.ascendancy.core;

import java.util.Locale;
import java.util.Arrays;

/** Stable passive nodes and a bounded, class-independent point economy. */
public final class Mastery {
    private Mastery(){}
    public enum Path {
        MIGHT("Might"), BASTION("Bastion"), ARCANUM("Arcanum"), FORTUNE("Fortune");
        public final String title;
        Path(String title){this.title=title;}
        public Node[] nodes(){return Arrays.stream(Node.values()).filter(n->n.path==this).toArray(Node[]::new);}
    }
    public enum Node {
        SHARPENED_EDGE("Edge",Path.MIGHT,0,5,0,Affixes.Stat.POWER,.018),
        KEEN_FOCUS("Precision",Path.MIGHT,1,4,3,Affixes.Stat.CRITICAL,.015),
        HEAVY_HAND("Impact",Path.MIGHT,1,4,3,Affixes.Stat.POWER,.025),
        WAR_RHYTHM("War Rhythm",Path.MIGHT,2,3,8,Affixes.Stat.RECOVERY,.012),
        BULWARK("Bulwark",Path.BASTION,0,5,0,Affixes.Stat.GUARD,.012),
        VIGOR("Vigor",Path.BASTION,1,4,3,Affixes.Stat.RECOVERY,.012),
        BLOODWARD("Bloodward",Path.BASTION,1,4,3,Affixes.Stat.LEECH,.009),
        LAST_STAND("Last Stand",Path.BASTION,2,3,8,Affixes.Stat.GUARD,.024),
        CONDUIT("Conduit",Path.ARCANUM,0,5,0,Affixes.Stat.SPELL_POWER,.022),
        CLEAR_MIND("Clarity",Path.ARCANUM,1,4,3,Affixes.Stat.EFFICIENCY,.020),
        QUICKEN("Quicken",Path.ARCANUM,1,4,3,Affixes.Stat.HASTE,.020),
        GRAND_RUNE("Grand Rune",Path.ARCANUM,2,3,8,Affixes.Stat.SPELL_POWER,.045),
        SEEKER("Seeker",Path.FORTUNE,0,5,0,Affixes.Stat.EXPERIENCE,.030),
        SCAVENGER("Scavenger",Path.FORTUNE,1,4,3,Affixes.Stat.LUCK,.012),
        LEARNER("Learner",Path.FORTUNE,1,4,3,Affixes.Stat.EXPERIENCE,.040),
        PROSPECTOR("Prospector",Path.FORTUNE,2,3,8,Affixes.Stat.LUCK,.024);
        public final String title;
        public final Path path;
        public final int tier,maxRank,requiredPrior;
        public final Affixes.Stat stat;
        public final double perRank;
        Node(String title,Path path,int tier,int maxRank,int requiredPrior,Affixes.Stat stat,double perRank){
            this.title=title;this.path=path;this.tier=tier;this.maxRank=maxRank;this.requiredPrior=requiredPrior;
            this.stat=stat;this.perRank=perRank;
        }
        /** Persistence key, independent of the packet's revision-local ordinal. */
        public String id(){return name().toLowerCase(Locale.ROOT);}
    }
    private static final Node[] NODES=Node.values();
    public static int earned(int level){return Math.max(0,level-1);}
    public static int rank(int[] ranks,Node node){
        return node.ordinal()<ranks.length?Math.clamp(ranks[node.ordinal()],0,node.maxRank):0;
    }
    public static int spent(int[] ranks){
        int spent=0;for(Node n:NODES)spent+=rank(ranks,n);return spent;
    }
    public static int available(int level,int[] ranks){return Math.max(0,earned(level)-spent(ranks));}
    public static int prior(int[] ranks,Node node){
        int sum=0;for(Node n:NODES)if(n.path==node.path&&n.tier<node.tier)sum+=rank(ranks,n);return sum;
    }
    public static boolean canAllocate(int level,int[] ranks,Node node){
        return available(level,ranks)>0&&rank(ranks,node)<node.maxRank&&prior(ranks,node)>=node.requiredPrior;
    }
    /** Deterministic normalization for malformed/older saves; prerequisite nodes precede descendants. */
    public static int[] sanitize(int level,int[] stored){
        int[] valid=new int[NODES.length];int remaining=earned(level);
        for(Node node:NODES){
            if(remaining<=0)break;
            int requested=rank(stored,node);
            if(requested==0||prior(valid,node)<node.requiredPrior)continue;
            int n=Math.min(requested,remaining);
            valid[node.ordinal()]=n;remaining-=n;
        }
        return valid;
    }
    public static void contribute(Affixes.Totals totals,int[] ranks){
        for(Node node:NODES){
            int r=rank(ranks,node);
            if(r>0)totals.addStat(node.stat,node.perRank*r);
        }
    }
}
