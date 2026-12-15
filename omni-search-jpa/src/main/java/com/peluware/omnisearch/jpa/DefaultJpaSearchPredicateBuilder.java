package com.peluware.omnisearch.jpa;


import com.peluware.omnisearch.EnumSearchCandidate;
import com.peluware.omnisearch.utils.ParseNumber;
import jakarta.persistence.criteria.*;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.metamodel.PluralAttribute;
import jakarta.persistence.metamodel.Type;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Year;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Default implementation of {@link JpaSearchPredicateBuilder} responsible for building the JPA Criteria
 * {@link Predicate} of a free-text search across all columns, embedded fields, element collections
 * and associations.
 *
 * <p>It handles special types like UUID, numbers, booleans, enums, and {@link java.time.Year}.</p>
 */
public class DefaultJpaSearchPredicateBuilder implements JpaSearchPredicateBuilder {

    /**
     * Pattern used to detect UUID values in string form.
     */
    private static final Pattern UUID_PATTERN = Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Logger log = LoggerFactory.getLogger(DefaultJpaSearchPredicateBuilder.class);

    /**
     * Builds a {@link Predicate} that searches across all basic, embeddable, and simple element collection fields.
     *
     * @return a combined OR predicate for all matched fields, a disjunction when there are none
     */
    @Override
    public <E> Predicate buildSearchPredicate(From<?, E> from, @NonNull String search, Set<String> propagations, CriteriaBuilder criteriaBuilder, Metamodel metamodel) {
        var predicates = new ArrayList<>(getSearchPredicates(search, from, criteriaBuilder, metamodel));

        var managedType = metamodel.managedType(from.getJavaType());
        for (var joinColumn : propagations) {
            if (!managedType.getAttribute(joinColumn).isAssociation()) {
                log.trace("Join column '{}' is not an association in {}", joinColumn, managedType.getJavaType().getName());
                continue;
            }

            var join = JpaUtils.getOrCreateJoin(from, joinColumn, JoinType.LEFT);
            predicates.addAll(getSearchPredicates(search, join, criteriaBuilder, metamodel));
        }

        if (predicates.isEmpty()) {
            return criteriaBuilder.disjunction();
        }

        return criteriaBuilder.or(predicates);
    }

    /**
     * Retrieves a list of predicates for all eligible attributes under a given {@link Path}.
     *
     * @param search          the search keyword
     * @param path            the current path to inspect
     * @param criteriaBuilder the criteria builder
     * @param metamodel       the metamodel used to resolve attributes
     * @return a collection of predicates matching the search keyword
     */
    @SuppressWarnings("java:S3776")
    protected Collection<Predicate> getSearchPredicates(String search, Path<?> path, CriteriaBuilder criteriaBuilder, Metamodel metamodel) {
        var javaType = path.getJavaType();
        var managedType = metamodel.managedType(javaType);
        var predicates = new ArrayList<Predicate>();

        for (var attribute : managedType.getAttributes()) {
            try {

                var propertyName = attribute.getName();
                var type = attribute.getPersistentAttributeType();

                if (type == Attribute.PersistentAttributeType.BASIC) {

                    var basicPredicate = getBasicPredicates(
                        search,
                        path.get(propertyName),
                        criteriaBuilder
                    );

                    if (basicPredicate != null) {
                        predicates.add(basicPredicate);
                    }
                } else if (type == Attribute.PersistentAttributeType.EMBEDDED) {

                    var embeddedPredicates = getSearchPredicates(
                        search,
                        path.get(propertyName),
                        criteriaBuilder,
                        metamodel
                    );

                    predicates.addAll(embeddedPredicates);
                } else if (type == Attribute.PersistentAttributeType.ELEMENT_COLLECTION &&
                    attribute instanceof PluralAttribute<?, ?, ?> plural &&
                    path instanceof From<?, ?> from &&
                    plural.getElementType().getPersistenceType() == Type.PersistenceType.BASIC) {

                    var basicPredicate = getBasicPredicates(
                        search,
                        JpaUtils.getOrCreateJoin(from, propertyName, JoinType.LEFT),
                        criteriaBuilder
                    );

                    if (basicPredicate != null) {
                        predicates.add(basicPredicate);
                    }
                }
            } catch (IllegalArgumentException e) {
                log.trace("Could not parse search value '{}' for attribute '{}': {}", search, attribute.getName(), e.getMessage());
            } catch (Exception e) {
                log.trace("Could not create predicate for attribute '{}': {}", attribute.getName(), e.getMessage());
            }
        }

        return predicates;
    }

    /**
     * Builds predicates for simple types like String, UUID, Number, Boolean, Year, and Enums.
     *
     * @param search          the search term
     * @param path            the path to the attribute
     * @param criteriaBuilder the criteria builder
     * @return a collection of predicates
     */
    @SuppressWarnings("java:S3776")
    protected @Nullable Predicate getBasicPredicates(String search, Path<?> path, CriteriaBuilder criteriaBuilder) {
        var type = path.getJavaType();

        if (String.class.isAssignableFrom(type)) {
            return criteriaBuilder.like(criteriaBuilder.lower(path.as(String.class)), "%" + search.toLowerCase() + "%");
        }

        if (UUID.class.isAssignableFrom(type) && UUID_PATTERN.matcher(search).matches()) {
            return criteriaBuilder.equal(path, UUID.fromString(search));
        }


        if ((Boolean.class.isAssignableFrom(type) || type == boolean.class) && search.matches("true|false")) {
            return criteriaBuilder.equal(path, Boolean.parseBoolean(search));
        }

        if (Year.class.isAssignableFrom(type) && search.matches("\\d{4}")) {
            return criteriaBuilder.equal(path, Year.parse(search));
        }

        if (type.isEnum()) {
            @SuppressWarnings("unchecked")
            var candidates = EnumSearchCandidate.collectEnumCandidates((Class<? extends Enum<?>>) type, search);
            if (candidates.isEmpty()) {
                return null;
            }
            return path.in(candidates);
        }


        if ((Number.class.isAssignableFrom(type) || type.isPrimitive()) && search.matches("[+-]?\\d*\\.?\\d+")) {
            for (var parser : ParseNumber.PARSERS) {
                if (type.isAssignableFrom(parser.type())) {
                    return criteriaBuilder.equal(path, parser.parse(search));
                }
            }
        }

        return null;
    }
}
