package org.example.service;

import org.example.dto.UserDto;
import org.example.dto.UserRequest;

public interface UserService {
    UserDto findUserById(Long id);
    UserDto createUser(UserRequest request);
    UserDto updateUser(Long id, UserRequest request);
    void removeUser(Long id);
}
