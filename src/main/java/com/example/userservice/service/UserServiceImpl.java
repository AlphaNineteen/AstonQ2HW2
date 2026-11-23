package com.example.userservice.service;

import com.example.userservice.dao.UserRepository;
import com.example.userservice.dto.UpsertUserRequest;
import com.example.userservice.dto.UserDto;
import com.example.userservice.entity.User;
import com.example.userservice.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository repository;

    public UserServiceImpl(UserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public UserDto create(UpsertUserRequest request) {
        if (repository.existsByEmail(request.email())) {
            throw new IllegalStateException("Email уже существует: " + request.email());
        }
        User saved = repository.save(new User(request.name(), request.email(), request.age()));
        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getById(Long id) {
        return repository.findById(id).map(this::toDto)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: id=" + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> getAll() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public UserDto update(Long id, UpsertUserRequest request) {
        User user = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: id=" + id));
        if (!user.getEmail().equals(request.email()) && repository.existsByEmail(request.email())) {
            throw new IllegalStateException("Email уже существует: " + request.email());
        }
        user.setName(request.name());
        user.setEmail(request.email());
        return toDto(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Пользователь не найден: id=" + id);
        }
        repository.deleteById(id);
    }

    private UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getAge());
    }
}
