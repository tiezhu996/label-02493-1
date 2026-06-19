package com.library.service.impl;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.library.config.LibraryConfig;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("BorrowServiceImpl 单元测试")
class BorrowServiceImplTest {

    private BookService bookService;
    private BookMapper bookMapper;
    private BorrowRecordMapper borrowRecordMapper;
    private LibraryConfig libraryConfig;
    private TestableBorrowServiceImpl borrowService;

    private Book sampleBook;

    @BeforeEach
    void setUp() {
        bookService = mock(BookService.class);
        bookMapper = mock(BookMapper.class);
        borrowRecordMapper = mock(BorrowRecordMapper.class);

        libraryConfig = new LibraryConfig();
        libraryConfig.setMaxBorrowCount(5);
        libraryConfig.setBorrowDays(30);
        libraryConfig.setRenewDays(15);
        libraryConfig.setMaxRenewCount(2);

        borrowService = new TestableBorrowServiceImpl(bookService, bookMapper, libraryConfig, borrowRecordMapper);

        sampleBook = new Book();
        sampleBook.setId(100L);
        sampleBook.setTitle("测试图书");
        sampleBook.setStock(5);
        sampleBook.setAvailable(3);
    }

    @Test
    @DisplayName("正常借书：扣减库存并保存借阅记录")
    void borrowSuccess() {
        Long userId = 1L;
        Long bookId = 100L;
        when(bookService.getById(bookId)).thenReturn(sampleBook);
        borrowService.activeBorrowCount = 0L;
        when(bookMapper.decreaseAvailable(bookId)).thenReturn(1);

        assertDoesNotThrow(() -> borrowService.borrow(userId, bookId));

        verify(bookMapper, times(1)).decreaseAvailable(bookId);
        assertEquals(1, borrowService.savedRecords.size());
        BorrowRecord saved = borrowService.savedRecords.get(0);
        assertEquals(userId, saved.getUserId());
        assertEquals(bookId, saved.getBookId());
        assertEquals(0, saved.getStatus());
        assertEquals(0, saved.getRenewCount());
        assertEquals(LocalDate.now().plusDays(30), saved.getDueDate());
    }

