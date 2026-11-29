/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package business.facade;

import business.converter.ConverterFactory;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import model.Artefato;
import model.Cenario;
import model.Cidade;
import model.Exercito;
import model.Habilidade;
import model.Jogador;
import model.Local;
import model.Mercado;
import model.Nacao;
import model.Partida;
import model.Personagem;
import model.Produto;
import model.Terreno;
import model.World;
import msgs.BaseMsgs;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import persistenceCommons.SysApoio;

/**
 *
 * @author gurgel
 */
public final class LocalFacade implements Serializable {

    private static final Log log = LogFactory.getLog(LocalFacade.class);
    private final SortedMap<String, String> landmarkImage = new TreeMap<>();
    private static final CenarioFacade cenarioFacade = new CenarioFacade();
    private static final CidadeFacade cidadeFacade = new CidadeFacade();
    private static final MercadoFacade mercadoFacade = new MercadoFacade();
    private static final NacaoFacade nacaoFacade = new NacaoFacade();

    public LocalFacade() {
        doLoadLandmarksImage();
    }

    private void doLoadLandmarksImage() {
        landmarkImage.put(";LFC;", "/images/mapa/feature_cave.gif");
        landmarkImage.put(";LFH;", "/images/mapa/feature_henges.gif");
        landmarkImage.put(";LFI;", "/images/mapa/feature_igloo.gif");
        landmarkImage.put(";LFK;", "/images/mapa/feature_lake.gif");
        landmarkImage.put(";LFL;", "/images/mapa/feature_liths.gif");
        landmarkImage.put(";LFE;", "/images/mapa/feature_temple.gif");
        landmarkImage.put(";LFR;", "/images/mapa/feature_ruins.gif");
        landmarkImage.put(";LFT;", "/images/mapa/feature_tower.gif");
        landmarkImage.put(";LFW;", "/images/mapa/feature_weirwood.gif");
    }

    /**
     * Landmarks that must NOT be handed out by the random respawn
     * ({@code MilestoneCalculos.executaLandmarkRespawn}).
     *
     * The registry above is shared by every scenario - it drives rendering AND, until this split, the
     * respawn pool - so simply registering a GoT-flavoured landmark would have started spawning it in
     * LOTR and First Age games too. Anything listed here is hand-seeded on the map only
     * ({@code hexagono.habilidades}), which is how the weirwoods are placed.
     *
     * If a landmark here should later respawn, gate it on a scenario/variante habilidade rather than
     * deleting it from this set (mirroring {@code ;STS;} for scenario special troops).
     */
    private static final Set<String> LANDMARKS_NO_RESPAWN = Collections.unmodifiableSet(
            new TreeSet<>(Arrays.asList(";LFW;")));

    public SortedMap<String, Artefato> getArtefatos(Local local) {
        return local.getArtefatos();
    }

    public static int getRow(Local local) {
        return Integer.parseInt(local.getCodigo().substring(2));
    }

    public static int getCol(Local local) {
        return Integer.parseInt(local.getCodigo().substring(0, 2));
    }

    public static int getRow(String coordinates) {
        return Integer.parseInt(coordinates.substring(2));
    }

    public static int getCol(String coordinates) {
        return Integer.parseInt(coordinates.substring(0, 2));
    }

    public static String getCoordenadas(Local local) {
        if (local == null) {
            return "-";
        } else {
            return local.getCoordenadas();
        }
    }

    public SortedMap<String, Exercito> getExercitos(Local local) {
        return local.getExercitos();
    }

    /**
     * List alive chars at the hex
     *
     * @param local
     * @return
     */
    public SortedMap<String, Personagem> getPersonagens(Local local) {
        PersonagemFacade personagemFacade = new PersonagemFacade();
        final SortedMap<String, Personagem> ret = new TreeMap<>();
        for (Personagem personagem : local.getPersonagens().values()) {
            if (personagemFacade.isLocalConhecido(personagem)) {
                ret.put(personagem.getCodigo(), personagem);
            }
        }
        return ret;
    }

