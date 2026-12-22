package dev.endless.ascendancy.core;

/** Growth is unbounded for practical play; bounded numerical operations prevent overflow. */
public final class Progression {
    private Progression() {}
    public static final int MAX_LEVEL=1_000_000_000;
    public static long threshold(int level) { return 50L+20L*Math.max(1,level); }
    public record Result(int level,long xp,int levelsGained) {}
    public static Result addXp(int level,long xp,long earned){
        level=Math.clamp(level,1,MAX_LEVEL); xp=Math.max(0,xp); earned=Math.max(0,earned);
        long total=xp>Long.MAX_VALUE-earned?Long.MAX_VALUE:xp+earned;
        int old=level;
        // Binary search the number of levels affordable using an arithmetic-series cost.
        int lo=0,hi=MAX_LEVEL-level;
        while(lo<hi){
            int n=lo+(hi-lo+1)/2;
            if(affordable(level,n,total)) lo=n; else hi=n-1;
        }
        level+=lo;
        total-=cost(old,lo);
        if(level==MAX_LEVEL) total=Math.min(total,threshold(level)-1);
        return new Result(level,total,lo);
    }
    private static boolean affordable(int level,int count,long budget){
        return count==0 || 50L+20L*level+10L*(count-1)<=budget/count;
    }
    private static long cost(int level,int count){
        // Max cost at the supported cap is approx 10^19; saturate rather than overflow.
        if(count==0)return 0;
        long a=count,b=50L+20L*level+10L*(count-1);
        return a>Long.MAX_VALUE/b?Long.MAX_VALUE:a*b;
    }
}
