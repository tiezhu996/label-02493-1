package com.library.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "library")
public class LibraryConfig {
    /** 最大借阅数量 */
    private int maxBorrowCount = 5;
    /** 借阅天数 */
    private int borrowDays = 30;
    /** 续借天数 */
    private int renewDays = 15;
    /** 最大续借次数 */
    private int maxRenewCount = 2;
}
