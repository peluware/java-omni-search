package com.peluware.omnisearch.mongodb;

import org.bson.conversions.Bson;

import java.util.Set;

/**
 * Builds the MongoDB {@link Bson} filter of a free-text search: the documents where some property
 * of the class, or of the properties in {@code propagations}, matches the search.
 *
 * <p>
 * Its counterpart for RSQL filters is {@link MongoQueryFilterBuilder}; {@link MongoOmniSearch} joins both with an {@code AND}.
 * </p>
 */
public interface MongoSearchFilterBuilder {

    /**
     * Creates the filter that matches the documents containing {@code search}.
     *
     * @param documentClass the document class to search
     * @param search        the text to look for, not blank
     * @param propagations  the nested properties of the document that are searched as well
     * @param <D>           the type of the document
     * @return a {@link Bson} filter for MongoDB queries
     */
    <D> Bson buildSearchFilter(Class<D> documentClass, String search, Set<String> propagations);
}
