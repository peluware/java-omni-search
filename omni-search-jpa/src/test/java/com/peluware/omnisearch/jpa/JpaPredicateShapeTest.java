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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("Forma del WHERE generado")
class JpaPredicateShapeTest {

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
        properties.put("hibernate.session_factory.statement_inspector", SqlCollector.class.getName());
        emf = Persistence.createEntityManagerFactory("test-pu", properties);
    }

    @BeforeEach
    void setUp() {
        em = emf.createEntityManager();
        em.getTransaction().begin();
        em.persist(User.builder().name("alice").email("alice@example.com").active(true).build());
        em.persist(User.builder().name("bob").email("bob@example.com").active(true).build());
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

    private String sqlFor(OmniSearchOptions options) {
        SqlCollector.clear();
        omniSearch.list(User.class, options);
        return SqlCollector.lastSelect().toLowerCase();
    }

    @Test
    @DisplayName("sin búsqueda ni query no se emite cláusula WHERE")
    void noOptionsMeansNoWhereClause() {
        var sql = sqlFor(new OmniSearchOptions());
        assertFalse(sql.contains("where"), sql);
    }

    @Test
    @DisplayName("con query hay WHERE, pero sin la tautología por delante")
    void queryOnlyDoesNotCarryATautology() {
        var sql = sqlFor(new OmniSearchOptions().query("name==alice"));
        assertFalse(sql.contains("1=1"), sql);
    }

    @Test
    @DisplayName("quitar la tautología no cambia qué filas vuelven")
    void resultsAreUnchanged() {
        assertEquals(2, omniSearch.list(User.class, new OmniSearchOptions()).size());
        assertEquals(1, omniSearch.list(User.class, new OmniSearchOptions().query("name==alice")).size());
        assertEquals(2, omniSearch.count(User.class, new OmniSearchOptions()));
    }
}
