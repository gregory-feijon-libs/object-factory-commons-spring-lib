package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

/**
 * {@link FactoryUtil} registered as a component class of {@code @SpringBootTest(classes = ...)}, without the
 * auto-configuration, which is how the test suites of object-factory-util and serializer-provider start it. Unlike
 * the {@code ApplicationContextRunner} tests, this goes through the Spring Boot test context loader.
 * <p>
 * Also pins what serializer-provider relies on when several beans share a type (it looks up every Gson and
 * {@code ObjectMapper} through {@code getBeansOfType}): the map keeps the bean names in definition order, and
 * {@code getBean} of an ambiguous type throws the library {@link ApiException}.
 */
@ExtendWith(FactoryUtilClassContextIsolation.class)
@SpringBootTest(classes = {FactoryUtil.class, FactoryUtilSpringBootTestRegistrationTest.TwoGreetingsConfiguration.class})
@DisplayName("FactoryUtil registered through @SpringBootTest(classes = ...)")
class FactoryUtilSpringBootTestRegistrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("Should initialize the static context with the test application context")
    void shouldInitializeStaticContext() {
        // Given / When
        boolean initialized = FactoryUtil.isContextInitialized();

        // Then
        assertThat(initialized).isTrue();
        assertThat(FactoryUtil.getBean(FactoryUtil.class)).isSameAs(applicationContext.getBean(FactoryUtil.class));
    }

    @Test
    @DisplayName("getBeansOfType should return every bean of the type keyed by name, in definition order")
    void shouldReturnBeansOfTypeInDefinitionOrder() {
        // Given
        GreetingService primary = applicationContext.getBean("primaryGreeting", GreetingService.class);
        GreetingService secondary = applicationContext.getBean("secondaryGreeting", GreetingService.class);

        // When
        Map<String, GreetingService> beans = FactoryUtil.getBeansOfType(GreetingService.class);

        // Then
        assertThat(beans).containsExactly(entry("primaryGreeting", primary), entry("secondaryGreeting", secondary));
    }

    @Test
    @DisplayName("getBean of a type with two beans should throw the library ApiException")
    void shouldThrowApiExceptionForAmbiguousType() {
        // When / Then
        assertThatThrownBy(() -> FactoryUtil.getBean(GreetingService.class))
                .isExactlyInstanceOf(ApiException.class)
                .hasMessage("Failed to retrieve bean of type: " + GreetingService.class.getName())
                .hasCauseExactlyInstanceOf(NoUniqueBeanDefinitionException.class);
    }

    static class TwoGreetingsConfiguration {

        @Bean
        GreetingService primaryGreeting() {
            return new GreetingService("primary");
        }

        @Bean
        GreetingService secondaryGreeting() {
            return new GreetingService("secondary");
        }
    }
}
