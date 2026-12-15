package com.peluware.omnisearch.mongodb;

import com.peluware.domain.Order;
import com.peluware.omnisearch.OmniSearch;
import com.peluware.omnisearch.OmniSearchBaseOptions;
import com.peluware.omnisearch.OmniSearchOptions;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.peluware.omnisearch.mongodb.mapping.CompositeMongoMappingProvider;
import com.peluware.omnisearch.mongodb.mapping.MongoMappingProvider;
import org.bson.BsonDocument;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.json.JsonWriterSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MongoDB-based implementation of the {@link OmniSearch} interface,
 * allowing flexible querying, sorting, and pagination of MongoDB documents.
 * Uses the native MongoDB Java Driver without any framework dependencies.
 */
public class MongoOmniSearch implements OmniSearch {

    private static final Logger log = LoggerFactory.getLogger(MongoOmniSearch.class);

    private final MongoDatabase database;
    private final MongoSearchFilterBuilder searchFilterBuilder;
    private final MongoQueryFilterBuilder queryFilterBuilder;
    private final MongoMappingProvider mappingProvider;

    public MongoOmniSearch(MongoDatabase database, MongoSearchFilterBuilder searchFilterBuilder, MongoQueryFilterBuilder queryFilterBuilder, MongoMappingProvider mappingProvider) {
        this.database = database;
        this.searchFilterBuilder = searchFilterBuilder;
        this.queryFilterBuilder = queryFilterBuilder;
        this.mappingProvider = mappingProvider;
    }

    public MongoOmniSearch(MongoDatabase database, MongoSearchFilterBuilder searchFilterBuilder, MongoQueryFilterBuilder queryFilterBuilder) {
        this(database, searchFilterBuilder, queryFilterBuilder, CompositeMongoMappingProvider.withDefaults());
    }

    public MongoOmniSearch(MongoDatabase database) {
        this(database, new DefaultMongoSearchFilterBuilder(), new DefaultMongoQueryFilterBuilder());
    }

    @Override
    public <E> List<E> list(Class<E> entityClass, OmniSearchOptions options) {

        var collectionName = mappingProvider.collectionName(entityClass);
        var collection = database.getCollection(collectionName, entityClass);

        var filter = filter(entityClass, options);

        var findIterable = collection.find(filter);

        // JSON con formato pretty
        debugJsonFilter(filter);

        // Apply sorting
        var sort = options.getSort();
        if (sort.isSorted()) {
            var sortDocument = new Document();
            for (var order : sort.orders()) {
                sortDocument.append(order.property(), order.direction() == Order.Direction.ASC ? 1 : -1);
            }
            findIterable = findIterable.sort(sortDocument);
        }

        // Apply pagination
        var pagination = options.getPagination();
        if (pagination.isPaginated()) {
            findIterable = findIterable
                    .skip(pagination.getNumber() * pagination.getSize())
                    .limit(pagination.getSize());
        }

        return Collections.unmodifiableList(findIterable.into(new ArrayList<>()));
    }


    /**
     * {@inheritDoc}
     *
     * <p>
     * This implementation constructs a count query based on the filtering criteria
     * provided in the {@link OmniSearchBaseOptions}.
     * </p>
     */
    @Override
    public <E> long count(Class<E> entityClass, OmniSearchBaseOptions options) {

        var collectionName = mappingProvider.collectionName(entityClass);
        var collection = database.getCollection(collectionName, entityClass);

        var filter = filter(entityClass, options);

        debugJsonFilter(filter);

        log.debug("Executing MongoDB count query: {} for entity: {}", filter, entityClass.getSimpleName());
        return collection.countDocuments(filter);
    }

    private <E> Bson filter(Class<E> entityClass, OmniSearchBaseOptions options) {
        var filters = new ArrayList<Bson>(2);

        var search = options.getSearch();
        if (search != null && !search.isBlank()) {
            filters.add(searchFilterBuilder.buildSearchFilter(entityClass, search, options.getPropagations()));
        }

        var query = options.getQuery();
        if (query != null) {
            filters.add(queryFilterBuilder.buildQueryFilter(entityClass, query));
        }

        return switch (filters.size()) {
            case 0 -> new Document();
            case 1 -> filters.getFirst();
            default -> Filters.and(filters);
        };
    }


    private void debugJsonFilter(Bson filter) {
        if (log.isDebugEnabled()) {
            var settings = JsonWriterSettings.builder()
                    .indent(true)
                    .build();

            log.debug("Filter (JSON): {}", filter
                    .toBsonDocument(BsonDocument.class, database.getCodecRegistry())
                    .toJson(settings));
        }
    }

}