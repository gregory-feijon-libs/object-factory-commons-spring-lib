package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

import java.util.List;

/**
 * Holder of a non-constant {@code static final} field, used to characterize writes to static final fields.
 */
public class StaticFinalFieldHolder {

    private static final List<String> VALUES = List.of("original");

    public static List<String> currentValues() {
        return VALUES;
    }
}
