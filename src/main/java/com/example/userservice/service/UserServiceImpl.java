package com.example.userservice.service;

import com.example.userservice.dao.UserDao;
import com.example.userservice.entity.User;
import com.example.userservice.exception.DaoException;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class UserServiceImpl implements UserService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$");

    private final UserDao userDao;

    public UserServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public User create(String name, String email, Integer age) {
        validate(name, email, age);
        return userDao.create(new User(name, email, age));
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null || id <= 0) {
            throw new DaoException("ID должен быть положительным числом", null);
        }
        return userDao.findById(id);
    }

    @Override
    public List<User> findAll() {
        return userDao.findAll();
    }

    @Override
    public User update(User user) {
        if (user == null || user.getId() == null) {
            throw new DaoException("Для обновления нужен пользователь с ID", null);
        }
        validate(user.getName(), user.getEmail(), user.getAge());
        return userDao.update(user);
    }

    @Override
    public void delete(Long id) {
        if (id == null || id <= 0) {
            throw new DaoException("ID должен быть положительным числом", null);
        }
        if (userDao.deleteById(id)) {
            return;
        }
        throw new DaoException("Пользователь id=" + id + " не найден", null);
    }

    private void validate(String name, String email, Integer age) {
        if (name == null || name.isBlank()) {
            throw new DaoException("Имя не может быть пустым", null);
        }
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new DaoException("Некорректный email: " + email, null);
        }
        if (age == null || age < 0 || age > 150) {
            throw new DaoException("Возраст должен быть от 0 до 150", null);
        }
    }
}