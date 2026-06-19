package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.PageResult;
import com.library.config.LibraryConfig;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("借阅服务单元测试")
class BorrowServiceImplTest {

    @Mock
    private BookService bookService;

    @Mock
    private BookMapper bookMapper;

    @Mock
    private BorrowRecordMapper borrowRecordMapper;

    @Spy
    @InjectMocks
    private BorrowServiceImpl borrowService;

    private LibraryConfig libraryConfig;

    private final Long userId = 1L;
    private final Long bookId = 100L;
    private final Long recordId = 1000L;

    @BeforeEach
    void setUp() {
        libraryConfig = new LibraryConfig();
        libraryConfig.setMaxBorrowCount(5);
        libraryConfig.setBorrowDays(30);
        libraryConfig.setRenewDays(15);
        libraryConfig.setMaxRenewCount(2);
        ReflectionTestUtils.setField(borrowService, "bookService", bookService);
        ReflectionTestUtils.setField(borrowService, "bookMapper", bookMapper);
        ReflectionTestUtils.setField(borrowService, "libraryConfig", libraryConfig);
        ReflectionTestUtils.setField(borrowService, "baseMapper", borrowRecordMapper);
    }

    private Book createBook(Long id, int available) {
        Book book = new Book();
        book.setId(id);
        book.setTitle("测试图书");
        book.setAvailable(available);
        book.setStock(10);
        return book;
    }

