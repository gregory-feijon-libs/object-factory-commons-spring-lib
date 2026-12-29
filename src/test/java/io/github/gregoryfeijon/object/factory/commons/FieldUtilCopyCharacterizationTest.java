package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.domain.characterization.CopyChild;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.CopyGrandParent;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.CopyParent;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.ImmutablePoint;
import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.FieldUtil;
import io.github.gregoryfeijon.object.factory.commons.utils.ReflectionUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import static io.github.gregoryfeijon.object.factory.commons.utils.TestUtil.getField;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

/**
 * Characterization of {@link FieldUtil} as object-factory-util uses it to copy an object field by field
 * ({@code ReflectionUtil.getFieldsAsCollection(obj, ArrayList::new)} followed by
 * {@code getProtectedFieldValue}/{@code setProtectedFieldValue} for each {@link Field}), fixed on the 3.0.0 baseline
 * (JDK 21).
 * <p>
 * A write to a {@code private} field of a superclass that is hidden by a subclass used to land on the most derived
 * field with the same name, because the last strategy resolved the field by name. That was fixed in 4.0.0 and 3.0.1:
 * the exact {@link Field} is written, so every hidden slot keeps its own state. The two tests that pinned the old
 * result now expect the fixed one; every other expectation is still the 3.0.0 baseline.
 */
@DisplayName("FieldUtil characterization (field-by-field copy)")
class FieldUtilCopyCharacterizationTest {

    @Nested
    @DisplayName("Copy of every field of a three-level hierarchy with hidden and final fields")
    class HierarchyCopyTests {

        @Test
        @DisplayName("Should copy every declared field, hidden ones included, from the same slot of the source")
        void shouldCopyEveryHierarchySlot() {
            // Given
            CopyChild source = new CopyChild("src", 1);
            CopyChild destination = new CopyChild("dest", 2);

            // When
            copyAllFields(source, destination);

            // Then
            assertThat(snapshot(destination)).isEqualTo(snapshot(source));
            assertThat(snapshot(destination)).containsExactly(
                    entry("CopyChild.name", "src-c-name"),
                    entry("CopyChild.version", 1),
                    entry("CopyParent.name", "src-p-name"),
                    entry("CopyParent.label", "src-p-label"),
                    entry("CopyGrandParent.code", "src-gp-code"),
                    entry("CopyGrandParent.name", "src-gp-name"),
                    entry("CopyGrandParent.label", "src-gp-label"));
        }

        @ParameterizedTest(name = "{0}.{1} -> {2}")
        @MethodSource("io.github.gregoryfeijon.object.factory.commons.FieldUtilCopyCharacterizationTest#declaredFieldValues")
        @DisplayName("getProtectedFieldValue should read the field of the declaring class, even when hidden")
        void shouldReadFieldOfDeclaringClass(Class<?> declaringClass, String fieldName, Object expected) {
            // Given
            CopyChild source = new CopyChild("src", 1);
            Field field = getField(declaringClass, fieldName);

            // When
            Object value = FieldUtil.getProtectedFieldValue(field, source);

            // Then
            assertThat(value).isEqualTo(expected);
        }

        @Test
        @DisplayName("setProtectedFieldValue on a hidden private superclass field should write the declaring class field")
        void shouldWriteDeclaringClassFieldWhenPrivateSuperclassFieldIsHidden() {
            // Given
            CopyChild destination = new CopyChild("dest", 2);
            Field parentName = getField(CopyParent.class, "name");

            // When
            FieldUtil.setProtectedFieldValue(parentName, destination, "written");

            // Then
            assertThat(snapshot(destination))
                    .containsEntry("CopyChild.name", "dest-c-name")
                    .containsEntry("CopyParent.name", "written")
                    .containsEntry("CopyGrandParent.name", "dest-gp-name");
        }

        @Test
        @DisplayName("setProtectedFieldValue on a hidden protected superclass field should write that exact field")
        void shouldWriteExactFieldWhenProtectedSuperclassFieldIsHidden() {
            // Given
            CopyChild destination = new CopyChild("dest", 2);
            Field grandParentLabel = getField(CopyGrandParent.class, "label");

            // When
            FieldUtil.setProtectedFieldValue(grandParentLabel, destination, "written");

            // Then
            assertThat(snapshot(destination))
                    .containsEntry("CopyGrandParent.label", "written")
                    .containsEntry("CopyParent.label", "dest-p-label");
        }

