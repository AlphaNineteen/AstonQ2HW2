package com.example.userservice.service;
import com.example.userservice.dao.UserDao;
import com.example.userservice.entity.User;
import com.example.userservice.exception.DaoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserDao userDao;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userDao);
    }



    @Test
    void createShouldPassValidUserToDao() {
        User expected = new User("Иван", "ivan@mail.ru", 30);
        when(userDao.create(any(User.class))).thenReturn(expected);

        User actual = userService.create("Иван", "ivan@mail.ru", 30);

        assertSame(expected, actual);
        verify(userDao).create(any(User.class));
        verifyNoMoreInteractions(userDao);
    }

    @Test
    void createShouldRejectInvalidEmail() {
        DaoException ex = assertThrows(DaoException.class,
                () -> userService.create("Иван", "не-почта", 30));

        assertEquals("Некорректный email: не-почта", ex.getMessage());
        verify(userDao, never()).create(any(User.class));
    }

    @Test
    void createShouldRejectNegativeAge() {
        assertThrows(DaoException.class,
                () -> userService.create("Иван", "ivan@mail.ru", -5));
        verify(userDao, never()).create(any(User.class));
    }

    @Test
    void createShouldAcceptZeroAge() {
        when(userDao.create(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User user = userService.create("Младенец", "baby@mail.ru", 0);

        assertEquals(0, user.getAge());
    }



    @Test
    void findByIdShouldDelegateToDao() {
        User user = new User("Аня", "anya@mail.ru", 25);
        when(userDao.findById(1L)).thenReturn(Optional.of(user));

        Optional<User> result = userService.findById(1L);

        assertTrue(result.isPresent());
        assertSame(user, result.get());
    }

    @Test
    void findByIdShouldRejectNullId() {
        assertThrows(DaoException.class, () -> userService.findById(null));
        verifyNoInteractions(userDao);
    }



    @Test
    void deleteShouldSucceedWhenDaoReturnsTrue() {
        when(userDao.deleteById(1L)).thenReturn(true);

        assertDoesNotThrow(() -> userService.delete(1L));
        verify(userDao).deleteById(1L);
    }

    @Test
    void deleteShouldThrowWhenUserNotFound() {
        when(userDao.deleteById(42L)).thenReturn(false);

        DaoException ex = assertThrows(DaoException.class, () -> userService.delete(42L));
        assertEquals("Пользователь id=42 не найден", ex.getMessage());
    }



    @Test
    void updateShouldValidateAndDelegate() {
        User user = new User("Сергей", "sergey@mail.ru", 21);
        user.setId(1L);
        when(userDao.update(user)).thenReturn(user);

        User result = userService.update(user);

        assertSame(user, result);
        verify(userDao).update(user);
    }



    @Test
    void findAllShouldReturnDaoList() {
        List<User> users = List.of(
                new User("А", "a@mail.ru", 1),
                new User("Б", "b@mail.ru", 2));
        when(userDao.findAll()).thenReturn(users);

        assertEquals(users, userService.findAll());
    }
}
