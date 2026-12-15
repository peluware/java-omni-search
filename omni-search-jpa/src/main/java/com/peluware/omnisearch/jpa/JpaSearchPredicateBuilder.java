package com.peluware.omnisearch.jpa;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Metamodel;

import java.util.Set;

/**
 * Builds the JPA {@link Predicate} of a free-text search: the rows where some column of the entity,
 * or of the associations in {@code propagations}, matches the search.
 *
 * <p>
 * Its counterpart for RSQL filters is {@link JpaQueryPredicateBuilder}; {@link JpaOmniSearch} joins both with an {@code AND}.
 * </p>
 */
public interface JpaSearchPredicateBuilder {

    /**
     * Creates the predicate that matches the rows containing {@code search}.
     *
     * @param from            the root entity of the query
     * @param search          the text to look for, not blank
     * @param propagations    the associations of the entity whose columns are searched as well
     * @param criteriaBuilder the criteria builder
     * @param metamodel       the metamodel used to resolve attributes
     * @param <E>             the type of the root entity
     * @return a {@link Predicate} for use in JPA criteria queries
     */
    <E> Predicate buildSearchPredicate(From<?, E> from, String search, Set<String> propagations, CriteriaBuilder criteriaBuilder, Metamodel metamodel);
}
