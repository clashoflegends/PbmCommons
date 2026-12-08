package persistence.reports;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SysPdfThemeTest {
    @TempDir Path folder;

    private Path render(String name, Boolean dark) throws Exception {
        Path path = folder.resolve(name + ".pdf");
        SysPdf pdf = dark == null ? new SysPdf(path.toString()) : new SysPdf(path.toString(), dark);
        assertTrue(pdf.isAtivo());
        pdf.impTitulo("Turn results");
        pdf.imp("Ordinary report paragraph");
        pdf.imp("Bold report paragraph", true);
        pdf.setBorder(1);
        pdf.escreveTabela(2);
        pdf.escreveCelulaTitulo("City details");
        pdf.escreveCelulaBold("City name");
        pdf.escreveCelula("Bronzegate");
        pdf.escreveSubTabela(2);
        pdf.escreveSubCelulaBold("Resources");
        pdf.escreveSubCelula("Wood 250");
        pdf.fechaSubTabela();
        pdf.escreveCelula("End of city");
        pdf.fechaTabela();
        Path portraitPath = folder.resolve("portrait.png");
        BufferedImage portrait = new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(portrait, "png", portraitPath.toFile());
        pdf.escreveTabela(2);
        pdf.escreveCelula("Portrait caption", portraitPath.toString());
        pdf.escreveCelula("Nested portrait caption", portraitPath.toString(), true);
        pdf.fechaTabela();
        pdf.escreveTabela(1);
        pdf.escreveCelulaImagem(portrait);
        pdf.fechaTabela();
        pdf.novaPagina();
        pdf.impTitulo("Map and portraits retain their colours");
        pdf.escreveImagem(new BufferedImage(5, 4, BufferedImage.TYPE_INT_RGB));
        // Exercise automatic page breaks as well as explicit novaPagina().
        for (int row = 0; row < 100; row++) pdf.imp("Report row " + row);
        pdf.fechaPdf();
        return path;
    }

    static boolean hasColour(byte[] content, String operator, int red, int green, int blue) {
        Matcher matches = Pattern.compile("([0-9.]+) ([0-9.]+) ([0-9.]+) " + operator + "\\b")
                .matcher(new String(content, StandardCharsets.ISO_8859_1));
        while (matches.find()) {
            if (Math.abs(Double.parseDouble(matches.group(1)) - red / 255.0) < 0.002
                    && Math.abs(Double.parseDouble(matches.group(2)) - green / 255.0) < 0.002
                    && Math.abs(Double.parseDouble(matches.group(3)) - blue / 255.0) < 0.002) return true;
        }
        return false;
    }

    @Test void darkModeColoursEveryPageAndPreservesTextAndPagination() throws Exception {
        Path whitePath = render("white", false);
        Path darkPath = render("dark", true);
        try (PdfReader white = new PdfReader(whitePath.toString());
                PdfReader dark = new PdfReader(darkPath.toString())) {
            assertTrue(dark.getNumberOfPages() >= 3);
            assertEquals(white.getNumberOfPages(), dark.getNumberOfPages());
            PdfTextExtractor whiteText = new PdfTextExtractor(white);
            PdfTextExtractor darkText = new PdfTextExtractor(dark);
            for (int page = 1; page <= dark.getNumberOfPages(); page++) {
                assertEquals(whiteText.getTextFromPage(page), darkText.getTextFromPage(page));
                assertTrue(hasColour(dark.getPageContent(page), "rg", 0x17, 0x1b, 0x21), "page background " + page);
                assertTrue(hasColour(dark.getPageContent(page), "rg", 0xe3, 0xe8, 0xef), "page text " + page);
                assertFalse(hasColour(white.getPageContent(page), "rg", 0x17, 0x1b, 0x21));
            }
            assertTrue(hasColour(dark.getPageContent(1), "RG", 0x59, 0x67, 0x78), "table borders");
        }
    }

    @Test void defaultAndExplicitWhiteRemainIdenticalAfterADarkPlayer() throws Exception {
        Path beforePath = render("default", null);
        render("dark", true);
        Path afterPath = render("white-after-dark", false);
        try (PdfReader before = new PdfReader(beforePath.toString());
                PdfReader after = new PdfReader(afterPath.toString())) {
            assertEquals(before.getNumberOfPages(), after.getNumberOfPages());
            for (int page = 1; page <= before.getNumberOfPages(); page++) {
                assertArrayEquals(before.getPageContent(page), after.getPageContent(page));
            }
        }
    }
}
