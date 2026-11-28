package com.example.selectcourse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.Announcement;
import com.example.selectcourse.mapper.AnnouncementMapper;
import com.example.selectcourse.service.AnnouncementService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementMapper announcementMapper;

    public AnnouncementServiceImpl(AnnouncementMapper announcementMapper) {
        this.announcementMapper = announcementMapper;
    }

    @Override
    public List<Announcement> listAll() {
        return announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .orderByDesc(Announcement::getCreateTime));
    }

    @Override
    public Announcement getById(Long id) {
        return announcementMapper.selectById(id);
    }

    @Override
    public void create(String title, String content, Long publisherId) {
        if (title == null || title.isBlank()) {
            throw new BizException("公告标题不能为空");
        }
        Announcement announcement = new Announcement();
        announcement.setTitle(title.trim());
        announcement.setContent(content);
        announcement.setPublisherId(publisherId);
        announcement.setCreateTime(LocalDateTime.now());
        announcementMapper.insert(announcement);
    }

    @Override
    public void delete(Long id) {
        announcementMapper.deleteById(id);
    }
}
