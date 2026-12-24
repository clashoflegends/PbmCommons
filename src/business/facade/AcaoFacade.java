/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package business.facade;

import baseLib.BaseModel;
import business.converter.ConverterFactory;
import business.rules.FortificationPlan;
import business.services.RecruitmentRules;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import model.Cenario;
import model.Cidade;
import model.Habilidade;
import model.Local;
import model.Mercado;
import model.Nacao;
import model.Ordem;
import model.Partida;
import model.Personagem;
import model.PersonagemOrdem;
import model.TipoTropa;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import persistenceCommons.BundleManager;
import persistenceCommons.SettingsManager;
import persistenceCommons.SysApoio;

/**
 *
 * @author gurgel
 */
public class AcaoFacade implements Serializable {

    private static final Log log = LogFactory.getLog(AcaoFacade.class);
    private static final BundleManager labels = SettingsManager.getInstance().getBundleManager();
    private final LocalFacade localFacade = new LocalFacade();
    private final NacaoFacade nacaoFacade = new NacaoFacade();

    public String getImproveRank(Ordem ordem) {
        try {
            return SysApoio.iif(ordem.isImprove(), labels.getString("SIM"), labels.getString("NAO"));
        } catch (NullPointerException e) {
            return "-";
        }
    }

    public boolean isPointsSetupUnderLimit(BaseModel actor, int nationPackagesLimit) {
        if (actor.isNacaoClass()) {
            Nacao nacao = (Nacao) actor;
            final int current = getPointsSetup(nacao);
            return current < nationPackagesLimit;
        }
        return false;
    }

    public int getPointsSetup(Ordem ordem) {
        try {
            return ordem.getHabilidadesPoints();
        } catch (NullPointerException ex) {
            return 0;
        }
    }

    public int getPointsSetup(Nacao nacao) {
        int points = 0;
        for (PersonagemOrdem po : nacao.getAcoes().values()) {
            try {
                points += getPointsSetup(po.getOrdem());
            } catch (NullPointerException ex) {
            }
        }
        return points;
    }

    public int getCusto(Ordem ordem) {
        try {
            return ordem.getCusto();
        } catch (NullPointerException ex) {
            return 0;
        }
    }

    public int getCusto(PersonagemOrdem order) {
        try {
            return order.getOrdem().getCusto();
        } catch (NullPointerException ex) {
            return 0;
        }
    }

    public int getCusto(PersonagemOrdem order, Nacao nation, Cenario cenario, Mercado market) {
        return forecastCost(order, nation, cenario, market, null, null);
    }

    /** A single forecast pass can reserve one new army per commander without changing game state. */
    public int forecastCost(PersonagemOrdem order, Nacao nation, Cenario cenario, Mercado market,
            Partida game, Set<Personagem> newArmies) {
        try {
            if (isImproveCitySize(order)) {
                return improvementCost(order, nation, cenario);
            }
            switch (order.getOrdem().getCodigo()) {
                case "411":
                case "413":
                    return recruitmentCost(order, nation, cenario, game, newArmies);
                case "490":
                    return bridgeCost(order, nation);
                case "531":
                    Cidade port = orderCity(order, nation);
                    if (port == null) return 0;
                    return switch (port.getDocas()) {
                        case 0 -> port.getTamanho() >= 3 ? 2500 : 0;
                        case 1 -> port.getTamanho() >= 4 ? 4000 : 0;
                        default -> 0;
                    };
                case "485", "486", "487", "488", "489":
                case "494":
                    final Cidade city = orderCity(order, nation);
                    if (city == null || city.getFortificacao() >= 5) return 0;
                    final boolean labour = "494".equals(order.getOrdem().getCodigo())
                            && FortificationPlan.usesForcedLabour(nation, city);
                    if (labour || nation.hasHabilidade(";NFOR;")) {
                        return FortificationPlan.calculate(city, labour).gold();
                    }
                    return nacaoFacade.getCidadeFortificacaoCusto(city);
                case "315":
                    int productType = ConverterFactory.estoqueToInt(order.getParametrosId().get(0));
                    int qtGold = market.getProdutoVlCompra(ConverterFactory.intToProduto(productType, market.getProdutos()));
                    int qtProduct = SysApoio.parseInt(order.getParametrosId().get(1));
                    return qtProduct * qtGold;
                case "946":
                    return transferCost(order, nation);
                case "530", "535":
                    // Fixed construction prices do not debit a discounted order fee.
                    return order.getOrdem().getCusto();
                default:
                    return orderFee(order.getOrdem(), nation);
            }
        } catch (NullPointerException ex) {
            return 0;
        }
    }

