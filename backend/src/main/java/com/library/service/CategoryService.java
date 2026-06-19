package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.entity.Category;
import java.util.List;

public interface CategoryService extends IService<Category> {
    List<Category> tree();
}
