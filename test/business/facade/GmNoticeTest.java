package business.facade;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.Jogador;
import model.Nacao;
import model.Partida;
import model.World;
import org.junit.jupiter.api.Test;
import persistenceCommons.XmlManager;
import static org.junit.jupiter.api.Assertions.*;

class GmNoticeTest {
    private World world() {
        World world = new World();
        Partida game = new Partida(); game.setId(925); game.setTurno(1);
        Jogador player = new Jogador(); player.setId(7); player.setLogin("fixture");
        game.setJogadorAtivo(player); world.setPartida(game);
        for (int i = 1; i <= 3; i++) {
            Nacao nation = new Nacao(); nation.setId(i); nation.setCodigo("N" + i);
            if (i != 3) nation.setOwner(player);
            nation.getMensagensNacao().put("Results", new ArrayList<>(List.of("Original result")));
            world.getNacoes().put(nation.getCodigo(), nation);
        }
        return world;
    }

    @Test void attachesOncePerOwnedNationAndDeduplicatesForThePlayer() {
        World world = world();
        GmNotice.attach(world, "Correction <literal> & 50%\nSecond line");
        GmNotice.attach(world, "Correction <literal> & 50%\nSecond line");
        assertEquals(List.of("Correction <literal> & 50%\nSecond line"), GmNotice.messages(world));
        assertFalse(world.getNacoes().get("N3").getMensagensNacao().containsKey(GmNotice.CATEGORY));
        assertEquals(List.of("Original result"), world.getNacoes().get("N1").getMensagensNacao().get("Results"));
        assertTrue(new NacaoFacade().getMensagensOther(world.getNacoes().get("N1")).isEmpty());
    }

    @Test void clearsAnExportCopyWithoutAffectingOtherResults() {
        World world = world();
        GmNotice.attach(world, "First"); GmNotice.attach(world, " ");
        assertTrue(GmNotice.messages(world).isEmpty());
        assertEquals(List.of("Original result"), world.getNacoes().get("N1").getMensagensNacao().get("Results"));
    }

    @Test void oldWorldNeedsNoNoticeAndExistingMapSurvivesSerialization() {
        World world = world();
        XmlManager xml = XmlManager.getInstance();
        assertTrue(GmNotice.messages((World) xml.fromXml(xml.toXml(world))).isEmpty());
        GmNotice.attach(world, "Correction");
        String serialized = xml.toXml(world);
        assertTrue(serialized.contains("<string>GMNotice</string>"));
        assertFalse(serialized.contains("<GMNotice>"));
        assertEquals(List.of("Correction"), GmNotice.messages((World) xml.fromXml(serialized)));
    }

    @Test void doesNotUseAlliedImportedNotices() {
        World world = world();
        Nacao ally = world.getNacoes().get("N3");
        Jogador other = new Jogador(); other.setId(8); ally.setOwner(other);
        world.getPartida().getJogadorAtivo().addNacao(ally); // team-order import can add this membership
        ally.getMensagensNacao().put(GmNotice.CATEGORY, List.of("Ally file"));
        assertTrue(GmNotice.messages(world).isEmpty());
        GmNotice.attach(world, "Own results");
        assertFalse(ally.getMensagensNacao().containsKey(GmNotice.CATEGORY));
        assertEquals(List.of("Own results"), GmNotice.messages(world));
    }

    @Test void headingsExistInFiveLanguagesWithoutChangingTheManualText() {
        for (String lang : new String[]{"en", "pt", "es", "it", "ca"}) {
            String title = GmNotice.title(925, 1, Locale.forLanguageTag(lang));
            assertTrue(title.contains("925")); assertFalse(title.contains("%s"));
            assertFalse(GmNotice.introduction(Locale.forLanguageTag(lang)).isBlank());
        }
    }

    @Test void englishRecipientDoesNotInheritTheServersLanguage() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("pt"));
            assertEquals("Corrected results - Game 925, turn 1", GmNotice.title(925, 1, Locale.ENGLISH));
            assertTrue(GmNotice.introduction(Locale.ENGLISH).startsWith("These results"));
        } finally {
            Locale.setDefault(previous);
        }
    }
}
