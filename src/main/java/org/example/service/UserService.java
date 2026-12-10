package org.example.service;

import org.example.model.User;

public interface UserService {
    public User findUserById(Long id);
    public void updateUser(User user);
    public void removeUser(Long id);
    public User saveUser(User user);
}
