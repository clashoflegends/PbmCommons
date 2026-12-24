package business.rules;

import model.Cidade;
import model.Nacao;

/** One regular fortification action: all actual steps are purchased together. */
public record FortificationPlan(int steps, int gold, int wood, int loyalty) {
    private static final int[] COSTS = {1000, 3000, 5000, 8000, 12000};

    /** Use the current city state, including changes from earlier actions this turn. */
    public static boolean usesForcedLabour(Nacao nation, Cidade city) {
        return nation != null && nation.hasHabilidade(";NTHR;")
                && city != null && city.getNacao() == nation
                && city.getRaca() != null && nation.getRaca() != null
                && city.getRaca() != nation.getRaca()
                && city.getFortificacao() < COSTS.length
                && city.getLealdade() >= StartupPackageRules.MIN_REMAINING_LOYALTY
                        + StartupPackageRules.LOYALTY_COST;
    }

    public static FortificationPlan calculate(Cidade city, boolean forcedLabour) {
        Nacao nation = city.getNacao();
        int requested = nation.hasHabilidade(";NFOR;") ? nation.getHabilidadeValor(";NFOR;") : 1;
        int fort = city.getFortificacao();
        int steps = Math.max(0, Math.min(requested, 5 - fort));
        int gold = 0, wood = 0;
        for (int i = 0; i < steps; i++) {
            int base = COSTS[fort+i];
            gold += nation.hasHabilidade(";NFG;") ? base * nation.getHabilidadeValor(";NFG;") / 100 : base;
            int timber = base;
            if (nation.hasHabilidadeNacao("0019") && nation.getHabilidadeNacaoValor("0019") > 0) {
                timber /= nation.getHabilidadeNacaoValor("0019");
            }
            if (nation.hasHabilidade(";PFW;") && nation.getHabilidadeValor(";PFW;") > 0) {
                timber /= nation.getHabilidadeValor(";PFW;");
            }
            wood += timber;
        }
        int loyalty = 0;
        if (forcedLabour) {
            int retained = 100 - Math.max(0, Math.min(100, nation.getHabilidadeValor(";NTHR;")));
            gold = gold * retained / 100;
            wood = wood * retained / 100;
            loyalty = StartupPackageRules.LOYALTY_COST;
        }
        return new FortificationPlan(steps, gold, wood, loyalty);
    }
}
