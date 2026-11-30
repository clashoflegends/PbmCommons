package business.facade;

import java.util.Arrays;
import java.util.List;
import model.Nacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NationMessageSectionsTest {
    private final NacaoFacade facade = new NacaoFacade();

    @Test void currentSectionsKeepOrderDuplicatesAndMultilineMessages() {
        Nacao n = new Nacao();
        n.getMensagensNacao().put("Results", Arrays.asList("first", "", null, "  ", "joined\ndetails", "first"));
        n.getMensagensNacao().put("Rumores", List.of("comet", "auction"));
        assertEquals(List.of("first", "joined\ndetails", "first"), facade.getMensagensResults(n));
        assertEquals(List.of("comet", "auction"), facade.getMensagensNews(n));
        assertTrue(facade.getMensagensOther(n).isEmpty());
    }

    @Test void legacyEncountersAndUnknownCategoriesRemainVisibleWithoutDuplication() {
        Nacao n = new Nacao();
        n.getMensagensNacao().put("Results", List.of("order"));
        n.getMensagensNacao().put("Encontros", List.of("legacy encounter"));
        n.getMensagensNacao().put("Rumores", List.of("legacy rumour"));
        n.getMensagensNacao().put("Combates", List.of("battle"));
        n.getMensagensNacao().put("Duelos", List.of("duel"));
        n.getMensagensNacao().put("Historical", List.of("other"));
        assertEquals(List.of("order", "legacy encounter"), facade.getMensagensResults(n));
        assertEquals(List.of("legacy rumour"), facade.getMensagensNews(n));
        assertEquals(List.of("battle", "duel", "other"), facade.getMensagensOther(n));
        assertEquals(6, n.getMensagensNacao().size());
    }

    @Test void missingAndNullListsAreEmpty() {
        Nacao n = new Nacao(); n.getMensagensNacao().put("Rumores", null);
        assertTrue(facade.getMensagensResults(n).isEmpty());
        assertTrue(facade.getMensagensNews(n).isEmpty());
        assertTrue(facade.getMensagensOther(n).isEmpty());
    }
}
