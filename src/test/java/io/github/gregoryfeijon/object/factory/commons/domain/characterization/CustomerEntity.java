package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Concrete class with overrides, bridge methods (generic accessors) and inherited interface default methods.
 */
public class CustomerEntity extends BaseEntity<Long> implements NamedEntity {

    private String name;

    @Override
    public Long getId() {
        return super.getId();
    }

    @Override
    public void setId(Long id) {
        super.setId(id);
    }

    @Override
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    protected String describe() {
        return "customer";
    }
}