        @Test
        @DisplayName("setProtectedFieldValue should overwrite an inherited private final field")
        void shouldOverwriteInheritedPrivateFinalField() {
            // Given
            CopyChild destination = new CopyChild("dest", 2);
            Field code = getField(CopyGrandParent.class, "code");

            // When
            FieldUtil.setProtectedFieldValue(code, destination, "new-code");

            // Then
            assertThat(FieldUtil.getProtectedFieldValue(code, destination)).isEqualTo("new-code");
        }

        @Test
        @DisplayName("setProtectedFieldValue should overwrite a non-constant final field of the leaf class")
        void shouldOverwriteLeafFinalField() {
            // Given
            CopyChild destination = new CopyChild("dest", 2);
            Field version = getField(CopyChild.class, "version");

            // When
            FieldUtil.setProtectedFieldValue(version, destination, 7);

            // Then
            assertThat(FieldUtil.getProtectedFieldValue(version, destination)).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("Record components")
    class RecordTests {

        @Test
        @DisplayName("getProtectedFieldValue should read a record component field")
        void shouldReadRecordComponentField() {
            // Given
            ImmutablePoint point = new ImmutablePoint(3, "three");

            // When
            Object value = FieldUtil.getProtectedFieldValue(getField(ImmutablePoint.class, "y"), point);

            // Then
            assertThat(value).isEqualTo("three");
        }

        @Test
        @DisplayName("setProtectedFieldValue should fail on a record component field and keep the value")
        void shouldFailOnRecordComponentField() {
            // Given
            ImmutablePoint point = new ImmutablePoint(3, "three");
            Field x = getField(ImmutablePoint.class, "x");

            // When / Then
            assertThatThrownBy(() -> FieldUtil.setProtectedFieldValue(x, point, 9))
                    .isExactlyInstanceOf(ApiException.class)
                    .hasMessage("Failed to set value for field 'x' after trying all strategies")
                    .hasCauseInstanceOf(IllegalAccessException.class);
            assertThat(point.x()).isEqualTo(3);
        }
    }

    static Stream<Arguments> declaredFieldValues() {
        return Stream.of(
                Arguments.of(CopyChild.class, "name", "src-c-name"),
                Arguments.of(CopyChild.class, "version", 1),
                Arguments.of(CopyParent.class, "name", "src-p-name"),
                Arguments.of(CopyParent.class, "label", "src-p-label"),
                Arguments.of(CopyGrandParent.class, "code", "src-gp-code"),
                Arguments.of(CopyGrandParent.class, "name", "src-gp-name"),
                Arguments.of(CopyGrandParent.class, "label", "src-gp-label"));
    }

    /**
     * Same loop as the field copy of object-factory-util: fields in {@code getFieldsAsCollection} order, each one read
     * from the source and written to the destination through {@link FieldUtil}.
     */
    private static void copyAllFields(Object source, Object destination) {
        ReflectionUtil.getFieldsAsCollection(destination, ArrayList::new).stream()
                .filter(field -> !field.isSynthetic())
                .forEach(field -> FieldUtil.setProtectedFieldValue(
                        field, destination, FieldUtil.getProtectedFieldValue(field, source)));
    }

    /**
     * Reads every declared, non-synthetic field of the hierarchy with plain reflection, independent of
     * {@link FieldUtil}, keyed by {@code DeclaringClass.field}.
     */
    private static Map<String, Object> snapshot(CopyChild target) {
        Map<String, Object> values = new LinkedHashMap<>();
        Stream.of(CopyChild.class, CopyParent.class, CopyGrandParent.class)
                .flatMap(type -> Stream.of(type.getDeclaredFields()))
                .filter(field -> !field.isSynthetic())
                .forEach(field -> values.put(
                        field.getDeclaringClass().getSimpleName() + "." + field.getName(), readRaw(field, target)));
        return values;
    }

    private static Object readRaw(Field field, Object target) {
        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read " + field, e);
        }
    }
}
