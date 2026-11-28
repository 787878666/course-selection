package com.example.selectcourse.service;

import com.example.selectcourse.entity.Announcement;

import java.util.List;

/**
 * 公告服务。
 */
public interface AnnouncementService {

    List<Announcement> listAll();

    Announcement getById(Long id);

    void create(String title, String content, Long publisherId);

    void delete(Long id);
}
