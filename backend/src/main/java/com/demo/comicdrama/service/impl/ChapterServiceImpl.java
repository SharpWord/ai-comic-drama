package com.demo.comicdrama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.service.ChapterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChapterServiceImpl implements ChapterService {

    @Autowired
    private ChapterMapper chapterMapper;

    @Override
    public List<Chapter> listByProject(Long projectId) {
        LambdaQueryWrapper<Chapter> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Chapter::getProjectId, projectId)
                .orderByAsc(Chapter::getChapterOrder);
        return chapterMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public Chapter create(Chapter chapter) {
        chapterMapper.insert(chapter);
        return chapter;
    }

    @Override
    @Transactional
    public Chapter update(Chapter chapter) {
        Chapter existing = chapterMapper.selectById(chapter.getId());
        if (existing == null) {
            throw new RuntimeException("章节不存在");
        }
        chapterMapper.updateById(chapter);
        return chapterMapper.selectById(chapter.getId());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Chapter chapter = chapterMapper.selectById(id);
        if (chapter == null) {
            throw new RuntimeException("章节不存在");
        }
        chapterMapper.deleteById(id);
    }

    @Override
    public Chapter getById(Long id) {
        Chapter chapter = chapterMapper.selectById(id);
        if (chapter == null) {
            throw new RuntimeException("章节不存在");
        }
        return chapter;
    }
}
