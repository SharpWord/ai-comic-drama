package com.demo.comicdrama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.dto.ProjectCreateRequest;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectMapper projectMapper;
    private final ChapterMapper chapterMapper;

    public ProjectServiceImpl(ProjectMapper projectMapper,
                              ChapterMapper chapterMapper) {
        this.projectMapper = projectMapper;
        this.chapterMapper = chapterMapper;
    }

    @Override
    @Transactional
    public Project create(ProjectCreateRequest request, Long userId) {
        Project project = new Project();
        project.setUserId(userId);
        project.setTitle(request.getTitle());
        project.setDescription(request.getOutline() != null ? request.getOutline() : request.getDescription());
        project.setStyle(request.getStyle() != null ? request.getStyle() : "japanese");
        project.setStatus("DRAFT");
        projectMapper.insert(project);

        Chapter chapter = new Chapter();
        chapter.setProjectId(project.getId());
        chapter.setTitle("第1话");
        chapter.setChapterOrder(1);
        chapter.setStatus("DRAFT");
        chapterMapper.insert(chapter);

        // 不再硬编码创建分镜，由前端通过 /api/generation/full-start 触发完整流水线

        return project;
    }

    @Override
    public List<Project> listByUser(Long userId) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getUserId, userId)
                .orderByDesc(Project::getCreateTime);
        return projectMapper.selectList(wrapper);
    }

    @Override
    public Project getById(Long id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new RuntimeException("项目不存在");
        }
        return project;
    }

    @Override
    public void delete(Long id) {
        Project project = getById(id);
        projectMapper.deleteById(project.getId());
    }

    @Override
    public Project update(Project project) {
        Project existing = getById(project.getId());
        projectMapper.updateById(project);
        return projectMapper.selectById(project.getId());
    }
}
