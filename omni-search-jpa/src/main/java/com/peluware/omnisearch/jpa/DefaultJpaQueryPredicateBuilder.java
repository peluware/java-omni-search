package com.peluware.omnisearch.jpa;

import com.peluware.omnisearch.jpa.rsql.DefaultRsqlJpaBuilderOptions;
import com.peluware.omnisearch.jpa.rsql.JpaPredicateVisitor;
import com.peluware.omnisearch.jpa.rsql.RsqlJpaBuilderOptions;
import cz.jirutka.rsql.parser.RSQLParser;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Metamodel;

/**
 * Default implementation of {@link JpaQueryPredicateBuilder}: parses the RSQL expression and turns
 * each node into a JPA Criteria {@link Predicate}.
 */
public class DefaultJpaQueryPredicateBuilder implements JpaQueryPredicateBuilder {

    private final RSQLParser rsqlParser;
    private final RsqlJpaBuilderOptions rsqlJpaBuilderOptions;

    public DefaultJpaQueryPredicateBuilder(RSQLParser rsqlParser, RsqlJpaBuilderOptions rsqlJpaBuilderOptions) {
        this.rsqlParser = rsqlParser;
        this.rsqlJpaBuilderOptions = rsqlJpaBuilderOptions;
    }

    public DefaultJpaQueryPredicateBuilder(RSQLParser rsqlParser) {
        this(rsqlParser, new DefaultRsqlJpaBuilderOptions());
    }

    public DefaultJpaQueryPredicateBuilder() {
        this(new RSQLParser());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <E> Predicate buildQueryPredicate(From<?, E> from, String query, CriteriaBuilder criteriaBuilder, Metamodel metamodel) {
        var node = rsqlParser.parse(query);
        var visitor = new JpaPredicateVisitor<>(from, rsqlJpaBuilderOptions, criteriaBuilder, metamodel);
        return node.accept(visitor);
    }
}
