package com.peluware.omnisearch.mongodb.mapping;

import com.peluware.omnisearch.mongodb.ReflectionUtils;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Mapping provider for Quarkus MongoDB with Panache ({@code @MongoEntity}).
 * <p>
 * Only contributes the collection name; Quarkus Panache relies on the native
 * driver POJO codec for property naming, which is covered by
 * {@link BsonDriverMongoMappingProvider}. Resolved reflectively so Quarkus does
 * not need to be on the classpath.
 */
public class QuarkusMongoMappingProvider implements MongoMappingProvider {

    private static final Class<?> MONGO_ENTITY_ANNOTATION;
    private static final Method MONGO_ENTITY_COLLECTION_METHOD;

    static {
        Class<?> annotation = null;
        try {
            annotation = Class.forName("io.quarkus.mongodb.panache.common.MongoEntity");
        } catch (ClassNotFoundException ignored) {
            // Quarkus MongoDB not on the classpath
        }
        MONGO_ENTITY_ANNOTATION = annotation;
        MONGO_ENTITY_COLLECTION_METHOD = annotation == null ? null : ReflectionUtils.tryGetMethod(annotation, "collection");
    }

    @Override
    public Optional<String> resolveCollectionName(Class<?> type) {
        if (MONGO_ENTITY_ANNOTATION == null) {
            return Optional.empty();
        }
        return ReflectionUtils.getAnnotationStringValue(type, MONGO_ENTITY_ANNOTATION, MONGO_ENTITY_COLLECTION_METHOD);
    }
}
