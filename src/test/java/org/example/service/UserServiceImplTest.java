package org.example.service;

import org.example.dao.UserDao;
import org.example.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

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
    void findUserByIdShouldReturnUserFromDao() {
        User user = mock(User.class);
        when(userDao.findById(1L)).thenReturn(user);

        User result = userService.findUserById(1L);

        assertSame(user, result);
        verify(userDao).findById(1L);
        verifyNoMoreInteractions(userDao);
    }

    @Test
    void findUserByIdShouldReturnNullWhenDaoReturnsNull() {
        when(userDao.findById(99L)).thenReturn(null);

        User result = userService.findUserById(99L);

        assertNull(result);
        verify(userDao).findById(99L);
    }

    @Test
    void updateUserShouldDelegateToDao() {
        User user = mock(User.class);

        userService.updateUser(user);

        verify(userDao).update(user);
        verifyNoMoreInteractions(userDao);
    }

    @Test
    void removeUserShouldDelegateToDao() {
        userService.removeUser(5L);

        verify(userDao).delete(5L);
        verifyNoMoreInteractions(userDao);
    }

    @Test
    void saveUserShouldSaveThenLoadAndReturnUser() {
        User user = createUserWithId(7L);
        when(userDao.findById(7L)).thenReturn(user);

        User result = userService.saveUser(user);

        assertSame(user, result);
        InOrder inOrder = inOrder(userDao);
        inOrder.verify(userDao).save(user);
        inOrder.verify(userDao).findById(7L);
        verifyNoMoreInteractions(userDao);
    }

    private User createUserWithId(long id) {
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(id);
        return user;
    }
}
