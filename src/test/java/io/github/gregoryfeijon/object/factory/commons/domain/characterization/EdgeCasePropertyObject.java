package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

/**
 * Hand-written accessors for property names that exercise the edge cases of
 * {@code StringUtils.capitalize}-based accessor name derivation.
 */
@SuppressWarnings({"java:S116", "java:S100"})
public class EdgeCasePropertyObject {

    private String x = "x-value";
    private String URL = "url-value";
    private boolean isActive = true;
    private boolean enabled = true;
    private Boolean visible = Boolean.TRUE;
    private String _under = "under-value";

    public String getX() {
        return x;
    }

    public void setX(String x) {
        this.x = x;
    }

    public String getURL() {
        return URL;
    }

    public void setURL(String url) {
        this.URL = url;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        this.isActive = active;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getVisible() {
        return visible;
    }

    public void setVisible(Boolean visible) {
        this.visible = visible;
    }

    public String get_under() {
        return _under;
    }

    public void set_under(String under) {
        this._under = under;
    }
}
