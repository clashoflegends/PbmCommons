/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package model;

import baseLib.BaseModel;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 *
 * @author jmoura
 */
public class TipoTropa extends BaseModel {

    private int movimento, upkeepMoney, upkeepFood, recruitCostMoney, recruitCostTime;
    private SortedMap<Terreno, Integer> ataqueTerreno = new TreeMap<>();
    private SortedMap<Terreno, Integer> defesaTerreno = new TreeMap<>();
    private SortedMap<Terreno, Integer> custoMovimento = new TreeMap<>();

    private Object readResolve() {
        if (ataqueTerreno == null)    ataqueTerreno = new TreeMap<>();
        if (defesaTerreno == null)    defesaTerreno = new TreeMap<>();
        if (custoMovimento == null)   custoMovimento = new TreeMap<>();
        return this;
    }

    public int getMovimento() {
        return movimento;
    }

    public void setMovimento(int movimento) {
        this.movimento = movimento;
    }

    public int getUpkeepMoney() {
        return upkeepMoney;
    }

    public void setUpkeepMoney(int upkeepMoney) {
        this.upkeepMoney = upkeepMoney;
    }

    public int getUpkeepFood() {
        return upkeepFood;
    }

    public void setUpkeepFood(int upkeepFood) {
        this.upkeepFood = upkeepFood;
    }

    public int getRecruitCostMoney() {
        return recruitCostMoney;
    }

    public void setRecruitCostMoney(int recruitCostMoney) {
        this.recruitCostMoney = recruitCostMoney;
    }

    public int getRecruitCostTime() {
        return recruitCostTime;
    }

    public void setRecruitCostTime(int recruitCostTime) {
        this.recruitCostTime = recruitCostTime;
    }

    public int getFactorWeapon(boolean isNewRules) {
        if (isNewRules && this.hasHabilidade(";TCW;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCW;");
        } else if (isNewRules && this.hasHabilidade(";TCW2;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCW2;");
        } else if (isNewRules && this.hasHabilidade(";TCW3;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCW3;");
        } else if (isNewRules && this.hasHabilidade(";TCW5;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCW5;");
        } else if (isNewRules && this.hasHabilidade(";TCW10;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCW10;");
        } else {
            return 1;
        }
    }

    public int getFactorArmor(boolean isNewRules) {
        if (isNewRules && this.hasHabilidade(";TCA;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCA;");
        } else if (isNewRules && this.hasHabilidade(";TCA2;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCA2;");
        } else if (isNewRules && this.hasHabilidade(";TCA3;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCA3;");
        } else if (isNewRules && this.hasHabilidade(";TCA5;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCA5;");
        } else if (isNewRules && this.hasHabilidade(";TCA10;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCA10;");
        } else {
            return 1;
        }
    }

    public float getFactorRecruits(boolean isNewRules) {
        if (isNewRules && this.hasHabilidade(";TCR;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR;");
        } else if (isNewRules && this.hasHabilidade(";TCR2;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR2;");
        } else if (isNewRules && this.hasHabilidade(";TCR3;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR3;");
        } else if (isNewRules && this.hasHabilidade(";TCR5;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR5;");
        } else if (isNewRules && this.hasHabilidade(";TCR10;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR10;");
        } else if (isNewRules && this.hasHabilidade(";TCR200;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR200;");
        } else if (isNewRules && this.hasHabilidade(";TCR500;")) {
            //NewRules: Cleanup when become standard rules
            return this.getHabilidadeValor(";TCR500;");
        } else if (isNewRules && this.hasHabilidade(";TCC2;")) {
            //NewRules: Cleanup when become standard rules
            return 1f / this.getHabilidadeValor(";TCC2;");
        } else {
            return 1f;
        }
    }

    /**
     * @return the ataqueTerreno
     */
    public SortedMap<Terreno, Integer> getAtaqueTerreno() {
        return ataqueTerreno;
    }

    /**
     * @param ataqueTerreno the ataqueTerreno to set
     */
    public void setAtaqueTerreno(SortedMap<Terreno, Integer> ataqueTerreno) {
        this.ataqueTerreno = ataqueTerreno;
    }

