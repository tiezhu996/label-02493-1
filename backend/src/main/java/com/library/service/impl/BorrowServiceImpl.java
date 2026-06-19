package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.PageResult;
import com.library.config.LibraryConfig;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.service.BookService;
import com.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class BorrowServiceImpl extends ServiceImpl<BorrowRecordMapper, BorrowRecord> implements BorrowService {

    private final BookService bookService;
    private final BookMapper bookMapper;
    private final LibraryConfig libraryConfig;

    @Override
    @Transactional
    public void borrow(Long userId, Long bookId) {
        Book book = bookService.getById(bookId);
        if (book == null) {
            throw new RuntimeException("图书不存在");
        }
        
        long count = lambdaQuery().eq(BorrowRecord::getUserId, userId).eq(BorrowRecord::getStatus, 0).count();
        if (count >= libraryConfig.getMaxBorrowCount()) {
            throw new RuntimeException("最多同时借阅" + libraryConfig.getMaxBorrowCount() + "本书");
        }
        
        // 原子操作减少库存
        int updated = bookMapper.decreaseAvailable(bookId);
        if (updated == 0) {
            throw new RuntimeException("图书库存不足");
        }
        
        BorrowRecord record = new BorrowRecord();
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(libraryConfig.getBorrowDays()));
        record.setStatus(0);
        record.setRenewCount(0);
        save(record);
    }

    @Override
    @Transactional
    public void returnBook(Long recordId, Long currentUserId) {
        BorrowRecord record = getById(recordId);
        if (record == null) {
            throw new RuntimeException("借阅记录不存在");
        }
        if (!record.getUserId().equals(currentUserId)) {
            throw new RuntimeException("无权操作他人的借阅记录");
        }
        if (record.getStatus() != 0) {
            throw new RuntimeException("该记录已归还");
        }
        
        record.setReturnDate(LocalDate.now());
        record.setStatus(1);
        updateById(record);
        
        // 原子操作增加库存
        bookMapper.increaseAvailable(record.getBookId());
    }

    @Override
    @Transactional
    public void renew(Long recordId, Long currentUserId) {
        BorrowRecord record = getById(recordId);
        if (record == null) {
            throw new RuntimeException("借阅记录不存在");
        }
        if (!record.getUserId().equals(currentUserId)) {
            throw new RuntimeException("无权操作他人的借阅记录");
        }
        if (record.getStatus() != 0) {
            throw new RuntimeException("该记录已归还，无法续借");
        }
        if (record.getRenewCount() >= libraryConfig.getMaxRenewCount()) {
            throw new RuntimeException("最多续借" + libraryConfig.getMaxRenewCount() + "次");
        }
        
        record.setDueDate(record.getDueDate().plusDays(libraryConfig.getRenewDays()));
        record.setRenewCount(record.getRenewCount() + 1);
        updateById(record);
    }

    @Override
    public PageResult<BorrowRecord> page(Integer current, Integer size, Long userId, Integer status) {
        Page<BorrowRecord> page = new Page<>(current, size);
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(BorrowRecord::getUserId, userId);
        }
        if (status != null) {
            wrapper.eq(BorrowRecord::getStatus, status);
        }
        wrapper.orderByDesc(BorrowRecord::getCreateTime);
        Page<BorrowRecord> result = page(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }
}