    public String getTerrenoNome(Local local) {
        try {
            return local.getTerreno().getNome();
        } catch (NullPointerException ex) {
            return "-";
        }
    }

    public String getClima(Local local) {
        try {
            return BaseMsgs.localClima[local.getClima()];
        } catch (NullPointerException ex) {
            return "-";
        }
    }

    public Cidade getCidade(Local local) {
        return local.getCidade();
    }

    public String getTerrenoCodigo(Local local) {
        return local.getTerreno().getCodigo();
    }

    /**
     * Deve ser utilizado quando importa o observador, no caso, se cidade é
     * oculta.
     *
     * @param local
     * @param observer
     * @return
     */
    public boolean isCidade(Local local, Nacao observer) {
        try {
            final Cidade cidade = local.getCidade();
            return (cidade != null && (!cidade.isOculto() || cidade.getNacao() == observer));
        } catch (NullPointerException ex) {
            return false;
        }
    }

    /**
     * Este deve ser usado para verificar a existencia da cidade, sem importar
     * se é oculta.
     *
     * @param local
     * @return
     */
    public boolean isCidade(Local local) {
        return (local.getCidade() != null);
    }

    public boolean isBigCity(Local local) {
        return (cidadeFacade.isBigCity(local.getCidade()));
    }

    public boolean isCidadeFortificada(Local local) {
        if (!isCidade(local)) {
            return false;
        }
        return local.getCidade().isFortificado();
    }

    public boolean isEstrada(Local local, int direcao) {
        return local.isEstrada(direcao);
    }

    public boolean isPonte(Local local, int direcao) {
        return local.isPonte(direcao);
    }

    public boolean isLanding(Local local, int direcao) {
        return local.isLanding(direcao);
    }

    public boolean isRiacho(Local local, int direcao) {
        return local.isRiacho(direcao);
    }

    public boolean isRio(Local local, int direcao) {
        return local.isRio(direcao);
    }

    public boolean isVau(Local local, int direcao) {
        return local.isVau(direcao);
    }

    public boolean isAncoravel(Local local) {
        return isAncoravelSemLanding(local) || business.NavalAccess.hasLanding(local);
    }

    /** Terrain/port criterion for callers that are not asking about a navy's anchoring rights. */
    public boolean isAncoravelSemLanding(Local local) {
        return local.getTerreno().isAncoravel() || this.isDocas(local);
    }

    public boolean isDocas(Local local) {
        try {
            return local.getCidade().getDocas() > 0;
        } catch (NullPointerException ex) {
            return false;
        }
    }

    /**
     * Testa o lado em que esta cruzando mais o dois adjacentes por um rio.
     *
     * @param destino
     * @param direcao
     * @return
     */
    public boolean isRioLado(Local local, int direcao) {
        boolean ret = false;
        for (int ii = -1; !ret && ii <= 1; ii++) {
            int temp = ConverterFactory.getDirecao(direcao + ii);
            if (!ret && local.isRio(temp)) {
                ret = true;
            }
        }
        return ret;
    }

    public boolean isBarcos(Local local) {
        ExercitoFacade exercitoFacade = new ExercitoFacade();
        for (Exercito exercito : local.getExercitos().values()) {
            if (exercitoFacade.isEsquadra(exercito)) {
                return true;
            }
        }
        return false;
    }

    public boolean isRastroExercito(Local local, int direcao) {
        return local.isRastro(direcao);
    }

    public Local getLocalVizinho(Local local, String direcao, SortedMap<String, Local> lista) {
        return lista.get(getIdentificacaoVizinho(local, direcao));
    }

    public Local getLocalVizinho(Local local, int direcao, SortedMap<String, Local> lista) {
        return lista.get(getIdentificacaoVizinho(local, direcao));
    }

    public String getIdentificacaoVizinho(Local atual, String nmDirecao) {
        return getIdentificacaoVizinho(atual, ConverterFactory.direcaoToInt(nmDirecao));
    }

