package com.peluware.omnisearch.mongodb.mapping;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Combines several {@link MongoMappingProvider}s, returning the first present
 * answer for each concern. Also centralizes the caching that used to be spread
 * across the individual name resolvers.
 */
public class CompositeMongoMappingProvider implements MongoMappingProvider {

    private final List<MongoMappingProvider> providers;
    private final Map<Class<?>, Optional<String>> collectionCache = new ConcurrentHashMap<>();
    private final Map<Field, Optional<String>> propertyCache = new ConcurrentHashMap<>();

    public CompositeMongoMappingProvider(List<MongoMappingProvider> providers) {
        this.providers = new CopyOnWriteArrayList<>(providers);
    }

    /**
     * @return a composite wired with the built-in providers (Bson driver, Spring Data, Quarkus, Morphia).
     */
    public static CompositeMongoMappingProvider withDefaults() {
        return new CompositeMongoMappingProvider(List.of(
                new BsonDriverMongoMappingProvider(),
                new SpringDataMongoMappingProvider(),
                new QuarkusMongoMappingProvider(),
                new MorphiaMongoMappingProvider()
        ));
    }

    /**
     * Registers an additional provider with the highest precedence and clears the caches.
     */
    public void addProvider(MongoMappingProvider provider) {
        providers.addFirst(provider);
        collectionCache.clear();
        propertyCache.clear();
    }

    @Override
    public Optional<String> resolveCollectionName(Class<?> type) {
        return collectionCache.computeIfAbsent(type, t -> firstPresent(p -> p.resolveCollectionName(t)));
    }

    @Override
    public Optional<String> resolvePropertyName(Field field) {
        return propertyCache.computeIfAbsent(field, f -> firstPresent(p -> p.resolvePropertyName(f)));
    }

    @Override
    public Optional<Boolean> isTransient(Field field) {
        return firstPresent(p -> p.isTransient(field));
    }

    private <R> Optional<R> firstPresent(Function<MongoMappingProvider, Optional<R>> resolver) {
        return providers.stream()
                .map(resolver)
                .flatMap(Optional::stream)
                .findFirst();
    }
}
