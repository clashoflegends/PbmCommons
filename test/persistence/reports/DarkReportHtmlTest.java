package persistence.reports;

import com.lowagie.text.pdf.PdfReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DarkReportHtmlTest {
    @TempDir Path folder;

    private String render(boolean dark, BufferedImage portrait) throws Exception {
        SysReport report = new SysReport();
        if (dark) report.setDarkHtml(true);
        PrintStream original = System.out;
        PrintStream output = null;
        try {
            report.consoleDesvia(folder.toString() + "/", "turn", 1, false);
            output = System.out;
            report.writeTitle("Turn 1");
            report.write("First event\nSecond event");
            report.writeTabela(2);
            report.writeCelulaPortrait("Commander", portrait, "missing-local-portrait.png");
            report.writeCelula("Order result");
            report.writeTabelaFecha();
            report.writeImg(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "map.png");
            report.consoleDesviaClose();
        } finally {
            System.setOut(original);
            if (output != null) output.close();
        }
        return Files.readString(folder.resolve("001/turn.htm"));
    }

    @Test void standaloneDarkDocumentEmbedsPortraitAndLeavesOnlyMapExternal() throws Exception {
        BufferedImage portrait = new BufferedImage(2, 3, BufferedImage.TYPE_INT_RGB);
        portrait.setRGB(0, 0, 0x123456);
        String html = render(true, portrait);
        assertTrue(html.startsWith("<!doctype html>"));
        assertTrue(html.contains("<style>"));
        assertTrue(html.contains("color-scheme: dark"));
        assertTrue(html.contains("@media print"));
        assertTrue(html.contains("</main>"));
        assertTrue(html.contains("</body></html>"));
        assertFalse(html.contains("<body><pre>"));
        assertFalse(html.contains("<link"));
        assertTrue(html.contains("<script>"));
        assertFalse(Pattern.compile("<script[^>]+src=", Pattern.CASE_INSENSITIVE).matcher(html).find());
        assertFalse(html.contains("url("));
        assertFalse(html.contains("missing-local-portrait"));
        Matcher images = Pattern.compile("<img[^>]*src=['\"]?([^'\" >]+)").matcher(html);
        assertTrue(images.find());
        assertTrue(images.group(1).startsWith("data:image/png;base64,"));
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder()
                .decode(images.group(1).substring("data:image/png;base64,".length()))));
        assertEquals(2, decoded.getWidth());
        assertEquals(3, decoded.getHeight());
        assertEquals(portrait.getRGB(0, 0), decoded.getRGB(0, 0));
        assertTrue(images.find());
        assertEquals("mapas/map.png", images.group(1));
        assertFalse(images.find());
        assertTrue(Files.exists(folder.resolve("001/mapas/map.png")));
        assertTrue(html.contains("First event\nSecond event"));
        assertTrue(html.contains("Order result"));
    }

    @Test void missingPortraitRetainsTextWithoutAnExternalImage() throws Exception {
        String html = render(true, null);
        assertTrue(html.contains("Commander"));
        assertFalse(html.contains("missing-local-portrait"));
        assertFalse(html.contains("data:image"));
    }

    @Test void legacyReportsKeepTheirPresentationByDefault() throws Exception {
        String html = render(false, null);
        assertTrue(html.startsWith("<html><head>"));
        assertTrue(html.contains("<body><pre>"));
        assertTrue(html.contains("</pre></body></html>"));
        assertTrue(html.contains("missing-local-portrait.png"));
        assertFalse(html.contains("<style>"));
    }

    @Test void darkHtmlDoesNotChangePdfPageContent() throws Exception {
        for (boolean dark : new boolean[] { false, true }) {
            SysReport report = new SysReport();
            report.setDarkHtml(dark);
            PrintStream original = System.out;
            PrintStream output = null;
            try {
                report.consoleDesvia(folder + "/", "pdf-" + dark, 1, true);
                output = System.out;
                report.writeTitle("Turn 1");
                report.write("First event\nSecond event");
                report.writeBold("Results");
                report.newLine();
                report.writeTabela(2);
                report.writeCelula("Commander");
                report.writeCelula("Order result");
                report.writeTabelaFecha();
                report.consoleDesviaClose();
            } finally {
                System.setOut(original);
                if (output != null) output.close();
            }
        }
        try (PdfReader light = new PdfReader(folder.resolve("001/pdf-false.pdf").toString());
                PdfReader dark = new PdfReader(folder.resolve("001/pdf-true.pdf").toString())) {
            assertTrue(light.getNumberOfPages() > 0);
            assertEquals(light.getNumberOfPages(), dark.getNumberOfPages());
            for (int page = 1; page <= light.getNumberOfPages(); page++) {
                assertArrayEquals(light.getPageContent(page), dark.getPageContent(page));
            }
        }
    }
}
