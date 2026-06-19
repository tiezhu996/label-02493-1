package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.PageResult;
import com.library.dto.LoginRequest;
import com.library.dto.LoginResponse;
import com.library.dto.RegisterDTO;
import com.library.entity.User;

public interface UserService extends IService<User> {
    LoginResponse login(LoginRequest request);
    void register(RegisterDTO dto);
    PageResult<User> page(Integer current, Integer size, String keyword);
}
