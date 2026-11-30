package com.example.userservice.service;

import com.example.userservice.dao.UserRepository;
import com.example.userservice.dto.UpsertUserRequest;
import com.example.userservice.dto.UserDto;
import com.example.userservice.entity.User;
import com.example.userservice.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.userservice.event.UserEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository repository;
    private final KafkaTemplate<String, UserEvent> kafkaTemplate;
    private final String userEventsTopic;

    public UserServiceImpl(UserRepository repository,
                           KafkaTemplate<String, UserEvent> kafkaTemplate,
                           @Value("${app.kafka.topics.user-events}") String userEventsTopic) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.userEventsTopic = userEventsTopic;
    }

    @Override
    @Transactional
    public UserDto create(UpsertUserRequest request) {
        if (repository.existsByEmail(request.email())) {
            throw new IllegalStateException("Email уже существует: " + request.email());
        }
        User saved = repository.save(new User(request.name(), request.email(), request.age()));
        publish(UserEvent.Operation.CREATED, saved.getEmail());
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
        User existing = repository.findById(id).orElseThrow();
        repository.deleteById(id);
        publish(UserEvent.Operation.DELETED, existing.getEmail());
    }

    private UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getAge());
    }

    private void publish(UserEvent.Operation operation, String email) {
        kafkaTemplate.send(userEventsTopic, email, new UserEvent(email, operation.name()));
    }
}
