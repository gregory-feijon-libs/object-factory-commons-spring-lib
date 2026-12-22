package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.context.ApplicationContext;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Reads and writes the static {@code ApplicationContext} reference of {@link FactoryUtil}, so that tests which
 * start their own contexts can save and restore it without leaking state into other test classes.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class FactoryUtilStaticState {

    static ApplicationContext current() {
        return contextRef().get();
    }

    static void set(ApplicationContext context) {
        contextRef().set(context);
    }

    @SuppressWarnings("unchecked")
    private static AtomicReference<ApplicationContext> contextRef() {
        try {
            Field field = FactoryUtil.class.getDeclaredField("contextRef");
            field.setAccessible(true);
            return (AtomicReference<ApplicationContext>) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot access FactoryUtil.contextRef", e);
        }
    }
}