    /**
     * @return the defesaTerreno
     */
    public SortedMap<Terreno, Integer> getDefesaTerreno() {
        return defesaTerreno;
    }

    /**
     * @param defesaTerreno the defesaTerreno to set
     */
    public void setDefesaTerreno(SortedMap<Terreno, Integer> defesaTerreno) {
        this.defesaTerreno = defesaTerreno;
    }

    /**
     * @return the custoMovimento
     */
    public SortedMap<Terreno, Integer> getMovimentoTerreno() {
        return custoMovimento;
    }

    /**
     * @param custoMovimento the custoMovimento to set
     */
    public void setMovimentoTerreno(SortedMap<Terreno, Integer> custoMovimento) {
        this.custoMovimento = custoMovimento;
    }

    public int getBonusTatica(int tatica) {
        //FIXME: adicionar ao banco de dados por tipo tropa.postergado apra nao focar mudanca no model agora.
        int tpTropa = getInt();
        int bonusTatica[][] = {{120, 100, 100, 100, 100, 80},
        {100, 100, 100, 120, 100, 80},
        {100, 120, 100, 80, 100, 100},
        {80, 100, 100, 100, 120, 100},
        {100, 80, 100, 100, 100, 120},
        {80, 100, 100, 100, 120, 100}};
        return (bonusTatica[tpTropa][tatica]);
    }

    private int getInt() {
        String tpTropa = this.getCodigo();
        int ret = 1;
        if (tpTropa.equalsIgnoreCase("CP")) {
            ret = 0;
        } else if (tpTropa.equalsIgnoreCase("CL")) {
            ret = 1;
        } else if (tpTropa.equalsIgnoreCase("IP")) {
            ret = 2;
        } else if (tpTropa.equalsIgnoreCase("IL")) {
            ret = 3;
        } else if (tpTropa.equalsIgnoreCase("AR")) {
            ret = 4;
        } else if (tpTropa.equalsIgnoreCase("ME")) {
            ret = 5;
        }
        return ret;
    }

    public boolean isFastMovement() {
        return this.hasHabilidade(";TTF;");
    }

    public boolean isBarcos() {
        return this.hasHabilidade(";TTN;");
    }

    /**
     * Has fixed attack strength per unit
     *
     * @return
     */
    public boolean isSiege() {
        return this.hasHabilidade(";TTS;");
    }

    /**
     * Has variable attack strength per unit, function of commander, train, morale, weapons, etc
     *
     * @return
     */
    public boolean isSiegeCategory() {
        return hasHabilidade(";TYTS;") || hasHabilidade(";TYTS2;");
    }

    /** Count mixed fixed and attack-based siege troops only once. */
    public boolean hasSiegeAttack() {
        return isSiege() || isSiegeCategory();
    }

    /** Old results stored TYTS as a marker with value 1, meaning full attack. */
    public int getSiegeAttackPercent() {
        if (hasHabilidade(";TYTS2;")) {
            return getHabilidadeValor(";TYTS2;");
        }
        if (!hasHabilidade(";TYTS;")) {
            return 0;
        }
        int percent = getHabilidadeValor(";TYTS;");
        return percent == 1 ? 100 : percent;
    }

    public boolean isGiant() {
        return this.hasHabilidade(";TGA;");
    }

    public boolean isAuctionable() {
        return !this.hasHabilidade(";LNA;");
    }

    public boolean isEncounterTrigger() {
        return this.hasHabilidade(";TME;");
    }

    public boolean isTransferable() {
        return this.hasHabilidade(";TNN;");
    }

    public boolean isMoveMountain() {
        return this.hasHabilidade(";TTM;");
    }

    public boolean isDoubleAttackOnAlliedCities() {
        return this.hasHabilidade(";TTD;") || this.hasHabilidade(";TAD;");
    }

    public boolean isHalfDefenseOutAlliedCities() {
        return this.hasHabilidade(";TTD;");
    }

    public boolean isBasicType() {
        return this.hasHabilidade(";TTB;");
    }
}
