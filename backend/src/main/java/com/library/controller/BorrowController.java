package com.library.controller;

import com.library.common.PageResult;
import com.library.common.Result;
import com.library.entity.BorrowRecord;
import com.library.service.BorrowService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/borrows")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;

    @GetMapping
    public Result<PageResult<BorrowRecord>> list(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Integer role = (Integer) request.getAttribute("role");
        // 管理员可以查看所有记录，普通用户只能查看自己的
        if (role != null && role == 1) {
            Long queryUserId = request.getParameter("userId") != null ? 
                Long.parseLong(request.getParameter("userId")) : null;
            return Result.success(borrowService.page(current, size, queryUserId, status));
        }
        return Result.success(borrowService.page(current, size, userId, status));
    }

    @PostMapping("/borrow")
    public Result<Void> borrow(@RequestParam Long bookId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        borrowService.borrow(userId, bookId);
        return Result.success();
    }

    @PostMapping("/return/{id}")
    public Result<Void> returnBook(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        borrowService.returnBook(id, userId);
        return Result.success();
    }

    @PostMapping("/renew/{id}")
    public Result<Void> renew(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        borrowService.renew(id, userId);
        return Result.success();
    }

    @GetMapping("/my")
    public Result<PageResult<BorrowRecord>> myBorrows(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(borrowService.page(current, size, userId, status));
    }
}
