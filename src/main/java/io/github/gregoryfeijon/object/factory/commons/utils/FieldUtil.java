package io.github.gregoryfeijon.object.factory.commons.utils;

import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.reflect.FieldUtils;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Utility class for working with fields using reflection.
 * <p>
 * This class provides methods to get and set field values, even for
 * protected or private fields, using various reflection techniques.
 * <p>
 * The value read or written is always the one of the exact {@link Field} received, including a field of a
 * superclass that is hidden by a field with the same name in a subclass of the target.
 * <p>
 * <strong>Strategy Pattern:</strong> Uses a fallback chain of access strategies:
 * <ol>
 *   <li>Setter/Getter methods (preferred - respects encapsulation)</li>
 *   <li>VarHandle API (Java 9+ - better performance)</li>
 *   <li>Apache Commons FieldUtils (fallback - maximum compatibility)</li>
 * </ol>
 * Setter/Getter methods are resolved by the field name, so they are used only when that name is not ambiguous in the
 * class hierarchy of the target. When more than one class of the hierarchy declares a field with that name, they are
 * skipped and the field is accessed directly (VarHandle, then FieldUtils).
 *
 * @author gregory.feijon
 * @since 1.0
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FieldUtil {

    /**
     * Functional interface for field setter strategies.
     */
    @FunctionalInterface
    private interface FieldSetterStrategy {
        void setValue(Field field, Object target, Object value) throws ReflectiveOperationException;
    }

    /**
     * Functional interface for field getter strategies.
     */
    @FunctionalInterface
    private interface FieldGetterStrategy {
        Object getValue(Field field, Object target) throws ReflectiveOperationException;
    }

    /**
     * Setter strategies that access the exact field, never resolved by name.
     * <p>
     * Declared before {@link #SETTER_STRATEGIES}, which is built from it.
     */
    private static final List<FieldSetterStrategy> DIRECT_SETTER_STRATEGIES = List.of(
            FieldUtil::setFieldValueWithHandles,
            FieldUtil::setValueUsingFieldUtils
    );

    /**
     * Getter strategies that access the exact field, never resolved by name.
     * <p>
     * Declared before {@link #GETTER_STRATEGIES}, which is built from it.
     */
    private static final List<FieldGetterStrategy> DIRECT_GETTER_STRATEGIES = List.of(
            FieldUtil::getFieldValueWithHandles,
            FieldUtil::getValueUsingFieldUtils
    );

    /**
     * Ordered setter strategies: the name-based setter first, then the direct strategies.
     */
    private static final List<FieldSetterStrategy> SETTER_STRATEGIES =
            withAccessorFirst(FieldUtil::setValueUsingSetter, DIRECT_SETTER_STRATEGIES);

    /**
     * Ordered getter strategies: the name-based getter first, then the direct strategies.
     */
    private static final List<FieldGetterStrategy> GETTER_STRATEGIES =
            withAccessorFirst(FieldUtil::getValueUsingGetter, DIRECT_GETTER_STRATEGIES);

    /**
     * Cache of the field names declared by more than one class of each hierarchy.
     */
    private static final Map<Class<?>, Set<String>> REPEATED_FIELD_NAMES_CACHE = new ConcurrentHashMap<>();

    /**
     * Sets the value of a field, even if it is protected or private.
     * <p>
     * The value is written to the exact field received, even when it is a superclass field hidden by a field with
     * the same name in a subclass of {@code dest}.
     * <p>
     * This method tries multiple approaches to set the field value:
     * <ol>
     *   <li>First tries to use a setter method (respects encapsulation), only when the field name is declared by a
     *   single class of the hierarchy of {@code dest}; otherwise the setter is skipped</li>
     *   <li>Then tries to use the VarHandle API (Java 9+, better performance)</li>
     *   <li>Finally falls back to Apache Commons FieldUtils (maximum compatibility)</li>
     * </ol>
     *
     * @param <T>         The type of the object containing the field
     * @param destField   The field to set (must not be null)
     * @param dest        The object containing the field (must not be null)
     * @param sourceValue The value to set (can be null)
     * @throws ApiException If the field value cannot be set by any method
     */
    public static <T> void setProtectedFieldValue(Field destField, T dest, Object sourceValue) {
        validateFieldParameters(destField, dest, "Destination object");

        Exception lastException = null;
        for (FieldSetterStrategy strategy : setterStrategiesFor(destField, dest)) {
            try {
                strategy.setValue(destField, dest, sourceValue);
                return;
            } catch (Exception e) {
                lastException = e;
            }
        }

        throw new ApiException(
                String.format("Failed to set value for field '%s' after trying all strategies",
                        destField.getName()),
                lastException);
    }

    /**
     * Gets the value of a field, even if it is protected or private.
     * <p>
     * The value is read from the exact field received, even when it is a superclass field hidden by a field with
     * the same name in a subclass of {@code target}.
     * <p>
     * This method tries multiple approaches to get the field value:
     * <ol>
     *   <li>First tries to use a getter method (respects encapsulation), only when the field name is declared by a
     *   single class of the hierarchy of {@code target}; otherwise the getter is skipped</li>
     *   <li>Then tries to use the VarHandle API (Java 9+, better performance)</li>
     *   <li>Finally falls back to Apache Commons FieldUtils (maximum compatibility)</li>
     * </ol>
     *
     * @param field  The field to get (must not be null)
     * @param target The object containing the field (must not be null)
     * @return The value of the field (can be null)
     * @throws ApiException If the field value cannot be retrieved by any method
     */
    public static Object getProtectedFieldValue(Field field, Object target) {
        validateFieldParameters(field, target, "Target object");

        Exception lastException = null;
        for (FieldGetterStrategy strategy : getterStrategiesFor(field, target)) {
            try {
                return strategy.getValue(field, target);
            } catch (Exception e) {
                lastException = e;
            }
        }

        throw new ApiException(
                String.format("Failed to get value from field '%s' after trying all strategies",
                        field.getName()),
                lastException);
    }

    /**
     * Checks if the value returned by a supplier is null.
     * <p>
     * This method is a convenience wrapper for null checking, useful for
     * method references and lambda expressions.
     *
     * @param <T>            The type of the value
     * @param getterValidate A supplier that provides the value to check
     * @return true if the value is null, false otherwise
     * @throws ApiException if the supplier itself is null
     */
    public static <T> boolean verifyNull(Supplier<T> getterValidate) {
        if (getterValidate == null) {
            throw new ApiException("Supplier cannot be null");
        }
        T value = getterValidate.get();
        return value == null;
    }

    // ==================== Strategy Selection ====================

    /**
     * Builds an ordered strategy list with the name-based accessor first, followed by the direct strategies.
     *
     * @param <S>              The strategy type
     * @param accessorStrategy The strategy that resolves the field by its name (setter or getter)
     * @param directStrategies The strategies that access the exact field
     * @return An unmodifiable list with the accessor strategy followed by the direct strategies
     */
    private static <S> List<S> withAccessorFirst(S accessorStrategy, List<S> directStrategies) {
        return Stream.concat(Stream.of(accessorStrategy), directStrategies.stream()).toList();
    }

    /**
     * Chooses the setter strategies for a field: the name-based setter is skipped when the field name is ambiguous
     * in the hierarchy of the target, because it could resolve to another field with the same name.
     *
     * @param field  The field to set
     * @param target The object containing the field
     * @return The ordered setter strategies to try
     */
    private static List<FieldSetterStrategy> setterStrategiesFor(Field field, Object target) {
        return isFieldNameRepeatedInHierarchy(field, target) ? DIRECT_SETTER_STRATEGIES : SETTER_STRATEGIES;
    }

    /**
     * Chooses the getter strategies for a field: the name-based getter is skipped when the field name is ambiguous
     * in the hierarchy of the target, because it could resolve to another field with the same name.
     *
     * @param field  The field to get
     * @param target The object containing the field
     * @return The ordered getter strategies to try
     */
    private static List<FieldGetterStrategy> getterStrategiesFor(Field field, Object target) {
        return isFieldNameRepeatedInHierarchy(field, target) ? DIRECT_GETTER_STRATEGIES : GETTER_STRATEGIES;
    }

    /**
     * Checks whether the name of the field is declared by more than one class of the hierarchy of the target.
     *
     * @param field  The field whose name is checked
     * @param target The object whose class hierarchy is inspected
     * @return true if the field name is repeated in the hierarchy, false otherwise
     */
    private static boolean isFieldNameRepeatedInHierarchy(Field field, Object target) {
        return REPEATED_FIELD_NAMES_CACHE
                .computeIfAbsent(target.getClass(), FieldUtil::findRepeatedFieldNames)
                .contains(field.getName());
    }

    /**
     * Finds the field names declared by more than one class of a hierarchy, from the given class up to
     * {@link Object}.
     *
     * @param type The most derived class of the hierarchy
     * @return The repeated field names (unmodifiable)
     */
    private static Set<String> findRepeatedFieldNames(Class<?> type) {
        Map<String, Long> occurrencesByName = FieldUtils.getAllFieldsList(type).stream()
                .collect(Collectors.groupingBy(Field::getName, Collectors.counting()));
        return occurrencesByName.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    // ==================== Setter Strategies ====================

    /**
     * Sets a field value using its setter method.
     * <p>
     * This is the preferred strategy as it respects the class's encapsulation
     * and any business logic in the setter.
     *
     * @param field  The field to set
     * @param target The object containing the field
     * @param value  The value to set
     * @throws ApiException If no setter is found or setter invocation fails
     */
    private static void setValueUsingSetter(Field field, Object target, Object value) {
        DynamicAccessorUtil.setValueDynamicallyThroughSetterNameFromField(field, target, value);
    }

    /**
     * Sets a field value using the VarHandle API.
     * <p>
     * This method uses Java's VarHandle API (Java 9+) to set the value of a field.
     * VarHandle provides better performance than traditional reflection while maintaining
     * type safety and memory ordering guarantees.
     * <p>
     * <strong>Benefits over Field.setAccessible():</strong>
     * <ul>
     *   <li>Better performance (no security checks on every access)</li>
     *   <li>Respects memory ordering (volatile semantics when needed)</li>
     *   <li>Type-safe operations</li>
     * </ul>
     *
     * @param field  The field to set
     * @param target The object containing the field
     * @param value  The value to set
     * @throws ReflectiveOperationException If the field value cannot be set using VarHandle
     */
    private static void setFieldValueWithHandles(Field field, Object target, Object value) throws ReflectiveOperationException {
        varHandleFor(field).set(target, value);
    }

    /**
     * Sets a field value using Apache Commons FieldUtils.
     * <p>
     * This is the fallback strategy that uses Apache Commons Lang reflection utilities.
     * It's the most compatible but also the slowest approach. It writes the exact field received, never another
     * field resolved by name.
     *
     * @param field  The field to set
     * @param target The object containing the field
     * @param value  The value to set
     * @throws ReflectiveOperationException If field access fails
     */
    private static void setValueUsingFieldUtils(Field field, Object target, Object value) throws ReflectiveOperationException {
        FieldUtils.writeField(field, target, value, true);
    }

    // ==================== Getter Strategies ====================

    /**
     * Gets a field value using its getter method.
     * <p>
     * This is the preferred strategy as it respects the class's encapsulation
     * and any business logic in the getter.
     *
     * @param field  The field to get
     * @param target The object containing the field
     * @return The value from the getter
     * @throws ApiException If no getter is found or getter invocation fails
     */
    private static Object getValueUsingGetter(Field field, Object target) {
        return DynamicAccessorUtil.getValueDynamicallyThroughGetterNameFromField(field, target);
    }

    /**
     * Gets a field value using the VarHandle API.
     * <p>
     * This method uses Java's VarHandle API (Java 9+) to get the value of a field.
     * VarHandle provides better performance than traditional reflection.
     *
     * @param field  The field to get
     * @param target The object containing the field
     * @return The value of the field
     * @throws ReflectiveOperationException If the field value cannot be retrieved using VarHandle
     */
    private static Object getFieldValueWithHandles(Field field, Object target) throws ReflectiveOperationException {
        return varHandleFor(field).get(target);
    }

    /**
     * Creates a VarHandle for the field with a private lookup in its declaring class, so a {@code private} field
     * of a superclass of the target is also reachable.
     *
     * @param field The field to access
     * @return The VarHandle of the field (read-only for {@code final} fields)
     * @throws IllegalAccessException If the declaring class does not grant private access to this class
     */
    private static VarHandle varHandleFor(Field field) throws IllegalAccessException {
        MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(
                field.getDeclaringClass(),
                MethodHandles.lookup());
        return lookup.unreflectVarHandle(field);
    }

    /**
     * Gets a field value using Apache Commons FieldUtils.
     * <p>
     * This is the fallback strategy that uses Apache Commons Lang reflection utilities.
     *
     * @param field  The field to get
     * @param target The object containing the field
     * @return The value of the field
     * @throws ReflectiveOperationException If field access fails
     */
    private static Object getValueUsingFieldUtils(Field field, Object target) throws ReflectiveOperationException {
        return FieldUtils.readField(field, target, true);
    }

    // ==================== Validation ====================

    /**
     * Validates parameters for field operations.
     *
     * @param field       The field to validate
     * @param target      The target object to validate
     * @param targetLabel Label for the target in error messages (e.g., "Destination object", "Target object")
     * @throws ApiException if any parameter is null
     */
    private static void validateFieldParameters(Field field, Object target, String targetLabel) {
        if (field == null) {
            throw new ApiException("Field cannot be null");
        }
        if (target == null) {
            throw new ApiException(targetLabel + " cannot be null");
        }
    }
}
