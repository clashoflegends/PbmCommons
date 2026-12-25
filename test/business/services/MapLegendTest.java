package business.services;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MapLegendTest {
    private BufferedImage marker(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        g.setColor(Color.RED); g.fillRect(0, 0, width, height); g.dispose();
        return image;
    }

    @Test
    void tallColumnsAndLongLabelsFitWithoutClipping() {
        List<MapLegend.Entry> tall = new ArrayList<>();
        for (int index = 0; index < 40; index++) tall.add(new MapLegend.Entry(marker(61, 61), "Entry " + index));
        String longLabel = "W".repeat(200);
        BufferedImage image = MapLegend.render("Legend", List.of(tall,
                List.of(new MapLegend.Entry(marker(9, 9), longLabel)),
                List.of(new MapLegend.Entry(marker(13, 80), "Last column"))));
        assertTrue(image.getWidth() > 1200);
        assertTrue(image.getHeight() > 800);
        int redPixels = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) != Color.RED.getRGB()) continue;
                redPixels++;
                assertTrue(x > 12 && x < image.getWidth() - 12);
                assertTrue(y > 12 && y < image.getHeight() - 12);
            }
        }
        assertEquals(40 * 61 * 61 + 9 * 9 + 13 * 80, redPixels);
    }

    @Test
    void tinyCitySymbolsLeaveRoomForEveryLabel() {
        List<MapLegend.Entry> rows = new ArrayList<>();
        for (int index = 0; index < 50; index++) rows.add(new MapLegend.Entry(marker(1, 1), "Town"));
        BufferedImage image = MapLegend.render("Legend", List.of(rows));
        List<Integer> markerRows = new ArrayList<>();
        for (int y = 0; y < image.getHeight(); y++) {
            if (image.getRGB(22, y) == Color.RED.getRGB()) markerRows.add(y);
        }
        assertEquals(50, markerRows.size());
        for (int index = 1; index < markerRows.size(); index++) {
            assertTrue(markerRows.get(index) - markerRows.get(index - 1) >= 27,
                    "Tiny glyphs must not collapse adjacent label rows");
        }
    }
}
