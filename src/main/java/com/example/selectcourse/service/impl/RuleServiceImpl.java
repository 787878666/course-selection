package com.example.selectcourse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.CourseRule;
import com.example.selectcourse.mapper.RuleMapper;
import com.example.selectcourse.service.RuleService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RuleServiceImpl implements RuleService {

    private final RuleMapper ruleMapper;

    public RuleServiceImpl(RuleMapper ruleMapper) {
        this.ruleMapper = ruleMapper;
    }

    @Override
    public CourseRule getBySemester(String semester) {
        return ruleMapper.selectOne(new LambdaQueryWrapper<CourseRule>()
                .eq(CourseRule::getSemester, semester));
    }

    @Override
    public List<CourseRule> listAll() {
        return ruleMapper.selectList(new LambdaQueryWrapper<CourseRule>()
                .orderByAsc(CourseRule::getSemester));
    }

    @Override
    public void saveOrUpdate(CourseRule rule) {
        if (rule.getId() != null) {
            CourseRule existing = ruleMapper.selectById(rule.getId());
            if (existing == null) {
                throw new BizException("规则不存在");
            }
            rule.setCreateTime(existing.getCreateTime());
            rule.setUpdateTime(LocalDateTime.now());
            ruleMapper.updateById(rule);
            return;
        }
        CourseRule bySemester = getBySemester(rule.getSemester());
        if (bySemester != null) {
            rule.setId(bySemester.getId());
            rule.setCreateTime(bySemester.getCreateTime());
            rule.setUpdateTime(LocalDateTime.now());
            ruleMapper.updateById(rule);
        } else {
            rule.setCreateTime(LocalDateTime.now());
            rule.setUpdateTime(LocalDateTime.now());
            ruleMapper.insert(rule);
        }
    }
}
