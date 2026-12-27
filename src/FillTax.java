package dirtypeanut.xp;

import java.math.BigDecimal;
import java.math.RoundingMode;

record FillTax(BigDecimal percent) {
    FillTax {
        if (percent.signum() < 0 || percent.compareTo(new BigDecimal("100")) > 0)
            throw new IllegalArgumentException("fill-tax-percent must be between 0 and 100");
    }
    int cost(Tier tier) {
        return tier.xp() + percent.multiply(BigDecimal.valueOf(tier.xp())).movePointLeft(2)
            .setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
    int count(Tier tier, int balance, int held, boolean bulk, int space) {
        int n = Math.min(bulk ? held : 1, balance / cost(tier));
        // The whole stack can convert in the hand without needing another slot.
        return n == held ? n : Math.min(space, n);
    }
}
