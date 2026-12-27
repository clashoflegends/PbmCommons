/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package business.facade;

import business.combat.ArmySim;
import business.interfaces.IExercito;
import java.io.Serializable;
import model.Cidade;
import model.Exercito;
import model.Local;
import model.Nacao;
import model.Pelotao;
import model.Terreno;
import model.TipoTropa;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

/**
 * The BattleSim's view of combat, and the one place its ownership boundary is defined.
 *
 * <h3>What the simulator owns, and what it borrows</h3>
 *
 * The player can retype anything in the BattleSim, so the rule is that every object he can edit must
 * belong to the simulator and nothing he edits may reach the world loaded from the EGF.
 *
 * <table>
 *   <tr><th>Type</th><th>Owned or shared</th><th>Why</th></tr>
 *   <tr><td>{@link ArmySim}</td><td>OWNED</td>
 *       <td>Created per simulation. Never a live {@link Exercito}.</td></tr>
 *   <tr><td>{@link Pelotao}</td><td>OWNED</td>
 *       <td>Holds quantity, training, weapon and armour, all editable. Cloned by
 *           {@code ArmySim.doClonePelotoes}.</td></tr>
 *   <tr><td>{@link TipoTropa}</td><td>shared, read only</td>
 *       <td>The scenario's troop catalogue. The simulator repoints a platoon at a different entry but
 *           never edits an entry, and copying it would break identity comparisons.</td></tr>
 *   <tr><td>{@link Cidade}</td><td>OWNED</td>
 *       <td>Holds loyalty, size and fortification, all editable and all three inputs to
 *           {@link #getCityDefenseCombat}. Cloned by {@code CombatScenario.setLocal}, shallowly, so
 *           its own {@code Nacao} / {@code Local} / {@code Terreno} stay shared. Moved here from
 *           "shared" when the city became a participant rather than scenery.</td></tr>
 *   <tr><td>{@link Nacao}, {@link Terreno}, {@link Local}</td><td>shared, read only</td>
 *       <td>Context, not content. Selected, never mutated.</td></tr>
 * </table>
 *
 * <h3>Moving the line</h3>
 *
 * When the catalogue itself becomes editable (magic items, NPCs and powers as what-if data),
 * {@code TipoTropa} moves to OWNED and gets cloned here like {@code Pelotao} is today. That is the
 * only change needed: the boundary is stated once, in this table, and enforced by
 * {@code ArmySimOwnershipTest} and {@code ArmySimWorldUnchangedTest}.
 *
 * <h3>Why this is written down</h3>
 *
 * Both {@code ArmySim} copy constructors used to do {@code platoons.putAll(source)}, which copies the
 * map and shares the platoons. Editing a platoon in the simulator therefore edited the real army for
 * the rest of the session, silently, on the one screen where a player expects to be able to try
 * anything. The fix is small; not noticing it for years was the expensive part.
 *
 * @author jmoura
 */
public class BattleSimFacade implements Serializable {

    private static final Log log = LogFactory.getLog(BattleSimFacade.class);
    private static final int[] bonusFortificacaoCumulativo = {0, 2000, 6000, 10000, 16000, 24000};
    private static final int[] bonusFortificacao = {0, 2000, 4000, 4000, 6000, 8000};
    private static final int[] bonusTamanho = {0, 200, 500, 1000, 2500, 5000};
    private final LocalFacade lf = new LocalFacade();
    private final NacaoFacade nf = new NacaoFacade();
    private final ExercitoFacade ef = new ExercitoFacade();

    public ArmySim clone(Exercito army) {
        return new ArmySim(army);
    }

    public ArmySim clone(ArmySim army) {
        return new ArmySim(army);
    }

    public Pelotao clone(Pelotao platoon) {
        return platoon.clone();
    }

    //Army methods start here
    public int getArmyAttackBase(IExercito army, String habilidade, Local local) {
        int ret = 0;
        for (Pelotao pelotao : army.getPelotoes().values()) {
            if (pelotao.getTipoTropa().hasHabilidade(habilidade)) {
                ret += this.getPlatoonAttack(pelotao, army, local);
            }
        }
        return ret;
    }

    public int getArmyAttackBaseNot(IExercito army, String habilidadeNot, Local local) {
        int ret = 0;
        for (Pelotao pelotao : army.getPelotoes().values()) {
            if (!pelotao.getTipoTropa().hasHabilidade(habilidadeNot)) {
                ret += this.getPlatoonAttack(pelotao, army, local);
            }
        }
        return ret;
    }

