package business.facade;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import model.Nacao;
import model.World;

/** Export metadata carried by the existing nation message map, never a new EGF field. */
public final class GmNotice {
    public static final String CATEGORY = "GMNotice";
    private static final ResourceBundle.Control BUNDLES = ResourceBundle.Control.getNoFallbackControl(
            ResourceBundle.Control.FORMAT_DEFAULT);

    private GmNotice() { }

    public static String title(int game, int turn, Locale locale) {
        return String.format(ResourceBundle.getBundle("resultnotice", locale, BUNDLES).getString("title"), game, turn);
    }

    public static String introduction(Locale locale) {
        return ResourceBundle.getBundle("resultnotice", locale, BUNDLES).getString("intro");
    }

    /** Called only by the exporter, on the player's in-memory world; never writes nation results. */
    public static void attach(World world, String notice) {
        for (Nacao nation : world.getNacoes().values()) {
            nation.getMensagensNacao().remove(CATEGORY);
            if (isOwned(world, nation) && notice != null && !notice.isBlank()) {
                nation.getMensagensNacao().put(CATEGORY, new ArrayList<>(List.of(notice)));
            }
        }
    }

    /** Only the active player's own nations; do not import an ally's notice from merged results. */
    public static List<String> messages(World world) {
        LinkedHashSet<String> notices = new LinkedHashSet<>();
        if (world != null && world.getPartida() != null) {
            for (Nacao nation : world.getNacoes().values()) {
                if (isOwned(world, nation)) {
                    List<String> messages = nation.getMensagensNacao().get(CATEGORY);
                    if (messages == null) continue;
                    for (String notice : messages) {
                        if (notice != null && !notice.isBlank()) notices.add(notice);
                    }
                }
            }
        }
        return new ArrayList<>(notices);
    }

    private static boolean isOwned(World world, Nacao nation) {
        return world.getPartida() != null && world.getPartida().getJogadorAtivo() != null
                && nation.getOwner() != null
                && nation.getOwner().getId() == world.getPartida().getJogadorAtivo().getId();
    }
}