    private BorrowRecord createBorrowRecord(Long id, Long userId, Long bookId, int status, int renewCount) {
        BorrowRecord record = new BorrowRecord();
        record.setId(id);
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(30));
        record.setStatus(status);
        record.setRenewCount(renewCount);
        return record;
    }

    private LambdaQueryChainWrapper<BorrowRecord> mockLambdaQueryChainWrapper(long count) {
        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<BorrowRecord> wrapper = mock(LambdaQueryChainWrapper.class);
        when(wrapper.eq(any(), any())).thenReturn(wrapper);
        when(wrapper.count()).thenReturn(count);
        return wrapper;
    }

    @Nested
    @DisplayName("借书功能测试")
    class BorrowTest {

        @Test
        @DisplayName("正常借书成功")
        void borrowSuccess() {
            Book book = createBook(bookId, 5);
            when(bookService.getById(bookId)).thenReturn(book);

            LambdaQueryChainWrapper<BorrowRecord> chainWrapper = mockLambdaQueryChainWrapper(0L);
            doReturn(chainWrapper).when(borrowService).lambdaQuery();

            when(bookMapper.decreaseAvailable(bookId)).thenReturn(1);
            doReturn(true).when(borrowService).save(any(BorrowRecord.class));

            assertDoesNotThrow(() -> borrowService.borrow(userId, bookId));

            verify(bookService).getById(bookId);
            verify(bookMapper).decreaseAvailable(bookId);
            verify(borrowService).save(any(BorrowRecord.class));
        }

        @Test
        @DisplayName("图书不存在时借书抛出异常")
        void borrowBookNotFound() {
            when(bookService.getById(bookId)).thenReturn(null);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.borrow(userId, bookId));
            assertEquals("图书不存在", exception.getMessage());

            verify(bookMapper, never()).decreaseAvailable(anyLong());
            verify(borrowService, never()).save(any(BorrowRecord.class));
        }

        @Test
        @DisplayName("超量借阅时抛出异常")
        void borrowExceedMaxCount() {
            Book book = createBook(bookId, 5);
            when(bookService.getById(bookId)).thenReturn(book);

            LambdaQueryChainWrapper<BorrowRecord> chainWrapper = mockLambdaQueryChainWrapper(5L);
            doReturn(chainWrapper).when(borrowService).lambdaQuery();

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.borrow(userId, bookId));
            assertTrue(exception.getMessage().contains("最多同时借阅"));

            verify(bookMapper, never()).decreaseAvailable(anyLong());
            verify(borrowService, never()).save(any(BorrowRecord.class));
        }

        @Test
        @DisplayName("库存不足时借书抛出异常")
        void borrowNoStock() {
            Book book = createBook(bookId, 0);
            when(bookService.getById(bookId)).thenReturn(book);

            LambdaQueryChainWrapper<BorrowRecord> chainWrapper = mockLambdaQueryChainWrapper(0L);
            doReturn(chainWrapper).when(borrowService).lambdaQuery();

            when(bookMapper.decreaseAvailable(bookId)).thenReturn(0);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.borrow(userId, bookId));
            assertEquals("图书库存不足", exception.getMessage());

            verify(borrowService, never()).save(any(BorrowRecord.class));
        }
    }

    @Nested
    @DisplayName("还书功能测试")
    class ReturnBookTest {

        @Test
        @DisplayName("正常还书成功")
        void returnBookSuccess() {
            BorrowRecord record = createBorrowRecord(recordId, userId, bookId, 0, 0);
            doReturn(record).when(borrowService).getById(recordId);
            doReturn(true).when(borrowService).updateById(any(BorrowRecord.class));
            when(bookMapper.increaseAvailable(bookId)).thenReturn(1);

            assertDoesNotThrow(() -> borrowService.returnBook(recordId, userId));

            assertEquals(1, record.getStatus());
            assertNotNull(record.getReturnDate());
            verify(borrowService).updateById(record);
            verify(bookMapper).increaseAvailable(bookId);
        }

        @Test
        @DisplayName("借阅记录不存在时还书抛出异常")
        void returnBookRecordNotFound() {
            doReturn(null).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.returnBook(recordId, userId));
            assertEquals("借阅记录不存在", exception.getMessage());

            verify(borrowService, never()).updateById(any());
            verify(bookMapper, never()).increaseAvailable(anyLong());
        }

        @Test
        @DisplayName("无权操作他人借阅记录时还书抛出异常")
        void returnBookNoPermission() {
            Long otherUserId = 2L;
            BorrowRecord record = createBorrowRecord(recordId, otherUserId, bookId, 0, 0);
            doReturn(record).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.returnBook(recordId, userId));
            assertEquals("无权操作他人的借阅记录", exception.getMessage());

            verify(borrowService, never()).updateById(any());
            verify(bookMapper, never()).increaseAvailable(anyLong());
        }

        @Test
        @DisplayName("已归还的记录再次还书抛出异常")
        void returnBookAlreadyReturned() {
            BorrowRecord record = createBorrowRecord(recordId, userId, bookId, 1, 0);
            doReturn(record).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.returnBook(recordId, userId));
            assertEquals("该记录已归还", exception.getMessage());

            verify(borrowService, never()).updateById(any());
            verify(bookMapper, never()).increaseAvailable(anyLong());
        }
    }

    @Nested
    @DisplayName("续借功能测试")
    class RenewTest {

        @Test
        @DisplayName("正常续借成功")
        void renewSuccess() {
            BorrowRecord record = createBorrowRecord(recordId, userId, bookId, 0, 0);
            LocalDate originalDueDate = record.getDueDate();
            doReturn(record).when(borrowService).getById(recordId);
            doReturn(true).when(borrowService).updateById(any(BorrowRecord.class));

            assertDoesNotThrow(() -> borrowService.renew(recordId, userId));

            assertEquals(originalDueDate.plusDays(libraryConfig.getRenewDays()), record.getDueDate());
            assertEquals(1, record.getRenewCount());
            verify(borrowService).updateById(record);
        }

        @Test
        @DisplayName("续借次数达到上限时抛出异常")
        void renewExceedMaxCount() {
            BorrowRecord record = createBorrowRecord(recordId, userId, bookId, 0, libraryConfig.getMaxRenewCount());
            doReturn(record).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.renew(recordId, userId));
            assertTrue(exception.getMessage().contains("最多续借"));

            verify(borrowService, never()).updateById(any());
        }

        @Test
        @DisplayName("借阅记录不存在时续借抛出异常")
        void renewRecordNotFound() {
            doReturn(null).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.renew(recordId, userId));
            assertEquals("借阅记录不存在", exception.getMessage());

            verify(borrowService, never()).updateById(any());
        }

        @Test
        @DisplayName("无权操作他人借阅记录时续借抛出异常")
        void renewNoPermission() {
            Long otherUserId = 2L;
            BorrowRecord record = createBorrowRecord(recordId, otherUserId, bookId, 0, 0);
            doReturn(record).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.renew(recordId, userId));
            assertEquals("无权操作他人的借阅记录", exception.getMessage());

            verify(borrowService, never()).updateById(any());
        }

        @Test
        @DisplayName("已归还的记录续借抛出异常")
        void renewAlreadyReturned() {
            BorrowRecord record = createBorrowRecord(recordId, userId, bookId, 1, 0);
            doReturn(record).when(borrowService).getById(recordId);

            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.renew(recordId, userId));
            assertEquals("该记录已归还，无法续借", exception.getMessage());

            verify(borrowService, never()).updateById(any());
        }

        @Test
        @DisplayName("多次续借后达到上限抛出异常")
        void renewMultipleTimesThenExceed() {
            BorrowRecord record = createBorrowRecord(recordId, userId, bookId, 0, 1);
            LocalDate originalDueDate = record.getDueDate();
            doReturn(record).when(borrowService).getById(recordId);
            doReturn(true).when(borrowService).updateById(any(BorrowRecord.class));

            assertDoesNotThrow(() -> borrowService.renew(recordId, userId));
            assertEquals(2, record.getRenewCount());
            assertEquals(originalDueDate.plusDays(libraryConfig.getRenewDays()), record.getDueDate());

            doReturn(record).when(borrowService).getById(recordId);
            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> borrowService.renew(recordId, userId));
            assertTrue(exception.getMessage().contains("最多续借"));
        }
    }

    @Nested
    @DisplayName("分页查询测试")
    class PageTest {

        @Test
        @DisplayName("管理员查看所有借阅记录")
        void pageQueryAllRecords() {
            BorrowRecord record1 = createBorrowRecord(1L, 1L, 100L, 0, 0);
            BorrowRecord record2 = createBorrowRecord(2L, 2L, 101L, 1, 1);
            Page<BorrowRecord> pageResult = new Page<>(1, 10);
            pageResult.setRecords(Arrays.asList(record1, record2));
            pageResult.setTotal(2);

            doReturn(pageResult).when(borrowService).page(any(Page.class), any(LambdaQueryWrapper.class));

            PageResult<BorrowRecord> result = borrowService.page(1, 10, null, null);

            assertEquals(2, result.getTotal());
            assertEquals(2, result.getRecords().size());
        }

        @Test
        @DisplayName("普通用户查看自己的借阅记录")
        void pageQueryUserRecords() {
            BorrowRecord record = createBorrowRecord(1L, userId, bookId, 0, 0);
            Page<BorrowRecord> pageResult = new Page<>(1, 10);
            pageResult.setRecords(Collections.singletonList(record));
            pageResult.setTotal(1);

            doReturn(pageResult).when(borrowService).page(any(Page.class), any(LambdaQueryWrapper.class));

            PageResult<BorrowRecord> result = borrowService.page(1, 10, userId, null);

            assertEquals(1, result.getTotal());
            assertEquals(1, result.getRecords().size());
            assertEquals(userId, result.getRecords().get(0).getUserId());
        }

        @Test
        @DisplayName("按状态筛选借阅记录")
        void pageQueryByStatus() {
            BorrowRecord record = createBorrowRecord(1L, userId, bookId, 0, 0);
            Page<BorrowRecord> pageResult = new Page<>(1, 10);
            pageResult.setRecords(Collections.singletonList(record));
            pageResult.setTotal(1);

            doReturn(pageResult).when(borrowService).page(any(Page.class), any(LambdaQueryWrapper.class));

            PageResult<BorrowRecord> result = borrowService.page(1, 10, userId, 0);

            assertEquals(1, result.getTotal());
            assertEquals(0, result.getRecords().get(0).getStatus());
        }
    }
}
