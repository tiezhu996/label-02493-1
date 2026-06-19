package com.library.controller;

import com.library.common.PageResult;
import com.library.common.Result;
import com.library.dto.BookDTO;
import com.library.entity.Book;
import com.library.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @GetMapping("/list")
    public Result<PageResult<Book>> list(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(bookService.page(current, size, keyword, categoryId));
    }

    @GetMapping("/{id}")
    public Result<Book> getById(@PathVariable Long id) {
        return Result.success(bookService.getById(id));
    }

    @PostMapping
    public Result<Void> save(@Valid @RequestBody BookDTO dto) {
        Book book = new Book();
        BeanUtils.copyProperties(dto, book);
        book.setAvailable(book.getStock() != null ? book.getStock() : 0);
        bookService.save(book);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody BookDTO dto) {
        if (dto.getId() == null) {
            throw new RuntimeException("图书ID不能为空");
        }
        Book existing = bookService.getById(dto.getId());
        if (existing == null) {
            throw new RuntimeException("图书不存在");
        }
        
        Book book = new Book();
        BeanUtils.copyProperties(dto, book);
        
        // 如果修改了库存，同步调整可借数量
        if (dto.getStock() != null && !dto.getStock().equals(existing.getStock())) {
            int borrowed = existing.getStock() - existing.getAvailable();
            int newAvailable = dto.getStock() - borrowed;
            book.setAvailable(Math.max(0, newAvailable));
        }
        
        bookService.updateById(book);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bookService.removeById(id);
        return Result.success();
    }
}
