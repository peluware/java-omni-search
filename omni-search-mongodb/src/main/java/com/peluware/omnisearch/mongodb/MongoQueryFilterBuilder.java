package com.peluware.omnisearch.mongodb;

import org.bson.conversions.Bson;

/**
 * Builds the MongoDB {@link Bson} filter of an RSQL query: the documents that satisfy its filter expression.
 *
 * <p>
 * Its counterpart for free-text searches is {@link MongoSearchFilterBuilder}; {@link MongoOmniSearch} joins both with an {@code AND}.
 * </p>
 */
public interface MongoQueryFilterBuilder {

    /**
     * Creates the filter that matches the documents satisfying {@code query}.
     *
     * @param documentClass the document class to search
     * @param query         the RSQL expression
     * @param <D>           the type of the document
     * @return a {@link Bson} filter for MongoDB queries
     */
    <D> Bson buildQueryFilter(Class<D> documentClass, String query);
}
