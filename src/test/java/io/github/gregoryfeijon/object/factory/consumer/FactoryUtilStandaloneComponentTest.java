package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link FactoryUtil} registered by hand, without the auto-configuration, the way the test suites of
 * serializer-provider and object-factory-util register it.
 */
@DisplayName("FactoryUtil as a standalone component")
@ExtendWith(FactoryUtilContextIsolation.class)
class FactoryUtilStandaloneComponentTest {

    static Stream<Arguments> manualRegistrations() {
        return Stream.of(
                Arguments.of(Named.of("component class", FactoryUtil.class)),
                Arguments.of(Named.of("@Bean created with new", FactoryUtilBeanConfiguration.class)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("manualRegistrations")
    @DisplayName("Should work when registered by hand")
    void shouldWorkWhenRegisteredByHand(Class<?> registration) {
        new ApplicationContextRunner()
                .withUserConfiguration(registration, GreetingConfiguration.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(FactoryUtil.class);
                    assertThat(FactoryUtil.isContextInitialized()).isTrue();
                    assertThat(FactoryUtil.getBeansOfType(GreetingService.class))
                            .containsOnlyKeys("greetingService")
                            .containsEntry("greetingService", context.getBean(GreetingService.class));
                });
    }

    @Test
    @DisplayName("getBean of a missing type should throw the library ApiException")
    void shouldThrowApiExceptionForMissingBean() {
        new ApplicationContextRunner()
                .withUserConfiguration(FactoryUtil.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThatThrownBy(() -> FactoryUtil.getBean(GreetingService.class))
                            .isExactlyInstanceOf(ApiException.class)
                            .hasMessage("Failed to retrieve bean of type: " + GreetingService.class.getName());
                });
    }

    static class FactoryUtilBeanConfiguration {

        @Bean
        FactoryUtil factoryUtil() {
            return new FactoryUtil();
        }
    }
}
