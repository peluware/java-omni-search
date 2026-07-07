package com.peluware.omnisearch.mongodb.mapping;

import org.bson.codecs.pojo.annotations.BsonIgnore;
import org.bson.codecs.pojo.annotations.BsonProperty;

import java.lang.reflect.Field;
import java.util.Optional;

/**
 * Mapping provider for the native MongoDB POJO driver annotations
 * ({@link BsonProperty}, {@link BsonIgnore}). Always available, since the driver
 * is a hard dependency of this module. Has no notion of a collection name.
 */
public class BsonDriverMongoMappingProvider implements MongoMappingProvider {

    @Override
    public Optional<String> resolvePropertyName(Field field) {
        var annotation = field.getAnnotation(BsonProperty.class);
        if (annotation != null && !annotation.value().isBlank()) {
            return Optional.of(annotation.value());
        }
        return Optional.empty();
    }

    @Override
    public Optional<Boolean> isTransient(Field field) {
        return field.isAnnotationPresent(BsonIgnore.class) ? Optional.of(true) : Optional.empty();
    }
}
