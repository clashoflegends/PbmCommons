package business.rules;

import business.facade.AcaoFacade;
import java.util.List;
import model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class ThematicEconomyTest {
    static void power(baseLib.BaseModel actor,String code,int value) {
        Habilidade h=new Habilidade();h.setCodigo(code);h.setValor(value);actor.addHabilidade(h);
    }
    static Cidade city(Nacao nation,int fort) {
        Cidade city=new Cidade();city.setNacao(nation);city.setFortificacao(fort);city.setTamanho(3);
        Local local=new Local();local.setCodigo("1010");local.setCidade(city);city.setLocal(local);
        return city;
    }
    static Exercito army(Nacao nation,Cidade city,boolean anchored) {
        Exercito army=new Exercito();army.setCodigo("fleet");army.setNacao(nation);army.setLocal(city.getLocal());
        if(!anchored) army.setComandante(new Personagem());
        for(boolean ship:List.of(true,false)) {
            TipoTropa type=new TipoTropa();type.setCodigo(ship?"ships":"infantry");type.setUpkeepMoney(ship?4:2);
            if(ship) {power(type,";TTN;",1);power(type,";TTF;",1);}
            Pelotao p=new Pelotao();p.setTipoTropa(type);p.setQtd(10);army.getPelotoes().put(p.getCodigo(),p);
        }
        return army;
    }
    @Test void twoActualFortStepsCostBothAndStopAtCap() {
        Nacao n=new Nacao();power(n,";NFOR;",2);Cidade c=city(n,3);
        assertEquals(new FortificationPlan(2,20000,20000,0),FortificationPlan.calculate(c,false));
        c.setFortificacao(4);
        assertEquals(new FortificationPlan(1,12000,12000,0),FortificationPlan.calculate(c,false));
        c.setFortificacao(5);assertEquals(0,FortificationPlan.calculate(c,false).steps());
    }
    @Test void forcedLabourRequiresAnOwnedForeignCultureCityAndEnoughLoyalty() {
        Nacao n = new Nacao();
        n.setRaca(new Raca());
        Cidade c = city(n, 1);
        c.setRaca(new Raca()); c.setLealdade(30);
        assertFalse(FortificationPlan.usesForcedLabour(n, c));
        power(n, ";NTHR;", 50);
        assertTrue(FortificationPlan.usesForcedLabour(n, c));
        c.setLealdade(29);
        assertFalse(FortificationPlan.usesForcedLabour(n, c));
        c.setLealdade(30); c.setRaca(n.getRaca());
        assertFalse(FortificationPlan.usesForcedLabour(n, c));
        c.setRaca(new Raca()); c.setNacao(new Nacao());
        assertFalse(FortificationPlan.usesForcedLabour(n, c));
        c.setNacao(n); c.setFortificacao(5);
        assertFalse(FortificationPlan.usesForcedLabour(n, c));
    }
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "Normal Fortify,          false, true,  30, false, 1, 3000",
        "Eligible at 30 loyalty,  true,  true,  30, false, 1, 1500",
        "Below minimum loyalty,   true,  true,  29, false, 1, 3000",
        "Home culture,            true,  false, 30, false, 1, 3000",
        "Labour with Builders,    true,  true,  30, true,  1,  750",
        "Two levels,              false, true,  30, false, 2, 8000",
        "Two levels with labour,  true,  true,  30, false, 2, 4000"
    })
    void fortifyCityForecastUsesTheCommandersCity(String scenario, boolean thralls,
            boolean foreignCulture, int loyalty, boolean builders, int levels, int expectedGold) {
        Nacao nation = new Nacao();
        nation.setRaca(new Raca());
        if (thralls) power(nation, ";NTHR;", 50);
        if (builders) power(nation, ";NFG;", 50);
        if (levels > 1) power(nation, ";NFOR;", levels);
        Cidade city = city(nation, 1);
        city.setNome("City");
        city.setRaca(foreignCulture ? new Raca() : nation.getRaca());
        city.setLealdade(loyalty);
        Personagem commander = new Personagem();
        commander.setCodigo("pc1");
        commander.setNome("Commander");
        commander.setNacao(nation);
        commander.setLocal(city.getLocal());
        Ordem fortify = new Ordem();
        fortify.setCodigo("494");
        PersonagemOrdem action = new PersonagemOrdem();
        action.setOrdem(fortify);
        action.setNome(commander.getNome());

        assertEquals(expectedGold, new AcaoFacade().getCusto(action, nation, null, null), scenario);
        assertEquals(loyalty, city.getLealdade());
        assertEquals(1, city.getFortificacao());
    }
    @Test void labourDiscountsActualCombinedCostOnceAndKeepsOrdinaryActionFreeOfLoyaltyCost() {
        Nacao n=new Nacao();power(n,";NFOR;",2);power(n,";NFG;",50);power(n,";PFW;",2);power(n,";NTHR;",50);
        Cidade c=city(n,3);
        assertEquals(new FortificationPlan(2,5000,5000,10),FortificationPlan.calculate(c,true));
        assertEquals(new FortificationPlan(2,10000,10000,0),FortificationPlan.calculate(c,false));
    }
    @Test void onlyAnchoredOwnedPortShipGoldQualifies() {
        Nacao n=new Nacao();power(n,";NNUP;",25);Cidade c=city(n,3);c.setDocas(1);
        Exercito fleet=army(n,c,true);
        assertEquals(10,NavalUpkeepRules.discount(n,List.of(fleet),6));
        assertEquals(0,NavalUpkeepRules.discount(n,List.of(army(n,c,false)),6));
        c.setDocas(0);assertEquals(0,NavalUpkeepRules.discount(n,List.of(fleet),6));
        c.setDocas(1);c.setNacao(new Nacao());assertEquals(0,NavalUpkeepRules.discount(n,List.of(fleet),6));
    }
    @Test void existingCreditsAndFreeTroopsCannotBeRefundedAgain() {
        Nacao n=new Nacao();power(n,";NNUP;",25);Cidade c=city(n,3);c.setDocas(1);Exercito a=army(n,c,true);
        power(n,";PUT;",50);assertEquals(5,NavalUpkeepRules.discount(n,List.of(a),6));
        power(n,";NMF;",2);assertEquals(3,NavalUpkeepRules.discount(n,List.of(a),6));
        power(n,";PDG;",50);assertEquals(0,NavalUpkeepRules.discount(n,List.of(a),6));
        assertEquals(10,a.getPelotoes().get("ships").getQtd());
    }
    @Test void tollsRequireReciprocalBridgeRoadAndMajorRiverAndNeverCountFords() {
        Local a=new Local(),b=new Local();
        a.setEstrada("3");a.setRio("3");a.setPonte("3");
        b.setEstrada("6");b.setRio("6");b.setPonte("6");
        assertTrue(TollCrossingRules.qualifies(a,d -> d==3?b:null));
        b.setRio("");assertFalse(TollCrossingRules.qualifies(a,d -> b));
        b.setRio("6");b.setPonte("");b.setVau("6");
        assertFalse(TollCrossingRules.qualifies(a,d -> b));
    }
    @Test void winterFoodUsesGameContextStoredValueAndPreservesTheLegacySignature() {
        Nacao n=new Nacao();power(n,";NWIN;",50);Cidade city=city(n,0);
        Local local=new Local() { @Override public int getProducaoClima(Produto p) { return 100; } };
        local.setCodigo("1010");city.setLocal(local);local.setCidade(city);
        Produto food=new Produto();food.setCodigo("cm");Produto wood=new Produto();wood.setCodigo("le");
        Cenario scenario=new Cenario();power(scenario,";SWC;",30);
        Partida game=new Partida();game.setCenario(scenario);game.setTurno(40);
        var facade=new business.facade.CidadeFacade();
        assertEquals(24,facade.getProducao(city,food,scenario,40));
        assertEquals(42,facade.getProducao(city,food,game));
        var locations=new business.facade.LocalFacade();
        assertEquals(42,locations.getProduction(local,food,game));
        assertEquals(70,locations.getProductionBase(local,food,game));
        assertEquals(24,facade.getProducao(city,wood,game));
        power(n,";NWIN;",25);assertEquals(33,facade.getProducao(city,food,game));
        power(game,";GW0;",1);assertEquals(24,facade.getProducao(city,food,game));
        game.setTurno(20);assertEquals(60,facade.getProducao(city,food,game));
    }
    @Test void winterProductionForUnknownCityOwnerKeepsTheOrdinaryBase() {
        Cidade city=city(null,0);
        Local local=new Local() { @Override public int getProducaoClima(Produto p) { return 100; } };
        local.setCodigo("1010");local.setCidade(city);city.setLocal(local);
        Produto food=new Produto();food.setCodigo("cm");Produto wood=new Produto();wood.setCodigo("le");
        Cenario scenario=new Cenario();power(scenario,";SWC;",30);
        Partida game=new Partida();game.setCenario(scenario);game.setTurno(40);
        var cities=new business.facade.CidadeFacade();
        var locations=new business.facade.LocalFacade();
        assertEquals(40,cities.getProductionWinterBase(city,food,game));
        assertEquals(40,locations.getProductionBase(local,food,game));
        assertEquals(40,locations.getProductionBase(local,wood,game));
        assertArrayEquals(new int[]{0,0},cities.getProducaoAndBonus(city,food,game));
        Nacao known=new Nacao();city.setNacao(known);
        assertEquals(40,locations.getProductionBase(local,food,game));
        power(known,";NWIN;",50);
        assertEquals(70,locations.getProductionBase(local,food,game));
        city.setNacao(null);game.setTurno(20);
        assertEquals(100,locations.getProductionBase(local,food,game));
    }
    @Test void oppressionUsesTheLargerPercentOnceAndLeavesOrdinaryTaxesAlone() {
        Nacao n=new Nacao();n.setImpostos(50);Cidade city=city(n,0);
        var facade=new business.facade.CidadeFacade();int base=facade.getArrecadacaoImpostos(city);
        assertEquals(2500,base);
        power(n,";NTAX;",25);assertEquals(3125,facade.getArrecadacaoImpostos(city));
        power(n,";NTL;",100);assertEquals(5000,facade.getArrecadacaoImpostos(city));
    }
}
