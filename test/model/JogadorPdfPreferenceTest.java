package model;

import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JogadorPdfPreferenceTest {
    @Test void preferenceDescriptionLoadsInEverySupportedLanguage() {
        for (String language : new String[] { "en", "pt", "es", "it", "ca" }) {
            ResourceBundle bundle = ResourceBundle.getBundle("rulesandhelpothers", Locale.forLanguageTag(language));
            String text = bundle.getString("DB.POWER.JPD");
            assertFalse(text.isBlank());
            assertFalse(text.contains("\\u"));
            assertNotNull(bundle.getString("DB.POWER.JRC")); // Existing keys still inherit the base bundle.
        }
    }

    @Test void onlyThePdfFlagEnablesDarkPdf() {
        Jogador player = new Jogador();
        assertFalse(player.isDarkPdf());
        Habilidade compact = new Habilidade(); compact.setCodigo(";JRC;");
        player.addHabilidade(compact);
        assertFalse(player.isDarkPdf());
        Habilidade dark = new Habilidade(); dark.setCodigo(";JPD;");
        player.addHabilidade(dark);
        assertTrue(player.isDarkPdf());
        assertTrue(player.hasHabilidade(";JRC;"));
        player.remHabilidade(";JPD;");
        assertFalse(player.isDarkPdf());
    }
}
