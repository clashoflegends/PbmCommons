package business;

import business.converter.ConverterFactory;
import model.Local;

/** Naval admission only. Terrain costs and the ship roster are not changed here. */
public final class NavalAccess {
    /** Edges of the current hex connected to this route, one bit per river side. */
    public record Passage(Entry entry, int rivers) { }

    private static final Passage BLOCKED = new Passage(Entry.BLOCKED, 0);
    private static final Passage SEA = new Passage(Entry.NAVIGABLE, 0);
    private static final Passage STOP = new Passage(Entry.LANDING_STOP, 0);

    public enum Entry {
        BLOCKED, NAVIGABLE, LANDING_STOP;
        public boolean isAllowed() { return this != BLOCKED; }
    }

    private NavalAccess() { }

    public static boolean hasLanding(Local local) {
        if (local == null || local.getTerreno() == null || local.getTerreno().isAgua()) {
            return false;
        }
        for (int side = 1; side <= 6; side++) {
            if (local.isLanding(side)) return true;
        }
        return false;
    }

    /** The destination's port boolean is supplied by adapters with a different city model. */
    public static Entry entry(Local from, Local to, int direction, int previous, boolean port) {
        return passage(from, to, direction, previous, port, null).entry();
    }

    public static Passage passage(Local from, Local to, int direction, int previous,
            boolean port, Passage arrival) {
        if (from == null || to == null || from.getTerreno() == null || to.getTerreno() == null
                || (arrival != null && arrival.entry() != Entry.NAVIGABLE)) return BLOCKED;
        int side = ConverterFactory.getDirecao(direction);
        int approach = ConverterFactory.getDirecao(side + 3);
        boolean fromSea = from.getTerreno().isAgua();
        boolean toSea = to.getTerreno().isAgua();
        if (toSea && (fromSea || previous == 0)) return SEA;

        int destination = toSea ? 0 : rivers(to);
        int contact = touching(approach);
        // A fresh order can enter a river at the anchorage's shared corner.
        // Only through traffic must stay on the river used to arrive.
        if (!fromSea && previous != 0) {
            int source = arrival != null ? arrival.rivers() : rivers(from);
            if (arrival == null) {
                source = connected(source, touching(ConverterFactory.getDirecao(previous)));
            }
            if ((source & touching(side)) == 0) return BLOCKED;
            if (toSea) return SEA;

            // The same corner is clockwise on one hex and counterclockwise on its neighbour.
            // A river running along the shared border connects both corners.
            if ((source & edge(side)) == 0 && (destination & edge(approach)) == 0) {
                contact = 0;
                if ((source & edge(side - 1)) != 0) contact |= edge(approach + 1);
                if ((source & edge(side + 1)) != 0) contact |= edge(approach - 1);
            }
        }
        int reachable = connected(destination, contact);
        if (reachable != 0) return new Passage(Entry.NAVIGABLE, reachable);
        if (fromSea && (to.getTerreno().isLitoral() || to.getTerreno().isAncoravel()
                || port || to.isLanding(approach))) return STOP;
        return BLOCKED;
    }

    private static int edge(int side) {
        return 1 << (ConverterFactory.getDirecao(side) - 1);
    }

    private static int touching(int side) {
        return edge(side - 1) | edge(side) | edge(side + 1);
    }

    private static int rivers(Local hex) {
        String sides = hex.getRio();
        int mask = 0;
        if (sides != null) {
            for (int i = 0; i < sides.length(); i++) {
                int side = sides.charAt(i) - '0';
                if (side >= 1 && side <= 6) mask |= edge(side);
            }
        }
        return mask;
    }

    /** Follow only adjoining river edges. Do not switch banks on a later step or hold. */
    private static int connected(int rivers, int contact) {
        int reached = rivers & contact;
        int before;
        do {
            before = reached;
            for (int side = 1; side <= 6; side++) {
                if ((reached & edge(side)) != 0) reached |= rivers & touching(side);
            }
        } while (before != reached);
        return reached;
    }
}
