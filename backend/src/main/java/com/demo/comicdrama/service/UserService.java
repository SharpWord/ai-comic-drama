package com.demo.comicdrama.service;

import com.demo.comicdrama.entity.User;

public interface UserService {
    User login(String username, String password);
    User register(String username, String password, String nickname);
    User getById(Long id);
}
