package dev.endless.ascendancy.core;

import java.util.*;
import java.util.random.RandomGenerator;

/** Finite definitions, generated instances. Only a rolled identity and magnitude are stored. */
public final class Affixes {
    private Affixes() {}
    public enum Stat {
        POWER("Attack damage", 0.035, 0.80),
        CRITICAL("Critical chance", 0.025, 0.65),
        GUARD("Damage reduction", 0.025, 0.65),
        LEECH("Damage returned as health", 0.012, 0.18),
        EXPERIENCE("Experience gain", 0.045, 1.50),
        RECOVERY("Health restored on kill (max health)", 0.012, 0.15),
        SPELL_POWER("Skill damage", 0.040, 1.20),
        HASTE("Skill cooldown reduction", 0.025, 0.55),
        EFFICIENCY("Skill mana cost reduction", 0.025, 0.55),
        LUCK("Extra gear drop chance", 0.015, 0.35);
        public final String label;
        public final double base, cap;
        Stat(String label, double base, double cap) { this.label=label; this.base=base; this.cap=cap; }
    }
    public record Context(float healthFraction, boolean sprinting, boolean crouching, boolean airborne) {}
    public enum Condition {
        ALWAYS(""), WOUNDED("while below half health"), HEALTHY("while above 80% health"),
        SPRINTING("while sprinting"), CROUCHING("while crouching"), AIRBORNE("while airborne");
        public final String label;
        Condition(String label) { this.label=label; }
        public boolean matches(Context c) {
            return switch (this) {
                case ALWAYS -> true;
                case WOUNDED -> c.healthFraction() < .5f;
                case HEALTHY -> c.healthFraction() > .8f;
                case SPRINTING -> c.sprinting();
                case CROUCHING -> c.crouching();
                case AIRBORNE -> c.airborne();
            };
        }
    }
    public enum Rarity {
        TEMPERED(1,1.0), RARE(2,1.3), EXALTED(3,1.6), MYTHIC(4,2.0);
        public final int slots;
        public final double multiplier;
        Rarity(int slots, double multiplier) { this.slots=slots; this.multiplier=multiplier; }
    }
    public record Roll(Stat stat, Condition condition, int basisPoints) {
        public Roll {
            Objects.requireNonNull(stat); Objects.requireNonNull(condition);
            if (basisPoints <= 0 || basisPoints > 100000) throw new IllegalArgumentException("Invalid affix magnitude");
        }
        public double value() { return basisPoints / 10000.0; }
        public String id() { return stat.name().toLowerCase(Locale.ROOT)+"."+condition.name().toLowerCase(Locale.ROOT); }
    }
    public record Gear(int rank, Rarity rarity, List<Roll> rolls) {
        public Gear {
            Objects.requireNonNull(rarity);
            if(rank<1 || rolls.isEmpty() || rolls.size()>rarity.slots) throw new IllegalArgumentException("Invalid gear");
            rolls=List.copyOf(rolls);
        }
    }
    public static int identityCount() { return Stat.values().length * Condition.values().length; }
    public static Rarity chooseRarity(RandomGenerator random) {
        int roll=random.nextInt(1000);
        return roll<12?Rarity.MYTHIC:roll<95?Rarity.EXALTED:roll<380?Rarity.RARE:Rarity.TEMPERED;
    }
    public static Gear generate(int rank, RandomGenerator random) {
        rank=Math.max(1,rank);
        Rarity rarity=chooseRarity(random);
        var rolls=new ArrayList<Roll>(rarity.slots);
        EnumSet<Stat> used=EnumSet.noneOf(Stat.class);
        Stat[] stats=Stat.values(); Condition[] conditions=Condition.values();
        double growth=1 + Math.log1p(rank-1)*.32;
        while(rolls.size()<rarity.slots) {
            Stat stat=stats[random.nextInt(stats.length)];
            if(!used.add(stat)) continue;
            Condition condition=random.nextBoolean()?Condition.ALWAYS:conditions[1+random.nextInt(conditions.length-1)];
            double situational=condition==Condition.ALWAYS?1:1.65;
            double magnitude=Math.min(stat.cap*.80,stat.base*growth*rarity.multiplier*situational*random.nextDouble(.85,1.16));
            rolls.add(new Roll(stat,condition,Math.max(1,(int)Math.round(magnitude*10000))));
        }
        return new Gear(rank,rarity,rolls);
    }
    public static final class Totals {
        private final double[] values=new double[Stat.values().length];
        public void add(Gear gear, Context context) {
            for(Roll roll:gear.rolls) if(roll.condition.matches(context)) values[roll.stat.ordinal()]+=roll.value();
        }
        public void addStat(Stat stat,double value){
            if(Double.isFinite(value)&&value>0)values[stat.ordinal()]+=value;
        }
        public double get(Stat stat) { return Math.min(stat.cap,values[stat.ordinal()]); }
    }
}
