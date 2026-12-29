package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.springframework.context.ApplicationContext;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Class-level variant of {@link FactoryUtilContextIsolation} for {@code @SpringBootTest} classes: clears the static
 * {@code ApplicationContext} reference of {@link FactoryUtil} before the Spring test context of the class is loaded
 * and restores the previous one after the class. Declare it <strong>before</strong> {@code @SpringBootTest}, so that
 * its {@code beforeAll} runs before the {@code SpringExtension} and its {@code afterAll} runs after it.
 * <p>
 * The test class that uses it must have a context configuration of its own (not shared with other classes), otherwise
 * a cached context would not call {@code setApplicationContext} again.
 */
class FactoryUtilClassContextIsolation implements BeforeAllCallback, AfterAllCallback {

    private static final Namespace NAMESPACE = Namespace.create(FactoryUtilClassContextIsolation.class);
    private static final String SAVED_CONTEXT_KEY = "saved";

    @Override
    public void beforeAll(ExtensionContext context) {
        AtomicReference<ApplicationContext> contextRef = contextRef();
        context.getStore(NAMESPACE).put(SAVED_CONTEXT_KEY, contextRef.get());
        contextRef.set(null);
    }

    @Override
    public void afterAll(ExtensionContext context) {
        contextRef().set(context.getStore(NAMESPACE).get(SAVED_CONTEXT_KEY, ApplicationContext.class));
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
