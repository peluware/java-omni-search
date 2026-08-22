package com.peluware.omnisearch.mongodb;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.peluware.omnisearch.OmniSearchOptions;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.*;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import java.util.List;

import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@DisplayName("MongoDB RSQL null operator, empty string and literal 'null'")
class MongoRsqlNullOperatorTest {

    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0")
            .withExposedPorts(27017);

    private MongoClient mongoClient;
    private MongoDatabase database;
    private MongoOmniSearch omniSearch;

    public static class Item {
        private ObjectId id;
        private String name;
        private String description;

        public Item() {
        }

        public Item(String name, String description) {
            this.name = name;
            this.description = description;
        }

        public ObjectId getId() {
            return id;
        }

        public void setId(ObjectId id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }

    @BeforeEach
    void setUp() {
        var codecRegistry = fromRegistries(
                MongoClientSettings.getDefaultCodecRegistry(),
                fromProviders(PojoCodecProvider.builder().automatic(true).build())
        );

        mongoClient = MongoClients.create(
                MongoClientSettings.builder()
                        .applyConnectionString(new ConnectionString(mongoDBContainer.getConnectionString()))
                        .codecRegistry(codecRegistry)
                        .build()
        );
        database = mongoClient.getDatabase("test_omnisearch");
        database.getCollection("item").deleteMany(Filters.empty());
        omniSearch = new MongoOmniSearch(database);

        database.getCollection("item", Item.class).insertMany(List.of(
                new Item("with-description", "hello"),
                new Item("null-description", null),
                new Item("literal-null-description", "null"),
                new Item("empty-description", "")
        ));
    }

    @AfterEach
    void tearDown() {
        if (mongoClient != null) {
            mongoClient.close();
        }
    }

    private List<String> names(String query) {
        return omniSearch.list(Item.class, new OmniSearchOptions().query(query))
                .stream()
                .map(Item::getName)
                .sorted()
                .toList();
    }

    @Test
    @DisplayName("=null= matches only documents whose value is null or missing")
    void isNull() {
        assertEquals(List.of("null-description"), names("description=null="));
    }

    @Test
    @DisplayName("=notnull= matches every document whose value is present and not null")
    void isNotNull() {
        assertEquals(List.of("empty-description", "literal-null-description", "with-description"), names("description=notnull="));
    }

    @Test
    @DisplayName("==null is the literal text 'null', not a null check")
    void literalNullText() {
        assertEquals(List.of("literal-null-description"), names("description==null"));
    }

    @Test
    @DisplayName("=='' matches the empty string, distinct from null")
    void emptyString() {
        assertEquals(List.of("empty-description"), names("description==''"));
    }

    @Test
    @DisplayName("count honours the null operator")
    void countWithNullOperator() {
        assertEquals(1, omniSearch.count(Item.class, new OmniSearchOptions().query("description=null=")));
    }
}
