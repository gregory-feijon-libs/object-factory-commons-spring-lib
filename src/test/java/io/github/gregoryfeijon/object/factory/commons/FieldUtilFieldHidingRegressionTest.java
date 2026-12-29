package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.FieldUtil;
import io.github.gregoryfeijon.object.factory.commons.utils.ReflectionUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression of the field hiding defect of {@link FieldUtil}: a {@code private} superclass field hidden by a field
 * with the same name in a subclass used to be written by name, landing on the most derived field, and name-based
 * setters/getters could resolve to a field of another class of the hierarchy. Fixed in 4.0.0 and 3.0.1.
 * <p>
 * Self-contained on purpose (plain Java domain in nested classes, no Spring, Lombok or shared test helpers), so the
 * same file runs unchanged in every maintained line. Field values are checked with plain reflection, independent of
 * {@link FieldUtil}.
 */
@DisplayName("FieldUtil field hiding regression")
class FieldUtilFieldHidingRegressionTest {

    @Nested
    @DisplayName("Hidden private fields without accessors")
    class HiddenPrivateFieldTests {

        @ParameterizedTest(name = "{0}.name")
        @ValueSource(classes = {PlainChild.class, PlainParent.class, PlainGrandParent.class})
        @DisplayName("setProtectedFieldValue should write only the slot of the declaring class")
        void shouldWriteOnlyDeclaringClassSlot(Class<?> declaringClass) {
            // Given
            PlainChild target = new PlainChild("dest");
            Map<String, Object> expected = snapshot(target);
            expected.put(declaringClass.getSimpleName() + ".name", "written");

            // When
            FieldUtil.setProtectedFieldValue(declaredField(declaringClass, "name"), target, "written");

            // Then
            assertThat(snapshot(target)).isEqualTo(expected);
        }

        @ParameterizedTest(name = "{0}.name")
        @ValueSource(classes = {PlainChild.class, PlainParent.class, PlainGrandParent.class})
        @DisplayName("getProtectedFieldValue should read the slot of the declaring class")
        void shouldReadDeclaringClassSlot(Class<?> declaringClass) {
            // Given
            PlainChild target = new PlainChild("src");

            // When
            Object value = FieldUtil.getProtectedFieldValue(declaredField(declaringClass, "name"), target);

            // Then
            assertThat(value).isEqualTo(snapshot(target).get(declaringClass.getSimpleName() + ".name"));
        }

        @Test
        @DisplayName("A field-by-field copy should leave every slot of the destination equal to the source")
        void shouldCopyEverySlot() {
            // Given
            PlainChild source = new PlainChild("src");
            PlainChild destination = new PlainChild("dest");

            // When
            copyAllFields(source, destination);

            // Then
            assertThat(snapshot(destination))
                    .isEqualTo(snapshot(source))
                    .containsEntry("PlainChild.name", "src-c-name")
                    .containsEntry("PlainParent.name", "src-p-name")
                    .containsEntry("PlainGrandParent.name", "src-gp-name");
        }

        @Test
        @DisplayName("A private superclass field with a unique name should be written and read")
        void shouldWriteAndReadUniquePrivateSuperclassField() {
            // Given
            PlainChild target = new PlainChild("dest");
            Field alias = declaredField(PlainParent.class, "alias");

            // When
            FieldUtil.setProtectedFieldValue(alias, target, "written");

            // Then
            assertThat(snapshot(target)).containsEntry("PlainParent.alias", "written");
            assertThat(FieldUtil.getProtectedFieldValue(alias, target)).isEqualTo("written");
        }
    }

    @Nested
    @DisplayName("Hidden protected fields")
    class HiddenProtectedFieldTests {

        @Test
        @DisplayName("setProtectedFieldValue and getProtectedFieldValue should use the exact protected field")
        void shouldWriteAndReadExactProtectedField() {
            // Given
            ProtectedChild target = new ProtectedChild();
            Field parentCode = declaredField(ProtectedParent.class, "code");

            // When
            FieldUtil.setProtectedFieldValue(parentCode, target, "written");

            // Then
            assertThat(snapshot(target))
                    .containsEntry("ProtectedParent.code", "written")
                    .containsEntry("ProtectedChild.code", "child-code");
            assertThat(FieldUtil.getProtectedFieldValue(parentCode, target)).isEqualTo("written");
        }
    }

    @Nested
    @DisplayName("Hidden fields with name-based accessors")
    class HiddenFieldWithAccessorsTests {

