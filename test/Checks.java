package dirtypeanut.xp;

public class Checks {
    public static void main(String[] args) {
        int total = 0;
        for (int l=0; l<=21863; l++) {
            int points=Math.toIntExact(Experience.threshold(l));
            assert Experience.level(points)==l;
            if(l>0) assert Experience.level(points-1)==l-1;
        }
        assert Experience.level(Integer.MAX_VALUE)==21863;
        for (int l=0, points=0; l<=1948; l++) {
            assert Tier.points(l)==points;
            points += l<16 ? 2*l+7 : l<31 ? 5*l-38 : 9*l-158;
        }
        for (String rate : new String[]{"0","2.5","10","100"}) for (int i=0; i<5; i++) {
            FillTax tax = new FillTax(new java.math.BigDecimal(rate));
            Tier tier = new Tier("test", "Test", net.kyori.adventure.text.format.NamedTextColor.WHITE, 0xffffff, new int[]{5,10,15,20,30}[i],java.util.List.of());
            int xp = 0;
            for (int l=0; l<tier.level(); l++) xp += l<16 ? 2*l+7 : 5*l-38;
            assert tier.xp() == xp;
            xp = tax.cost(tier);
            if (rate.equals("10")) assert xp == new int[]{61,176,347,605,1535}[i];
            if (rate.equals("0")) assert xp == tier.xp();
            if (rate.equals("100")) assert xp == 2*tier.xp();
            for (int held=1; held<=64; held++)
                for (int space : new int[]{0,1,17,63,64})
                    for (int balance : new int[]{0,xp-1,xp,xp+1,5345,held*xp-1,held*xp})
                        for (boolean bulk : new boolean[]{true,false}) {
                            int n = tax.count(tier,balance,held,bulk,space);
                            assert n>=0 && n<=held && (bulk || n<=1);
                            assert n*xp<=balance && (n==held || n<=space);
                            assert n==held || n==space || (!bulk && n==1) || balance-n*xp<xp;
                            total++;
                        }
        }
        assert 5345-3*Tier.points(30)-2*Tier.points(20)-Tier.points(5)==5;
        System.out.println(total+" fill cases and level checks passed");
    }
}
