package business.rules;

import business.converter.ConverterFactory;
import java.util.function.IntFunction;
import model.Local;

/** Toll eligibility requires both physical sides of one road/major-river/bridge edge. */
public final class TollCrossingRules {
    private TollCrossingRules() { }
    public static boolean qualifies(Local local,IntFunction<Local> neighbour) {
        for(int d=1;d<=6;d++) {
            if(!local.isEstrada(d) || !local.isRio(d) || !local.isPonte(d)) continue;
            Local other=neighbour.apply(d);
            int opposite=ConverterFactory.getDirecao(d+3);
            if(other!=null && other.isEstrada(opposite) && other.isRio(opposite)
                    && other.isPonte(opposite)) return true;
        }
        return false;
    }
}
