package business;

import business.converter.ConverterFactory;
import business.facade.LocalFacade;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.SortedMap;
import java.util.Set;
import java.util.HashSet;
import model.Local;

/** Naval routes pay the actual cost of each step. Stopping is independent of cost. */
public final class NavalRange {
    private record State(Local hex, NavalAccess.Passage arrival) { }
    private record Node(State state, int cost, ArmyPath path, long sequence) { }
    private NavalRange() { }

    public static HashMap<Local, ArmyPath> calculate(SortedMap<String, Local> map,
            MovimentoExercito settings) {
        return search(map, settings, Set.of(settings.getOrigem()));
    }

    public record Forecast(Map<Local, ArmyPath> firstTurn, Map<Local, ArmyPath> secondTurn) { }

    /** A fresh order may leave any affordable endpoint, including an ordinary shore. */
    public static Forecast forecast(SortedMap<String, Local> map, MovimentoExercito settings) {
        var first = calculate(map, settings);
        Set<Local> starts = new HashSet<>(first.keySet());
        starts.add(settings.getOrigem());
        return new Forecast(first, search(map, settings, starts));
    }

    // Retain the previous entry points for clients compiled against the Landing-only search.
    public static HashMap<Local, ArmyPath> calculate(SortedMap<String, Local> map,
            MovimentoExercito settings, Set<Local> landingHexes) {
        return calculate(map, settings);
    }

    public static Forecast forecast(SortedMap<String, Local> map, MovimentoExercito settings,
            Set<Local> landingHexes) {
        return forecast(map, settings);
    }

    public static boolean touchesLanding(ArmyPath path, Set<Local> landingHexes) {
        return landingHexes.contains(path.getStart()) || path.getSteps().stream()
                .anyMatch(step -> landingHexes.contains(step.getDestino()));
    }

    private static HashMap<Local, ArmyPath> search(SortedMap<String, Local> map,
            MovimentoExercito settings, Set<Local> starts) {
        HashMap<Local, ArmyPath> result = new HashMap<>();
        LocalFacade facade = new LocalFacade();
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingInt(Node::cost)
                .thenComparingLong(Node::sequence));
        Map<State, Integer> best = new HashMap<>();
        long sequence = 0;
        for (Local seed : starts) {
            State start = new State(seed, null);
            queue.add(new Node(start, 0, new ArmyPath(seed), sequence++));
            best.put(start, 0);
        }
        while (!queue.isEmpty()) {
            Node node = queue.remove();
            if (best.get(node.state()) != node.cost()) continue;
            int previous = node.state().arrival() == null ? 0
                    : ConverterFactory.getDirecao(node.path().getLastMove().getDirecao() + 3);
            for (int direction = 1; direction <= 6; direction++) {
                Local next = map.get(facade.getIdentificacaoVizinho(node.state().hex(), direction));
                if (next == null || next == node.path().getStart()) continue;
                MovimentoExercito step;
                ArmyPath path;
                try {
                    step = settings.clone();
                } catch (CloneNotSupportedException e) { throw new IllegalStateException(e); }
                step.setOrigem(node.state().hex()); step.setDestino(next);
                step.setDirecao(direction); step.setDirecaoAnterior(previous);
                step.setNavalArrival(node.state().arrival());
                int cost = step.getCustoMovimento();
                if (cost <= 0 || cost > 99 || cost > settings.getLimiteMovimento() - node.cost()) continue;
                int total = node.cost() + cost;
                State state = new State(next, step.getNavalPassage());
                if (best.getOrDefault(state, Integer.MAX_VALUE) <= total) continue;
                try { path = node.path().clone(); }
                catch (CloneNotSupportedException e) { throw new IllegalStateException(e); }
                best.put(state, total); path.setCost(total); path.addStep(step);
                if (!result.containsKey(next) || result.get(next).getCost() > total) {
                    result.put(next, path);
                }
                if (state.arrival().entry() == NavalAccess.Entry.LANDING_STOP) continue;
                queue.add(new Node(state, total, path, sequence++));
            }
        }
        return result;
    }

    /** Non-Shore naval Landing sites; decorative tags on water/native anchorages are ignored. */
    public static Set<Local> landingHexes(SortedMap<String, Local> map) {
        Set<Local> result = new HashSet<>();
        LocalFacade facade = new LocalFacade();
        for (Local to : map.values()) {
            if (!NavalAccess.hasLanding(to) || to.getTerreno().isLitoral()
                    || facade.isAncoravelSemLanding(to)) continue;
            for (int side = 1; side <= 6; side++) {
                if (!to.isLanding(side)) continue;
                Local from = map.get(facade.getIdentificacaoVizinho(to, side));
                if (from != null && from.getTerreno() != null && from.getTerreno().isAgua()) {
                    result.add(to);
                    break;
                }
            }
        }
        return result;
    }
}
