package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.PageResult;
import com.library.entity.BorrowRecord;

public interface BorrowService extends IService<BorrowRecord> {
    void borrow(Long userId, Long bookId);
    void returnBook(Long recordId, Long currentUserId);
    void renew(Long recordId, Long currentUserId);
    PageResult<BorrowRecord> page(Integer current, Integer size, Long userId, Integer status);
}
