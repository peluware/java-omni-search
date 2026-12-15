package com.peluware.omnisearch.mongodb;

import com.peluware.omnisearch.mongodb.mapping.CompositeMongoMappingProvider;
import com.peluware.omnisearch.mongodb.mapping.MongoMappingProvider;
import com.peluware.omnisearch.mongodb.rsql.DefaultRsqlMongoBuilderOptions;
import com.peluware.omnisearch.mongodb.rsql.MongoFilterVisitor;
import com.peluware.omnisearch.mongodb.rsql.RsqlMongoBuilderOptions;
import cz.jirutka.rsql.parser.RSQLParser;
import org.bson.conversions.Bson;

/**
 * Default implementation of {@link MongoQueryFilterBuilder}: parses the RSQL expression and turns
 * each node into a MongoDB {@link Bson} filter.
 */
public class DefaultMongoQueryFilterBuilder implements MongoQueryFilterBuilder {

    private final RSQLParser rsqlParser;
    private final RsqlMongoBuilderOptions rsqlBuilderOptions;
    private final MongoMappingProvider mappingProvider;

    public DefaultMongoQueryFilterBuilder(RSQLParser rsqlParser, RsqlMongoBuilderOptions rsqlBuilderOptions, MongoMappingProvider mappingProvider) {
        this.rsqlParser = rsqlParser;
        this.rsqlBuilderOptions = rsqlBuilderOptions;
        this.mappingProvider = mappingProvider;
    }

    public DefaultMongoQueryFilterBuilder(RSQLParser rsqlParser, RsqlMongoBuilderOptions rsqlBuilderOptions) {
        this(rsqlParser, rsqlBuilderOptions, CompositeMongoMappingProvider.withDefaults());
    }

    public DefaultMongoQueryFilterBuilder(RSQLParser rsqlParser) {
        this(rsqlParser, new DefaultRsqlMongoBuilderOptions());
    }

    public DefaultMongoQueryFilterBuilder() {
        this(new RSQLParser());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <D> Bson buildQueryFilter(Class<D> documentClass, String query) {
        var node = rsqlParser.parse(query);
        var visitor = new MongoFilterVisitor<>(documentClass, rsqlBuilderOptions, mappingProvider);
        return node.accept(visitor);
    }
}
