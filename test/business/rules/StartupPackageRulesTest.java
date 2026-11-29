package business.rules;

import java.util.TreeMap;
import model.Habilidade;
import model.Nacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StartupPackageRulesTest {
    static Habilidade power(String code, String type) {
        Habilidade h = new Habilidade(); h.setCodigo(code); h.setTipo(type); return h;
    }
    @Test void missingMetadataAndWrongNationFailClosed() {
        Nacao nation = new Nacao();
        Habilidade pack = power(";SP112;", "PACKAGE");
        var children = new TreeMap<String,Habilidade>(); pack.setHabilidades(children);
        assertFalse(StartupPackageRules.eligible(nation, pack));
        Habilidade gate = power(";FSP112;", "FILTER"), effect = power(";NCIT;", "NATION");
        children.put(gate.getCodigo(), gate); children.put(effect.getCodigo(), effect);
        assertFalse(StartupPackageRules.eligible(nation, pack));
        nation.addHabilidade(gate);
        assertTrue(StartupPackageRules.eligible(nation, pack));
        children.remove(effect.getCodigo());
        assertFalse(StartupPackageRules.eligible(nation, pack));
        assertFalse(StartupPackageRules.isNewPackage(";SP115;"));
    }
    @Test void thresholdIsPreGainConditionRatherThanResultCap() {
        assertEquals(8, StartupPackageRules.trainingGain(48,4,50));
        assertEquals(2, StartupPackageRules.trainingGain(49,1,50));
        assertEquals(3, StartupPackageRules.trainingGain(50,3,50));
        assertEquals(4, StartupPackageRules.trainingGain(0,4,50));
        assertEquals(4, StartupPackageRules.trainingGain(48,4,40));
    }
    @Test void winterRestoresOnlyMissingProductionWithExplicitWinter() {
        assertEquals(70, StartupPackageRules.winterFoodFactor(40,50,true));
        assertEquals(40, StartupPackageRules.winterFoodFactor(40,50,false));
        assertEquals(100, StartupPackageRules.winterFoodFactor(100,50,true));
    }
    @Test void appendedPurchasesAlwaysFollowCapitalAndPrecedeFill() {
        for (int n=103;n<=138;n++) {
            if(n==115) continue;
            String code=String.format(";SP%03d;",n);
            assertTrue(StartupPackageRules.priority(code,"GOT13")>1099);
            assertTrue(StartupPackageRules.priority(code,"GOT13")<1149);
            assertTrue(StartupPackageRules.priority(code,"WDO16")>1452);
            assertTrue(StartupPackageRules.priority(code,"WDO16")<1501);
        }
        var unique=new java.util.HashSet<Integer>();
        for(int n:java.util.List.of(103,118,119,120,121,122,123,136)) {
            int priority=StartupPackageRules.priority(";SP"+n+";","GRECIA02");
            assertTrue(priority>1000 && priority<1020);assertTrue(unique.add(priority));
        }
        unique.clear();
        for(int n=103;n<=138;n++) if(n!=115) assertTrue(unique.add(
                StartupPackageRules.priority(";SP"+n+";","GOT13")));
    }
}
