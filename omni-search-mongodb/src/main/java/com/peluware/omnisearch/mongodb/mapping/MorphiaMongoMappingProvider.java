package com.peluware.omnisearch.mongodb.mapping;

import com.peluware.omnisearch.mongodb.ReflectionUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Mapping provider for Morphia annotations ({@code @Entity}, {@code @Property},
 * {@code @Transient}), supporting both the modern {@code dev.morphia.annotations}
 * and the legacy {@code org.mongodb.morphia.annotations} packages.
 * <p>
 * Resolved reflectively so Morphia does not need to be on the classpath.
 */
public class MorphiaMongoMappingProvider implements MongoMappingProvider {

    private static final Class<?> ENTITY_ANNOTATION;
    private static final Method ENTITY_VALUE_METHOD;

    private static final Class<?> PROPERTY_ANNOTATION;
    private static final Method PROPERTY_VALUE_METHOD;

    private static final Class<?> TRANSIENT_ANNOTATION;

    static {
        ENTITY_ANNOTATION = tryLoad("dev.morphia.annotations.Entity", "org.mongodb.morphia.annotations.Entity");
        ENTITY_VALUE_METHOD = ENTITY_ANNOTATION == null ? null : ReflectionUtils.tryGetMethod(ENTITY_ANNOTATION, "value");

        PROPERTY_ANNOTATION = tryLoad("dev.morphia.annotations.Property", "org.mongodb.morphia.annotations.Property");
        PROPERTY_VALUE_METHOD = PROPERTY_ANNOTATION == null ? null : ReflectionUtils.tryGetMethod(PROPERTY_ANNOTATION, "value");

        TRANSIENT_ANNOTATION = tryLoad("dev.morphia.annotations.Transient", "org.mongodb.morphia.annotations.Transient");
    }

    private static Class<?> tryLoad(String... classNames) {
        for (var className : classNames) {
            try {
                return Class.forName(className);
            } catch (ClassNotFoundException ignored) {
                // try the next candidate package
            }
        }
        return null;
    }

    @Override
    public Optional<String> resolveCollectionName(Class<?> type) {
        if (ENTITY_ANNOTATION == null) {
            return Optional.empty();
        }
        return ReflectionUtils.getAnnotationStringValue(type, ENTITY_ANNOTATION, ENTITY_VALUE_METHOD);
    }

    @Override
    public Optional<String> resolvePropertyName(Field field) {
        if (PROPERTY_ANNOTATION == null) {
            return Optional.empty();
        }
        return ReflectionUtils.getAnnotationStringValue(field, PROPERTY_ANNOTATION, PROPERTY_VALUE_METHOD);
    }

    @Override
    public Optional<Boolean> isTransient(Field field) {
        return ReflectionUtils.hasAnnotation(field, TRANSIENT_ANNOTATION) ? Optional.of(true) : Optional.empty();
    }
}
