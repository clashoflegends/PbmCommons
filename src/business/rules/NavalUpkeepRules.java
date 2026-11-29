package business.rules;

import business.facade.ArmyUpkeepAllowance;
import business.interfaces.IExercito;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import model.Nacao;
import model.Pelotao;

/** Remaining ship-gold costs after existing credits. Anchored ships live in garrison platoons. */
public final class NavalUpkeepRules {
    private NavalUpkeepRules() { }
    private static final class Cost {
        final IExercito army;
        final Pelotao platoon;
        final long raw;
        long remaining;
        Cost(IExercito army,Pelotao platoon) {
            this.army=army; this.platoon=platoon;
            raw=Math.max(0L,(long)platoon.getQtd()*platoon.getTipoTropa().getUpkeepMoney());
            remaining=raw;
        }
    }
    public static int discount(Nacao nation,Collection<? extends IExercito> armies,int turn) {
        if(!nation.hasHabilidade(";NNUP;")) return 0;
        List<Cost> costs=new ArrayList<>();
        for(IExercito army:armies) {
            if(army.getNacao()!=nation) continue;
            for(Pelotao p:army.getPelotoes().values()) costs.add(new Cost(army,p));
        }
        for(String code:List.of(";PUT1;",";PUT;",";PAU;",";PDG;")) {
            if(!nation.hasHabilidade(code) || (code.equals(";PAU;") && turn>5)) continue;
            Predicate<Cost> eligible=c -> switch(code) {
                case ";PAU;" -> true;
                case ";PDG;" -> c.army.isGarrison() && ownedPortCity(c.army,nation,false);
                default -> ownedPortCity(c.army,nation,false)
                        && c.army.getLocal().getCidade().getFortificacao()>=(code.equals(";PUT;")?3:1);
            };
            long total=costs.stream().filter(eligible).mapToLong(c -> c.raw).sum();
            long refund=code.equals(";PDG;") ? total-total*nation.getHabilidadeValor(code)/100
                    : total*nation.getHabilidadeValor(code)/100;
            allocateRefund(costs,eligible,total,Math.max(0,refund));
        }
        var allowance=ArmyUpkeepAllowance.discountByPlatoon(costs.stream().map(c -> c.platoon).toList(),
                nation.getHabilidadeNacaoValor("0053"),nation.getHabilidadeValor(";NMF;"));
        long discount=0;
        int percent=Math.max(0,Math.min(100,nation.getHabilidadeValor(";NNUP;")));
        for(Cost c:costs) {
            c.remaining=Math.max(0,c.remaining-allowance.getOrDefault(c.platoon,0));
            if(c.platoon.getTipoTropa().isBarcos() && c.army.isGarrison() && ownedPortCity(c.army,nation,true)) {
                discount+=c.remaining*percent/100;
            }
        }
        return Math.toIntExact(discount);
    }
    private static boolean ownedPortCity(IExercito army,Nacao nation,boolean port) {
        return army.getLocal()!=null && army.getLocal().getCidade()!=null
                && army.getLocal().getCidade().getNacao()==nation
                && army.getLocal().getCidade().getTamanho()>0
                && (!port || army.getLocal().getCidade().getDocas()>0);
    }
    private static void allocateRefund(List<Cost> costs,Predicate<Cost> eligible,long total,long refund) {
        if(total<=0) return;
        long cumulative=0,allocated=0;
        for(Cost c:costs) {
            if(!eligible.test(c)) continue;
            cumulative+=c.raw;
            long target=java.math.BigInteger.valueOf(refund).multiply(java.math.BigInteger.valueOf(cumulative))
                    .divide(java.math.BigInteger.valueOf(total)).longValueExact();
            c.remaining=Math.max(0,c.remaining-(target-allocated));
            allocated=target;
        }
    }
}