        @ParameterizedTest(name = "{0}.name")
        @ValueSource(classes = {AccessorChild.class, AccessorParent.class})
        @DisplayName("Accessors on both levels should be skipped and the exact slot written and read")
        void shouldSkipAccessorsDeclaredOnBothLevels(Class<?> declaringClass) {
            // Given
            AccessorChild target = new AccessorChild();
            Map<String, Object> expected = snapshot(target);
            expected.put(declaringClass.getSimpleName() + ".name", "written");
            Field name = declaredField(declaringClass, "name");

            // When
            FieldUtil.setProtectedFieldValue(name, target, "written");
            Object value = FieldUtil.getProtectedFieldValue(name, target);

            // Then
            assertThat(value).isEqualTo("written");
            assertThat(snapshot(target)).isEqualTo(expected);
            assertThat(target.accessorCalls).isZero();
        }

        @Test
        @DisplayName("An accessor only on the parent should not be used to write the hidden field of the child")
        void shouldWriteChildSlotWhenOnlyParentHasAccessors() {
            // Given
            SilentChild target = new SilentChild();
            Field childName = declaredField(SilentChild.class, "name");

            // When
            FieldUtil.setProtectedFieldValue(childName, target, "written");

            // Then
            assertThat(snapshot(target))
                    .containsEntry("SilentChild.name", "written")
                    .containsEntry("AccessorParent.name", "parent-name");
            assertThat(FieldUtil.getProtectedFieldValue(childName, target)).isEqualTo("written");
            assertThat(target.accessorCalls).isZero();
        }

        @Test
        @DisplayName("An accessor of an ancestor above the declaring class should not be used")
        void shouldWriteIntermediateSlotWhenAncestorHasAccessors() {
            // Given
            SilentGrandChild target = new SilentGrandChild();
            Field intermediateName = declaredField(SilentChild.class, "name");

            // When
            FieldUtil.setProtectedFieldValue(intermediateName, target, "written");

            // Then
            assertThat(snapshot(target))
                    .containsEntry("SilentChild.name", "written")
                    .containsEntry("AccessorParent.name", "parent-name");
            assertThat(target.accessorCalls).isZero();
        }
    }

    @Nested
    @DisplayName("Unique field names with accessors")
    class UniqueNameAccessorTests {

        @Test
        @DisplayName("setProtectedFieldValue should still call the overriding setter with its business rule")
        void shouldCallOverridingSetter() {
            // Given
            UpperCaseStatusHolder target = new UpperCaseStatusHolder();

            // When
            FieldUtil.setProtectedFieldValue(declaredField(StatusHolder.class, "status"), target, "open");

            // Then
            assertThat(snapshot(target)).containsEntry("StatusHolder.status", "OPEN");
            assertThat(target.accessorCalls).isEqualTo(1);
        }