    private int bridgeCost(PersonagemOrdem order, Nacao nation) {
        if (order.getParametrosId().isEmpty()) return 0;
        // Stored directions use the original order codes, independent of the UI language.
        int side = Integer.parseInt(ConverterFactory.direcaoToStr(order.getParametrosId().get(0)));
        Cidade city = orderCity(order, nation);
        if (side == 0 || city == null || city.getLocal() == null) return 0;
        Local hex = city.getLocal();
        if (hex.isPonte(side) || hex.isVau(side)) return 0;
        if (hex.isRiacho(side)) return 5000;
        return hex.isRio(side) && hex.isEstrada(side) ? 10000 : 0;
    }

    private int transferCost(PersonagemOrdem order, Nacao nation) {
        List<String> args = order.getParametrosId();
        if (args.size() < 2) return 0;
        int recipient = SysApoio.parseInt(args.get(0));
        if (recipient <= 0 || recipient == SysApoio.parseInt(nation.getCodigo())) return 0;
        Cidade city = orderCity(order, nation);
        if (city != null && city.isSitiado()) return 0;
        // The catalogue fee is an affordability gate. Commission is paid first, then the transfer.
        int cash = nation.getMoney();
        if (cash < orderFee(order.getOrdem(), nation)) return 0;
        int requested = Math.min(cash, SysApoio.parseInt(args.get(1)));
        if (requested <= 0) return 0;
        int commission = requested / 10;
        return commission + Math.min(requested, cash - commission);
    }

    private int recruitmentCost(PersonagemOrdem order, Nacao nation, Cenario scenario,
            Partida game, Set<Personagem> newArmies) {
        List<String> args = order.getParametrosId();
        if (args.size() < 2) return 0;
        String code = args.get(1);
        if (code == null || code.isBlank()) return 0;
        TipoTropa troop = scenario.getTipoTropas().get(code);
        if (troop == null || !code.equalsIgnoreCase(troop.getCodigo())) {
            troop = scenario.getTipoTropas().values().stream()
                    .filter(t -> code.equalsIgnoreCase(t.getCodigo())).findFirst().orElse(null);
        }
        if (troop == null) return 0;
        Personagem commander = orderCharacter(order, nation);
        Cidade city = commander == null ? nacaoFacade.getCidade(nation, order.getNome())
                : commander.getLocal() == null ? null : commander.getLocal().getCidade();
        int quantity = SysApoio.parseInt(args.get(0));
        if (game != null && city != null && city.getNacao() != null) {
            // In a host city the owner supplies the slots and the recruiter supplies the order limit.
            Nacao owner = city.getNacao();
            boolean sameCulture = city.getRaca() != null && city.getRaca() == owner.getRaca();
            int slots = RecruitmentRules.citySlots(city.getTamanho(), sameCulture, owner);
            int limit = Math.min(slots, RecruitmentRules.orderSlots(slots, game, nation));
            float factor = troop.getFactorRecruits(game.isNewRules());
            if (!(factor > 0)) return 0;
            int maximum = (int) (limit / factor);
            quantity = quantity <= 0 ? maximum : Math.min(quantity, maximum);
        } else if (quantity <= 0) {
            quantity = nacaoFacade.getCidadeRecruitingLimit(nation, order.getNome(), scenario);
        }
        if (quantity <= 0) return 0;
        long purchase = (long) quantity * troop.getRecruitCostMoney();
        if (nation.hasHabilidade(";NDH;")) {
            purchase = purchase * (100 - nation.getHabilidadeValor(";NDH;")) / 100;
        }
        long cost = orderFee(order.getOrdem(), nation) + purchase;
        // City recruitment is into the garrison or a designated target in the free-creation scenario.
        if (commander != null && !nation.hasHabilidadeNacao("0021") && !nation.hasHabilidade(";PAF;")
                && !new PersonagemFacade().isInExercito(commander)
                && (newArmies == null || newArmies.add(commander))) {
            cost += armyCreationCost(scenario);
        }
        return (int) Math.min(Integer.MAX_VALUE, cost);
    }

    private static int armyCreationCost(Cenario scenario) {
        for (String flag : List.of(";GA2;", ";GA5;", ";GA1;", ";GA0;")) {
            if (scenario.hasHabilidade(flag)) return scenario.getHabilidadeValor(flag);
        }
        return 5000;
    }

    private static Personagem orderCharacter(PersonagemOrdem order, Nacao nation) {
        String name = order.getNome();
        // A character and a city can share a name. Resolve character orders at the actor's hex.
        if (!"F".equals(order.getOrdem().getTipoPersonagem())) {
            for (Personagem pc : nation.getPersonagens()) {
                if (name.equals(pc.getNome())) {
                    return pc;
                }
            }
        }
        return null;
    }

