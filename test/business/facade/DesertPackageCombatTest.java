package business.facade;

import business.combat.ArmySim;
import java.util.TreeMap;
import model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DesertPackageCombatTest {
    private final BattleSimFacade facade = new BattleSimFacade();
    private static Terreno terrain(String code) { Terreno t = new Terreno(); t.setCodigo(code); return t; }
    private static Habilidade power(String code, int value) {
        Habilidade h = new Habilidade(); h.setCodigo(code); h.setValor(value); return h;
    }
    private static Nacao nation(String code) { Nacao n = new Nacao(); n.setCodigo(code); return n; }
    private static Cidade city(Nacao n, Terreno terrain) {
        Local l = new Local(); l.setCodigo("1010"); l.setCoordenadas("1010"); l.setTerreno(terrain);
        Cidade c = new Cidade(); c.setNacao(n); c.setLocal(l); c.setTamanho(4); c.setLealdade(60);
        l.setCidade(c); return c;
    }
    private float defense(Nacao n, Nacao owner, String ground, boolean ship) {
        Terreno t = terrain(ground); TipoTropa type = new TipoTropa(); type.setCodigo("inf");
        var defenses = new TreeMap<Terreno, Integer>(); defenses.put(t, 100); type.setDefesaTerreno(defenses);
        if (ship) type.addHabilidade(power(";TTN;", 1));
        Pelotao p = new Pelotao(); p.setTipoTropa(type); p.setQtd(10); p.setTreino(0);
        ArmySim army = new ArmySim("Host", t, n);
        // Loaded terrain differs deliberately: army's selected terrain controls the effect.
        Local local = city(owner, terrain("P")).getLocal();
        if (owner == null) local.setCidade(null);
        army.setLocal(local); return facade.getPlatoonDefense(army, p);
    }
    @Test void desertDefenseUsesStoredPercentForOwnAndAlliedCities() {
        Nacao n = nation("1"), ally = nation("2"); n.addHabilidade(power(";NTD;", 25));
        n.addRelacionamento(ally, 2);
        assertEquals(1250f, defense(n,n,"D",false));
        assertEquals(1250f, defense(n,ally,"D",false));
    }
    @Test void noBonusOutsideDesertAlliedCitiesOrForShips() {
        Nacao n = nation("1"), other = nation("2"); n.addHabilidade(power(";NTD;",20));
        n.addRelacionamento(other,0); assertEquals(1000f,defense(n,other,"D",false));
        n.addRelacionamento(other,-2); assertEquals(1000f,defense(n,other,"D",false));
        assertEquals(1000f,defense(n,null,"D",false));
        assertEquals(1000f,defense(n,n,"P",false));
        assertEquals(1000f,defense(n,n,"D",true));
        n.remHabilidade(";NTD;"); assertEquals(1000f,defense(n,n,"D",false));
    }
    @Test void desertCityAttackUsesStoredPercentOnceAndLeavesDefenseUnchanged() {
        Nacao n = nation("1"); Cidade c = city(n,terrain("D"));
        int base = facade.getCityAttackCombat(c), defense = facade.getCityDefenseCombat(c);
        n.addHabilidade(power(";PAD;",33));
        assertEquals(base + base*33/100,facade.getCityAttackCombat(c));
        assertEquals(defense,facade.getCityDefenseCombat(c));
        c.getLocal().setTerreno(terrain("P")); assertEquals(base,facade.getCityAttackCombat(c));
    }
}
