package com.peluware.omnisearch.jpa;

import com.peluware.omnisearch.OmniSearchOptions;
import com.peluware.omnisearch.jpa.entities.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.*;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("JPA RSQL null operator, empty string and literal 'null'")
class JpaRsqlNullOperatorTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15")
            .withDatabaseName("omnisearch_test")
            .withUsername("test")
            .withPassword("test");

    private EntityManagerFactory emf;
    private EntityManager em;
    private JpaOmniSearch omniSearch;

    @BeforeAll
    void init() {
        var properties = new HashMap<String, String>();
        properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        properties.put("jakarta.persistence.jdbc.url", postgres.getJdbcUrl());
        properties.put("jakarta.persistence.jdbc.user", postgres.getUsername());
        properties.put("jakarta.persistence.jdbc.password", postgres.getPassword());
        properties.put("hibernate.hbm2ddl.auto", "create-drop");
        properties.put("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        emf = Persistence.createEntityManagerFactory("test-pu", properties);
    }

    @BeforeEach
    void setUp() {
        em = emf.createEntityManager();
        em.getTransaction().begin();
        em.persist(user("with-email", "alice@example.com", User.Level.LOW));
        em.persist(user("null-email", null, User.Level.LOW));
        em.persist(user("literal-null-email", "null", User.Level.LOW));
        em.persist(user("empty-email", "", User.Level.LOW));
        em.persist(user("null-level", "bob@example.com", null));
        em.getTransaction().commit();
        omniSearch = new JpaOmniSearch(em);
    }

    @AfterEach
    void tearDown() {
        em.getTransaction().begin();
        em.createQuery("DELETE FROM User").executeUpdate();
        em.getTransaction().commit();
        em.close();
    }

    @AfterAll
    void close() {
        emf.close();
    }

    private static User user(String name, String email, User.Level level) {
        return User.builder().name(name).email(email).active(true).level(level).build();
    }

    private List<String> names(String query) {
        return omniSearch.list(User.class, new OmniSearchOptions().query(query))
                .stream()
                .map(User::getName)
                .sorted()
                .toList();
    }

    @Test
    @DisplayName("=null= matches only rows whose value is SQL NULL")
    void isNull() {
        assertEquals(List.of("null-email"), names("email=null="));
    }

    @Test
    @DisplayName("=notnull= matches every row whose value is not NULL (empty string included)")
    void isNotNull() {
        assertEquals(List.of("empty-email", "literal-null-email", "null-level", "with-email"), names("email=notnull="));
    }

    @Test
    @DisplayName("==null is the literal text 'null', not SQL NULL")
    void literalNullText() {
        assertEquals(List.of("literal-null-email"), names("email==null"));
    }

    @Test
    @DisplayName("=='' matches the empty string, distinct from NULL")
    void emptyString() {
        assertEquals(List.of("empty-email"), names("email==''"));
    }

    @Test
    @DisplayName("=null= works on an enum column")
    void isNullOnEnum() {
        assertEquals(List.of("null-level"), names("level=null="));
    }

    @Test
    @DisplayName("count honours the null operator")
    void countWithNullOperator() {
        assertEquals(1, omniSearch.count(User.class, new OmniSearchOptions().query("email=null=")));
    }
}