        @Test
        @DisplayName("getProtectedFieldValue should still call the overriding getter with its business rule")
        void shouldCallOverridingGetter() {
            // Given
            UpperCaseStatusHolder target = new UpperCaseStatusHolder();

            // When
            Object value = FieldUtil.getProtectedFieldValue(declaredField(StatusHolder.class, "status"), target);

            // Then
            assertThat(value).isEqualTo("status:NEW");
            assertThat(target.accessorCalls).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Final fields")
    class FinalFieldTests {

        @Test
        @DisplayName("setProtectedFieldValue should overwrite an inherited private final field that is not hidden")
        void shouldOverwriteInheritedFinalField() {
            // Given
            FinalChild target = new FinalChild("dest");

            // When
            FieldUtil.setProtectedFieldValue(declaredField(FinalParent.class, "token"), target, "written");

            // Then
            assertThat(snapshot(target)).containsEntry("FinalParent.token", "written");
        }

        @Test
        @DisplayName("setProtectedFieldValue should write only the declaring class slot of a hidden private final field")
        void shouldWriteOnlyDeclaringClassSlotOfHiddenFinalField() {
            // Given
            FinalChild target = new FinalChild("dest");

            // When
            FieldUtil.setProtectedFieldValue(declaredField(FinalParent.class, "id"), target, "written");

            // Then
            assertThat(snapshot(target))
                    .containsEntry("FinalParent.id", "written")
                    .containsEntry("FinalChild.id", "dest-c-id");
        }
    }

    @Nested
    @DisplayName("Fields that cannot be written")
    class UnwritableFieldTests {

        @Test
        @DisplayName("setProtectedFieldValue should fail on a record component field and keep the value")
        void shouldFailOnRecordComponentField() {
            // Given
            Point point = new Point(3, "three");

            // When / Then
            assertThatThrownBy(() -> FieldUtil.setProtectedFieldValue(declaredField(Point.class, "x"), point, 9))
                    .isExactlyInstanceOf(ApiException.class)
                    .hasMessage("Failed to set value for field 'x' after trying all strategies")
                    .hasCauseInstanceOf(IllegalAccessException.class);
            assertThat(point.x()).isEqualTo(3);
            assertThat(FieldUtil.getProtectedFieldValue(declaredField(Point.class, "y"), point)).isEqualTo("three");
        }

        @Test
        @DisplayName("setProtectedFieldValue should fail on a static final field and keep the value")
        void shouldFailOnStaticFinalField() {
            // Given
            ConstantHolder holder = new ConstantHolder();

            // When / Then
            assertThatThrownBy(() -> FieldUtil.setProtectedFieldValue(
                    declaredField(ConstantHolder.class, "CONSTANT"), holder, "changed"))
                    .isExactlyInstanceOf(ApiException.class)
                    .hasMessage("Failed to set value for field 'CONSTANT' after trying all strategies")
                    .hasCauseInstanceOf(IllegalAccessException.class);
            assertThat(ConstantHolder.constant()).isEqualTo("constant");
        }
    }

    @Nested
    @DisplayName("Field of a class outside the hierarchy of the target")
    class ForeignFieldTests {

        @Test
        @DisplayName("setProtectedFieldValue should fail and keep the field of the target with the same name")
        void shouldFailToWriteForeignField() {
            // Given
            PlainGrandParent target = new PlainGrandParent("dest");
            Field foreignName = declaredField(ForeignHolder.class, "name");

            // When / Then
            assertThatThrownBy(() -> FieldUtil.setProtectedFieldValue(foreignName, target, "written"))
                    .isExactlyInstanceOf(ApiException.class)
                    .hasMessage("Failed to set value for field 'name' after trying all strategies")
                    .hasCauseExactlyInstanceOf(IllegalArgumentException.class);
            assertThat(snapshot(target)).containsEntry("PlainGrandParent.name", "dest-gp-name");
        }

        @Test
        @DisplayName("getProtectedFieldValue should fail instead of reading the field of the target with the same name")
        void shouldFailToReadForeignField() {
            // Given
            PlainGrandParent target = new PlainGrandParent("src");
            Field foreignName = declaredField(ForeignHolder.class, "name");

            // When / Then
            assertThatThrownBy(() -> FieldUtil.getProtectedFieldValue(foreignName, target))
                    .isExactlyInstanceOf(ApiException.class)
                    .hasMessage("Failed to get value from field 'name' after trying all strategies")
                    .hasCauseExactlyInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Static superclass field with the same name as an instance field")
    class StaticNameClashTests {

        private static final String PARENT_STATIC_LABEL = "parent-static-label";

        @AfterEach
        void restoreParentStaticLabel() {
            writeRawStatic(declaredField(StaticLabelParent.class, "label"), PARENT_STATIC_LABEL);
        }

        @Test
        @DisplayName("Accessors should be skipped and the instance slot written and read, keeping the static field")
        void shouldSkipAccessorsWhenParentStaticFieldHasSameName() {
            // Given
            StaticLabelChild target = new StaticLabelChild();
            Field childLabel = declaredField(StaticLabelChild.class, "label");

            // When
            FieldUtil.setProtectedFieldValue(childLabel, target, "written");
            Object value = FieldUtil.getProtectedFieldValue(childLabel, target);

            // Then
            assertThat(value).isEqualTo("written");
            assertThat(snapshot(target)).containsEntry("StaticLabelChild.label", "written");
            assertThat(target.accessorCalls).isZero();
            assertThat(readRaw(declaredField(StaticLabelParent.class, "label"), null))
                    .isEqualTo(PARENT_STATIC_LABEL);
        }
    }

    // ==================== Helpers ====================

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
     * Reads every declared instance field of the hierarchy with plain reflection, keyed by
     * {@code DeclaringClass.field}.
     */
    private static Map<String, Object> snapshot(Object target) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Class<?> type = target.getClass(); type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!field.isSynthetic() && !Modifier.isStatic(field.getModifiers())) {
                    values.put(type.getSimpleName() + "." + field.getName(), readRaw(field, target));
                }
            }
        }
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