    @Test
    @DisplayName("借书失败：图书不存在")
    void borrowFailWhenBookNotFound() {
        when(bookService.getById(999L)).thenReturn(null);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> borrowService.borrow(1L, 999L));
        assertEquals("图书不存在", ex.getMessage());
        verify(bookMapper, never()).decreaseAvailable(anyLong());
    }

    @Test
    @DisplayName("借书失败：库存不足，原子扣减返回 0")
    void borrowFailWhenStockInsufficient() {
        Long userId = 1L;
        Long bookId = 100L;
        when(bookService.getById(bookId)).thenReturn(sampleBook);
        borrowService.activeBorrowCount = 0L;
        when(bookMapper.decreaseAvailable(bookId)).thenReturn(0);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> borrowService.borrow(userId, bookId));
        assertEquals("图书库存不足", ex.getMessage());
        assertTrue(borrowService.savedRecords.isEmpty());
    }

    @Test
    @DisplayName("借书失败：超量借阅，达到最大借阅数量")
    void borrowFailWhenExceedMaxBorrowCount() {
        Long userId = 1L;
        Long bookId = 100L;
        when(bookService.getById(bookId)).thenReturn(sampleBook);
        borrowService.activeBorrowCount = 5L;

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> borrowService.borrow(userId, bookId));
        assertTrue(ex.getMessage().contains("最多同时借阅"));
        verify(bookMapper, never()).decreaseAvailable(anyLong());
        assertTrue(borrowService.savedRecords.isEmpty());
    }

    @Test
    @DisplayName("正常还书：更新状态并恢复库存")
    void returnBookSuccess() {
        Long recordId = 10L;
        Long userId = 1L;
        BorrowRecord record = buildActiveRecord(recordId, userId);
        borrowService.recordStore.put(recordId, record);
        when(bookMapper.increaseAvailable(record.getBookId())).thenReturn(1);

        assertDoesNotThrow(() -> borrowService.returnBook(recordId, userId));

        assertEquals(1, record.getStatus());
        assertEquals(LocalDate.now(), record.getReturnDate());
        verify(bookMapper, times(1)).increaseAvailable(record.getBookId());
        assertTrue(borrowService.updatedRecords.contains(record));
    }

    @Test
    @DisplayName("还书失败：权限校验，非本人无法操作")
    void returnBookFailWhenNotOwner() {
        Long recordId = 10L;
        BorrowRecord record = buildActiveRecord(recordId, 1L);
        borrowService.recordStore.put(recordId, record);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> borrowService.returnBook(recordId, 2L));
        assertEquals("无权操作他人的借阅记录", ex.getMessage());
        verify(bookMapper, never()).increaseAvailable(anyLong());
        assertTrue(borrowService.updatedRecords.isEmpty());
    }

    @Test
    @DisplayName("续借失败：达到最大续借次数上限")
    void renewFailWhenExceedMaxRenewCount() {
        Long recordId = 10L;
        Long userId = 1L;
        BorrowRecord record = buildActiveRecord(recordId, userId);
        record.setRenewCount(2);
        borrowService.recordStore.put(recordId, record);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> borrowService.renew(recordId, userId));
        assertTrue(ex.getMessage().contains("最多续借"));
        assertTrue(borrowService.updatedRecords.isEmpty());
    }

    @Test
    @DisplayName("续借成功：到期日延长且续借次数+1")
    void renewSuccess() {
        Long recordId = 10L;
        Long userId = 1L;
        BorrowRecord record = buildActiveRecord(recordId, userId);
        record.setRenewCount(0);
        LocalDate originalDueDate = record.getDueDate();
        borrowService.recordStore.put(recordId, record);

        assertDoesNotThrow(() -> borrowService.renew(recordId, userId));

        assertEquals(originalDueDate.plusDays(15), record.getDueDate());
        assertEquals(1, record.getRenewCount());
        assertTrue(borrowService.updatedRecords.contains(record));
    }

    @Test
    @DisplayName("续借失败：权限校验，非本人无法续借")
    void renewFailWhenNotOwner() {
        Long recordId = 10L;
        BorrowRecord record = buildActiveRecord(recordId, 1L);
        borrowService.recordStore.put(recordId, record);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> borrowService.renew(recordId, 99L));
        assertEquals("无权操作他人的借阅记录", ex.getMessage());
        assertTrue(borrowService.updatedRecords.isEmpty());
    }

    private BorrowRecord buildActiveRecord(Long recordId, Long userId) {
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setBookId(100L);
        record.setBorrowDate(LocalDate.now().minusDays(5));
        record.setDueDate(LocalDate.now().plusDays(25));
        record.setStatus(0);
        record.setRenewCount(0);
        return record;
    }

    /**
     * 测试用子类：重写继承自 ServiceImpl 的方法，避免触发真实数据库访问。
     */
    static class TestableBorrowServiceImpl extends BorrowServiceImpl {
        long activeBorrowCount = 0L;
        final Map<Long, BorrowRecord> recordStore = new HashMap<>();
        final java.util.List<BorrowRecord> savedRecords = new java.util.ArrayList<>();
        final java.util.List<BorrowRecord> updatedRecords = new java.util.ArrayList<>();
        private final AtomicLong idGen = new AtomicLong(1000L);

        TestableBorrowServiceImpl(BookService bookService, BookMapper bookMapper,
                                  LibraryConfig libraryConfig, BorrowRecordMapper borrowRecordMapper) {
            super(bookService, bookMapper, libraryConfig);
            this.baseMapper = borrowRecordMapper;
        }

        @Override
        public LambdaQueryChainWrapper<BorrowRecord> lambdaQuery() {
            LambdaQueryChainWrapper<BorrowRecord> wrapper = mock(LambdaQueryChainWrapper.class);
            when(wrapper.eq(any(), any())).thenReturn(wrapper);
            when(wrapper.count()).thenReturn(activeBorrowCount);
            return wrapper;
        }

        @Override
        public boolean save(BorrowRecord entity) {
            if (entity.getId() == null) {
                entity.setId(idGen.incrementAndGet());
            }
            savedRecords.add(entity);
            recordStore.put(entity.getId(), entity);
            return true;
        }

        @Override
        public BorrowRecord getById(Serializable id) {
            return recordStore.get(((Number) id).longValue());
        }

        @Override
        public boolean updateById(BorrowRecord entity) {
            updatedRecords.add(entity);
            recordStore.put(entity.getId(), entity);
            return true;
        }
    }
}
