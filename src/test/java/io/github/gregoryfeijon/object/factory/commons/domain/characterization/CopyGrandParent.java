package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Top of a three-level hierarchy without accessors, shaped like the entities that object-factory-util copies field
 * by field: a {@code private final} field with a unique name, a {@code private} field hidden by every subclass and a
 * {@code protected} field hidden by the middle level.
 */
@SuppressWarnings("unused")
public class CopyGrandParent {

    private final String code;
    private String name;
    protected String label;

    protected CopyGrandParent(String prefix) {
        this.code = prefix + "-gp-code";
        this.name = prefix + "-gp-name";
        this.label = prefix + "-gp-label";
    }
}
