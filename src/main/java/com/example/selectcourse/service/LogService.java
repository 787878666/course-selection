package com.example.selectcourse.service;

import com.example.selectcourse.entity.OperationLog;

import java.util.List;

/**
 * 操作日志服务。
 */
public interface LogService {

    void log(Long userId, String action, String detail, String ip);

    List<OperationLog> listRecent(int limit);
}
