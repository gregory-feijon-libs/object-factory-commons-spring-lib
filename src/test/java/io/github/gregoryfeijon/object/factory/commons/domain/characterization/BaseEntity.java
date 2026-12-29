package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Generic superclass whose accessors are overridden with concrete types (bridge methods) by {@link CustomerEntity}.
 *
 * @param <I> identifier type
 */
public abstract class BaseEntity<I> {

    private I id;
    private boolean active;

    public I getId() {
        return id;
    }

    public void setId(I id) {
        this.id = id;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    protected String describe() {
        return "base";
    }
}