    public int getArmyAttackBaseLand(IExercito army, Local local) {
        return getArmyAttackBaseNot(army, ";TTN;", local);
    }

    public float getArmyAttack(IExercito exercito, boolean naval) {
        float ret = 0;
        for (Pelotao pelotao : exercito.getPelotoes().values()) {
            if (naval == pelotao.getTipoTropa().isBarcos()) {
                ret += getPlatoonAttack(pelotao, exercito, exercito.getLocal(), exercito.getTerreno());
            }
        }
        return ret;
    }

    public int getArmyAttackBonus(IExercito army) {
        return army.getAttackBonus();
    }

    private float getArmyBonusModifier(IExercito exercito) {
        return ((float) exercito.getComandantePericia() + (float) exercito.getMoral() + 200f) / 4f;
    }

    public int getArmyDefense(IExercito exercito, boolean naval) {
        //TODO: combate em terra vs. naval
        int ret = 0;
        for (Pelotao pelotao : exercito.getPelotoes().values()) {
            if (naval == pelotao.getTipoTropa().isBarcos()) {
                ret += getPlatoonDefense(exercito, pelotao);
            }
        }
        return ret;
    }

    //replaced getConstituicaoTotalLand
    public int getArmyDefenseTotalLand(IExercito army) {
        int ret = 0;
        float total = 0F;
        for (Pelotao pelotao : army.getPelotoes().values()) {
            if (!pelotao.getTipoTropa().isBarcos()) {
                total += getPlatoonDefense(army, pelotao);
            }
        }
        if (total > 0F) {
            ret += (int) total + army.getArmyDefenseBonus();
        }
        return ret;
    }

    public int getArmyDefenseBonus(IExercito army) {
        return army.getArmyDefenseBonus();
    }

    //Platoon methods start here
    public float getPlatoonAttack(Pelotao pelotao, IExercito exercito, Local local) {
        /*
        * the local can change depending on the usage, but keeps terraina nd local in sync. 
        * NPC AI trying to decide where to attack.
         */
        return getPlatoonAttack(pelotao, exercito, local, exercito.getTerreno());
    }

    public float getPlatoonAttack(Pelotao pelotao, IExercito exercito) {
        //for use in BattleSim and Judge.Combats
        return getPlatoonAttack(pelotao, exercito, exercito.getLocal(), exercito.getTerreno());
    }

    /**
     * A platoon's attack. THE one implementation, shared with the Judge since T-426.
     *
     * <h3>Why this is now the only copy</h3>
     *
     * {@code ExercitoControlFacade.getPlatoonAttack} was a second implementation of this same
     * formula and the two had drifted. Checked term by term before merging: quantity, training,
     * weapon, the allied-city doubling and {@code ;PAB;}/{@code ;PABN;} were identical, and this
     * class's {@code getArmyBonusModifier(exercito) / 100f} is exactly the Judge's
     * {@code (skillCommander + moral + 200f) / 400f}. Exactly one rule differed - the
     * {@code ;AAW;} woods bonus below, which existed only in the Judge's copy and is folded in here.
     *
     * John approved the convergence 2026-09-20. It was the cheap moment: no nation in the live game
     * carries {@code ;AAW;}, so the Judge's numbers do not move today, while leaving it split would
     * have meant the two drifting further apart the first time a scenario granted it.
     *
     * <h3>The terrain is a PARAMETER, and that is the point</h3>
     *
     * The Judge's copy read terrain off {@code local.getTerreno()}. Taking it separately is what
     * lets the BattleSim answer "what if this battle were fought in forest" - an {@code ArmySim}
     * carries an editable {@code terreno} alongside the real hex. Every live Judge caller passes
     * the army's own hex, so the two readings coincide there and no Judge number changes.
     *
     * @param local   where the battle is, for the city and capital-distance rules
     * @param terreno the ground being fought on, which the simulator lets the player change
     */
    public float getPlatoonAttack(Pelotao pelotao, IExercito exercito, final Local local,
            final Terreno terreno) {
        float ret = 0;
        try {
            float forcaTrop = getTroopAttack(pelotao.getTipoTropa(), exercito, local, terreno)
                    * (float) pelotao.getQtd()
                    * ((float) pelotao.getTreino() + (float) pelotao.getModAtaque() + 100f)
                    / 300f;
            ret = forcaTrop * getArmyBonusModifier(exercito) / 100f;
            //A = ataque com bonus em floresta
            if (terreno != null && terreno.isFloresta()) {
                int woods = exercito.getNacao().hasHabilidade(";AAW;")
                        ? exercito.getNacao().getHabilidadeValor(";AAW;") : 0;
                if (!pelotao.getTipoTropa().isBarcos() && exercito.getNacao().hasHabilidade(";NWA;")) {
                    woods = Math.max(woods, exercito.getNacao().getHabilidadeValor(";NWA;"));
                }
                ret += ret * woods / 100f;
            }
        } catch (NullPointerException ex) {
        }
        return ret;
    }

