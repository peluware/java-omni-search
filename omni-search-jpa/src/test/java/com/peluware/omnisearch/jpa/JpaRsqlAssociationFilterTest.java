package com.peluware.omnisearch.jpa;

import com.peluware.omnisearch.OmniSearchOptions;
import com.peluware.omnisearch.jpa.entities.Countinent;
import com.peluware.omnisearch.jpa.entities.Country;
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

/**
 * Filtros RSQL sobre una asociación a-uno anulable.
 *
 * <p>
 * Con un INNER JOIN las filas sin asociación desaparecen de la consulta entera, no solo del
 * predicado, así que nunca llegan a evaluarse. Estos casos son los que lo delatan.
 * </p>
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("JPA RSQL sobre asociaciones anulables")
class JpaRsqlAssociationFilterTest {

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

        var america = Countinent.builder().code("AM").name("América").build();
        em.persist(america);

        var ecuador = Country.builder().code("EC").name("Ecuador").countinent(america).build();
        var peru = Country.builder().code("PE").name("Perú").countinent(america).build();
        em.persist(ecuador);
        em.persist(peru);

        em.persist(user("con-ecuador", ecuador));
        em.persist(user("con-peru", peru));
        em.persist(user("sin-pais", null));

        em.getTransaction().commit();
        omniSearch = new JpaOmniSearch(em);
    }

    @AfterEach
    void tearDown() {
        em.getTransaction().begin();
        em.createQuery("DELETE FROM User").executeUpdate();
        em.createQuery("DELETE FROM Country").executeUpdate();
        em.createQuery("DELETE FROM Countinent").executeUpdate();
        em.getTransaction().commit();
        em.close();
    }

    @AfterAll
    void close() {
        emf.close();
    }

    private static User user(String name, Country country) {
        return User.builder().name(name).email(name + "@example.com").active(true).country(country).build();
    }

    private List<String> names(String query) {
        return omniSearch.list(User.class, new OmniSearchOptions().query(query))
                .stream()
                .map(User::getName)
                .sorted()
                .toList();
    }

    @Test
    @DisplayName("=null= sobre la asociación encuentra las filas que no la tienen")
    void associationIsNull() {
        assertEquals(List.of("sin-pais"), names("country=null="));
    }

    @Test
    @DisplayName("=null= sobre el id de la asociación encuentra las filas que no la tienen")
    void associationIdIsNull() {
        assertEquals(List.of("sin-pais"), names("country.code=null="));
    }

    @Test
    @DisplayName("=null= sobre un campo de la asociación encuentra las filas que no la tienen")
    void associationFieldIsNull() {
        assertEquals(List.of("sin-pais"), names("country.name=null="));
    }

    @Test
    @DisplayName("=notnull= deja fuera solo a las que no tienen asociación")
    void associationIsNotNull() {
        assertEquals(List.of("con-ecuador", "con-peru"), names("country.name=notnull="));
    }

    @Test
    @DisplayName("una igualdad sigue filtrando igual que antes")
    void associationEquality() {
        assertEquals(List.of("con-ecuador"), names("country.code==EC"));
    }

    @Test
    @DisplayName("un OR puede rescatar a las filas sin asociación por la otra rama")
    void orRescuesRowsWithoutAssociation() {
        assertEquals(List.of("con-ecuador", "sin-pais"), names("country.code==EC,name==sin-pais"));
    }

    @Test
    @DisplayName("la negación alcanza a las filas sin asociación de un nivel más abajo")
    void nestedAssociationIsNull() {
        assertEquals(List.of("sin-pais"), names("country.countinent.code=null="));
    }
}
