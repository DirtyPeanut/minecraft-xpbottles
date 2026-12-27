package dirtypeanut.xp;

import org.bukkit.entity.Player;

// Convert from raw points using integer thresholds. In particular, an exact
// threshold must never leave the player at 99.99999% of the preceding level.
final class Experience {
    static long threshold(int level) {
        long l = level;
        if (l <= 16) return l * (l + 6);
        if (l <= 31) return (5*l*l - 81*l + 720)/2;
        return (9*l*l - 325*l + 4440)/2;
    }

    static int level(int points) {
        if (points < 0) throw new IllegalArgumentException("Negative XP balance");
        int lo = 0, hi = 21864;
        while (lo + 1 < hi) {
            int mid = (lo + hi) >>> 1;
            if (threshold(mid) <= points) lo = mid;
            else hi = mid;
        }
        return lo;
    }

    static int balance(Player p) {
        int level = p.getLevel();
        if (level < 0 || level >= 21864) return -1;
        long base = threshold(level);
        long value = base + Math.round(p.getExp() * (threshold(level+1) - base));
        return value > Integer.MAX_VALUE ? -1 : (int)value;
    }

    static void set(Player p, int points) {
        int level = level(points);
        long base = threshold(level);
        p.setLevel(level);
        p.setExp((float)(points-base)/(threshold(level+1)-base));
        p.setTotalExperience(points);
    }
}
