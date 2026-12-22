package io.github.gregoryfeijon.object.factory.consumer;

import org.springframework.context.annotation.Bean;

/**
 * Declares a {@link GreetingService} bean. Do not annotate it with a stereotype: the component scan of the
 * {@code @SpringBootApplication} used in the context tests would then register it.
 */
class GreetingConfiguration {

    @Bean
    GreetingService greetingService() {
        return new GreetingService("hello");
    }
}
