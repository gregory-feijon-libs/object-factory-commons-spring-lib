package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.domain.characterization.EdgeCasePropertyObject;
import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.DynamicAccessorUtil;
import io.github.gregoryfeijon.object.factory.commons.utils.PropertyCopier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.util.stream.Stream;

import static io.github.gregoryfeijon.object.factory.commons.utils.TestUtil.getField;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Characterization of accessor names derived from field names (via {@code StringUtils.capitalize}) in
 * {@link DynamicAccessorUtil} and {@link PropertyCopier}, fixed on the 3.0.0 baseline (JDK 21).
 */
@DisplayName("Accessor name derivation characterization")
class PropertyNameDerivationCharacterizationTest {

    @Nested
    @DisplayName("DynamicAccessorUtil getter derived from field")
    class GetterDerivationTests {

        @ParameterizedTest(name = "field {0} -> {1}")
        @MethodSource("io.github.gregoryfeijon.object.factory.commons.PropertyNameDerivationCharacterizationTest#resolvableFields")
        @DisplayName("Should resolve the getter derived from the field name")
        void shouldResolveDerivedGetter(String fieldName, Object expectedValue) {
            Field field = getField(EdgeCasePropertyObject.class, fieldName);

            Object value = DynamicAccessorUtil.getValueDynamicallyThroughGetterNameFromField(
                    field, new EdgeCasePropertyObject());

            assertThat(value).isEqualTo(expectedValue);
        }

        @Test
        @DisplayName("Should not resolve 'isIsActive' for a boolean field named isActive")
        void shouldNotResolveGetterForIsPrefixedBooleanField() {
            Field field = getField(EdgeCasePropertyObject.class, "isActive");
            EdgeCasePropertyObject obj = new EdgeCasePropertyObject();

            assertThatThrownBy(() -> DynamicAccessorUtil.getValueDynamicallyThroughGetterNameFromField(field, obj))
                    .isInstanceOf(ApiException.class)
                    .hasMessage("There's no getter with specified name: isIsActive");
        }
    }

    @Nested
    @DisplayName("DynamicAccessorUtil setter derived from field")
    class SetterDerivationTests {

        @ParameterizedTest(name = "field {0} <- {2}")
        @MethodSource("io.github.gregoryfeijon.object.factory.commons.PropertyNameDerivationCharacterizationTest#writableFields")
        @DisplayName("Should invoke the setter derived from the field name")
        void shouldInvokeDerivedSetter(String fieldName, Object ignored, Object newValue) {
            Field field = getField(EdgeCasePropertyObject.class, fieldName);
            EdgeCasePropertyObject obj = new EdgeCasePropertyObject();

            DynamicAccessorUtil.setValueDynamicallyThroughSetterNameFromField(field, obj, newValue);

            assertThat(DynamicAccessorUtil.getValueDynamicallyThroughGetterNameFromField(field, obj))
                    .isEqualTo(newValue);
        }

        @Test
        @DisplayName("Should not resolve 'setIsActive' for a boolean field named isActive")
        void shouldNotResolveSetterForIsPrefixedBooleanField() {
            Field field = getField(EdgeCasePropertyObject.class, "isActive");
            EdgeCasePropertyObject obj = new EdgeCasePropertyObject();

            assertThatThrownBy(() -> DynamicAccessorUtil.setValueDynamicallyThroughSetterNameFromField(field, obj, false))
                    .isInstanceOf(ApiException.class)
                    .hasMessage("There's no setter with specified name: setIsActive");
            assertThat(obj.isActive()).isTrue();
        }
    }

    @Nested
    @DisplayName("PropertyCopier with edge case property names")
    class CopierDerivationTests {

        @Test
        @DisplayName("Should copy every property except the boolean field named isActive")
        void shouldCopyEdgeCaseProperties() {
            EdgeCasePropertyObject source = new EdgeCasePropertyObject();
            source.setX("x-copied");
            source.setURL("url-copied");
            source.setActive(false);
            source.setEnabled(false);
            source.setVisible(Boolean.FALSE);
            source.set_under("under-copied");
            EdgeCasePropertyObject target = new EdgeCasePropertyObject();

            PropertyCopier.copyProperties(source, target);

            assertThat(target.getX()).isEqualTo("x-copied");
            assertThat(target.getURL()).isEqualTo("url-copied");
            assertThat(target.isEnabled()).isFalse();
            assertThat(target.getVisible()).isFalse();
            assertThat(target.get_under()).isEqualTo("under-copied");
            assertThat(target.isActive()).isTrue();
        }
    }

    static Stream<Arguments> resolvableFields() {
        return Stream.of(
                Arguments.of("x", "x-value"),
                Arguments.of("URL", "url-value"),
                Arguments.of("enabled", true),
                Arguments.of("visible", Boolean.TRUE),
                Arguments.of("_under", "under-value"));
    }

    static Stream<Arguments> writableFields() {
        return Stream.of(
                Arguments.of("x", "x-value", "x-new"),
                Arguments.of("URL", "url-value", "url-new"),
                Arguments.of("enabled", true, false),
                Arguments.of("visible", Boolean.TRUE, Boolean.FALSE),
                Arguments.of("_under", "under-value", "under-new"));
    }
}
