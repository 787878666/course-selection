package com.example.selectcourse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.selectcourse.entity.Course;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface CourseMapper extends BaseMapper<Course> {

    /**
     * 乐观锁自增已选人数（容量未满时生效），返回影响行数。
     * 并发选课必须使用该原生 SQL，不允许改写成 MyBatis-Plus 的 updateById。
     */
    @Update("UPDATE t_course SET selected_count = selected_count + 1, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version} AND selected_count < capacity")
    int incrementSelectedCount(@Param("id") Long id, @Param("version") Integer version);

    /**
     * 乐观锁自减已选人数，返回影响行数。
     */
    @Update("UPDATE t_course SET selected_count = selected_count - 1, version = version + 1 "
            + "WHERE id = #{id} AND version = #{version} AND selected_count > 0")
    int decrementSelectedCount(@Param("id") Long id, @Param("version") Integer version);
}
