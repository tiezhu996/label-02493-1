package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.library.config.LibraryConfig;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.mapper.BookMapper;
import com.library.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.Serializable;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("借阅服务单元测试")
class BorrowServiceImplTest {

    @Mock
    private BookService bookService;

    @Mock
    private BookMapper bookMapper;

    private BorrowServiceImpl borrowService;

    private final Long userId = 1L;
    private final Long bookId = 1L;
    private final Long recordId = 1L;

    private static class TestBorrowService extends BorrowServiceImpl {
        private long currentBorrowCount;
        private BorrowRecord recordToReturn;
        private boolean saveResult = true;
        private boolean updateResult = true;

        TestBorrowService(BookService bookService, BookMapper bookMapper, LibraryConfig libraryConfig) {
            super(bookService, bookMapper, libraryConfig);
        }

        void setCurrentBorrowCount(long count) {
            this.currentBorrowCount = count;
        }

        void setRecordToReturn(BorrowRecord record) {
            this.recordToReturn = record;
        }

        @Override
        public long count(Wrapper<BorrowRecord> wrapper) {
            return currentBorrowCount;
        }

        @Override
        public BorrowRecord getById(Serializable id) {
            return recordToReturn;
        }

        @Override
        public boolean save(BorrowRecord entity) {
            return saveResult;
        }

        @Override
        public boolean updateById(BorrowRecord entity) {
            return updateResult;
        }
    }

    private LibraryConfig createLibraryConfig() {
        LibraryConfig config = new LibraryConfig();
        config.setMaxBorrowCount(5);
        config.setBorrowDays(30);
        config.setRenewDays(15);
        config.setMaxRenewCount(2);
        return config;
    }

    private BorrowRecord createTestBorrowRecord(Long id, Long uid, Long bid, int status, int renewCount) {
        BorrowRecord record = new BorrowRecord();
        record.setId(id);
        record.setUserId(uid);
        record.setBookId(bid);
        record.setStatus(status);
        record.setRenewCount(renewCount);
        record.setBorrowDate(LocalDate.now().minusDays(5));
        record.setDueDate(LocalDate.now().plusDays(25));
        return record;
    }

    @BeforeEach
    void setUp() {
        LibraryConfig libraryConfig = createLibraryConfig();
        borrowService = new TestBorrowService(bookService, bookMapper, libraryConfig);
    }

    @Test
    @DisplayName("正常借书成功")
    void borrowShouldSucceedWhenBookAvailableAndUnderLimit() {
        Book book = new Book();
        book.setId(bookId);
        book.setTitle("测试图书");
        book.setAvailable(3);

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setCurrentBorrowCount(2);

        when(bookService.getById(bookId)).thenReturn(book);
        when(bookMapper.decreaseAvailable(bookId)).thenReturn(1);

        assertDoesNotThrow(() -> testService.borrow(userId, bookId));

        verify(bookService, times(1)).getById(bookId);
        verify(bookMapper, times(1)).decreaseAvailable(bookId);
    }

    @Test
    @DisplayName("借书时图书不存在抛出异常")
    void borrowShouldThrowWhenBookNotFound() {
        when(bookService.getById(bookId)).thenReturn(null);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> borrowService.borrow(userId, bookId));
        assertEquals("图书不存在", exception.getMessage());

