package com.example.userservice.service;

import com.example.userservice.dto.UpsertUserRequest;
import com.example.userservice.dto.UserDto;

import java.util.List;

public interface UserService {
    UserDto create(UpsertUserRequest request);
    UserDto getById(Long id);
    List<UserDto> getAll();
    UserDto update(Long id, UpsertUserRequest request);
    void delete(Long id);
}