package io.github.gregoryfeijon.object.factory.consumer;

import io.github.gregoryfeijon.object.factory.commons.utils.factory.FactoryUtil;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.springframework.context.ApplicationContext;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Clears the static {@code ApplicationContext} reference of {@link FactoryUtil} before each test and restores it
 * afterwards, so that tests which start their own contexts do not leak state into other test classes.
 */
class FactoryUtilContextIsolation implements BeforeEachCallback, AfterEachCallback {

    private static final Namespace NAMESPACE = Namespace.create(FactoryUtilContextIsolation.class);
    private static final String SAVED_CONTEXT_KEY = "saved";

    @Override
    public void beforeEach(ExtensionContext context) {
        AtomicReference<ApplicationContext> contextRef = contextRef();
        context.getStore(NAMESPACE).put(SAVED_CONTEXT_KEY, contextRef.get());
        contextRef.set(null);
    }

    @Override
    public void afterEach(ExtensionContext context) {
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
