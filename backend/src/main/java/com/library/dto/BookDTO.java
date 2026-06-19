package com.library.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class BookDTO {
    private Long id;
    
    @Size(max = 20, message = "ISBN长度不能超过20")
    private String isbn;
    
    @NotBlank(message = "书名不能为空")
    @Size(max = 200, message = "书名长度不能超过200")
    private String title;
    
    @Size(max = 100, message = "作者长度不能超过100")
    private String author;
    
    @Size(max = 100, message = "出版社长度不能超过100")
    private String publisher;
    
    private String publishDate;
    private Long categoryId;
    
    @DecimalMin(value = "0.0", message = "价格不能为负数")
    private BigDecimal price;
    
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;
    
    private String description;
    private String coverUrl;
    private Integer status;
}
