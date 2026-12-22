package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Top of a three-level hierarchy in which {@code name} is hidden by every subclass.
 */
@SuppressWarnings("unused")
public class FieldHidingGrandParent {

    private Long id;
    protected String name;
}