    private static void writeRawStatic(Field field, Object value) {
        try {
            field.setAccessible(true);
            field.set(null, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot write " + field, e);
        }
    }

    private static Field declaredField(Class<?> type, String name) {
        try {
            return type.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException("No field " + name + " in " + type, e);
        }
    }

    // ==================== Domain ====================

    @SuppressWarnings({"unused", "java:S2387"})
    public static class PlainGrandParent {
        private String name;

        public PlainGrandParent(String prefix) {
            this.name = prefix + "-gp-name";
        }
    }

    @SuppressWarnings({"unused", "java:S2387"})
    public static class PlainParent extends PlainGrandParent {
        private String name;
        private String alias;

        public PlainParent(String prefix) {
            super(prefix);
            this.name = prefix + "-p-name";
            this.alias = prefix + "-p-alias";
        }
    }

    @SuppressWarnings({"unused", "java:S2387"})
    public static class PlainChild extends PlainParent {
        private String name;

        public PlainChild(String prefix) {
            super(prefix);
            this.name = prefix + "-c-name";
        }
    }

    @SuppressWarnings("java:S2387")
    public static class ProtectedParent {
        protected String code = "parent-code";
    }

    @SuppressWarnings("java:S2387")
    public static class ProtectedChild extends ProtectedParent {
        protected String code = "child-code";
    }

    /**
     * Name-based accessors (Lombok-like) that count their calls.
     */
    public static class AccessorParent {
        protected int accessorCalls;
        private String name = "parent-name";

        public String getName() {
            accessorCalls++;
            return name;
        }

        public void setName(String name) {
            accessorCalls++;
            this.name = name;
        }
    }

    /**
     * Hides {@code name} and overrides its accessors, as Lombok {@code @Getter @Setter} on both levels does.
     */
    @SuppressWarnings("java:S2387")
    public static class AccessorChild extends AccessorParent {
        private String name = "child-name";

        @Override
        public String getName() {
            accessorCalls++;
            return name;
        }

        @Override
        public void setName(String name) {
            accessorCalls++;
            this.name = name;
        }
    }

    /**
     * Hides {@code name} without accessors of its own.
     */
    @SuppressWarnings({"unused", "java:S2387"})
    public static class SilentChild extends AccessorParent {
        private String name = "silent-name";
    }

    public static class SilentGrandChild extends SilentChild {
    }

    public static class StatusHolder {
        protected int accessorCalls;
        private String status = "NEW";

        public String getStatus() {
            accessorCalls++;
            return status;
        }

        public void setStatus(String status) {
            accessorCalls++;
            this.status = status;
        }
    }

    /**
     * Overrides the accessors of a field with a unique name, applying a business rule.
     */
    public static class UpperCaseStatusHolder extends StatusHolder {

        @Override
        public String getStatus() {
            return "status:" + super.getStatus();
        }

        @Override
        public void setStatus(String status) {
            super.setStatus(status.toUpperCase(Locale.ROOT));
        }
    }

    @SuppressWarnings({"unused", "java:S2387"})
    public static class FinalParent {
        private final String id;
        private final String token;

        public FinalParent(String prefix) {
            this.id = prefix + "-p-id";
            this.token = prefix + "-token";
        }
    }

    @SuppressWarnings({"unused", "java:S2387"})
    public static class FinalChild extends FinalParent {
        private final String id;

        public FinalChild(String prefix) {
            super(prefix);
            this.id = prefix + "-c-id";
        }
    }

    public record Point(int x, String y) {
    }

    public static class ConstantHolder {
        private static final String CONSTANT = String.valueOf("constant");

        public static String constant() {
            return CONSTANT;
        }
    }

    @SuppressWarnings("unused")
    public static class ForeignHolder {
        private String name = "foreign-name";
    }

    /**
     * Declares a non-final {@code static} field with the same name as an instance field of its subclass.
     */
    @SuppressWarnings({"unused", "java:S1444", "java:S3008"})
    public static class StaticLabelParent {
        private static String label = "parent-static-label";
    }

    /**
     * Hides the static {@code label} of the parent with an instance field and name-based accessors that count calls.
     */
    @SuppressWarnings("java:S2387")
    public static class StaticLabelChild extends StaticLabelParent {
        private String label = "child-label";
        private int accessorCalls;

        public String getLabel() {
            accessorCalls++;
            return label;
        }

        public void setLabel(String label) {
            accessorCalls++;
            this.label = label;
        }
    }
}
