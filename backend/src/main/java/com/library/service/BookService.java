package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.PageResult;
import com.library.entity.Book;

public interface BookService extends IService<Book> {
    PageResult<Book> page(Integer current, Integer size, String keyword, Long categoryId);
}
