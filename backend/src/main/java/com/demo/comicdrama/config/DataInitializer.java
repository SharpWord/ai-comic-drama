package com.demo.comicdrama.config;

import com.demo.comicdrama.entity.User;
import com.demo.comicdrama.mapper.UserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userMapper.selectCount(null) == 0) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("123456"));
            admin.setNickname("管理员");
            userMapper.insert(admin);

            User tester = new User();
            tester.setUsername("testuser");
            tester.setPassword(passwordEncoder.encode("123456"));
            tester.setNickname("测试用户");
            userMapper.insert(tester);

            System.out.println(">>> 默认账号已创建: admin/123456  testuser/123456");
        }
    }
}
