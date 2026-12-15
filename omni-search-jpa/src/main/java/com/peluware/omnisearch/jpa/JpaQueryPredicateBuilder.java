package com.peluware.omnisearch.jpa;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Metamodel;

/**
 * Builds the JPA {@link Predicate} of an RSQL query: the rows that satisfy its filter expression.
 *
 * <p>
 * Its counterpart for free-text searches is {@link JpaSearchPredicateBuilder}; {@link JpaOmniSearch} joins both with an {@code AND}.
 * </p>
 */
public interface JpaQueryPredicateBuilder {

    /**
     * Creates the predicate that matches the rows satisfying {@code query}.
     *
     * @param from            the root entity of the query
     * @param query           the RSQL expression
     * @param criteriaBuilder the criteria builder
     * @param metamodel       the metamodel used to resolve attributes
     * @param <E>             the type of the root entity
     * @return a {@link Predicate} for use in JPA criteria queries
     */
    <E> Predicate buildQueryPredicate(From<?, E> from, String query, CriteriaBuilder criteriaBuilder, Metamodel metamodel);
}
