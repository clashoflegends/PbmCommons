package business.facade;

import java.util.HashSet;
import java.util.List;
import model.Cenario;
import model.Cidade;
import model.Exercito;
import model.Habilidade;
import model.HabilidadeNacao;
import model.Local;
import model.Nacao;
import model.Ordem;
import model.Partida;
import model.Personagem;
import model.PersonagemOrdem;
import model.TipoTropa;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderCostForecastTest {
    private final AcaoFacade facade = new AcaoFacade();
    private final Nacao nation = new Nacao();
    private final Cenario scenario = new Cenario();

    private void power(String code, int value) {
        power(nation, code, value);
    }

    private void power(baseLib.BaseModel target, String code, int value) {
        Habilidade power = new Habilidade();
        power.setCodigo(code);
        power.setValor(value);
        target.addHabilidade(power);
    }

    private void legacy(String code, int value) {
        HabilidadeNacao power = new HabilidadeNacao();
        power.setCodigo(code);
        power.setVlHabilidadeNacao(value);
        nation.addHabilidadeNacao(power);
    }

    private PersonagemOrdem action(String code, String type, int fee) {
        Ordem definition = new Ordem();
        definition.setCodigo(code);
        definition.setTipoPersonagem(type);
        definition.setCusto(fee);
        PersonagemOrdem action = new PersonagemOrdem();
        action.setNome("Actor");
        action.setOrdem(definition);
        return action;
    }

    private int cost(PersonagemOrdem action) {
        return facade.getCusto(action, nation, scenario, null);
    }

    private Cidade cityAtActor() {
        Local location = new Local();
        location.setCodigo("1234");
        Cidade city = new Cidade();
        city.setNome("Harbour");
        city.setNacao(nation);
        city.setLocal(location);
        city.setTamanho(4);
        Personagem actor = new Personagem();
        actor.setNome("Actor");
        actor.setCodigo("pc");
        actor.setNacao(nation);
        actor.setLocal(location);
        return city;
    }

    @ParameterizedTest
    @CsvSource({
        "555,C,;PEC;,2000,1600", "725,C,;PEC;,10000,8000", "728,C,;PEC;,5000,4000",
        "950,C,;PEC;,25000,20000", "555,E,;PED;,2000,1600", "731,A,;PER;,5000,4000",
        "737,M,;PEW;,5000,4000", "875,F,;PET;,1000,800", "555,E,;PEC;,2000,2000",
        "897,A,;PER;,200,160", "967,A,;PER;,1000,800", "985,A,;PER;,1000,800",
        "705,M,;PEW;,1000,800", "924,M,;PEW;,50000,40000",
        "731,A,;PEW;,5000,5000", "737,M,;PER;,5000,5000",
        "731,R,;PER;,5000,5000", "737,W,;PEW;,5000,5000", "555,X,;PEC;,2000,2000"
    })
    void discountsOnlyTheConfiguredOrderType(String code, String type, String flag, int base, int expected) {
        PersonagemOrdem action = action(code, type, base);
        assertEquals(base, cost(action));
        power(flag, 20);
        assertEquals(expected, cost(action));
        assertEquals(base, facade.getCusto(action.getOrdem()));
    }

    @ParameterizedTest
    @CsvSource({"731,A,;PER;", "737,M,;PEW;"})
    void fertilityAppliesAfterClassFeeRounding(String code, String type, String flag) {
        power(flag, 20);
        power(";PPU;", 25);
        assertEquals(60, cost(action(code, type, 102)));
    }

    @Test void legacyDiscountsAreFallbacksAndNamingRoundsAfterEachStep() {
        PersonagemOrdem naming = action("734", "E", 101);
        legacy("0041", 1);
        assertEquals(80, cost(naming));
        legacy("0049", 50);
        assertEquals(40, cost(naming));
        power(";PED;", 25);
        power(";PPU;", 25);
        assertEquals(56, cost(naming));
        assertEquals(75, cost(action("746", "E", 101)));
        assertEquals(75, cost(action("747", "E", 134)));
        assertEquals(75, cost(action("731", "A", 101)));
    }

    @ParameterizedTest
    @CsvSource({"0,3,2500", "1,4,4000", "1,3,0", "0,2,0", "2,5,0"})
    void dockPriceDependsOnTheActorsCurrentCity(int docks, int size, int price) {
        power(";PEC;", 20);
        Cidade namesake = new Cidade();
        namesake.setNome("Actor");
        namesake.setNacao(nation);
        Cidade city = cityAtActor();
        city.setDocas(docks);
        city.setTamanho(size);
        assertEquals(price, cost(action("531", "C", 2500)));
        assertEquals(docks, city.getDocas());
    }

    @Test void constructionUsesItsOwnDiscounts() {
        Cidade city = cityAtActor();
        city.setFortificacao(1);
        power(";PEC;", 20);
        power(";PET;", 20);
        power(";PED;", 20);
        assertEquals(4000, cost(action("530", "E", 4000)));
        assertEquals(2500, cost(action("535", "E", 2500)));
        assertEquals(3000, cost(action("494", "C", 0)));
        power(";NFG;", 50);
        assertEquals(1500, cost(action("494", "C", 0)));
        PersonagemOrdem fort = action("486", "F", 1500);
        fort.setNome(city.getNome());
        assertEquals(1500, cost(fort));
        PersonagemOrdem growth = action("550", "C", 0);
        assertEquals(10000, cost(growth));
        legacy("0045", 2);
        assertEquals(5000, cost(growth));
        power(";PPB;", 4);
        assertEquals(2500, cost(growth));
        scenario.setCodigo("WDO");
        assertEquals(2000, cost(growth));
    }

    @ParameterizedTest
    @CsvSource({"NO,5000", "ne,10000", "L,0", "SE,0", "SO,0", "O,0", "C,0", "invalid,0"})
    void bridgeUsesTheSelectedEdgeAndIgnoresCommanderDiscount(String side, int price) {
        Local hex = cityAtActor().getLocal();
        hex.setRiacho("145");
        hex.setRio("23");
        hex.setEstrada("2");
        hex.setPonte("4");
        hex.setVau("5");
        power(";PEC;", 20);
        PersonagemOrdem order = action("490", "C", 0);
        order.setParametrosId(List.of(side));
        assertEquals(price, cost(order));
        assertEquals("4", hex.getPonte());
    }

    @ParameterizedTest
    @CsvSource({"6000,5000,5500", "5000,5000,5000", "2000,5000,2000", "6000,109,119",
        "1000,10,11", "999,10,0", "6000,0,0", "6000,-1,0", "6000,'',0"})
    void transferPaysCommissionFirstAndUsesTheAvailableBalance(int money, String amount, int expected) {
        nation.setMoney(money);
        nation.setCodigo("1");
        PersonagemOrdem order = action("946", "F", 1000);
        order.setParametrosId(List.of("2", amount));
        assertEquals(expected, cost(order));
        assertEquals(money, nation.getMoney());
    }

    @Test void transferGateUsesCityDiscountButTheCommissionDoesNot() {
        nation.setMoney(800);
        nation.setCodigo("1");
        Cidade city = cityAtActor();
        PersonagemOrdem order = action("946", "F", 1000);
        order.setNome(city.getNome());
        order.setParametrosId(List.of("2", "100"));
        assertEquals(0, cost(order));
        power(";PET;", 20);
        assertEquals(110, cost(order));
        city.setSitiado(true);
        assertEquals(0, cost(order));
        city.setSitiado(false);
        order.setParametrosId(List.of("1", "100"));
        assertEquals(0, cost(order));
    }

    @Test void troopPurchaseIsSeparateFromTheOrderFee() {
        power(";PEC;", 20);
        TipoTropa troop = new TipoTropa();
        troop.setCodigo("troop");
        troop.setRecruitCostMoney(5);
        scenario.addTipoTropa(troop);
        PersonagemOrdem recruit = action("411", "C", 0);
        recruit.setParametrosId(List.of("100", "troop"));
        assertEquals(500, cost(recruit));
        recruit.getOrdem().setCusto(100);
        assertEquals(580, cost(recruit));
        power(";NDH;", 10);
        assertEquals(530, cost(recruit));
    }

    private PersonagemOrdem recruit(String quantity, int price) {
        TipoTropa troop = new TipoTropa();
        troop.setCodigo("ship");
        troop.setRecruitCostMoney(price);
        scenario.getTipoTropas().put("Ships", troop);
        PersonagemOrdem order = action("411", "C", 0);
        order.setParametrosId(List.of(quantity, "ship"));
        return order;
    }

    @Test void creationIsIndependentOfHiringDiscountAndArmyPassengersPayNoCreationFee() {
        cityAtActor();
        Personagem pc = nation.getPersonagens().get(0);
        PersonagemOrdem order = recruit("10", 500);
        power(";NDH;", 10);
        assertEquals(9500, cost(order));
        pc.setExercito(new Exercito());
        assertEquals(4500, cost(order));
        pc.setExercito(null);
        Personagem leader = new Personagem();
        pc.setLider(leader);
        assertEquals(9500, cost(order));
        leader.setExercito(new Exercito());
        assertEquals(4500, cost(order));
    }

    @ParameterizedTest
    @CsvSource({";GA0;,0", ";GA1;,1000", ";GA2;,2000", ";GA5;,5000"})
    void creationUsesScenarioPriceEvenForFreeTroops(String flag, int price) {
        cityAtActor();
        PersonagemOrdem order = recruit("10", 0);
        power(scenario, flag, price);
        assertEquals(price, cost(order));
        power(";PAF;", 0);
        assertEquals(0, cost(order));
        nation.remHabilidade(";PAF;");
        legacy("0021", 0);
        assertEquals(0, cost(order));
    }

    @Test void reservesOneArmyPerCommanderAndHonoursTheSlotLimitForBlankAndOversizedOrders() {
        Partida game = new Partida();
        game.setCenario(scenario);
        power(game, ";GNR;", 1);
        power(scenario, ";GRL100;", 100);
        power(";NDH;", 10);
        cityAtActor();
        PersonagemOrdem order = recruit("", 11);
        power(scenario.getTipoTropas().get("Ships"), ";TCR10;", 10);
        var planned = new HashSet<Personagem>();
        assertEquals(5099, facade.forecastCost(order, nation, scenario, null, game, planned));
        order.setParametrosId(List.of("25", "ship"));
        assertEquals(99, facade.forecastCost(order, nation, scenario, null, game, planned));
        order.setParametrosId(List.of("3", "ship"));
        assertEquals(29, facade.forecastCost(order, nation, scenario, null, game, planned));
        assertEquals(1, planned.size());
        assertEquals(5029, facade.forecastCost(order, nation, scenario, null, game, new HashSet<>()));
    }

    @Test void hostSuppliesCitySlotsButRecruiterSuppliesOrderLimitAndDiscount() {
        Partida game = new Partida();
        game.setCenario(scenario);
        power(game, ";GNR;", 1);
        power(";PAF;", 1);
        power(";PRA;", 1);
        power(";NDH;", 10);
        power(";NRE;", 20);
        Cidade city = cityAtActor();
        Nacao host = new Nacao();
        city.setNacao(host);
        host.setRaca(new model.Raca());
        city.setRaca(host.getRaca());
        power(host, ";NRE;", 100);
        PersonagemOrdem order = recruit("", 10);
        power(scenario.getTipoTropas().get("Ships"), ";TCR10;", 10);
        assertEquals(450, facade.forecastCost(order, nation, scenario, null, game, null));
        city.setRaca(new model.Raca());
        assertEquals(360, facade.forecastCost(order, nation, scenario, null, game, null));
        power(game, ";GRL100;", 100);
        order.setParametrosId(List.of("1000", "ship"));
        assertEquals(108, facade.forecastCost(order, nation, scenario, null, game, null));
    }

    @Test void cityRecruitmentDoesNotCreateAnArmyForANamesakeAndMissingInputsDoNotReserveGold() {
        Cidade city = cityAtActor();
        city.setNome("Actor");
        PersonagemOrdem order = recruit("10", 100);
        order.getOrdem().setTipoPersonagem("F");
        assertEquals(1000, cost(order));
        order.setParametrosId(List.of(""));
        assertEquals(0, cost(order));
        order.setParametrosId(List.of("1", "missing"));
        assertEquals(0, cost(order));
    }
}
