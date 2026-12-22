package dev.endless.ascendancy.core;

import java.util.Locale;
import java.util.Objects;

/** All dimensions change simulated behavior; no cosmetic permutations are counted. */
public final class Skills {
    private Skills() {}
    public enum Form {
        BOLT(12,1,.95,1.35), FAN(8,6,.50,.85), NOVA(5,10,-1,.60);
        public final double range, dot, power;
        public final int targets;
        Form(double range,int targets,double dot,double power) { this.range=range; this.targets=targets; this.dot=dot; this.power=power; }
    }
    public enum Element {
        FORCE(1.25), EMBER(.95), FROST(.9), VENOM(.8), DRAIN(.85);
        public final double power;
        Element(double power) { this.power=power; }
    }
    public enum Tempo {
        RAPID(.72,12,11), BALANCED(1,24,18), HEAVY(1.65,48,27);
        public final double power;
        public final int cooldown, mana;
        Tempo(double power,int cooldown,int mana){this.power=power;this.cooldown=cooldown;this.mana=mana;}
    }
    public enum Rune { AMPLIFY, ECONOMIZE, REACH, EXECUTE }
    public record Pattern(Form form, Element element, Tempo tempo, Rune rune) {
        public Pattern { Objects.requireNonNull(form);Objects.requireNonNull(element);Objects.requireNonNull(tempo);Objects.requireNonNull(rune); }
        public static Pattern starter(){return new Pattern(Form.BOLT,Element.FORCE,Tempo.BALANCED,Rune.AMPLIFY);}
        public double range(){return form.range*(rune==Rune.REACH?1.55:1);}
        public int cooldown(){return tempo.cooldown;}
        public int mana(){return (int)Math.ceil(tempo.mana*(rune==Rune.ECONOMIZE?.65:1));}
        public double damage(int level, boolean woundedTarget){
            double scale=5+Math.log1p(Math.max(0,level-1)) * 3.5;
            return scale*form.power*element.power*tempo.power*(rune==Rune.AMPLIFY?1.25:1)*(rune==Rune.EXECUTE&&woundedTarget?1.65:1);
        }
        public String id(){return String.join(" ",form.name(),element.name(),tempo.name(),rune.name()).toLowerCase(Locale.ROOT);}
        public static Pattern parse(String form,String element,String tempo,String rune){
            return new Pattern(Form.valueOf(form.toUpperCase(Locale.ROOT)),Element.valueOf(element.toUpperCase(Locale.ROOT)),Tempo.valueOf(tempo.toUpperCase(Locale.ROOT)),Rune.valueOf(rune.toUpperCase(Locale.ROOT)));
        }
    }
    public static long combinationCount(){
        return (long)Form.values().length*Element.values().length*Tempo.values().length*Rune.values().length;
    }
}
