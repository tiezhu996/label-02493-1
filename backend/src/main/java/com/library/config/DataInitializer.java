package com.library.config;

import com.library.entity.User;
import com.library.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // 只在首次启动时初始化密码（检查密码是否为占位符）
        User admin = userMapper.selectById(1L);
        if (admin != null && admin.getPassword().equals("INIT_PLACEHOLDER")) {
            admin.setPassword(passwordEncoder.encode("admin123"));
            userMapper.updateById(admin);
            log.info("Admin password initialized");
        }
        
        User user = userMapper.selectById(2L);
        if (user != null && user.getPassword().equals("INIT_PLACEHOLDER")) {
            user.setPassword(passwordEncoder.encode("user123"));
            userMapper.updateById(user);
            log.info("Test user password initialized");
        }
    }
}