    public String getIdentificacaoVizinho(Local atual, int direcao) {
        if (direcao == 0) {
            //short circuit response
            return atual.getCodigo();
        }
        //int newHex[] = this.identificacaoToInt();
        Integer lCol = LocalFacade.getCol(atual);
        Integer lRow = LocalFacade.getRow(atual);
        //calcula row & col
        switch (direcao) {
            case 0: //C 0 0
                break;
            case 1: //NO 0 -1
                if ((lRow % 2) == 1) {
                    lCol--;
                }
                lRow--;
                break;
            case 2: //NE +1 -1
                if ((lRow % 2) == 0) {
                    lCol++;
                }
                lRow--;
                break;
            case 3: //L +1 0
                lCol++;
                break;
            case 4: //SE +1 +1
                if ((lRow % 2) == 0) {
                    lCol++;
                }
                lRow++;
                break;
            case 5: //SO 0 +1
                if ((lRow % 2) == 1) {
                    lCol--;
                }
                lRow++;
                break;
            case 6: //O -1 0
                lCol--;
                break;
            default:
                //direcao inválida
                lCol = -1;
                lRow = -1;
                break;
        }
        //converte de volta para string e retorna o Hex
        return SysApoio.pointToCoord(lCol, lRow);
    }

    public int getDistancia(Local origem, Local destino) {
        if (origem == destino) {
            return 0;
        } else {
            int rowOrigem = LocalFacade.getRow(origem);
            int colOrigem = LocalFacade.getCol(origem);
            int rowDestino = LocalFacade.getRow(destino);
            int colDestino = LocalFacade.getCol(destino);
            return SysApoio.getDistancia(colOrigem, colDestino, rowOrigem, rowDestino);
        }
    }

    /**
     * Return highValue if there isn't a capital
     *
     * @param nation
     * @param destino
     * @return
     */
    public int getDistanciaToCapital(Nacao nation, Local destino) {
        Local capital;
        try {
            capital = nation.getCapital().getLocal();
        } catch (NullPointerException e) {
            //Return highValue if there isn't a capital
            return 9999;
        }
        return this.getDistancia(capital, destino);
    }

    public HashMap<Local, Integer> getLocalRange(Local local, int range, boolean borderOnly, SortedMap<String, Local> listLocais) {
        HashMap<Local, Integer> list = new HashMap<>();
        for (Local target : listLocais.values()) {
            final int distancia = getDistancia(local, target);
            if (borderOnly && distancia == range) {
                //no filling, border only
                list.put(target, distancia);
            } else if (!borderOnly && distancia <= range) {
                //with filling
                list.put(target, distancia);
            }
        }
        return list;
    }

    public boolean isAgua(Local local) {
        return local.getTerreno().isAgua();
    }

    public boolean isVisible(Local local) {
        return local.isVisible();
    }

