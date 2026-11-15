package com.example.userservice.dao;

import com.example.userservice.config.HibernateUtil;
import com.example.userservice.entity.User;
import com.example.userservice.exception.DaoException;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserDaoImplTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("testdb")
                    .withUsername("test")
                    .withPassword("test");

    private final UserDao userDao = new UserDaoImpl();

    @BeforeAll
    static void initHibernate() {
        HibernateUtil.reconfigure(
                POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(),
                POSTGRES.getPassword());
    }

    @AfterEach
    void cleanTable() {
        // Изоляция тестов: чистим таблицу после каждого теста
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            session.createMutationQuery("DELETE FROM User").executeUpdate();
            tx.commit();
        }
    }

    @AfterAll
    static void shutdown() {
        HibernateUtil.shutdown();
    }

    @Test
    @Order(1)
    void createShouldPersistUser() {
        User created = userDao.create(new User("Иван", "ivan@mail.ru", 30));

        assertNotNull(created.getId(), "Hibernate должен сгенерировать ID");
        assertNotNull(created.getCreatedAt(), "createdAt должен заполняться автоматически");

        User loaded = userDao.findById(created.getId()).orElseThrow();
        assertEquals("Иван", loaded.getName());
        assertEquals("ivan@mail.ru", loaded.getEmail());
        assertEquals(30, loaded.getAge());
    }

    @Test
    @Order(2)
    void findByIdShouldReturnEmptyForUnknownId() {
        assertTrue(userDao.findById(9999L).isEmpty());
    }

    @Test
    @Order(3)
    void findAllShouldReturnAllUsers() {
        userDao.create(new User("Аня", "anya@mail.ru", 25));
        userDao.create(new User("Борис", "boris@mail.ru", 40));

        List<User> all = userDao.findAll();
        assertEquals(2, all.size());
        assertEquals("Аня", all.get(0).getName());
    }

    @Test
    @Order(4)
    void updateShouldChangeFields() {
        User user = userDao.create(new User("Сергей", "sergey@mail.ru", 20));
        user.setName("Сергей Новый");
        user.setAge(21);

        User updated = userDao.update(user);

        assertEquals("Сергей Новый", updated.getName());
        assertEquals(21, updated.getAge());
        assertEquals("Сергей Новый",
                userDao.findById(updated.getId()).orElseThrow().getName());
    }

    @Test
    @Order(5)
    void deleteByIdShouldRemoveUserAndReturnTrue() {
        User user = userDao.create(new User("Мария", "maria@mail.ru", 33));

        assertTrue(userDao.deleteById(user.getId()));
        assertTrue(userDao.findById(user.getId()).isEmpty());
    }

    @Test
    @Order(6)
    void deleteByIdShouldReturnFalseForUnknownId() {
        assertFalse(userDao.deleteById(12345L));
    }

    @Test
    void createShouldThrowOnDuplicateEmail() {
        userDao.create(new User("Первый", "dup@mail.ru", 30));

        DaoException ex = assertThrows(DaoException.class,
                () -> userDao.create(new User("Второй", "dup@mail.ru", 40)));
        assertEquals("Пользователь с таким email уже существует", ex.getMessage());
    }
}