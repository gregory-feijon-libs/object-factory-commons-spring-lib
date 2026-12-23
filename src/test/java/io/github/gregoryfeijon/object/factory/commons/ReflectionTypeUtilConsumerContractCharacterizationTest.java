package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.domain.SimpleObject;
import io.github.gregoryfeijon.object.factory.commons.domain.characterization.GenericFieldsHolder;
import io.github.gregoryfeijon.object.factory.commons.domain.enums.StatusEnum;
import io.github.gregoryfeijon.object.factory.commons.utils.ReflectionTypeUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

import static io.github.gregoryfeijon.object.factory.commons.utils.TestUtil.getField;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Characterization of the {@link ReflectionTypeUtil} members that object-factory-util uses to resolve and classify
 * field types during a deep copy ({@code getRawType}, {@code isCollection}, {@code isClassMapCollection},
 * {@code isPrimitiveOrEnum}, {@code isWrapperType}, {@code defaultValueFor}), fixed on the 3.0.0 baseline (JDK 21).
 * <p>
 * {@code getRawType} is fed with {@link java.lang.reflect.Field#getGenericType()} of real fields, as the consumer does,
 * and the exact resulting class is asserted (the existing tests only check {@code isArray()} for generic arrays).
 */
@DisplayName("ReflectionTypeUtil characterization (deep copy type contract)")
class ReflectionTypeUtilConsumerContractCharacterizationTest {

    @Nested
    @DisplayName("getRawType(Field.getGenericType())")
    class GetRawTypeTests {

        @ParameterizedTest(name = "{0} -> {1}")
        @MethodSource("io.github.gregoryfeijon.object.factory.commons.ReflectionTypeUtilConsumerContractCharacterizationTest#rawTypeTable")
        @DisplayName("Should resolve the exact raw class of each generic field shape")
        void shouldResolveExactRawType(String fieldName, Class<?> expected) throws ClassNotFoundException {
            // Given
            Type genericType = getField(GenericFieldsHolder.class, fieldName).getGenericType();

            // When
            Class<?> rawType = ReflectionTypeUtil.getRawType(genericType);

            // Then
            assertThat(rawType).isEqualTo(expected);
        }
    }

    @Nested
    @DisplayName("Collection, map, primitive, enum and wrapper classification")
    class ClassificationTests {

        @ParameterizedTest(name = "{0}: collection={1}, classMapCollection={2}, primitiveOrEnum={3}, wrapper={4}")
        @MethodSource("io.github.gregoryfeijon.object.factory.commons.ReflectionTypeUtilConsumerContractCharacterizationTest#classificationTable")
        @DisplayName("Should classify each type exactly as the baseline")
        void shouldClassifyExactly(Class<?> type, boolean collection, boolean classMapCollection,
                                   boolean primitiveOrEnum, boolean wrapper) {
            // Given / When
            boolean actualCollection = ReflectionTypeUtil.isCollection(type);
            boolean actualClassMapCollection = ReflectionTypeUtil.isClassMapCollection(type);
            boolean actualPrimitiveOrEnum = ReflectionTypeUtil.isPrimitiveOrEnum(type);
            boolean actualWrapper = ReflectionTypeUtil.isWrapperType(type);

            // Then
            assertThat(new boolean[]{actualCollection, actualClassMapCollection, actualPrimitiveOrEnum, actualWrapper})
                    .containsExactly(collection, classMapCollection, primitiveOrEnum, wrapper);
        }
    }

    @Nested
    @DisplayName("defaultValueFor")
    class DefaultValueForTests {

        @ParameterizedTest(name = "{0} -> {1}")
        @MethodSource("io.github.gregoryfeijon.object.factory.commons.ReflectionTypeUtilConsumerContractCharacterizationTest#defaultValueTable")
        @DisplayName("Should return the exact default (value and boxed class) of each type")
        void shouldReturnExactDefault(Class<?> type, Object expected) {
            // Given / When
            Object value = ReflectionTypeUtil.defaultValueFor(type);

            // Then
            // equals of the boxed types also compares the class (Integer 0 is not Long 0)
            assertThat(value).isEqualTo(expected);
        }
    }

    static Stream<Arguments> rawTypeTable() {
        return Stream.of(
                Arguments.of("plain", String.class),
                Arguments.of("primitive", int.class),
                Arguments.of("plainArray", String[].class),
                Arguments.of("list", List.class),
                Arguments.of("nestedMap", Map.class),
                Arguments.of("upperWildcardSet", java.util.Set.class),
                Arguments.of("lowerWildcardList", List.class),
                Arguments.of("unboundedWildcardList", List.class),
                Arguments.of("bounded", Number.class),
                Arguments.of("unbounded", Object.class),
                Arguments.of("boundedArray", Number[].class),
                Arguments.of("parameterizedArray", List[].class));
    }

    static Stream<Arguments> classificationTable() {
        return Stream.of(
                Arguments.of(int.class, false, false, true, false),
                Arguments.of(boolean.class, false, false, true, false),
                Arguments.of(Integer.class, false, false, false, true),
                Arguments.of(BigDecimal.class, false, false, false, true),
                Arguments.of(String.class, false, false, false, true),
                Arguments.of(LocalDate.class, false, false, false, true),
                Arguments.of(StatusEnum.class, false, false, true, false),
                Arguments.of(SimpleObject.class, false, false, false, false),
                Arguments.of(Object.class, false, false, false, false),
                Arguments.of(Optional.class, false, false, false, false),
                Arguments.of(int[].class, false, false, false, false),
                Arguments.of(String[].class, false, false, false, false),
                Arguments.of(Collection.class, true, true, false, false),
                Arguments.of(List.class, true, true, false, false),
                Arguments.of(ArrayList.class, true, true, false, false),
                Arguments.of(LinkedList.class, true, true, false, false),
                Arguments.of(HashSet.class, true, true, false, false),
                Arguments.of(Map.class, false, true, false, false),
                Arguments.of(HashMap.class, false, true, false, false),
                Arguments.of(TreeMap.class, false, true, false, false),
                Arguments.of(EnumMap.class, false, true, false, false));
    }

    static Stream<Arguments> defaultValueTable() {
        return Stream.of(
                Arguments.of(boolean.class, Boolean.FALSE),
                Arguments.of(byte.class, (byte) 0),
                Arguments.of(short.class, (short) 0),
                Arguments.of(int.class, 0),
                Arguments.of(long.class, 0L),
                Arguments.of(char.class, '\0'),
                Arguments.of(float.class, 0.0F),
                Arguments.of(double.class, 0.0D),
                Arguments.of(Integer.class, null),
                Arguments.of(Boolean.class, null),
                Arguments.of(String.class, null),
                Arguments.of(void.class, null));
    }
}