    private Cidade orderCity(PersonagemOrdem order, Nacao nation) {
        Personagem pc = orderCharacter(order, nation);
        if (pc == null) return nacaoFacade.getCidade(nation, order.getNome());
        return pc.getLocal() == null ? null : pc.getLocal().getCidade();
    }

    private int improvementCost(PersonagemOrdem order, Nacao nation, Cenario scenario) {
        Cidade city = orderCity(order, nation);
        if (city == null || city.getTamanho() >= 5) return 0;
        Nacao owner = city.getNacao();
        int divisor = owner.hasHabilidade(";PPB;") ? owner.getHabilidadeValor(";PPB;")
                : owner.getHabilidadeNacaoValor("0045");
        int unitCost = 2000 / Math.max(1, divisor);
        boolean wdo = scenario != null && scenario.getCodigo() != null && scenario.isWdo();
        return (city.getTamanho() + (wdo ? 0 : 1)) * unitCost;
    }

    // Only these orders use the character-naming fee, including the successor and garrison variants.
    private static final Set<String> NAMING_ORDERS = Set.of("724", "725", "728", "729", "731", "732",
            "734", "735", "737", "738", "741", "743", "747");

    private static int orderFee(Ordem order, Nacao nation) {
        int fee = order.getCusto();
        if (nation == null || fee == 0) return fee;
        // Match the configured order type exactly, even for a character with multiple skills.
        String type = order.getTipoPersonagem();
        String power = switch (type == null ? "" : type) {
            case "E" -> ";PED;";
            case "A" -> ";PER;";
            case "C" -> ";PEC;";
            case "M" -> ";PEW;";
            case "F" -> ";PET;";
            default -> null;
        };
        if (power != null && nation.hasHabilidade(power)) {
            fee = fee * (100 - nation.getHabilidadeValor(power)) / 100;
        } else if ("E".equals(type) && nation.hasHabilidadeNacao("0041")) {
            fee = (int) (fee * 0.8f);
        }
        if (NAMING_ORDERS.contains(order.getCodigo())) {
            // Apply fertility after the class discount, truncating at each step.
            int discount = nation.hasHabilidade(";PPU;") ? nation.getHabilidadeValor(";PPU;")
                    : nation.getHabilidadeNacaoValor("0049");
            fee = fee * (100 - discount) / 100;
        }
        return fee;
    }

    public Collection<Habilidade> getHabilidades(Ordem ordem) {
        return ordem.getHabilidades().values();
    }

    public boolean isSetup(Ordem ordem) {
        return ordem.isNacaoOrdem();
    }

    public String getSetupDescription(Ordem ordem) {
        String ret = "";
        for (Habilidade hab : ordem.getHabilidades().values()) {
            if (hab.isPackage()) {
                for (Habilidade habilidade : hab.getHabilidades().values()) {
                    ret += habilidade.getNome() + "\n";
                }
            }
        }
        return ret;
    }

    public boolean isScout(PersonagemOrdem po) {
        try {
            return po.getOrdem().hasHabilidade(";ASR;");
        } catch (NullPointerException e) {
            return false;
        }
    }

    /**
     * The orders that raise a city's SIZE, which is what the {@code ;SCC;} proximity cap governs.
     *
     * Keyed on the order code rather than on an order habilidade, because the code IS an order's
     * behaviour here: PbmJudge's {@code OrdemJudgeFactory} dispatches on {@code switch (getCdOrdem())}
     * and these six are exactly the codes it routes to {@code OrdemBaseImproveCity}, whose
     * {@code criticaRequisitos} applies the cap. A code outside the set never reaches that class, so
     * the set cannot drift from the server short of someone editing that switch. 548 is in it because
     * it raises the size as well as the fortification.
     */
    private static final Set<Integer> IMPROVE_CITY_SIZE_ORDERS =
            new HashSet<>(Arrays.asList(548, 550, 551, 552, 553, 554));

    /** @see #IMPROVE_CITY_SIZE_ORDERS */
    public boolean isImproveCitySize(PersonagemOrdem po) {
        try {
            return IMPROVE_CITY_SIZE_ORDERS.contains(SysApoio.parseInt(po.getOrdem().getCodigo()));
        } catch (NullPointerException e) {
            return false;
        }
    }

    public boolean isMovimento(PersonagemOrdem po) {
        try {
            return po.getOrdem().isTipoMovimentacao();
        } catch (NullPointerException e) {
            return false;
        }
    }

