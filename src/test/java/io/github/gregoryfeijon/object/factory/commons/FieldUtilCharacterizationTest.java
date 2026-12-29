package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.domain.TestObject;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.StaticFinalFieldHolder;
import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.FieldUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static io.github.gregoryfeijon.object.factory.commons.utils.TestUtil.getField;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Characterization of {@link FieldUtil} on {@code final} fields, fixed on the 3.0.0 baseline (JDK 21).
 * <p>
 * The deep copy of object-factory-util writes instance {@code final} fields through
 * {@link FieldUtil#setProtectedFieldValue}, so the exact outcome must not change across versions.
 */
@DisplayName("FieldUtil characterization (final fields)")
class FieldUtilCharacterizationTest {

    @Nested
    @DisplayName("Instance final field")
    class InstanceFinalFieldTests {

        @Test
        @DisplayName("Should overwrite an instance final field without throwing")
        void shouldOverwriteInstanceFinalField() throws Exception {
            // Given
            TestObject obj = new TestObject();
            Field field = getField(TestObject.class, "finalField");

            // When
            FieldUtil.setProtectedFieldValue(field, obj, "modified");

            // Then
            assertThat(FieldUtil.getProtectedFieldValue(field, obj)).isEqualTo("modified");
            field.setAccessible(true);
            assertThat(field.get(obj)).isEqualTo("modified");
        }

        @Test
        @DisplayName("Should overwrite an instance final field with null")
        void shouldOverwriteInstanceFinalFieldWithNull() {
            // Given
            TestObject obj = new TestObject();
            Field field = getField(TestObject.class, "finalField");

            // When
            FieldUtil.setProtectedFieldValue(field, obj, null);

            // Then
            assertThat(FieldUtil.getProtectedFieldValue(field, obj)).isNull();
        }
    }

    @Nested
    @DisplayName("Static final field")
    class StaticFinalFieldTests {

        @Test
        @DisplayName("Should fail with ApiException after all strategies and keep the original value")
        void shouldFailOnStaticFinalField() {
            // Given
            StaticFinalFieldHolder holder = new StaticFinalFieldHolder();
            Field field = getField(StaticFinalFieldHolder.class, "VALUES");

            // When / Then
            assertThatThrownBy(() -> FieldUtil.setProtectedFieldValue(field, holder, null))
                    .isInstanceOf(ApiException.class)
                    .hasMessage("Failed to set value for field 'VALUES' after trying all strategies")
                    .hasCauseInstanceOf(IllegalAccessException.class);
            assertThat(StaticFinalFieldHolder.currentValues()).containsExactly("original");
        }
    }
}
