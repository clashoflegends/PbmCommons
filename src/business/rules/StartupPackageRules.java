package business.rules;

import java.util.List;
import java.util.Map;
import model.Habilidade;
import model.Nacao;

/** Shared contract for the additional thematic startup packages. */
public final class StartupPackageRules {
    public static final int INCREASE = 200;
    public static final int EVACUATION_RANGE = 3;
    public static final int RECEIVER_LOYALTY = 5;
    public static final int FORT_LEVEL = 1;
    public static final int LOYALTY_COST = 10;
    public static final int MIN_REMAINING_LOYALTY = 20;
    public static final int ROYAL_LOYALTY_CEILING = 70;

    private static final Map<Integer, List<String>> COMPONENTS = Map.ofEntries(
        Map.entry(103, List.of(";NMC;")), Map.entry(104, List.of(";PCD;", ";NFG;")),
        Map.entry(105, List.of(";PGH;")), Map.entry(106, List.of(";PBT;")),
        Map.entry(107, List.of(";PDB;")), Map.entry(108, List.of(";NNC;")),
        Map.entry(109, List.of(";PDBN;")), Map.entry(110, List.of(";NSPR;")),
        Map.entry(111, List.of(";PCF;")), Map.entry(112, List.of(";NCIT;")),
        Map.entry(113, List.of(";NEVC;")), Map.entry(114, List.of(";PAB;")),
        Map.entry(116, List.of(";PCW;")), Map.entry(117, List.of(";NFT;")),
        Map.entry(118, List.of(";PEC;")), Map.entry(119, List.of(";PCF4;")),
        Map.entry(120, List.of(";NPC2;")), Map.entry(121, List.of(";NWA;")),
        Map.entry(122, List.of(";NGR;")), Map.entry(123, List.of(";PCI;")),
        Map.entry(124, List.of(";NIL;")), Map.entry(125, List.of(";NWP;")),
        Map.entry(126, List.of(";PTB;")), Map.entry(127, List.of(";NWCF;")),
        Map.entry(128, List.of(";NSP;")), Map.entry(129, List.of(";PFM;")),
        Map.entry(130, List.of(";NTHR;")), Map.entry(131, List.of(";NWIN;")),
        Map.entry(132, List.of(";NROY;")), Map.entry(133, List.of(";NSET;")),
        Map.entry(134, List.of(";NTOL;")), Map.entry(135, List.of(";NTAX;")),
        Map.entry(136, List.of(";NNUP;")), Map.entry(137, List.of(";NLEV;")),
        Map.entry(138, List.of(";NFOR;")));

    private StartupPackageRules() { }

    public static int number(String code) {
        if (code == null || !code.matches(";SP[0-9]{3};")) return -1;
        int number = Integer.parseInt(code.substring(3, 6));
        return COMPONENTS.containsKey(number) ? number : -1;
    }

    public static boolean isNewPackage(String code) { return number(code) >= 0; }

    public static String gate(String code) {
        int number = number(code);
        return number < 0 ? "" : ";FSP" + number + ";";
    }

    public static List<String> components(String code) {
        return COMPONENTS.getOrDefault(number(code), List.of());
    }

    public static boolean isCohort(Nacao nation) {
        if (nation == null || nation.getHabilidades() == null) return false;
        return COMPONENTS.keySet().stream().anyMatch(n -> nation.hasHabilidade(";FSP" + n + ";"));
    }

    /** Known new packages fail closed; old package/EGF interpretation stays with the caller. */
    public static boolean eligible(Nacao nation, Habilidade pack) {
        if (pack == null || !isNewPackage(pack.getCodigo())) return false;
        if (nation == null || nation.getHabilidades()==null || pack.getTipo() == null || !pack.isPackage()
                || pack.getHabilidades() == null) return false;
        Habilidade filter = pack.getHabilidades().get(gate(pack.getCodigo()));
        if (filter == null || filter.getTipo() == null || !filter.isFilter()
                || !nation.hasHabilidade(filter.getCodigo())) return false;
        for (String code : components(pack.getCodigo())) {
            Habilidade component = pack.getHabilidades().get(code);
            if (component == null || !"NATION".equalsIgnoreCase(component.getTipo())) return false;
        }
        for (Habilidade component : pack.getHabilidades().values()) {
            if (component == null || component.getTipo() == null) return false;
            if (component.isFilter() && !nation.hasHabilidade(component.getCodigo())) return false;
            if (!component.isFilter() && !components(pack.getCodigo()).contains(component.getCodigo())) return false;
        }
        return true;
    }

    /** Relative group within the appended block, never a priority before existing packages. */
    public static int group(String code) {
        return switch (number(code)) {
            case 119 -> 1;
            case 123 -> 2;
            case 120 -> 3;
            case 133 -> 4;
            default -> 0;
        };
    }

    public static int priority(String code, String variant) {
        int number=number(code);
        if(number<0) throw new IllegalArgumentException("Unknown thematic package");
        if("GRECIA02".equals(variant) || "GRECIA03".equals(variant)) {
            int group=group(code);
            if(group>0) return 1014+group;
            int index=List.of(103,118,121,122,136).indexOf(number);
            if(index<0) throw new IllegalArgumentException("Package has no Greek offering");
            return 1010+index;
        }
        // The DB requires UNIQUE (variant, priority), including independent ongoing powers.
        int base="WDO16".equals(variant)?1460:1110;
        if(group(code)>0) return base+30+group(code);
        List<Integer> ongoing=List.of(103,104,105,106,107,108,109,110,111,112,113,114,
                116,117,118,121,122,124,125,126,127,128,129,130,131,132,134,135,136,137,138);
        return base+ongoing.indexOf(number);
    }

    public static int trainingGain(int naturalBefore, int normal, int threshold) {
        if (normal <= 0 || naturalBefore <= 0 || naturalBefore >= threshold) return normal;
        return Math.toIntExact((long) normal * INCREASE / 100);
    }

    public static int winterFoodFactor(int normalFactor, int restorePercent, boolean winterActive) {
        if (!winterActive) return normalFactor;
        int percent = Math.max(0, Math.min(100, restorePercent));
        return normalFactor + (int) ((long) (100 - normalFactor) * percent / 100);
    }
}
