package com.example.userservice.controller;

import com.example.userservice.dto.UpsertUserRequest;
import com.example.userservice.dto.UserDto;
import com.example.userservice.service.UserService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Tag(name = "Users", description = "Управление пользователями")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    // Значение приходит из внешнего конфига через config-server
    @Value("${app.greeting:default-value}")
    private String greeting;

    public UserController(UserService service) {
        this.service = service;
    }

    // Собирает модель «данные + ссылки» для одного пользователя
    private EntityModel<UserDto> toModel(UserDto user) {
        return EntityModel.of(user,
                linkTo(methodOn(UserController.class).getById(user.id())).withSelfRel(),
                linkTo(methodOn(UserController.class).getAll()).withRel("users"));
    }

    @Operation(summary = "Получить список всех пользователей")
    @ApiResponse(responseCode = "200", description = "Список пользователей с HATEOAS-ссылками")
    @GetMapping
    public CollectionModel<EntityModel<UserDto>> getAll() {
        List<EntityModel<UserDto>> users = service.getAll().stream()
                .map(this::toModel)
                .toList();

        return CollectionModel.of(users,
                linkTo(methodOn(UserController.class).getAll()).withSelfRel());
    }

    @Operation(summary = "Получить пользователя по ID")
    @ApiResponse(responseCode = "200", description = "Пользователь найден")
    @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    @GetMapping("/{id}")
    public EntityModel<UserDto> getById(@PathVariable("id") Long id) {
        return toModel(service.getById(id));
    }

    @Operation(summary = "Создать пользователя")
    @ApiResponse(responseCode = "201", description = "Пользователь создан, событие отправлено в Kafka")
    @ApiResponse(responseCode = "400", description = "Ошибка валидации запроса")
    @PostMapping
    public ResponseEntity<EntityModel<UserDto>> create(@Valid @RequestBody UpsertUserRequest request) {
        UserDto created = service.create(request);

        EntityModel<UserDto> model = toModel(created);

        return ResponseEntity
                .created(linkTo(methodOn(UserController.class).getById(created.id())).toUri())
                .body(model);
    }

    @Operation(summary = "Обновить пользователя по ID")
    @ApiResponse(responseCode = "200", description = "Пользователь обновлён")
    @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    @PutMapping("/{id}")
    public EntityModel<UserDto> update(@PathVariable("id") Long id,
                                       @Valid @RequestBody UpsertUserRequest request) {
        return toModel(service.update(id, request));
    }

    @Operation(summary = "Удалить пользователя по ID")
    @ApiResponse(responseCode = "204", description = "Пользователь удалён, событие отправлено в Kafka")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }

    @Operation(summary = "Проверка external configuration (config-server)")
    @ApiResponse(responseCode = "200", description = "Значение app.greeting из внешнего конфига")
    @GetMapping("/greeting")
    public String greeting() {
        return greeting;
    }

    private int unstableCallCount = 0;

    @Operation(summary = "Нестабильный эндпоинт для демонстрации circuit breaker")
    @ApiResponse(responseCode = "200", description = "Ответ от основного метода или fallback")
    @GetMapping("/unstable")
    @CircuitBreaker(name = "unstable", fallbackMethod = "unstableFallback")
    public ResponseEntity<String> unstable() {
        // Каждые 2 из 3 вызовов падают — чтобы быстро собрать статистику сбоев
        unstableCallCount++;
        if (unstableCallCount % 3 != 0) {
            throw new RuntimeException("Simulated failure in unstable endpoint");
        }
        return ResponseEntity.ok("OK from unstable endpoint");
    }

    // Вызывается вместо исключения, когда брейкер открыт или вызов упал
    private ResponseEntity<String> unstableFallback(Throwable cause) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Fallback: сервис недоступен, вызов перехвачен circuit breaker");
    }


}
