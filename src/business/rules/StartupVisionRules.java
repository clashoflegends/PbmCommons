package business.rules;

import model.Cidade;

/** The city vision radius used by the player exporter, without revealing any hex. */
public final class StartupVisionRules {
    private StartupVisionRules() { }

    public static int cityRadius(Cidade city) {
        int radius = city.getTamanho() - 1;
        if (city.getLealdade() > 60) radius++;
        if (city.getNacao().hasHabilidade(";NME;")
                && city.getRaca() != null && city.getRaca().equals(city.getNacao().getRaca())) radius++;
        return Math.max(0, radius);
    }
}