    /** Variable wall damage only. Fixed siege damage is an independent, additive contribution. */
    public float getVariableSiegeAttack(Pelotao platoon, IExercito army, Local local, Terreno terrain) {
        int percent = platoon.getTipoTropa().getSiegeAttackPercent();
        if (percent <= 0 || platoon.getQtd() <= 0) {
            return 0;
        }
        float attack = getPlatoonAttack(platoon, army, local, terrain);
        return percent == 100 ? attack : (float) (attack * (double) percent / 100);
    }

    private float getTroopAttack(TipoTropa tpTropa, IExercito exercito, final Local local, final Terreno terreno) {
        try {
            float tropasValor = tpTropa.getAtaqueTerreno().get(terreno);
            if (tpTropa.isDoubleAttackOnAlliedCities() && lf.isCidade(local)) {
                //D = ataque dobrado se defendendo cidade aliada
                try {
                    Nacao nacaoCidade = local.getCidade().getNacao();
                    if (exercito.getNacao().equals(nacaoCidade) || nf.isAliado(exercito.getNacao(), nacaoCidade)) {
                        tropasValor = tropasValor * 2f;
                    }
                } catch (NullPointerException ex) {
                }
            }
            if (exercito.getNacao().hasHabilidade(";PAB;") && !tpTropa.isBarcos()
                    && lf.getDistanciaToCapital(exercito.getNacao(), local)
                    <= exercito.getNacao().getHabilidadeValor(";PAB;")) {
                tropasValor += tropasValor * 0.15f;
            }
            if (exercito.getNacao().hasHabilidade(";PABN;") && tpTropa.isBarcos()
                    && lf.getDistanciaToCapital(exercito.getNacao(), local) <= exercito.getNacao().getHabilidadeValor(";PABN;")) {
                tropasValor += tropasValor * 0.15f;
            }
            return (tropasValor);
        } catch (NullPointerException ex) {
            //nao tem a tropa, retorna forca 0
            return 0f;
        }
    }

    private float getTroopDefense(TipoTropa tpTropa, Terreno terreno) {
        try {
            return tpTropa.getDefesaTerreno().get(terreno);
        } catch (NullPointerException ex) {
            return 0;
        }
    }

    public float getPlatoonDefense(IExercito army, Pelotao pelotao) {
        final TipoTropa tpTropa = pelotao.getTipoTropa();
        float vlConstituicao = getTroopDefense(tpTropa, army.getTerreno());
        //D = defesa eh metade do ataque outside allied or owned cities
        if (tpTropa.isHalfDefenseOutAlliedCities()) {
            try {
                final Nacao nacaoCidade = army.getLocal().getCidade().getNacao();
                if (!army.getNacao().equals(nacaoCidade) && !nf.isAliado(army.getNacao(), nacaoCidade)) {
                    vlConstituicao = vlConstituicao / 2f;
                }
            } catch (NullPointerException e) {
                vlConstituicao = vlConstituicao / 2f;
            }
        }
        //heroes leading army have bonuses
        if (ef.isHero(army) && tpTropa.hasHabilidade(";TAH;")) {
            vlConstituicao += vlConstituicao * tpTropa.getHabilidadeValor(";TAH;") / 100;
        }
        if (army.getNacao().hasHabilidade(";PDB;") && !tpTropa.isBarcos()
                && lf.getDistanciaToCapital(army.getNacao(), army.getLocal()) <= army.getNacao().getHabilidadeValor(";PDB;")) {
            vlConstituicao += vlConstituicao * 0.2f;
        }
        if (army.getNacao().hasHabilidade(";PDBN;") && tpTropa.isBarcos()
                && lf.getDistanciaToCapital(army.getNacao(), army.getLocal()) <= army.getNacao().getHabilidadeValor(";PDBN;")) {
            vlConstituicao += vlConstituicao * 0.2f;
        }
        if (!tpTropa.isBarcos() && army.getTerreno().isDeserto()
                && army.getNacao().hasHabilidade(";NTD;") && army.getLocal() != null
                && army.getLocal().getCidade() != null
                && army.getLocal().getCidade().getNacao() != null
                && nf.isAliado(army.getNacao(), army.getLocal().getCidade().getNacao())) {
            vlConstituicao += vlConstituicao * army.getNacao().getHabilidadeValor(";NTD;") / 100f;
        }

        float vlArmadura;
        if (army.isGameHasResourceManagement()) {
            vlArmadura = (float) pelotao.getModDefesa(); //GOT
        } else {
            vlArmadura = pelotao.getTreino(); //WDO
        }
        return pelotao.getQtd() * vlConstituicao * (1F + vlArmadura / 100F);
    }

