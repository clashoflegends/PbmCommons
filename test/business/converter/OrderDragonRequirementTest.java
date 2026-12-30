package business.converter;

import java.util.Properties;
import model.Habilidade;
import model.Ordem;
import org.junit.jupiter.api.Test;
import persistenceCommons.SettingsManager;
import static org.junit.jupiter.api.Assertions.*;

class OrderDragonRequirementTest {
    @Test
    void dragonPowerIsShownOnceAsARequirementEvenWithTheLegacyNoneToken() {
        Ordem order = new Ordem(); order.setCodigo("812"); order.setNumero(1812);
        order.setDescricao("Fly on Dragonback"); order.setTipo("Mov"); order.setTipoPersonagem("X");
        order.setRequisitos("None"); order.setDificuldade("Aut"); order.setAjuda("Help");
        order.setParametrosIde(new String[]{"Coordenada"});
        order.setParametrosIdeDisplay(new String[]{"Coordinates"});
        String before = TitleFactory.getOrdemDisplay(order);
        Habilidade flag = new Habilidade(); flag.setCodigo(";ORDR;"); flag.setTipo("ORDER");
        flag.setNome("Dragon prerequisite feature"); order.addHabilidade(flag);
        String after = TitleFactory.getOrdemDisplay(order);
        String label = SettingsManager.getInstance().getBundleManager().getString("DB.POWER.ORDR");
        assertFalse(before.contains(label));
        assertTrue(after.contains("\n\t-" + label));
        assertEquals(after.indexOf(label), after.lastIndexOf(label));
        assertFalse(after.contains("Dragon prerequisite feature"));
    }

    @Test
    void allFivePrerequisiteTranslationsLoadWithJavaPropertiesEncoding() throws Exception {
        for (String suffix : new String[]{"", "_pt", "_es", "_it", "_ca"}) {
            Properties labels = new Properties();
            try (var in = getClass().getResourceAsStream("/rulesandhelpothers" + suffix + ".properties")) {
                assertNotNull(in); labels.load(in);
            }
            String value = labels.getProperty("DB.POWER.ORDR");
            assertNotNull(value); assertFalse(value.isBlank());
            assertFalse(value.contains("\\u")); assertFalse(value.contains("\ufffd"));
            if (suffix.equals("_pt")) assertTrue(value.contains("drag\u00e3o"));
            if (suffix.equals("_es")) assertTrue(value.contains("drag\u00f3n"));
        }
    }
}
