package business.services;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;

/** Sizes an exported legend from its prepared artwork and translated labels. */
public final class MapLegend {
    private static final int GAP = 12;
    private static final int LEFT = 22;
    private static final int TOP = 50;
    private static final Font FONT = new Font("Verdana", Font.BOLD, 14);

    private MapLegend() { }

    public record Entry(Image image, String label) { }

    public static BufferedImage render(String title, List<List<Entry>> columns) {
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D measure = scratch.createGraphics();
        int[] widths = new int[columns.size()];
        int width = LEFT;
        int height = 800;
        try {
            measure.setFont(FONT);
            FontMetrics metrics = measure.getFontMetrics();
            width = Math.max(width, LEFT + metrics.stringWidth(title));
            int columnX = LEFT;
            for (int index = 0; index < columns.size(); index++) {
                int columnHeight = TOP;
                for (Entry entry : columns.get(index)) {
                    widths[index] = Math.max(widths[index], entry.image().getWidth(null)
                            + GAP + metrics.stringWidth(entry.label()));
                    columnHeight += Math.max(entry.image().getHeight(null), metrics.getHeight()) + GAP;
                }
                height = Math.max(height, columnHeight + GAP);
                columnX += widths[index] + GAP * 2;
            }
            width = Math.max(1200, Math.max(width + GAP * 2, columnX));
        } finally {
            measure.dispose();
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setColor(Color.BLUE);
            graphics.drawRect(GAP, GAP, width - GAP * 2, height - GAP * 2);
            graphics.setFont(FONT);
            graphics.drawString(title, LEFT, 30);
            FontMetrics metrics = graphics.getFontMetrics();
            int x = LEFT;
            for (int index = 0; index < columns.size(); index++) {
                int y = TOP;
                for (Entry entry : columns.get(index)) {
                    int rowHeight = Math.max(entry.image().getHeight(null), metrics.getHeight());
                    graphics.drawImage(entry.image(), x, y + (rowHeight - entry.image().getHeight(null)) / 2, null);
                    int baseline = y + (rowHeight - metrics.getHeight()) / 2 + metrics.getAscent();
                    graphics.drawString(entry.label(), x + entry.image().getWidth(null) + GAP, baseline);
                    y += rowHeight + GAP;
                }
                x += widths[index] + GAP * 2;
            }
        } finally {
            graphics.dispose();
        }
        return result;
    }
}
