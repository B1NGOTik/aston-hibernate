package org.example.dao;

import org.example.model.User;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class UserDaoIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("users_test")
            .withUsername("test")
            .withPassword("test");

    private static SessionFactory sessionFactory;
    private UserDao userDao;

    @BeforeAll
    static void setUpSessionFactory() {
        Configuration configuration = new Configuration();
        configuration.addAnnotatedClass(User.class);
        configuration.setProperty("hibernate.connection.driver_class", "org.postgresql.Driver");
        configuration.setProperty("hibernate.connection.url", postgres.getJdbcUrl());
        configuration.setProperty("hibernate.connection.username", postgres.getUsername());
        configuration.setProperty("hibernate.connection.password", postgres.getPassword());
        configuration.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        configuration.setProperty("hibernate.show_sql", "false");

        sessionFactory = configuration.buildSessionFactory();
    }

    @AfterAll
    static void closeSessionFactory() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @BeforeEach
    void cleanDatabase() {
        userDao = new UserDao(sessionFactory);
        try (Session session = sessionFactory.openSession()) {
            var tx = session.beginTransaction();
            session.createMutationQuery("delete from User").executeUpdate();
            tx.commit();
        }
    }

    @Test
    void saveShouldPersistUser() {
        User user = createUser("Pavel", 22, "pavel@example.com");

        userDao.save(user);

        assertTrue(user.getUserId() > 0);
        User found = userDao.findById(user.getUserId());
        assertNotNull(found);
        assertEquals("Pavel", found.getName());
        assertEquals(22, found.getAge());
        assertEquals("pavel@example.com", found.getEmail());
    }

    @Test
    void findByIdShouldReturnNullWhenUserDoesNotExist() {
        assertNull(userDao.findById(-1L));
    }

    @Test
    void findByIdShouldReturnSavedUser() {
        User user = createUser("Anna", 25, "anna@example.com");
        userDao.save(user);

        User found = userDao.findById(user.getUserId());

        assertNotNull(found);
        assertEquals(user.getUserId(), found.getUserId());
        assertEquals("Anna", found.getName());
    }

    @Test
    void updateShouldChangeExistingUser() {
        User user = createUser("Pavel", 22, "old@example.com");
        userDao.save(user);

        user.setName("Pavel Updated");
        user.setAge(23);
        user.setEmail("new@example.com");
        userDao.update(user);

        User updated = userDao.findById(user.getUserId());
        assertNotNull(updated);
        assertEquals("Pavel Updated", updated.getName());
        assertEquals(23, updated.getAge());
        assertEquals("new@example.com", updated.getEmail());
    }

    @Test
    void deleteShouldRemoveExistingUser() {
        User user = createUser("Delete Me", 30, "delete@example.com");
        userDao.save(user);
        long id = user.getUserId();

        userDao.delete(id);

        assertNull(userDao.findById(id));
    }

    @Test
    void deleteShouldNotFailWhenUserDoesNotExist() {
        assertDoesNotThrow(() -> userDao.delete(-1L));
    }

    private User createUser(String name, int age, String email) {
        User user = new User();
        user.setName(name);
        user.setAge(age);
        user.setEmail(email);
        user.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        return user;
    }
}
