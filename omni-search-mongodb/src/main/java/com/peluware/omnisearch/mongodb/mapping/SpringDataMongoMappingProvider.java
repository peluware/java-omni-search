package com.peluware.omnisearch.mongodb.mapping;

import com.peluware.omnisearch.mongodb.ReflectionUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Mapping provider for Spring Data MongoDB annotations
 * ({@code @Document}, {@code @Field}, {@code @Transient}).
 * <p>
 * Resolved reflectively so Spring Data does not need to be on the classpath;
 * every method is a no-op when it is absent.
 */
public class SpringDataMongoMappingProvider implements MongoMappingProvider {

    private static final Class<?> DOCUMENT_ANNOTATION;
    private static final Method DOCUMENT_COLLECTION_METHOD;
    private static final Method DOCUMENT_VALUE_METHOD;

    private static final Class<?> FIELD_ANNOTATION;
    private static final Method FIELD_VALUE_METHOD;

    private static final Class<?> TRANSIENT_ANNOTATION;

    static {
        DOCUMENT_ANNOTATION = tryLoad("org.springframework.data.mongodb.core.mapping.Document");
        DOCUMENT_COLLECTION_METHOD = DOCUMENT_ANNOTATION == null ? null : ReflectionUtils.tryGetMethod(DOCUMENT_ANNOTATION, "collection");
        DOCUMENT_VALUE_METHOD = DOCUMENT_ANNOTATION == null ? null : ReflectionUtils.tryGetMethod(DOCUMENT_ANNOTATION, "value");

        FIELD_ANNOTATION = tryLoad("org.springframework.data.mongodb.core.mapping.Field");
        FIELD_VALUE_METHOD = FIELD_ANNOTATION == null ? null : ReflectionUtils.tryGetMethod(FIELD_ANNOTATION, "value");

        TRANSIENT_ANNOTATION = tryLoad("org.springframework.data.annotation.Transient");
    }

    private static Class<?> tryLoad(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    @Override
    public Optional<String> resolveCollectionName(Class<?> type) {
        if (DOCUMENT_ANNOTATION == null) {
            return Optional.empty();
        }
        // @Document.collection() takes precedence over the deprecated value()
        var collection = ReflectionUtils.getAnnotationStringValue(type, DOCUMENT_ANNOTATION, DOCUMENT_COLLECTION_METHOD);
        if (collection.isPresent()) {
            return collection;
        }
        return ReflectionUtils.getAnnotationStringValue(type, DOCUMENT_ANNOTATION, DOCUMENT_VALUE_METHOD);
    }

    @Override
    public Optional<String> resolvePropertyName(Field field) {
        if (FIELD_ANNOTATION == null) {
            return Optional.empty();
        }
        return ReflectionUtils.getAnnotationStringValue(field, FIELD_ANNOTATION, FIELD_VALUE_METHOD);
    }

    @Override
    public Optional<Boolean> isTransient(Field field) {
        return ReflectionUtils.hasAnnotation(field, TRANSIENT_ANNOTATION) ? Optional.of(true) : Optional.empty();
    }
}
