package dev.endless.ascendancy.core;

import java.util.SplittableRandom;

/** Challenge contracts generated on demand, no giant registry or entity tick loop. */
public final class Challenges {
    private Challenges() {}
    public enum Objective { HOSTILES, UNDERGROUND, NIGHT, SKILL_KILLS }
    public record Spec(int rank,Objective objective,int target,long rewardXp,int rewardEssence) {}
    public static Spec generate(long seed,int rank) {
        rank=Math.clamp(rank,1,Progression.MAX_LEVEL);
        var random=new SplittableRandom(seed ^ (0x9E3779B97F4A7C15L*rank));
        Objective objective=rank==1?Objective.HOSTILES:Objective.values()[random.nextInt(Objective.values().length)];
        int target=8+random.nextInt(5)+Math.min(300,(int)Math.sqrt(rank)*3);
        return new Spec(rank,objective,target,80L+rank*40L,4+Math.min(rank,1000));
    }
}
