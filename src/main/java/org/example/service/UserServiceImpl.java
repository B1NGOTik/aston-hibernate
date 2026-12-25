package org.example.service;

import org.example.dao.UserDao;
import org.example.model.User;

public class UserServiceImpl implements UserService {
    private UserDao userDao;

    public UserServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public User findUserById(Long userId) {
        return userDao.findById(userId);
    }

    @Override
    public void updateUser(User user) {
        userDao.update(user);
    }

    @Override
    public void removeUser(Long userId) {
        userDao.delete(userId);
    }

    @Override
    public User saveUser(User user) {
        userDao.save(user);
        return findUserById(user.getUserId());
    }
}
