package business;

import java.awt.Image;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Optional presentation of terrain and map symbols; does not select locations or change game information.
 * Drawing hooks return true when handled and must preserve the supplied graphics state.
 */
@FunctionalInterface
public interface MapTerrainStyle {

    /** Returns the styled tile, or the supplied default for terrain this style does not replace. */
    Image getTerrainImage(String terrainCode, Image defaultImage);

    /** Optional landing-edge appearance; directions use the existing map order, 1 through 6. */
    default Image getLandingImage(int direction, Image defaultImage) {
        return defaultImage;
    }

    default Image getRoadImage(int direction, Image defaultImage) {
        return defaultImage;
    }

    default Image getRiverImage(int direction, Image defaultImage) {
        return defaultImage;
    }

    default Image getStreamImage(int direction, Image defaultImage) {
        return defaultImage;
    }

    default Image getBridgeImage(int direction, Image defaultImage) {
        return defaultImage;
    }

    /** Presentation of the existing Vau flag, without adding roads or changing crossing rules. */
    default Image getCrossingImage(int direction, Image defaultImage) {
        return defaultImage;
    }

    default boolean drawFortification(Graphics2D graphics, int x, int y, int level, boolean ruin) {
        return false;
    }

    default boolean drawSettlement(Graphics2D graphics, int x, int y, int size, boolean hidden,
            Color fill, Color border) {
        return false;
    }

    default boolean drawDockMarker(Graphics2D graphics, int x, int y, int level) {
        return false;
    }

    default boolean drawCapitalMarker(Graphics2D graphics, int x, int y) {
        return false;
    }

    default boolean drawCoordinates(Graphics2D graphics, int x, int y, String coordinates) {
        return false;
    }

    /** Index follows the existing fortification/settlement/docks/capital/hidden legend entries. */
    default Image getCityLegendImage(int index, Image defaultImage) {
        return defaultImage;
    }

    /** Replaces only the marker image, before the existing per-army/per-nation grouping. */
    default Image getArmyImage(Color fill, Color border, Image defaultImage) {
        return defaultImage;
    }

    /** Naval marker; existing styles keep their army artwork by default. */
    default Image getNavyImage(Color fill, Color border, Image defaultImage) {
        return getArmyImage(fill, border, defaultImage);
    }
}
