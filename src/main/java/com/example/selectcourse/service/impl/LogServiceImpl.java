package com.example.selectcourse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.entity.OperationLog;
import com.example.selectcourse.entity.User;
import com.example.selectcourse.mapper.LogMapper;
import com.example.selectcourse.mapper.UserMapper;
import com.example.selectcourse.service.LogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LogServiceImpl implements LogService {

    private final LogMapper logMapper;
    private final UserMapper userMapper;

    public LogServiceImpl(LogMapper logMapper, UserMapper userMapper) {
        this.logMapper = logMapper;
        this.userMapper = userMapper;
    }

    @Override
    public void log(Long userId, String action, String detail, String ip) {
        OperationLog log = new OperationLog();
        log.setUserId(userId);
        log.setUsername(resolveUsername(userId));
        log.setAction(action);
        log.setDetail(detail);
        log.setIp(ip);
        log.setCreateTime(LocalDateTime.now());
        logMapper.insert(log);
    }

    @Override
    public List<OperationLog> listRecent(int limit) {
        return logMapper.selectList(new LambdaQueryWrapper<OperationLog>()
                .orderByDesc(OperationLog::getCreateTime)
                .last("LIMIT " + limit));
    }

    private String resolveUsername(Long userId) {
        if (userId == null) {
            return null;
        }
        User user = userMapper.selectById(userId);
        return user == null ? String.valueOf(userId) : user.getUsername();
    }
}
