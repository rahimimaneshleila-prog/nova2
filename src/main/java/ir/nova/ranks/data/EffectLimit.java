package ir.nova.ranks.data;

public class EffectLimit {
    public int maxLevel = 1;        // 1 = level I
    public int usesPerHour = 0;     // 0 = unlimited
    public int minutesPerUse = 0;   // 0 = until the player turns it off
    public EffectLimit() {}
    public EffectLimit(int maxLevel, int usesPerHour, int minutesPerUse) {
        this.maxLevel = maxLevel; this.usesPerHour = usesPerHour; this.minutesPerUse = minutesPerUse;
    }
}
