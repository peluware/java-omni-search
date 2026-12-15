package com.peluware.omnisearch.jpa;

import com.peluware.omnisearch.OmniSearch;
import com.peluware.omnisearch.OmniSearchBaseOptions;
import com.peluware.omnisearch.OmniSearchOptions;
import jakarta.persistence.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Predicate;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * JPA-based implementation of the {@link OmniSearch} interface,
 * allowing flexible querying, sorting, and pagination of JPA-managed entities.
 */
public class JpaOmniSearch implements OmniSearch {

    private final EntityManager entityManager;
    private final JpaSearchPredicateBuilder searchPredicateBuilder;
    private final JpaQueryPredicateBuilder queryPredicateBuilder;

    public JpaOmniSearch(EntityManager entityManager, JpaSearchPredicateBuilder searchPredicateBuilder, JpaQueryPredicateBuilder queryPredicateBuilder) {
        this.entityManager = entityManager;
        this.searchPredicateBuilder = searchPredicateBuilder;
        this.queryPredicateBuilder = queryPredicateBuilder;
    }

    public JpaOmniSearch(EntityManager entityManager) {
        this(entityManager, new DefaultJpaSearchPredicateBuilder(), new DefaultJpaQueryPredicateBuilder());
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * This implementation constructs a dynamic JPA criteria query using the given {@link OmniSearchOptions}.
     * It supports filtering (via RSQL), joins, sorting, and pagination.
     * </p>
     */
    @Override
    public <E> List<E> list(Class<E> entityClass, OmniSearchOptions options) {
        return list(entityClass, options, Map.of());
    }

    public <E> List<E> list(Class<E> entityClass, OmniSearchOptions options, Map<String, Object> hints) {
        var cb = entityManager.getCriteriaBuilder();
        var cq = cb.createQuery(entityClass);
        var root = cq.from(entityClass);

        var predicate = predicate(root, options, cb);
        if (predicate != null) {
            cq.where(predicate);
        }

        var sort = options.getSort();
        if (sort.isSorted()) {
            cq.orderBy(JpaUtils.getOrders(sort, root, cb, entityManager.getMetamodel()));
        }

        var query = entityManager.createQuery(cq);

        hints.forEach(query::setHint);

        var pagination = options.getPagination();
        if (pagination.isPaginated()) {
            query
                .setFirstResult(pagination.getNumber() * pagination.getSize())
                .setMaxResults(pagination.getSize());
        }

        return query.getResultList();
    }


    /**
     * {@inheritDoc}
     *
     * <p>
     * This implementation constructs a count query based on the filtering and join
     * criteria provided in the {@link OmniSearchBaseOptions}.
     * </p>
     */
    @Override
    public <E> long count(Class<E> entityClass, OmniSearchBaseOptions options) {
        return count(entityClass, options, Map.of());
    }

    public <E> long count(Class<E> entityClass, OmniSearchBaseOptions options, Map<String, Object> hints) {

        var cb = entityManager.getCriteriaBuilder();
        var cq = cb.createQuery(Long.class);
        var root = cq.from(entityClass);

        var predicate = predicate(root, options, cb);

        cq.select(cb.count(root));
        if (predicate != null) {
            cq.where(predicate);
        }

        var query = entityManager.createQuery(cq);

        hints.forEach(query::setHint);

        return query.getSingleResult();
    }

    private <E> @Nullable Predicate predicate(From<?, E> root, OmniSearchBaseOptions options, CriteriaBuilder cb) {
        var metamodel = entityManager.getMetamodel();
        var predicates = new ArrayList<Predicate>(2);

        var search = options.getSearch();
        if (search != null && !search.isBlank()) {
            predicates.add(searchPredicateBuilder.buildSearchPredicate(root, search, options.getPropagations(), cb, metamodel));
        }

        var query = options.getQuery();
        if (query != null) {
            predicates.add(queryPredicateBuilder.buildQueryPredicate(root, query, cb, metamodel));
        }

        return switch (predicates.size()) {
            case 0 -> null;
            case 1 -> predicates.getFirst();
            default -> cb.and(predicates);
        };
    }

}
