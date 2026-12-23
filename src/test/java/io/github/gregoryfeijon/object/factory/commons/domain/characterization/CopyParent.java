package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Middle level of the copy hierarchy: hides the private {@code name} and the protected {@code label}.
 */
@SuppressWarnings({"unused", "java:S2387"})
public class CopyParent extends CopyGrandParent {

    private String name;
    protected String label;

    protected CopyParent(String prefix) {
        super(prefix);
        this.name = prefix + "-p-name";
        this.label = prefix + "-p-label";
    }
}
