package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Leaf of the copy hierarchy: hides the private {@code name} and adds a non-constant {@code private final} field.
 */
@SuppressWarnings({"unused", "java:S2387"})
public class CopyChild extends CopyParent {

    private String name;
    private final Integer version;

    public CopyChild(String prefix, Integer version) {
        super(prefix);
        this.name = prefix + "-c-name";
        this.version = version;
    }
}
