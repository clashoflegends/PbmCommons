package business;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import model.Cenario;
import model.Cidade;
import model.Local;
import model.Nacao;
import model.Exercito;
import model.Jogador;
import model.Terreno;
import business.facade.CidadeFacade;
import business.converter.ColorFactory;
import persistenceCommons.SettingsManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class MapTerrainStyleTest {

    private MapaManager map() {
        Cenario scenario = new Cenario();
        scenario.setCodigo("GOT12");
        return new MapaManager(scenario, new JPanel());
    }

    private Local hex() {
        Terreno terrain = new Terreno();
        terrain.setCodigo("P");
        Local local = new Local();
        local.setCodigo("0101");
        local.setCoordenadas("0101");
        local.setTerreno(terrain);
        local.setVisible(true);
        local.setEstrada("");
        local.setRio("");
        local.setRiacho("");
        local.setVau("");
        local.setPonte("");
        local.setRastro("");
        local.setLanding("123456");
        return local;
    }

    private static void samePixels(BufferedImage expected, BufferedImage actual) {
        assertEquals(expected.getWidth(), actual.getWidth());
        assertEquals(expected.getHeight(), actual.getHeight());
        assertArrayEquals(expected.getRGB(0, 0, expected.getWidth(), expected.getHeight(), null, 0,
                expected.getWidth()), actual.getRGB(0, 0, actual.getWidth(), actual.getHeight(), null, 0,
                actual.getWidth()));
    }

    private Cidade city(Local local, int size, int fortification, boolean hidden, boolean capital, int docks) {
        Nacao nation = new Nacao();
        nation.setCodigo("5"); nation.setNome("Test nation");
        nation.setFillColor(Color.RED); nation.setBorderColor(Color.BLACK);
        Cidade city = new Cidade();
        city.setNacao(nation); city.setLocal(local); city.setTamanho(size); city.setFortificacao(fortification);
        city.setOculto(hidden); city.setCapital(capital); city.setDocas(docks);
        local.setCidade(city);
        return city;
    }

    @Test
    void defaultCityAndMountainCoordinatePixelsArePreserved() {
        for (String scenarioCode : new String[]{"GOT12", "SW001"}) {
            for (String terrainCode : new String[]{"P", "M"}) {
                Cenario scenario = new Cenario(); scenario.setCodigo(scenarioCode);
                MapaManager map = new MapaManager(scenario, new JPanel());
                List<Local> hexes = new ArrayList<>();
                for (int size = 0; size <= 5; size++) {
                    Local local = hex();
                    String coordinate = String.format("%02d01", size + 1);
                    local.setCodigo(coordinate); local.setCoordenadas(coordinate);
                    local.getTerreno().setCodigo(terrainCode);
                    city(local, size, size, size > 0, size % 2 == 1, size % 3);
                    hexes.add(local);
                }
                BufferedImage baseline = map.printMapaGeral(hexes, List.of(), null);
                map.setTerrainStyle((code, original) -> original);
                samePixels(baseline, map.printMapaGeral(hexes, List.of(), null));
            }
        }
    }

    @Test
    void cityHooksRespectKnownHiddenDataGoldMinesAndCapitalConditions() {
        for (boolean goldMine : new boolean[]{false, true}) {
            Cenario scenario = new Cenario(); scenario.setCodigo(goldMine ? "SW001" : "GOT12");
            MapaManager map = new MapaManager(scenario, new JPanel());
            Local local = hex(); local.setVisible(false);
            Cidade city = city(local, 1, 3, true, true, 2);
            List<String> calls = new ArrayList<>();
            map.setTerrainStyle(new MapTerrainStyle() {
                @Override public java.awt.Image getTerrainImage(String code, java.awt.Image original) { return original; }
                @Override public boolean drawFortification(java.awt.Graphics2D g, int x, int y, int level, boolean ruin) {
                    calls.add("fort:" + level + ":" + ruin); return true;
                }
                @Override public boolean drawSettlement(java.awt.Graphics2D g, int x, int y, int size, boolean hidden,
                        Color fill, Color border) {
                    if (city.getNacao() != null) {
                        assertEquals(Color.RED, fill); assertEquals(Color.BLACK, border);
                    } else {
                        assertNotNull(fill); assertNotNull(border);
                    }
                    calls.add("city:" + size + ":" + hidden); return true;
                }
                @Override public boolean drawDockMarker(java.awt.Graphics2D g, int x, int y, int level) {
                    calls.add("docks:" + level); return true;
                }
                @Override public boolean drawCapitalMarker(java.awt.Graphics2D g, int x, int y) {
                    calls.add("capital"); return true;
                }
                @Override public boolean drawCoordinates(java.awt.Graphics2D g, int x, int y, String coordinates) {
                    calls.add("coordinate:" + coordinates); return true;
                }
            });
            map.printMapaGeral(List.of(local), List.of(), null);
            assertEquals(goldMine ? List.of("fort:3:false", "coordinate:0101")
                    : List.of("fort:3:false", "city:1:true", "docks:2", "capital", "coordinate:0101"), calls);
            if (!goldMine) {
                calls.clear(); city.setCapital(false); city.setTamanho(0); city.setNacao(null);
                map.printMapaGeral(List.of(local), List.of(), null);
                // Unknown ownership retains facade fallback colors and must not hide a known ruin.
                assertEquals("fort:3:true", calls.get(0));
                assertFalse(calls.contains("capital"));
            }
        }
    }

    @Test
    void nationAndCityColorsKeepExistingFallbacksAndAccessibilityOverrides() {
        CidadeFacade facade = new CidadeFacade();
        SettingsManager settings = SettingsManager.getInstance();
        String unknownBefore = settings.getConfig("ColorUnknown", ""), barbarianBefore = settings.getConfig("ColorBarbarian", "");
        try {
            settings.setConfig("ColorUnknown", "123456"); settings.setConfig("ColorBarbarian", "abcdef");
            assertEquals(ColorFactory.colorFill[0], facade.getNacaoColorFill(null));
            assertEquals(ColorFactory.colorFill[0], facade.getNationColorFill(null));
            assertEquals(ColorFactory.colorBorder[0], facade.getNacaoColorBorder(null));
            assertEquals(ColorFactory.colorBorder[0], facade.getNationColorBorder(null));
            for (int code : new int[]{0, 5, 14, 999}) {
                Nacao nation = new Nacao(); nation.setCodigo(Integer.toString(code));
                nation.setNome(code == 14 ? "Barbarians" : "Test nation");
                Jogador owner = new Jogador(); owner.setId(1); nation.setOwner(owner);
                Cidade city = new Cidade(); city.setNacao(nation);
                Color expected = code == 0 ? new Color(0x123456) : code == 14 ? new Color(0xABCDEF)
                        : ColorFactory.colorFill[code == 999 ? 0 : code];
                assertEquals(expected, facade.getNationColorFill(nation));
                assertEquals(expected, facade.getNacaoColorFill(city));
                assertEquals(facade.getNacaoColorBorder(city), facade.getNationColorBorder(nation));
                nation.setFillColor(Color.PINK); nation.setBorderColor(Color.CYAN);
                assertEquals(code == 0 || code == 14 ? expected : Color.PINK, facade.getNationColorFill(nation));
                assertEquals(facade.getNacaoColorFill(city), facade.getNationColorFill(nation));
                assertEquals(Color.CYAN, facade.getNationColorBorder(nation));
                assertEquals(Color.CYAN, facade.getNacaoColorBorder(city));
            }
        } finally {
            settings.setConfig("ColorUnknown", unknownBefore);
            settings.setConfig("ColorBarbarian", barbarianBefore);
        }
    }

    @Test
    void defaultArmyBitmapsAreUnchangedInBothGroupingModes() {
        SettingsManager settings = SettingsManager.getInstance();
        String previous = settings.getConfig("DrawAllArmyIcons", "1");
        try {
            MapaManager map = map(); Local local = hex();
            Nacao red = new Nacao(); red.setCodigo("5"); red.setFillColor(Color.RED); red.setBorderColor(Color.BLACK);
            Nacao blue = new Nacao(); blue.setCodigo("6"); blue.setFillColor(Color.BLUE); blue.setBorderColor(Color.WHITE);
            for (int index = 0; index < 8; index++) {
                Exercito army = new Exercito(); army.setCodigo("A" + index);
                army.setNacao(index % 2 == 0 ? red : blue); army.setLocal(local);
            }
            for (String mode : new String[]{"1", "0"}) {
                settings.setConfig("DrawAllArmyIcons", mode); map.setTerrainStyle(null);
                BufferedImage baseline = map.printMapaGeral(List.of(local), List.of(), null);
                List<Color> colors = new ArrayList<>();
                map.setTerrainStyle(new MapTerrainStyle() {
                    @Override public java.awt.Image getTerrainImage(String code, java.awt.Image original) { return original; }
                    @Override public java.awt.Image getArmyImage(Color fill, Color border, java.awt.Image original) {
                        colors.add(fill); return original;
                    }
                });
                samePixels(baseline, map.printMapaGeral(List.of(local), List.of(), null));
                assertEquals(List.of(Color.RED, Color.BLUE, Color.RED, Color.BLUE, Color.RED, Color.BLUE, Color.RED, Color.BLUE), colors);
            }
        } finally {
            settings.setConfig("DrawAllArmyIcons", previous);
        }
    }

    @Test
    void overflowingNationMarkersRenderWithoutDroppingArmyData() {
        assertEquals(0, MapaManager.getArmyOverflowCount(null));
        for (int[] sample : new int[][]{{0,0,0},{8,8,0},{9,2,0},{9,9,2},{10,10,3},{100,100,93}}) {
            Local local = hex();
            Nacao[] nations = new Nacao[sample[1]];
            for (int index = 0; index < nations.length; index++) {
                nations[index] = new Nacao(); nations[index].setCodigo(String.format("%03d", index + 1));
            }
            for (int index = 0; index < sample[0]; index++) {
                Exercito army = new Exercito(); army.setCodigo(String.format("A%03d", index));
                army.setNacao(nations[index % nations.length]); army.setLocal(local);
            }
            assertEquals(sample[2], MapaManager.getArmyOverflowCount(local));
            assertNotNull(map().printMapaGeral(List.of(local), List.of(), null));
            assertEquals(sample[0], local.getExercitos().size());
        }
    }

    @Test
    void defaultIdentityAndRemovedProviderRenderIdentically() {
        MapaManager map = map();
        Local local = hex();
        local.setEstrada("123456");
        local.setRio("123456");
        local.setRiacho("123456");
        local.setPonte("123456");
        local.setVau("123456");
        BufferedImage baseline = map.printMapaGeral(List.of(local), List.of(), null);
        map.setTerrainStyle((code, original) -> original);
        samePixels(baseline, map.printMapaGeral(List.of(local), List.of(), null));
        map.setTerrainStyle(null);
        samePixels(baseline, map.printMapaGeral(List.of(local), List.of(), null));
    }

    @Test
    void providerSurvivesReloadAndDoesNotReplaceGlobalTiles() {
        MapaManager styled = map();
        Local local = hex();
        BufferedImage replacement = new BufferedImage(61, 61, BufferedImage.TYPE_INT_ARGB);
        replacement.setRGB(30, 30, Color.MAGENTA.getRGB());
        var original = ImageManager.getInstance().getTerrainImages("P");
        List<String> requested = new ArrayList<>();
        styled.setTerrainStyle((code, fallback) -> {
            requested.add(code);
            return replacement;
        });
        assertEquals(Color.MAGENTA.getRGB(), styled.printMapaGeral(List.of(local), List.of(), null).getRGB(30, 30));
        assertSame(original, ImageManager.getInstance().getTerrainImages("P"));
        for (int i = 0; i < 3; i++) {
            assertEquals(Color.MAGENTA.getRGB(), styled.redrawMapaGeral(List.of(local), List.of(), null).getRGB(30, 30));
        }
        assertEquals(List.of("P", "P", "P", "P"), requested);
        MapaManager unstyled = map();
        assertNotEquals(Color.MAGENTA.getRGB(), unstyled.printMapaGeral(List.of(local), List.of(), null).getRGB(30, 30));
    }

    @Test
    void legendUsesTheSameProvider(@TempDir Path directory) throws Exception {
        MapaManager map = map();
        map.printLegenda(directory + File.separator);
        BufferedImage baseline = ImageIO.read(directory.resolve("map - legend.png").toFile());
        List<String> requested = new ArrayList<>();
        List<Integer> cityEntries = new ArrayList<>();
        List<java.awt.Point> fortOrigins = new ArrayList<>(), settlementOrigins = new ArrayList<>();
        map.setTerrainStyle(new MapTerrainStyle() {
            @Override public java.awt.Image getTerrainImage(String code, java.awt.Image original) {
                requested.add(code); return original;
            }
            @Override public java.awt.Image getCityLegendImage(int index, java.awt.Image original) {
                cityEntries.add(index); return original;
            }
            @Override public boolean drawFortification(java.awt.Graphics2D g, int x, int y, int level, boolean ruin) {
                assertEquals(3, level); assertFalse(ruin);
                fortOrigins.add(new java.awt.Point(x, y)); return false;
            }
            @Override public boolean drawSettlement(java.awt.Graphics2D g, int x, int y, int size, boolean hidden,
                    Color fill, Color border) {
                assertEquals(5, size); assertFalse(hidden);
                settlementOrigins.add(new java.awt.Point(x, y)); return false;
            }
        });
        map.printLegenda(directory + File.separator);
        assertEquals(List.of("?", "E", "C", "L", "F", "P", "M", "H", "S", "D", "W", "K", "L", "P"), requested);
        assertEquals(java.util.stream.IntStream.range(0, 21).boxed().toList(), cityEntries);
        assertEquals(2, fortOrigins.size());
        assertEquals(fortOrigins, settlementOrigins, "Both visible and fog samples must share one symbol origin");
        samePixels(baseline, ImageIO.read(directory.resolve("map - legend.png").toFile()));
    }

    @Test
    void landingHookUsesAllSixDirectionsOnMapAndLegend(@TempDir Path directory) {
        MapaManager map = map();
        List<Integer> requested = new ArrayList<>();
        map.setTerrainStyle(new MapTerrainStyle() {
            @Override public java.awt.Image getTerrainImage(String code, java.awt.Image original) {
                return original;
            }
            @Override public java.awt.Image getLandingImage(int direction, java.awt.Image original) {
                requested.add(direction);
                return original;
            }
        });
        map.printMapaGeral(List.of(hex()), List.of(), null);
        assertEquals(List.of(1, 2, 3, 4, 5, 6), requested);
        requested.clear();
        map.printLegenda(directory + File.separator);
        assertEquals(List.of(1, 2, 3, 4, 5, 6), requested);
    }

    @Test
    void networkHooksUseAllDirectionsOnMapAndLegend(@TempDir Path directory) {
        MapaManager map = map();
        List<Integer> roads = new ArrayList<>(), rivers = new ArrayList<>(), streams = new ArrayList<>();
        List<Integer> bridges = new ArrayList<>(), crossings = new ArrayList<>();
        map.setTerrainStyle(new MapTerrainStyle() {
            @Override public java.awt.Image getTerrainImage(String code, java.awt.Image original) {
                return original;
            }
            @Override public java.awt.Image getRoadImage(int direction, java.awt.Image original) {
                roads.add(direction); return original;
            }
            @Override public java.awt.Image getRiverImage(int direction, java.awt.Image original) {
                rivers.add(direction); return original;
            }
            @Override public java.awt.Image getStreamImage(int direction, java.awt.Image original) {
                streams.add(direction); return original;
            }
            @Override public java.awt.Image getBridgeImage(int direction, java.awt.Image original) {
                bridges.add(direction); return original;
            }
            @Override public java.awt.Image getCrossingImage(int direction, java.awt.Image original) {
                crossings.add(direction); return original;
            }
        });
        Local local = hex();
        local.setEstrada("123456"); local.setRio("123456"); local.setRiacho("123456");
        local.setPonte("123456"); local.setVau("123456");
        map.printMapaGeral(List.of(local), List.of(), null);
        List<Integer> expected = List.of(1, 2, 3, 4, 5, 6);
        assertEquals(expected, roads); assertEquals(expected, rivers); assertEquals(expected, streams);
        assertEquals(expected, bridges); assertEquals(expected, crossings);
        roads.clear(); rivers.clear(); streams.clear();
        bridges.clear(); crossings.clear();
        map.printLegenda(directory + File.separator);
        assertEquals(expected, roads); assertEquals(expected, rivers); assertEquals(expected, streams);
        assertEquals(expected, bridges); assertEquals(expected, crossings);
    }
}