    //City methods start here
    public int getCityFortficationDefense(Cidade city) {
        return bonusFortificacaoCumulativo[city.getFortificacao()];
    }

    /**
     * Determine o valor do Centro Populacional, pelo tamanho, e adicione o
     * restante dos pontos de Fortificação. A Defesa do Centro Populacional é o
     * resultado da soma, modificado pela lealdade.
     */
    public int getCityDefenseBase(Cidade cidade) {
        return getCityDefense(cidade.getTamanho(), cidade.getFortificacao(), cidade.getLealdade());
    }

    public int getCityDefense(int tamanho, int fortificacao, int lealdade) {
        int ret = 0;
        ret += bonusTamanho[tamanho] + bonusFortificacaoCumulativo[fortificacao];
        if (lealdade == 0) {
            ret += ret;
        } else {
            ret += ret * lealdade / 100;
        }
        return ret;
    }

    public int getCityDefenseCombat(Cidade city) {
        int ret = this.getCityDefenseBase(city) + city.getDefenseBonus();
        if (city.getNacao() == null) {
            if (city.getTamanho() > 0) {
                log.error(String.format("City without nation, why? %s  %s", city.getCoordenadas(), city.toString()));
            }
            return ret;
        }
        if (city.getNacao().hasHabilidade(";PFD;") && city.isFortificado()) {
            ret += this.getCityFortficationDefense(city) * city.getNacao().getHabilidadeValor(";PFD;") / 100;
        }
        if (city.getNacao().hasHabilidade(";PCD;") && city.getLocal().getTerreno().isMontanha()) {
            ret += ret * city.getNacao().getHabilidadeValor(";PCD;") / 100;
        }
        if (city.getNacao().hasHabilidade(";NWD;") && city.getLocal().getTerreno().isFloresta()) {
            ret += ret * city.getNacao().getHabilidadeValor(";NWD;") / 100;
        }
        if (city.getNacao().hasHabilidade(";NWS;") && city.getLocal().getTerreno().isPantano()) {
            ret += ret * city.getNacao().getHabilidadeValor(";NWS;") / 100;
        }
        return ret;
    }

    public int getCityAttackCombat(Cidade city) {
        int ret = this.getCityDefenseBase(city);
        if (city.getNacao() == null) {
            return ret;
        }
        if (city.getNacao().hasHabilidade(";NCM;") && city.getLocal().getTerreno().isMontanha()) {
            ret += ret * city.getNacao().getHabilidadeValor(";NCM;") / 100;
        }
        if (city.getNacao().hasHabilidade(";PAW;") && city.getLocal().getTerreno().isFloresta()) {
            ret += ret * city.getNacao().getHabilidadeValor(";PAW;") / 100;
        }
        if (city.getNacao().hasHabilidade(";PAD;") && city.getLocal().getTerreno().isDeserto()) {
            ret += ret * city.getNacao().getHabilidadeValor(";PAD;") / 100;
        }
        return ret;
    }

    /**
     * calcula ataque das maquinas de guerra contra a fortificacao da cidade
     */
    public int getCitySiegeCombatFactor(Cidade city, int vlSiege) {
        int fator = 0;
        int forcaAtaque = vlSiege;
        for (int ii = city.getFortificacao(); ii > 0; ii--) {
            if (forcaAtaque >= bonusFortificacao[ii]) {
                fator++;
                forcaAtaque -= bonusFortificacao[ii];
            } else {
                break;
            }
        }
        return fator;
    }
}
