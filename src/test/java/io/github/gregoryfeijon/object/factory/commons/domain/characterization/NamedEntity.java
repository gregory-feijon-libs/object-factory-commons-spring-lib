package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Interface with an abstract getter and default methods, used to characterize method discovery.
 */
public interface NamedEntity {

    String getName();

    default String getDisplayName() {
        return "Named: " + getName();
    }

    default boolean isNamed() {
        return getName() != null;
    }
}
