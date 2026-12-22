package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.exception.ApiException;
import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link FactoryUtil} registered by hand, without the auto-configuration, the way the test suites of
 * serializer-provider and object-factory-util register it.
 */
@DisplayName("FactoryUtil as a standalone component")
class FactoryUtilStandaloneComponentTest {

    private ApplicationContext savedContext;

    @BeforeEach
    void clearFactoryUtilContext() {
        savedContext = FactoryUtilStaticState.current();
        FactoryUtilStaticState.set(null);
    }

    @AfterEach
    void restoreFactoryUtilContext() {
        FactoryUtilStaticState.set(savedContext);
    }

    @Test
    @DisplayName("Should work when registered as a component class")
    void shouldWorkWhenRegisteredAsComponentClass() {
        new ApplicationContextRunner()
                .withUserConfiguration(FactoryUtil.class, GreetingConfiguration.class)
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
    @DisplayName("Should work when declared as a @Bean created with new")
    void shouldWorkWhenDeclaredAsBean() {
        new ApplicationContextRunner()
                .withUserConfiguration(FactoryUtilBeanConfiguration.class, GreetingConfiguration.class)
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

    static class GreetingConfiguration {

        @Bean
        GreetingService greetingService() {
            return new GreetingService("hello");
        }
    }
}
