package com.peluware.omnisearch.mongodb.mapping;

import java.lang.reflect.Field;
import java.util.Optional;

/**
 * Single contract that groups every ODM-specific mapping concern in one place:
 * collection naming, property naming and transient detection.
 * <p>
 * One implementation per integration (Spring Data, Morphia, Quarkus, the Bson
 * driver, ...) owns all it knows about that integration. Each method returns an
 * {@link Optional} so a provider only answers for the concerns it understands
 * ({@link Optional#empty()} means "no opinion"); providers are then combined by
 * {@link CompositeMongoMappingProvider}.
 * <p>
 * The {@code *} convenience methods apply the library default when no provider
 * has an opinion, and are what consumers should normally call.
 */
public interface MongoMappingProvider {

    /**
     * @param type the document class
     * @return the collection name declared for {@code type}, or empty if this provider has no opinion
     */
    default Optional<String> resolveCollectionName(Class<?> type) {
        return Optional.empty();
    }

    /**
     * @param field the document field
     * @return the persisted field name declared for {@code field}, or empty if this provider has no opinion
     */
    default Optional<String> resolvePropertyName(Field field) {
        return Optional.empty();
    }

    /**
     * @param field the document field
     * @return {@code true}/{@code false} if this provider explicitly (de)marks the field as transient,
     * or empty if it has no opinion
     */
    default Optional<Boolean> isTransient(Field field) {
        return Optional.empty();
    }

    /**
     * @return the resolved collection name, falling back to the lower-cased simple class name
     */
    default String collectionName(Class<?> type) {
        return resolveCollectionName(type).orElseGet(() -> type.getSimpleName().toLowerCase());
    }

    /**
     * @return the resolved property name, falling back to the raw field name
     */
    default String propertyName(Field field) {
        return resolvePropertyName(field).orElseGet(field::getName);
    }

    /**
     * @return whether the field is transient according to any provider (defaults to {@code false})
     */
    default boolean isFieldTransient(Field field) {
        return isTransient(field).orElse(false);
    }
}