    /**
     * True when this order relocates the character issuing it AND the destination can be computed
     * from the parameters alone.
     *
     * <b>A movement-TYPED order is not necessarily a move.</b> Over the whole {@code ordem_cenario}
     * catalogue, {@code tp_ordem='Mov'} covers sixteen orders and exactly two of them leave the
     * character where it stands - {@code Bloq} (840), which sets a blockade facing and subtracts
     * morale, and {@code MovCity} (845), which moves a CITY. Those two are the only ones whose first
     * parameter is a bare {@code Direcao}; every real character move carries either a destination
     * {@code Coordenada} or a plotted {@code Direcao_Ex} path. So the test is on parameter SHAPE and
     * needs no list of codes, which is what keeps it true for a scenario that adds a movement order
     * tomorrow.
     * <p>
     * {@code Coordenada} is looked for in ANY position, not just the first: {@code ArtMov} (826,
     * "Use Movement Magic Item") carries it behind the item and {@code FeitMov} (825, "Cast Movement
     * Spell") behind the spell, and both land the character on that hex.
     *
     * @see #isStationaryMovement
     */
    public boolean movesTheCharacter(PersonagemOrdem po) {
        if (!isMovimento(po)) {
            return false;
        }
        for (int ii = 0; ii < po.getOrdem().getParametrosIdeQtd(); ii++) {
            if (po.getOrdem().getParametroIde(ii).contains("Coordenada")) {
                return true;
            }
        }
        return po.getOrdem().getParametroIde(0).contains("Direcao_Ex");
    }

    /**
     * True for a movement-typed order that is KNOWN not to relocate the character: a bare
     * {@code Direcao} first parameter, which across the catalogue is {@code Bloq} and {@code MovCity}
     * and nothing else.
     *
     * This is deliberately not the negation of {@link #movesTheCharacter}. A third case exists - a
     * movement order that does relocate the character to a hex the parameters do not name, such as
     * {@code ArtMov} 805, which carries only {@code Artefato_Carried}. For that one the honest answer
     * is "they move, I cannot say where", and a caller that must not guess needs to tell it apart
     * from "they stay put".
     */
    public boolean isStationaryMovement(PersonagemOrdem po) {
        if (!isMovimento(po)) {
            return false;
        }
        final String first = po.getOrdem().getParametroIde(0);
        return first.contains("Direcao") && !first.contains("Direcao_Ex");
    }

    public boolean isResourceTransport(PersonagemOrdem po) {
        try {
            return po.getOrdem().hasHabilidade(";ART;");
        } catch (NullPointerException e) {
            return false;
        }
    }

    public boolean isMovimentoDirection(PersonagemOrdem po) {
        try {
            return po.getOrdem().isTipoMovimentacao() && po.getOrdem().getParametroIde(0).contains("Direcao");
        } catch (NullPointerException e) {
            return false;
        }
    }

    public Local getLocalDestination(Personagem pers, PersonagemOrdem po, SortedMap<String, Local> locais) {
        for (int ii = 0; ii < po.getOrdem().getParametrosIdeQtd(); ii++) {
            if (!po.getOrdem().getParametroIde(ii).contains("Coordenada")) {
                continue;
            }
            final String coord = po.getParametrosId().get(ii);
            return locais.get(coord);
        }
        return null;
    }

    /**
     * Assumes that last city parameter is the destination
     *
     * @param pers
     * @param po
     * @param locais
     * @return
     */
    public SortedMap<Integer, Local> getCityDestination(Personagem pers, PersonagemOrdem po, SortedMap<String, Local> locais) {
        final SortedMap<Integer, Local> cities = new TreeMap<>();
        int sequence = 1;
        for (int ii = 0; ii < po.getOrdem().getParametrosIdeQtd(); ii++) {
            if (!po.getOrdem().getParametroIde(ii).contains("Cidade") && !po.getOrdem().getParametroIde(ii).contains("Coordenada")) {
                continue;
            }
            final String coord = po.getParametrosId().get(ii);
            cities.put(sequence++, locais.get(coord));
        }
        return cities;
    }

    public SortedMap<Integer, Local> getLocalDestinationPath(Personagem pers, PersonagemOrdem po, SortedMap<String, Local> locais) {
        //FIXME: Regrets not having hex list as opposed to directions list. Fixme someday?
        Local currentBase = pers.getLocal();
        final SortedMap<Integer, Local> pathArmyMov = new TreeMap<>();
        int idx = 0;
        final List<String> directions = new ArrayList<>();
        directions.addAll(ConverterFactory.armyPathToList(po.getParametrosId().get(0)));
        for (String direction : directions) {
            //TODO: If there's army movement, then needs to calculate final hex. 
            final String coord = localFacade.getIdentificacaoVizinho(currentBase, direction);
            currentBase = locais.get(coord);
            pathArmyMov.put(idx++, currentBase);
        }
        return pathArmyMov;
    }
}