    public boolean isVisible(Local local, Jogador observer, World world) {
        final String flags = local.getVisibilidadeNacao();
        if (flags == null || flags.trim().equals("")) {
            //no one has visibility
            return false;
        }
        String[] elem = flags.split(";");
        for (String elem1 : elem) {
            String[] nat = elem1.split("=");
            if (SysApoio.parseInt(nat[1]) <= 0) {
                continue;
            }
            for (Nacao nation : world.getNacoes().values()) {
                if (SysApoio.parseInt(nat[0]) != nation.getId()) {
                    continue;
                }
                if (observer.isJogadorAliado(nation)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isCampingAllowed(Jogador player, Local local) {
        try {
            for (Nacao nation : player.getNacoes().values()) {
                if (!nacaoFacade.isHexagonoRestrictedToCamping(nation, local)) {
                    return true;
                }
            }
            return (false);
        } catch (Exception exception) {
            return false;
        }
    }

    /**
     * @param personagem
     * @param tipo
     * @param tipo 0 = todos - self
     * @param tipo 1 = mesma nacao - minha nacao
     * @param tipo 2 = outras nacoes - self
     * @param tipo 3 = em exercito e com pericia de comandante, qualquer nacao -
     * self + Null (optional)
     * @param tipo 4 = todos + self
     * @param tipo 5 = outras nacoes nao-aliadas (inimigos + neutros de outras nacoes); sem a minha nacao nem aliados - self
     * @param tipo 6 = a minha nacao + nacoes amigas (sem inimigos) - self
     * @param tipo 7 = a minha nacao + nacoes amigas (sem inimigos) + o actor
     * @return
     */
    public Personagem[] listPersonagemLocal(Local local, Personagem personagem, int tipo) {
        List<Personagem> ret = new ArrayList();
        switch (tipo) {
            case 0:
                ret.addAll(local.getPersonagens().values());
                ret.remove(personagem);
                break;
            case 1:
                for (Personagem pers : local.getPersonagens().values()) {
                    if (personagem != pers && personagem.getNacao() == pers.getNacao()) {
                        ret.add(pers);
                    }
                }
                ret.remove(personagem);
                break;
            case 2:
                ret.addAll(local.getPersonagens().values());
                ret.removeAll(personagem.getNacao().getPersonagens());
                ret.remove(personagem);
                break;
            case 3:
                for (Personagem pers : local.getPersonagens().values()) {
                    if (pers.isComandante()) {
                        ret.add(pers);
                    }
                }
                if (personagem != null && personagem.isComandaExercito()) {
                    ret.remove(personagem);
                }
                break;
            case 4:
                ret.addAll(local.getPersonagens().values());
                break;
            case 5:
                // "NoNacao": other nations that are NOT allies (enemies + neutrals of other nations).
                // Excludes self, my own nation, and allied nations. isAmigo(self)==false, so the own-nation
                // check must be explicit or your own PCs leak in.
                for (Personagem pers : local.getPersonagens().values()) {
                    if (personagem != pers
                            && personagem.getNacao() != pers.getNacao()
                            && !personagem.getNacao().isAmigo(pers.getNacao())) {
                        ret.add(pers);
                    }
                }
                ret.remove(personagem);
                break;
            case 6:
                // mine + friendly nations, no enemies (flip of case 5). isAmigo(self) is false
                // (getRelacionamento(this)==0), so own nation must be matched explicitly.
                for (Personagem pers : local.getPersonagens().values()) {
                    if (personagem != pers
                            && (personagem.getNacao() == pers.getNacao()
                                || personagem.getNacao().isAmigo(pers.getNacao()))) {
                        ret.add(pers);
                    }
                }
                ret.remove(personagem);
                break;
            case 7:
                // case 6 + the actor: mine + friendly nations (no enemies), actor kept.
                for (Personagem pers : local.getPersonagens().values()) {
                    if (personagem.getNacao() == pers.getNacao()
                            || personagem.getNacao().isAmigo(pers.getNacao())) {
                        ret.add(pers);
                    }
                }
                break;
            default:
                break;
        }
        return (Personagem[]) ret.toArray(new Personagem[0]);
    }

    public Personagem[] listPersonagemLocal(Local local, Nacao nacao) {
        List<Personagem> ret = new ArrayList();
        for (Personagem pers : local.getPersonagens().values()) {
            if (nacao == pers.getNacao() && !pers.isHero()) {
                //check if hero
                ret.add(pers);
            }
        }
        return (Personagem[]) ret.toArray(new Personagem[0]);
    }

    public void doClearVisibility(Local local, Partida game) {
        if (!local.isVisible()) {
            local.setRastro("");
            //remove all terrain landmarks
            this.remTerrainLandmark(local);
            //remove volatile
            local.remHabilidade(";LHO;");
            //remove battle sites
            local.remHabilidade(";LHC;");
            if (!game.isInformationNetwork()) {
                //battle sites visible if GIN is enabled for the game
                local.remHabilidade(";LHCA;");
                local.remHabilidade(";LHCN;");
            }
        }
        if (!local.isProducaoInfo()) {
            local.clearProducao();
        }
        local.setVisibilidadeNacao("");
    }

    public boolean isCombatTookPlace(Local local) {
        return local.hasHabilidade(";LHC;");
    }

    public boolean isCombatTookPlaceBigNavy(Local local) {
        return local.hasHabilidade(";LHCN;");
    }

    public boolean isCombatTookPlaceBigArmy(Local local) {
        return local.hasHabilidade(";LHCA;");
    }

    public boolean isOverrunTookPlace(Local local) {
        return local.hasHabilidade(";LHO;");
    }

    public boolean isTerrenoMontanhaColina(Terreno terreno) {
        return terreno.isMontanha() || terreno.isColina();
    }

    public boolean isTerrenoFloresta(Terreno terreno) {
        return terreno.isFloresta();
    }

    public boolean isTerrenoPlains(Terreno terreno) {
        return terreno.isPlanicie();
    }

    public boolean hasTerrainLandmark(Local local) {
        for (String landmark : getTerrainLandmarksImage().keySet()) {
            if (local.hasHabilidade(landmark)) {
                return true;
            }
        }
        return false;
    }

    public boolean isTerrainLandmark(Habilidade landmark) {
        return landmark.hasHabilidade(";FFL;");
    }

    public boolean isTerrainLandmarkSpire(Local local) {
        return local.hasHabilidade(";LFT;");
    }

    public boolean isTerrainLandmarkLake(Local local) {
        return local.hasHabilidade(";LFK;");
    }

    public boolean isTerrainLandmarkLith(Local local) {
        return local.hasHabilidade(";LFL;");
    }

    public boolean isTerrainLandmark(Local local) {
        for (Habilidade landmark : local.getHabilidades().values()) {
            if (isTerrainLandmark(landmark)) {
                return true;
            }
        }
        return false;
    }

    public boolean isTerrainLandmarkCave(Local local) {
        return local.hasHabilidade(";LFC;");
    }

    public boolean isTerrainLandmarkHenge(Local local) {
        return local.hasHabilidade(";LFH;");
    }

    public boolean isTerrainLandmarkIgloo(Local local) {
        return local.hasHabilidade(";LFI;");
    }

    public boolean isTerrainLandmarkRuin(Local local) {
        return local.hasHabilidade(";LFR;");
    }

    public boolean isTerrainLandmarkTemple(Local local) {
        return local.hasHabilidade(";LFE;");
    }

    /** Weirwood (GoT): hand-seeded only, never part of the random respawn pool. */
    public boolean isTerrainLandmarkWeirwood(Local local) {
        return local.hasHabilidade(";LFW;");
    }

    public boolean isTerrainLandmarkSpent(Local local) {
        return local.hasHabilidade(";LFX;");
    }

    public List<Habilidade> getTerrainLandmark(Local local) {
        List<Habilidade> ret = new ArrayList<>();
        for (Habilidade landmark : local.getHabilidades().values()) {
            if (isTerrainLandmark(landmark)) {
                ret.add(landmark);
            }
        }
        return ret;
    }

    public SortedMap<String, String> getTerrainLandmarksImage() {
        return landmarkImage;
    }

    /**
     * The landmark codes the Judge may place at random (see {@link #LANDMARKS_NO_RESPAWN}). This is NOT the
     * full registry: use {@link #getTerrainLandmarksImage} for rendering/naming, which must know every code.
     */
    public Set<String> getTerrainLandmarksCodigo() {
        final SortedSet<String> ret = new TreeSet<>(landmarkImage.keySet());
        ret.removeAll(LANDMARKS_NO_RESPAWN);
        return ret;
    }

    public boolean remTerrainLandmark(Local local) {
        boolean ret = false;
        final List<Habilidade> list = new ArrayList<>(local.getHabilidades().values());
        for (Habilidade hab : list) {
            if (hab.hasHabilidade(";FFL;")) {
                local.remHabilidade(hab);
                ret = true;
            }
        }
        return ret;
    }

    public void addHabilidade(Local local, Habilidade hab) {
        local.addHabilidade(hab);
    }

    /**
     *
     * @param baseLocal the value of baseHex
     * @param range the value of range
     */
    public Set<Local> listLocalRange(Local baseLocal, int range, SortedMap<String, Local> lista) {
        final Set<Local> visibleHexes = new TreeSet<>();
        final Set<Local> borderHexes = new TreeSet<>();
        //cant mutate borderHex while in a loop.
        final Set<Local> newBorderHexes = new TreeSet<>();

        //add self
        visibleHexes.add(baseLocal);
        //initial seed for border
        borderHexes.add(baseLocal);
        for (int radius = 1; radius <= range; radius++) {
            for (Local border : borderHexes) {
                for (int ii = 1; ii < 7; ii++) {
                    Local localVizinho = this.getLocalVizinho(border, ii, lista);
                    if (localVizinho == null) {
                        //edge of map
                        continue;
                    }
                    if (visibleHexes.contains(localVizinho)) {
                        //Already done, inside the border
                        continue;
                    }
                    //list border for the next loop, overlap removed by Set.
                    newBorderHexes.add(localVizinho);
                }
            }
            //clear list for a new hex
            borderHexes.clear();
            borderHexes.addAll(newBorderHexes);
            //add all visible to final list. Set will remove intersection
            visibleHexes.addAll(newBorderHexes);
            //clear new border
            newBorderHexes.clear();
        }
        return visibleHexes;
    }

    public void remDecorations(Local local) {
        //landmarks
        remTerrainLandmark(local);
        //roads 
        local.setEstrada("");
        //rivers
        local.setRiacho("");
        local.setRio("");
        //bridges
        local.setPonte("");
        local.setVau("");
    }

    public void setTerrenoHighSea(Local local, Terreno terreno) {
        local.setTerreno(terreno);
    }

    public boolean isKeyLocal(Local local) {
        try {
            return local.hasHabilidade(";LSK;");
        } catch (NullPointerException e) {
            return false;
        }
    }

    public boolean isKeyLocalCity(Local local) {
        return isKeyLocal(local) || cidadeFacade.isKeyCity(local.getCidade());
    }

    public SortedMap<Produto, Integer> getProduction(Local hex) {
        return hex.getProducao();
    }

    public int getProductionNatural(Local hex, Produto product) {
        return hex.getProducaoNatural(product);
    }

    public int getProductionClimate(Local hex, Produto product) {
        return hex.getProducaoClima(product);
    }

    public int getProduction(Local hex, Produto produto, Cenario cenario, int turno) {
        if (this.isCidade(hex)) {
            return cidadeFacade.getProducao(hex.getCidade(), produto, cenario, turno);
        } else {
            return this.getProductionBase(hex, produto, cenario, turno);
        }
    }

    public int getProduction(Local local,Produto product,model.Partida game) {
        return isCidade(local) ? cidadeFacade.getProducao(local.getCidade(),product,game)
                : getProductionBase(local,product,game.getCenario(),game.getTurno());
    }

    public int getProductionBase(Local local,Produto product,model.Partida game) {
        return isCidade(local) ? cidadeFacade.getProductionWinterBase(local.getCidade(),product,game)
                : getProductionBase(local,product,game.getCenario(),game.getTurno());
    }

    public int getProductionBonusWihtout(Local local,Produto product,model.Partida game) {
        if(!isCidade(local)) return getProductionBase(local,product,game);
        int[] production=cidadeFacade.getProducaoAndBonus(local.getCidade(),product,game);
        return production[0]-production[1];
    }

    public int getProductionSell(Local local,Produto product,Mercado market,model.Partida game) {
        return mercadoFacade.getSell(product,getProduction(local,product,game),market);
    }

    public int getProductionBestSell(Local local,Mercado market,model.Partida game) {
        int best=0;
        for(Produto product:market.getProdutos()) best=Math.max(best,getProductionSell(local,product,market,game));
        return best;
    }

    public int getProductionBase(Local hex, Produto produto, Cenario cenario, int turno) {
        return this.getProductionClimate(hex, produto) * cenarioFacade.getResourcesWinterReduction(cenario, turno) / 100;
    }

    /**
     *
     * @param hex
     * @param produto
     * @param cenario
     * @param turno
     * @return production modified by city but discounting bonus from powers
     */
    public int getProductionBonusWihtout(Local hex, Produto produto, Cenario cenario, int turno) {
        int[] producaoAndBonus = cidadeFacade.getProducaoAndBonus(hex.getCidade(), produto, cenario, turno);
        return producaoAndBonus[0] - producaoAndBonus[1];
    }

    /**
     *
     * @param hex
     * @param produto
     * @param cenario
     * @param turno
     * @return only the amount of bonus from nation powers, excluding the base
     * production.
     */
    private int getProductionBonusOnly(Local hex, Produto produto, Cenario cenario, int turno) {
        return cidadeFacade.getProducaoAndBonus(hex.getCidade(), produto, cenario, turno)[1];
    }

    /**
     * local production only. Don't consider city storages. Do consider nation
     * and city powers.
     *
     * @param hex
     * @param product
     * @param market
     * @param scenario
     * @param turn
     * @return
     */
    public int getProductionSell(Local hex, Produto product, Mercado market, Cenario scenario, int turn) {
        final int qtProduct = getProduction(hex, product, scenario, turn);
        return mercadoFacade.getSell(product, qtProduct, market);
    }

    /**
     * local production only. Don't consider city storages. Do consider nation
     * and city powers.
     *
     * @param hex
     * @param mercado
     * @param cenario
     * @param turno
     * @return
     */
    public int getProductionBestSell(Local hex, Mercado mercado, Cenario cenario, int turno) {
        return mercadoFacade.getBestSellProduction(hex, mercado, cenario, turno);
    }

    public List listaPresencas(Local hex) {
        PersonagemFacade personagemFacade = new PersonagemFacade();
        List listaPresencas = new ArrayList();
        //lista personagems
        try {
            for (Personagem personagem : hex.getPersonagens().values()) {
                if (personagemFacade.isComandaExercito(personagem)) {
                    listaPresencas.add(personagem.getExercito());
                } else {
                    listaPresencas.add(personagem);
                }
            }
        } catch (NullPointerException ex) {
        }
        //FIXME: lista exercitos
        //FIXME: lista artefatos
        return listaPresencas;
    }

    public String getNome(Local local) {
        return local.getNome();
    }

    public String getDocasNome(Local local) {
        return cidadeFacade.getDocasNome(local.getCidade());
    }

    public String getFortificacaoNome(Local local) {
        return cidadeFacade.getFortificacaoNome(local.getCidade());
    }

    public String getNacaoNome(Local local) {
        try {
            return cidadeFacade.getNacaoNome(local.getCidade());
        } catch (NullPointerException e) {
            return "-";
        }
    }

    /**
     * Strips padding from a hex's six direction sets (river, brook, ford, road, bridge, landing).
     * <p>
     * Each is one digit per hex side, read back with {@code contains()}, so surrounding whitespace
     * carries no meaning - but it is not free: the columns are {@code varchar(6)}, exactly the six
     * sides, and the map editor concatenates onto whatever it loaded (most stored rows are a single
     * space). A hex that ends up using all six sides then needs 7 characters and the world import dies
     * on a MysqlDataTruncation, aborting the whole run. Applied where a world file is written and where
     * one is read back, so neither a new file nor an existing one can carry the padding.
     */
    public static void normalizeDirections(Local local) {
        if (local == null) {
            return;
        }
        local.setRio(trimDirections(local.getRio()));
        local.setRiacho(trimDirections(local.getRiacho()));
        local.setVau(trimDirections(local.getVau()));
        local.setEstrada(trimDirections(local.getEstrada()));
        local.setPonte(trimDirections(local.getPonte()));
        local.setLanding(trimDirections(local.getLanding()));
    }

    /** Normalizes every hex of a world. */
    public static void normalizeDirections(java.util.Collection<Local> locais) {
        if (locais == null) {
            return;
        }
        for (Local local : locais) {
            normalizeDirections(local);
        }
    }

    private static String trimDirections(String direcoes) {
        return direcoes == null ? "" : direcoes.trim();
    }

    public String getTamanhoNome(Local local) {
        return cidadeFacade.getTamanhoNome(local.getCidade());
    }
}
