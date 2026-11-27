package com.example.selectcourse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.selectcourse.entity.Selection;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SelectionMapper extends BaseMapper<Selection> {

    /**
     * 候补转正：仅当记录仍为 WAITING 时更新，避免并发退课导致重复转正。
     */
    @Update("UPDATE t_selection SET status = 'SELECTED', update_time = NOW() "
            + "WHERE id = #{id} AND status = 'WAITING'")
    int promoteWaiting(@Param("id") Long id);

    /**
     * 转正回退：占座失败时把已转正的候补回退为 WAITING，保证状态与人数一致。
     */
    @Update("UPDATE t_selection SET status = 'WAITING', update_time = NOW() "
            + "WHERE id = #{id} AND status = 'SELECTED'")
    int demoteWaiting(@Param("id") Long id);
}
