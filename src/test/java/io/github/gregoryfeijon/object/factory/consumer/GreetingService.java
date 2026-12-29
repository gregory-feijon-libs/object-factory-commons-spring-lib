package io.github.gregoryfeijon.object.factory.consumer;

/**
 * Plain bean used by the consumer-side context tests.
 *
 * @param greeting the greeting returned by the bean
 */
record GreetingService(String greeting) {
}
