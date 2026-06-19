package com.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.library.entity.Book;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BookMapper extends BaseMapper<Book> {
    
    @Update("UPDATE book SET available = available - 1, update_time = NOW() WHERE id = #{id} AND available > 0 AND deleted = 0")
    int decreaseAvailable(@Param("id") Long id);
    
    @Update("UPDATE book SET available = available + 1, update_time = NOW() WHERE id = #{id} AND deleted = 0")
    int increaseAvailable(@Param("id") Long id);
}
