package ir.nova.ranks.data;

import java.util.*;

public class Rank {
    public String id;              // unique, lowercase, used by the website bot
    public String name = "";
    public String prefix = "";
    public int color = 0xFFFFFF;
    public int priority = 0;
    public boolean all = false;    // admin: everything unlocked, no limits
    public boolean fly = false;
    public boolean noHunger = false;
    public boolean noFall = false;
    public Map<String, EffectLimit> effects = new LinkedHashMap<>();
    public Set<String> particles = new LinkedHashSet<>();

    public Rank() {}
    public Rank(String id, String name) { this.id = id; this.name = name; }

    public boolean canFly() { return all || fly; }
    public boolean canNoHunger() { return all || noHunger; }
    public boolean canNoFall() { return all || noFall; }
    public boolean hasParticle(String p) { return all || particles.contains(p); }
}
