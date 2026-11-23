package com.example.userservice.service;

import com.example.userservice.dao.UserRepository;
import com.example.userservice.dto.UpsertUserRequest;
import com.example.userservice.dto.UserDto;
import com.example.userservice.entity.User;
import com.example.userservice.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository repository;

    @InjectMocks
    private UserServiceImpl service;

    @Test
    void createShouldReturnDto() {
        when(repository.existsByEmail("a@mail.ru")).thenReturn(false);
        when(repository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserDto dto = service.create(new UpsertUserRequest("Ivan", "a@mail.ru", 30));

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.email()).isEqualTo("a@mail.ru");
    }

    @Test
    void createShouldThrowOnDuplicateEmail() {
        when(repository.existsByEmail("a@mail.ru")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new UpsertUserRequest("Ivan", "a@mail.ru", 30)))
                .isInstanceOf(IllegalStateException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void getByIdShouldReturnDto() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User("Ivan", "a@mail.ru", 30)));

        assertThat(service.getById(1L).name()).isEqualTo("Ivan");
    }

    @Test
    void getByIdShouldThrowWhenUnknownId() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateShouldChangeFields() {
        User user = new User("Old", "old@mail.ru", 30);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.existsByEmail("new@mail.ru")).thenReturn(false);

        UserDto dto = service.update(1L, new UpsertUserRequest("New", "new@mail.ru", 30));

        assertThat(dto.name()).isEqualTo("New");
        assertThat(dto.email()).isEqualTo("new@mail.ru");
    }

    @Test
    void updateShouldThrowWhenUnknownId() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, new UpsertUserRequest("N", "n@mail.ru", 30)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteShouldCallRepository() {
        when(repository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void deleteShouldThrowWhenUnknownId() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }
}
