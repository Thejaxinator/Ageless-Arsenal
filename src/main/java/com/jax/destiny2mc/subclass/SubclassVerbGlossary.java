package com.jax.destiny2mc.subclass;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Canonical Destiny 3.0 Subclass Verb Glossary used by the Inspection Card in SubclassSelectorScreen.
 */
public final class SubclassVerbGlossary {
    public record VerbEntry(String id, String title, String element, int argbColor, String definition) {}

    public static final List<VerbEntry> ALL = List.of(
            new VerbEntry("scorch", "SCORCH", "solar", 0xFFF2721B,
                    "Target burns with stacking Solar damage over time. Reaching 100 stacks triggers an Ignition."),
            new VerbEntry("ignition", "IGNITION", "solar", 0xFFFFAA33,
                    "A large radial Solar explosion triggered at 100 Scorch stacks, dealing heavy blast damage nearby."),
            new VerbEntry("radiant", "RADIANT", "solar", 0xFFFFC857,
                    "Your weapons deal +25% bonus combat damage and pierce Barrier shields."),
            new VerbEntry("jolt", "JOLT", "arc", 0xFF5CC2F2,
                    "Target is charged with Arc Light; taking further damage discharges chain lightning to nearby foes."),
            new VerbEntry("volatile", "VOLATILE", "void", 0xFFB184E5,
                    "Target is afflicted with unstable Void energy and explodes in a Void detonation upon taking damage."),
            new VerbEntry("devour", "DEVOUR", "void", 0xFFC27AFF,
                    "Any final blow restores a burst of health, grants Grenade energy, and extends Devour."),
            new VerbEntry("freeze", "FREEZE", "stasis", 0xFF4D88FF,
                    "Target is encased in Stasis matter and immobilized; heavy incoming damage triggers a Shatter."),
            new VerbEntry("shatter", "SHATTER", "stasis", 0xFF9AD0FF,
                    "Fracturing a Frozen target or Stasis crystal unleashes radial Stasis shrapnel damage."),
            new VerbEntry("suspend", "SUSPEND", "strand", 0xFF35E076,
                    "Target is lifted off the ground and entangled helplessly in a web of Strand matter."),
            new VerbEntry("unravel", "UNRAVEL", "strand", 0xFF42F59B,
                    "Attacking an Unraveled target weaves seeking Strand threads that strike and Unravel nearby foes.")
    );

    private static final Map<String, VerbEntry> BY_ID = Map.ofEntries(
            Map.entry("scorch", ALL.get(0)),
            Map.entry("ignition", ALL.get(1)),
            Map.entry("radiant", ALL.get(2)),
            Map.entry("jolt", ALL.get(3)),
            Map.entry("volatile", ALL.get(4)),
            Map.entry("devour", ALL.get(5)),
            Map.entry("freeze", ALL.get(6)),
            Map.entry("shatter", ALL.get(7)),
            Map.entry("suspend", ALL.get(8)),
            Map.entry("unravel", ALL.get(9))
    );

    private SubclassVerbGlossary() {}

    public static List<VerbEntry> resolveFor(SubclassPerkEntry entry) {
        if (entry == null) return List.of();
        List<VerbEntry> matched = new ArrayList<>();
        for (String key : entry.verbs()) {
            VerbEntry v = BY_ID.get(key.toLowerCase(Locale.ROOT));
            if (v != null && !matched.contains(v)) {
                matched.add(v);
            }
        }
        String text = (entry.description() == null ? "" : entry.description()).toLowerCase(Locale.ROOT);
        for (VerbEntry v : ALL) {
            if (!matched.contains(v) && text.contains(v.id())) {
                matched.add(v);
            }
            if (matched.size() >= 3) break;
        }
        return matched;
    }
}
