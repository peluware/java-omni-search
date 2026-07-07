package com.peluware.omnisearch.mongodb.rsql;

import com.peluware.omnisearch.mongodb.ReflectionUtils;
import com.peluware.omnisearch.mongodb.mapping.CompositeMongoMappingProvider;
import com.peluware.omnisearch.mongodb.mapping.MongoMappingProvider;
import cz.jirutka.rsql.parser.ast.*;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.mongodb.client.model.Filters.*;

public class MongoFilterVisitor<T> implements RSQLVisitor<Bson, Void> {

    private static final Logger log = LoggerFactory.getLogger(MongoFilterVisitor.class);

    private final Class<T> documentClass;
    private final RsqlMongoBuilderOptions builderOptions;
    private final MongoMappingProvider mappingProvider;

    // Per-instance cache to avoid repeated reflection within a query
    private final Map<String, FieldPath> fieldPathCache = new ConcurrentHashMap<>();

    public MongoFilterVisitor(Class<T> documentClass, RsqlMongoBuilderOptions builderOptions, MongoMappingProvider mappingProvider) {
        this.documentClass = documentClass;
        this.builderOptions = builderOptions;
        this.mappingProvider = mappingProvider;
    }

    public MongoFilterVisitor(Class<T> documentClass, RsqlMongoBuilderOptions builderOptions) {
        this(documentClass, builderOptions, CompositeMongoMappingProvider.withDefaults());
    }

    public MongoFilterVisitor(Class<T> documentClass) {
        this(documentClass, new DefaultRsqlMongoBuilderOptions());
    }

    @Override
    public Bson visit(AndNode node, Void param) {
        log.debug("Creating Bson for AndNode: {}", node);
        return visitLogicalNode(node);
    }

    @Override
    public Bson visit(OrNode node, Void param) {
        log.debug("Creating Bson for OrNode: {}", node);
        return visitLogicalNode(node);
    }

    private Bson visitLogicalNode(LogicalNode node) {
        var children = node.getChildren();
        if (children.isEmpty()) {
            return where("false"); // disjunction equivalent
        }

        var filters = new ArrayList<Bson>();
        for (var childNode : children) {
            filters.add(childNode.accept(this));
        }

        return switch (node.getOperator()) {
            case OR -> or(filters);
            case AND -> and(filters);
        };
    }

    @Override
    public Bson visit(ComparisonNode node, Void param) {
        log.debug("Creating Predicate for ComparisonNode: {}", node);
        var argumentParser = builderOptions.getArgumentParser();

        var fieldPath = findFieldType(node.getSelector(), documentClass);
        var castedArguments = argumentParser.parse(node.getArguments(), fieldPath.type);

        var comparisionFilterBuilder = builderOptions.getComparisionFilterBuilder();

        return comparisionFilterBuilder.buildComparisionFilter(
                fieldPath.path,
                fieldPath.type,
                node.getOperator(),
                castedArguments
        );
    }

    protected FieldPath findFieldType(String originalPath, Class<?> clazz) {
        // Usar cache
        var cacheKey = clazz.getName() + "#" + originalPath;
        var cached = fieldPathCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        var graph = originalPath.split("\\.");
        var currentClass = clazz;
        var paths = new ArrayList<String>();

        for (var attribute : graph) {
            // Usar Apache Commons FieldUtils - maneja herencia automáticamente
            var field = FieldUtils.getField(currentClass, attribute, true);

            if (field == null) {
                log.trace("Field '{}' not found in class hierarchy of '{}'", attribute, currentClass.getName());
                throw new IllegalArgumentException(String.format("Field '%s' not found in class hierarchy of '%s'", attribute, currentClass.getName()));
            }

            // Resolver tipo usando Apache Commons TypeUtils para manejo de genéricos
            var resolvedClass = ReflectionUtils.resolveFieldType(field, currentClass);

            currentClass = (resolvedClass.isArray() || Collection.class.isAssignableFrom(resolvedClass))
                    ? ReflectionUtils.resolveComponentFieldType(field, currentClass)
                    : resolvedClass;

            paths.add(mappingProvider.propertyName(field));
            log.trace("Resolved field '{}' to path '{}' with type '{}'", attribute, paths.getLast(), currentClass.getName());
        }

        var resolvedPath = String.join(".", paths);
        var result = new FieldPath(resolvedPath, currentClass);

        // Cache del resultado
        fieldPathCache.put(cacheKey, result);

        log.debug("Resolved full path '{}' to '{}' with final type '{}'", originalPath, resolvedPath, currentClass.getName());

        return result;
    }


    protected record FieldPath(String path, Class<?> type) {
    }
}