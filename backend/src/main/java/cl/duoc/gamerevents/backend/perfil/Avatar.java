package cl.duoc.gamerevents.backend.perfil;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Catálogo de avatares del sitio. El código es el nombre del archivo de imagen. */
public enum Avatar {
    MANDO, ROBOT, DRAGON, NINJA, NAVE, CORONA, FANTASMA, RAYO;

    public String codigo() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<Avatar> desde(String codigo) {
        return Arrays.stream(values()).filter(a -> a.codigo().equals(codigo)).findFirst();
    }

    public static List<String> codigos() {
        return Arrays.stream(values()).map(Avatar::codigo).toList();
    }
}
