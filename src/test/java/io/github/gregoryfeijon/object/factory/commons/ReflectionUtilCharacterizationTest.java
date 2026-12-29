package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.domain.characterization.BaseEntity;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.CustomerEntity;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.FieldHidingChild;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.FieldHidingGrandParent;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.FieldHidingParent;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.NamedEntity;
import io.github.gregoryfeijon.object.factory.commons.utils.ReflectionUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Characterization of {@link ReflectionUtil} method and field discovery, fixed on the 3.0.0 baseline (JDK 21).
 * <p>
 * Synthetic members that are not bridge methods (for example the ones added by the JaCoCo agent) and members
 * declared by {@link Object} are left out, so the assertions do not depend on the coverage agent or on the JDK.
 */
@DisplayName("ReflectionUtil characterization")
class ReflectionUtilCharacterizationTest {

    private static final List<String> CUSTOMER_GETTERS = List.of(
            "CustomerEntity#getId():Long",
            "CustomerEntity#getId():Object[bridge]",
            "CustomerEntity#getName():String",
            "NamedEntity#getDisplayName():String",
            "NamedEntity#isNamed():boolean",
            "BaseEntity#getId():Object",
            "BaseEntity#isActive():boolean");

    private static final List<String> CUSTOMER_SETTERS = List.of(
            "CustomerEntity#setId(Long):void",
            "CustomerEntity#setId(Object):void[bridge]",
            "CustomerEntity#setName(String):void",
            "BaseEntity#setId(Object):void",
            "BaseEntity#setActive(boolean):void");

    private static final List<String> CUSTOMER_OTHER_METHODS = List.of(
            "CustomerEntity#describe():String",
            "BaseEntity#describe():String");

    private static final Map<Class<?>, Integer> HIERARCHY_RANK = Map.of(
            CustomerEntity.class, 0,
            NamedEntity.class, 1,
            BaseEntity.class, 2,
            Object.class, 3);

    @Nested
    @DisplayName("Method discovery on a hierarchy with overrides, bridges and default methods")
    class MethodDiscoveryTests {

        @Test
        @DisplayName("findGetMethods should return the exact set of getters")
        void shouldFindExactGetters() {
            List<Method> getters = ReflectionUtil.findGetMethods(new CustomerEntity());

            assertThat(describeUserMethods(getters)).containsExactlyInAnyOrderElementsOf(CUSTOMER_GETTERS);
            assertThat(getters).extracting(Method::getName).contains("getClass");
            assertDeclaringClassOrder(getters);
        }

        @Test
        @DisplayName("findSetMethods should return the exact set of setters")
        void shouldFindExactSetters() {
            List<Method> setters = ReflectionUtil.findSetMethods(new CustomerEntity());

            assertThat(describeUserMethods(setters)).containsExactlyInAnyOrderElementsOf(CUSTOMER_SETTERS);
            assertDeclaringClassOrder(setters);
        }

        @Test
        @DisplayName("getMethodsAsList should return the exact set of methods")
        void shouldListExactMethods() {
            Collection<Method> methods = ReflectionUtil.getMethodsAsList(new CustomerEntity());

            List<String> expected = new ArrayList<>(CUSTOMER_GETTERS);
            expected.addAll(CUSTOMER_SETTERS);
            expected.addAll(CUSTOMER_OTHER_METHODS);
            assertThat(describeUserMethods(methods)).containsExactlyInAnyOrderElementsOf(expected);
            assertDeclaringClassOrder(methods);
        }
    }

    @Nested
    @DisplayName("getFieldsAsCollection(Object, Supplier) on a three-level hierarchy with field hiding")
    class FieldOrderTests {

        private static final List<String> EXPECTED_FIELDS = List.of(
                "FieldHidingChild.name",
                "FieldHidingChild.extra",
                "FieldHidingParent.name",
                "FieldHidingParent.level",
                "FieldHidingGrandParent.id",
                "FieldHidingGrandParent.name");

        @Test
        @DisplayName("Should return the exact ordered fields in an ArrayList")
        void shouldReturnOrderedFieldsInArrayList() {
            ArrayList<Field> fields = ReflectionUtil.getFieldsAsCollection(new FieldHidingChild(), ArrayList::new);

            assertThat(describeUserFields(fields)).containsExactlyElementsOf(EXPECTED_FIELDS);
        }

        @Test
        @DisplayName("Should return the exact ordered fields in a LinkedHashSet")
        void shouldReturnOrderedFieldsInLinkedHashSet() {
            LinkedHashSet<Field> fields =
                    ReflectionUtil.getFieldsAsCollection(new FieldHidingChild(), LinkedHashSet::new);

            assertThat(describeUserFields(fields)).containsExactlyElementsOf(EXPECTED_FIELDS);
        }

        @Test
        @DisplayName("Should keep hidden fields as distinct entries of each declaring class")
        void shouldKeepHiddenFieldsDistinct() {
            LinkedHashSet<Field> fields =
                    ReflectionUtil.getFieldsAsCollection(new FieldHidingChild(), LinkedHashSet::new);

            assertThat(fields.stream().filter(f -> f.getName().equals("name")).map(Field::getDeclaringClass))
                    .containsExactly(FieldHidingChild.class, FieldHidingParent.class, FieldHidingGrandParent.class);
        }
    }

    private static List<String> describeUserMethods(Collection<Method> methods) {
        return methods.stream()
                .filter(ReflectionUtilCharacterizationTest::isUserMethod)
                .map(ReflectionUtilCharacterizationTest::describe)
                .toList();
    }

    private static boolean isUserMethod(Method method) {
        return method.getDeclaringClass() != Object.class && (!method.isSynthetic() || method.isBridge());
    }

    private static String describe(Method method) {
        String params = Arrays.stream(method.getParameterTypes())
                .map(Class::getSimpleName)
                .collect(Collectors.joining(","));
        return method.getDeclaringClass().getSimpleName() + "#" + method.getName() + "(" + params + "):"
                + method.getReturnType().getSimpleName() + (method.isBridge() ? "[bridge]" : "");
    }

    private static void assertDeclaringClassOrder(Collection<Method> methods) {
        List<Integer> ranks = methods.stream()
                .filter(method -> !method.isSynthetic() || method.isBridge())
                .map(method -> HIERARCHY_RANK.get(method.getDeclaringClass()))
                .toList();
        assertThat(ranks).doesNotContainNull().isSorted();
    }

    private static List<String> describeUserFields(Collection<Field> fields) {
        return fields.stream()
                .filter(field -> !field.isSynthetic())
                .map(field -> field.getDeclaringClass().getSimpleName() + "." + field.getName())
                .toList();
    }
}