        verify(bookMapper, never()).decreaseAvailable(anyLong());
    }

    @Test
    @DisplayName("借书时库存不足抛出异常")
    void borrowShouldThrowWhenStockNotEnough() {
        Book book = new Book();
        book.setId(bookId);
        book.setTitle("测试图书");
        book.setAvailable(0);

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setCurrentBorrowCount(1);

        when(bookService.getById(bookId)).thenReturn(book);
        when(bookMapper.decreaseAvailable(bookId)).thenReturn(0);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.borrow(userId, bookId));
        assertEquals("图书库存不足", exception.getMessage());

        verify(bookMapper, times(1)).decreaseAvailable(bookId);
    }

    @Test
    @DisplayName("超量借阅时抛出异常")
    void borrowShouldThrowWhenExceedMaxBorrowCount() {
        Book book = new Book();
        book.setId(bookId);
        book.setTitle("测试图书");
        book.setAvailable(5);

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setCurrentBorrowCount(5);

        when(bookService.getById(bookId)).thenReturn(book);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.borrow(userId, bookId));
        assertEquals("最多同时借阅5本书", exception.getMessage());

        verify(bookMapper, never()).decreaseAvailable(anyLong());
    }

    @Test
    @DisplayName("正常还书成功")
    void returnBookShouldSucceedWhenRecordExistsAndOwnedByUser() {
        BorrowRecord record = createTestBorrowRecord(recordId, userId, bookId, 0, 0);

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        when(bookMapper.increaseAvailable(bookId)).thenReturn(1);

        assertDoesNotThrow(() -> testService.returnBook(recordId, userId));
        assertEquals(1, record.getStatus());
        assertNotNull(record.getReturnDate());
        verify(bookMapper, times(1)).increaseAvailable(bookId);
    }

    @Test
    @DisplayName("还书时记录不存在抛出异常")
    void returnBookShouldThrowWhenRecordNotFound() {
        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(null);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.returnBook(recordId, userId));
        assertEquals("借阅记录不存在", exception.getMessage());

        verify(bookMapper, never()).increaseAvailable(anyLong());
    }

    @Test
    @DisplayName("还书时权限不足抛出异常")
    void returnBookShouldThrowWhenUserNotOwner() {
        Long otherUserId = 2L;
        BorrowRecord record = createTestBorrowRecord(recordId, otherUserId, bookId, 0, 0);

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.returnBook(recordId, userId));
        assertEquals("无权操作他人的借阅记录", exception.getMessage());

        verify(bookMapper, never()).increaseAvailable(anyLong());
    }

    @Test
    @DisplayName("还书时记录已归还抛出异常")
    void returnBookShouldThrowWhenAlreadyReturned() {
        BorrowRecord record = createTestBorrowRecord(recordId, userId, bookId, 1, 0);
        record.setReturnDate(LocalDate.now().minusDays(1));

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.returnBook(recordId, userId));
        assertEquals("该记录已归还", exception.getMessage());

        verify(bookMapper, never()).increaseAvailable(anyLong());
    }

    @Test
    @DisplayName("正常续借成功")
    void renewShouldSucceedWhenUnderLimit() {
        LocalDate originalDueDate = LocalDate.now().plusDays(10);
        BorrowRecord record = createTestBorrowRecord(recordId, userId, bookId, 0, 0);
        record.setDueDate(originalDueDate);

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        assertDoesNotThrow(() -> testService.renew(recordId, userId));
        assertEquals(1, record.getRenewCount());
        assertEquals(originalDueDate.plusDays(15), record.getDueDate());
    }

    @Test
    @DisplayName("续借次数达到上限抛出异常")
    void renewShouldThrowWhenExceedMaxRenewCount() {
        BorrowRecord record = createTestBorrowRecord(recordId, userId, bookId, 0, 2);
        record.setDueDate(LocalDate.now().plusDays(5));

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.renew(recordId, userId));
        assertEquals("最多续借2次", exception.getMessage());
        assertEquals(2, record.getRenewCount());
    }

    @Test
    @DisplayName("续借时记录不存在抛出异常")
    void renewShouldThrowWhenRecordNotFound() {
        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(null);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.renew(recordId, userId));
        assertEquals("借阅记录不存在", exception.getMessage());
    }

    @Test
    @DisplayName("续借时权限不足抛出异常")
    void renewShouldThrowWhenUserNotOwner() {
        Long otherUserId = 2L;
        BorrowRecord record = createTestBorrowRecord(recordId, otherUserId, bookId, 0, 0);
        record.setDueDate(LocalDate.now().plusDays(10));

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.renew(recordId, userId));
        assertEquals("无权操作他人的借阅记录", exception.getMessage());
    }

    @Test
    @DisplayName("续借时记录已归还抛出异常")
    void renewShouldThrowWhenAlreadyReturned() {
        BorrowRecord record = createTestBorrowRecord(recordId, userId, bookId, 1, 0);
        record.setReturnDate(LocalDate.now().minusDays(1));

        TestBorrowService testService = (TestBorrowService) borrowService;
        testService.setRecordToReturn(record);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> testService.renew(recordId, userId));
        assertEquals("该记录已归还，无法续借", exception.getMessage());
    }
}
