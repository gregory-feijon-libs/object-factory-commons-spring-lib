package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.config.ObjectFactoryCommonsAutoConfiguration;
import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Context tests of {@link ObjectFactoryCommonsAutoConfiguration} as a consumer application sees it.
 * <p>
 * Lives outside the library package so that no component scan of the library (or of its test sources)
 * reaches the configurations declared here.
 */
@DisplayName("ObjectFactoryCommonsAutoConfiguration context tests")
@ExtendWith(FactoryUtilContextIsolation.class)
class ObjectFactoryCommonsAutoConfigurationTest {

    private static final String AUTO_CONFIGURATION_FQN =
            "io.github.gregoryfeijon.object.factory.commons.config.ObjectFactoryCommonsAutoConfiguration";

    @Test
    @DisplayName("Should register exactly one FactoryUtil and initialize its static context")
    void shouldRegisterFactoryUtilThroughAutoConfiguration() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ObjectFactoryCommonsAutoConfiguration.class))
                .withUserConfiguration(GreetingConfiguration.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(FactoryUtil.class);
                    assertThat(FactoryUtil.isContextInitialized()).isTrue();
                    assertThat(FactoryUtil.getBean(GreetingService.class))
                            .isSameAs(context.getBean(GreetingService.class));
                });
    }

    @Test
    @DisplayName("Should be listed in the AutoConfiguration.imports discovered by Spring Boot")
    void shouldBeDiscoveredThroughAutoConfigurationImports() {
        List<String> candidates = new ArrayList<>();
        ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader()).forEach(candidates::add);

        assertThat(candidates).contains(AUTO_CONFIGURATION_FQN);
        assertThat(ObjectFactoryCommonsAutoConfiguration.class.getName()).isEqualTo(AUTO_CONFIGURATION_FQN);
    }

    @Test
    @DisplayName("Should register FactoryUtil in a minimal @SpringBootApplication")
    void shouldRegisterFactoryUtilInMinimalApplication() {
        new ApplicationContextRunner()
                .withUserConfiguration(MinimalApplication.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(FactoryUtil.class);
                    assertThat(FactoryUtil.isContextInitialized()).isTrue();
                });
    }

    @Test
    @DisplayName("Should not register FactoryUtil when excluded through spring.autoconfigure.exclude")
    void shouldNotRegisterFactoryUtilWhenExcluded() {
        new ApplicationContextRunner()
                .withUserConfiguration(MinimalApplication.class)
                .withPropertyValues("spring.autoconfigure.exclude=" + AUTO_CONFIGURATION_FQN)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(FactoryUtil.class);
                    assertThat(FactoryUtil.isContextInitialized()).isFalse();
                });
    }

    @SpringBootApplication
    static class MinimalApplication {
    }
}
