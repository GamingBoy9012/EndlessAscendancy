package dev.endless.ascendancy.core;

import java.util.*;

/** Four fixed, tag-gated starter class kits. */
public final class Classes {
    private Classes() {}
    public enum WeaponTag {
        SWORD("weapons/sword"), AXE("weapons/axe"), BOW("weapons/bow"), FOCUS("weapons/focus");
        private final String path;
        WeaponTag(String path){this.path=path;}
        public String path(){return path;}
        public String display(){return name().toLowerCase(Locale.ROOT);}
    }
    public record Skill(String name,String description,Skills.Pattern pattern,WeaponTag weapon) {
        public Set<String> tags(){
            return Set.of("weapon:"+weapon.display(),
                "element:"+pattern.element().name().toLowerCase(Locale.ROOT),
                "form:"+pattern.form().name().toLowerCase(Locale.ROOT),
                "tempo:"+pattern.tempo().name().toLowerCase(Locale.ROOT),
                "rune:"+pattern.rune().name().toLowerCase(Locale.ROOT));
        }
    }
    public enum Archetype {
        VANGUARD("Vanguard","Close-range fighter who turns a sword into sweeping force and fire.",
            WeaponTag.SWORD,
            new Skill("Crescent Cut","Strike a focused target with physical force.",new Skills.Pattern(Skills.Form.BOLT,Skills.Element.FORCE,Skills.Tempo.BALANCED,Skills.Rune.EXECUTE),WeaponTag.SWORD),
            new Skill("Blazing Arc","Sweep a fan of burning blades across nearby foes.",new Skills.Pattern(Skills.Form.FAN,Skills.Element.EMBER,Skills.Tempo.HEAVY,Skills.Rune.AMPLIFY),WeaponTag.SWORD),
            new Skill("Battle Rhythm","Rapidly strike nearby enemies with chilling precision.",new Skills.Pattern(Skills.Form.NOVA,Skills.Element.FROST,Skills.Tempo.RAPID,Skills.Rune.ECONOMIZE),WeaponTag.SWORD)),
        WARDEN("Warden","Axe guardian built to hold ground, break groups, and endure.",
            WeaponTag.AXE,
            new Skill("Riftbreaker","Crush one target with a heavy blow.",new Skills.Pattern(Skills.Form.BOLT,Skills.Element.FORCE,Skills.Tempo.HEAVY,Skills.Rune.EXECUTE),WeaponTag.AXE),
            new Skill("Groundsplitter","Smash a wide area and poison the survivors.",new Skills.Pattern(Skills.Form.NOVA,Skills.Element.VENOM,Skills.Tempo.HEAVY,Skills.Rune.REACH),WeaponTag.AXE),
            new Skill("Iron Tempest","Rapidly drain strength from a ring of foes.",new Skills.Pattern(Skills.Form.NOVA,Skills.Element.DRAIN,Skills.Tempo.RAPID,Skills.Rune.ECONOMIZE),WeaponTag.AXE)),
        RANGER("Ranger","Bow specialist who controls lanes and picks off wounded targets.",
            WeaponTag.BOW,
            new Skill("Piercing Shot","Strike a distant target with concentrated force.",new Skills.Pattern(Skills.Form.BOLT,Skills.Element.FORCE,Skills.Tempo.HEAVY,Skills.Rune.REACH),WeaponTag.BOW),
            new Skill("Frost Volley","Sweep a cone of distant enemies with chilling force.",new Skills.Pattern(Skills.Form.FAN,Skills.Element.FROST,Skills.Tempo.RAPID,Skills.Rune.REACH),WeaponTag.BOW),
            new Skill("Ember Mark","Burn a focused target with a precise shot.",new Skills.Pattern(Skills.Form.BOLT,Skills.Element.EMBER,Skills.Tempo.BALANCED,Skills.Rune.EXECUTE),WeaponTag.BOW)),
        ARCANIST("Arcanist","Focus wielder who shapes elemental blasts and restorative magic.",
            WeaponTag.FOCUS,
            new Skill("Arc Lance","Launch a powerful bolt of arcane force.",new Skills.Pattern(Skills.Form.BOLT,Skills.Element.FORCE,Skills.Tempo.BALANCED,Skills.Rune.AMPLIFY),WeaponTag.FOCUS),
            new Skill("Glacier Bloom","Freeze a cluster of enemies around the caster.",new Skills.Pattern(Skills.Form.NOVA,Skills.Element.FROST,Skills.Tempo.HEAVY,Skills.Rune.AMPLIFY),WeaponTag.FOCUS),
            new Skill("Siphon Ray","Drain health from a fan of nearby enemies.",new Skills.Pattern(Skills.Form.FAN,Skills.Element.DRAIN,Skills.Tempo.RAPID,Skills.Rune.ECONOMIZE),WeaponTag.FOCUS));
        private final String title,description;
        private final WeaponTag weapon;
        private final List<Skill> skills;
        Archetype(String title,String description,WeaponTag weapon,Skill... skills){
            this.title=title;this.description=description;this.weapon=weapon;this.skills=List.of(skills);
        }
        public String title(){return title;}
        public String description(){return description;}
        public WeaponTag weapon(){return weapon;}
        public List<Skill> skills(){return skills;}
        public Skill skill(int index){return skills.get(Math.floorMod(index,skills.size()));}
        public static Archetype parse(String raw){return valueOf(raw.toUpperCase(Locale.ROOT));}
    }
    public static long skillCount(){return Arrays.stream(Archetype.values()).mapToLong(c->c.skills().size()).sum();}
}
