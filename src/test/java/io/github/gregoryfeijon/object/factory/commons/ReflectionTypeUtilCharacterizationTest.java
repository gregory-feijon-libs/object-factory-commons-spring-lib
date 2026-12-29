package io.github.gregoryfeijon.object.factory.commons;

import io.github.gregoryfeijon.object.factory.commons.domain.SimpleObject;
import io.github.gregoryfeijon.object.factory.commons.domain.enums.StatusEnum;
import io.github.gregoryfeijon.object.factory.commons.utils.ReflectionTypeUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Characterization of the simple type allowlist of {@link ReflectionTypeUtil}, fixed on the 3.0.0 baseline
 * (JDK 21).
 * <p>
 * serializer-provider uses {@link ReflectionTypeUtil#isSimpleType(Class)} as the allowlist of its binary
 * deserialization, so both the wrapper set and the classification must stay identical.
 */
@DisplayName("ReflectionTypeUtil characterization (simple type allowlist)")
class ReflectionTypeUtilCharacterizationTest {

    @Test
    @DisplayName("getWrapperTypes should return exactly the baseline set")
    void shouldReturnExactWrapperTypes() {
        assertThat(ReflectionTypeUtil.getWrapperTypes())
                .extracting(Class::getName)
                .containsExactlyInAnyOrder(
                        "java.lang.Boolean", "java.lang.Byte", "java.util.UUID",
                        "java.lang.Integer", "java.lang.Double", "java.lang.Float",
                        "java.lang.Long", "java.lang.Short", "java.lang.Number",
                        "java.util.Date", "java.sql.Time", "java.time.LocalDateTime",
                        "java.time.LocalDate", "java.time.LocalTime", "java.time.temporal.Temporal",
                        "java.time.Instant", "java.lang.String", "java.lang.Character",
                        "java.text.Format");
    }

    @ParameterizedTest(name = "isSimpleType({0}) = {1}")
    @MethodSource("simpleTypeTable")
    @DisplayName("isSimpleType should classify the fixed table exactly as the baseline")
    void shouldClassifySimpleTypes(Class<?> type, boolean expected) {
        assertThat(ReflectionTypeUtil.isSimpleType(type)).isEqualTo(expected);
    }

    static Stream<Arguments> simpleTypeTable() {
        return Stream.of(
                Arguments.of(int.class, true), Arguments.of(long.class, true),
                Arguments.of(double.class, true), Arguments.of(float.class, true),
                Arguments.of(short.class, true), Arguments.of(byte.class, true),
                Arguments.of(char.class, true), Arguments.of(boolean.class, true),
                Arguments.of(Integer.class, true), Arguments.of(Long.class, true),
                Arguments.of(Double.class, true), Arguments.of(Float.class, true),
                Arguments.of(Short.class, true), Arguments.of(Byte.class, true),
                Arguments.of(Character.class, true), Arguments.of(Boolean.class, true),
                Arguments.of(String.class, true), Arguments.of(BigDecimal.class, true),
                Arguments.of(BigInteger.class, true), Arguments.of(AtomicInteger.class, true),
                Arguments.of(LocalDate.class, true), Arguments.of(LocalDateTime.class, true),
                Arguments.of(LocalTime.class, true), Arguments.of(Instant.class, true),
                Arguments.of(ZonedDateTime.class, true), Arguments.of(OffsetDateTime.class, true),
                Arguments.of(Duration.class, false), Arguments.of(Period.class, false),
                Arguments.of(ZoneId.class, false), Arguments.of(Date.class, true),
                Arguments.of(java.sql.Date.class, true), Arguments.of(java.sql.Timestamp.class, true),
                Arguments.of(java.sql.Time.class, true), Arguments.of(UUID.class, true),
                Arguments.of(SimpleDateFormat.class, true), Arguments.of(StringBuilder.class, false),
                Arguments.of(int[].class, true), Arguments.of(Integer[].class, true),
                Arguments.of(String[].class, true), Arguments.of(int[][].class, false),
                Arguments.of(Object.class, false), Arguments.of(Object[].class, false),
                Arguments.of(SimpleObject.class, false), Arguments.of(StatusEnum.class, false),
                Arguments.of(ArrayList.class, false), Arguments.of(HashMap.class, false),
                Arguments.of(Optional.class, false));
    }
}
