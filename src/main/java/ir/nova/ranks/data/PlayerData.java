package ir.nova.ranks.data;

import java.util.*;

public class PlayerData {
    public static class Active { public int level = 1; public long until = 0; }

    public String name = "";
    public String rank = "default";
    public long expiry = 0;        // epoch millis, 0 = permanent
    public boolean flyOn = true, hungerOn = true, fallOn = true, particlesOn = true;
    public String particle = "";
    public Map<String, Active> active = new HashMap<>();
    public Map<String, List<Long>> uses = new HashMap<>();
}
