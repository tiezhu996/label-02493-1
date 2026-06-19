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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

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
    private LibraryConfig libraryConfig;

    @InjectMocks
    private BorrowServiceImpl borrowService;

    private Long userId;
    private Long bookId;
    private Long recordId;
    private Book testBook;

    @BeforeEach
    void setUp() {
        userId = 1L;
        bookId = 100L;
        recordId = 1000L;

        testBook = new Book();
        testBook.setId(bookId);
        testBook.setTitle("测试图书");
        testBook.setAvailable(5);
        testBook.setStock(10);
    }

    @Test
    @DisplayName("正常借书 - 成功")
    void borrow_shouldSucceed_whenBookAvailableAndUnderLimit() {
        when(bookService.getById(bookId)).thenReturn(testBook);

        BorrowServiceImpl spyService = spy(borrowService);
        LambdaQueryChainWrapper<BorrowRecord> chainWrapper = mock(LambdaQueryChainWrapper.class);
        doReturn(chainWrapper).when(spyService).lambdaQuery();
        when(chainWrapper.eq(any(), any())).thenReturn(chainWrapper);
        when(chainWrapper.eq(any(), any())).thenReturn(chainWrapper);
        when(chainWrapper.count()).thenReturn(0L);

        doReturn(true).when(spyService).save(any(BorrowRecord.class));
        when(bookMapper.decreaseAvailable(bookId)).thenReturn(1);

        assertDoesNotThrow(() -> spyService.borrow(userId, bookId));

        verify(bookMapper, times(1)).decreaseAvailable(bookId);
        verify(spyService, times(1)).save(any(BorrowRecord.class));
    }

    @Test
    @DisplayName("借书失败 - 图书不存在")
    void borrow_shouldThrowException_whenBookNotFound() {
        when(bookService.getById(bookId)).thenReturn(null);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> borrowService.borrow(userId, bookId));
        assertEquals("图书不存在", exception.getMessage());
    }

    @Test
    @DisplayName("借书失败 - 库存不足")
    void borrow_shouldThrowException_whenStockNotEnough() {
        when(bookService.getById(bookId)).thenReturn(testBook);

        BorrowServiceImpl spyService = spy(borrowService);
        LambdaQueryChainWrapper<BorrowRecord> chainWrapper = mock(LambdaQueryChainWrapper.class);
        doReturn(chainWrapper).when(spyService).lambdaQuery();
        when(chainWrapper.eq(any(), any())).thenReturn(chainWrapper);
        when(chainWrapper.eq(any(), any())).thenReturn(chainWrapper);
        when(chainWrapper.count()).thenReturn(0L);

        when(bookMapper.decreaseAvailable(bookId)).thenReturn(0);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.borrow(userId, bookId));
        assertEquals("图书库存不足", exception.getMessage());

        verify(bookMapper, times(1)).decreaseAvailable(bookId);
        verify(spyService, never()).save(any(BorrowRecord.class));
    }

    @Test
    @DisplayName("借书失败 - 超量借阅")
    void borrow_shouldThrowException_whenExceedMaxBorrowCount() {
        when(bookService.getById(bookId)).thenReturn(testBook);

        BorrowServiceImpl spyService = spy(borrowService);
        LambdaQueryChainWrapper<BorrowRecord> chainWrapper = mock(LambdaQueryChainWrapper.class);
        doReturn(chainWrapper).when(spyService).lambdaQuery();
        when(chainWrapper.eq(any(), any())).thenReturn(chainWrapper);
        when(chainWrapper.eq(any(), any())).thenReturn(chainWrapper);
        when(chainWrapper.count()).thenReturn(5L);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.borrow(userId, bookId));
        assertEquals("最多同时借阅5本书", exception.getMessage());

        verify(bookMapper, never()).decreaseAvailable(anyLong());
        verify(spyService, never()).save(any(BorrowRecord.class));
    }

    @Test
    @DisplayName("正常还书 - 成功")
    void returnBook_shouldSucceed_whenValidRecord() {
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setStatus(0);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);
        doReturn(true).when(spyService).updateById(any(BorrowRecord.class));
        when(bookMapper.increaseAvailable(bookId)).thenReturn(1);

        assertDoesNotThrow(() -> spyService.returnBook(recordId, userId));

        assertEquals(1, record.getStatus());
        assertNotNull(record.getReturnDate());
        assertEquals(LocalDate.now(), record.getReturnDate());
        verify(bookMapper, times(1)).increaseAvailable(bookId);
        verify(spyService, times(1)).updateById(record);
    }

    @Test
    @DisplayName("还书失败 - 借阅记录不存在")
    void returnBook_shouldThrowException_whenRecordNotFound() {
        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(null).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.returnBook(recordId, userId));
        assertEquals("借阅记录不存在", exception.getMessage());
    }

    @Test
    @DisplayName("还书失败 - 权限校验：操作他人记录")
    void returnBook_shouldThrowException_whenNotOwner() {
        Long otherUserId = 2L;
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(otherUserId);
        record.setStatus(0);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.returnBook(recordId, userId));
        assertEquals("无权操作他人的借阅记录", exception.getMessage());

        verify(spyService, never()).updateById(any());
        verify(bookMapper, never()).increaseAvailable(anyLong());
    }

    @Test
    @DisplayName("还书失败 - 已归还")
    void returnBook_shouldThrowException_whenAlreadyReturned() {
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setStatus(1);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.returnBook(recordId, userId));
        assertEquals("该记录已归还", exception.getMessage());
    }

    @Test
    @DisplayName("正常续借 - 成功")
    void renew_shouldSucceed_whenValidRecord() {
        LocalDate originalDueDate = LocalDate.now().plusDays(30);
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setStatus(0);
        record.setDueDate(originalDueDate);
        record.setRenewCount(0);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);
        doReturn(true).when(spyService).updateById(any(BorrowRecord.class));

        assertDoesNotThrow(() -> spyService.renew(recordId, userId));

        assertEquals(originalDueDate.plusDays(15), record.getDueDate());
        assertEquals(1, record.getRenewCount());
        verify(spyService, times(1)).updateById(record);
    }

    @Test
    @DisplayName("续借失败 - 借阅记录不存在")
    void renew_shouldThrowException_whenRecordNotFound() {
        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(null).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.renew(recordId, userId));
        assertEquals("借阅记录不存在", exception.getMessage());
    }

    @Test
    @DisplayName("续借失败 - 权限校验：操作他人记录")
    void renew_shouldThrowException_whenNotOwner() {
        Long otherUserId = 2L;
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(otherUserId);
        record.setStatus(0);
        record.setRenewCount(0);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.renew(recordId, userId));
        assertEquals("无权操作他人的借阅记录", exception.getMessage());

        verify(spyService, never()).updateById(any());
    }

    @Test
    @DisplayName("续借失败 - 已归还")
    void renew_shouldThrowException_whenAlreadyReturned() {
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setStatus(1);
        record.setRenewCount(0);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.renew(recordId, userId));
        assertEquals("该记录已归还，无法续借", exception.getMessage());
    }

    @Test
    @DisplayName("续借失败 - 续借次数上限")
    void renew_shouldThrowException_whenExceedMaxRenewCount() {
        BorrowRecord record = new BorrowRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setStatus(0);
        record.setRenewCount(2);

        BorrowServiceImpl spyService = spy(borrowService);
        doReturn(record).when(spyService).getById(recordId);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> spyService.renew(recordId, userId));
        assertEquals("最多续借2次", exception.getMessage());

        verify(spyService, never()).updateById(any());
    }
}
