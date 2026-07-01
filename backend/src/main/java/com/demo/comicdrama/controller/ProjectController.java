package com.demo.comicdrama.controller;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.dto.ApiResponse;
import com.demo.comicdrama.dto.ProjectCreateRequest;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.entity.StoryCharacter;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.entity.User;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.CharacterMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.service.ProjectService;
import com.demo.comicdrama.service.ai.StylePreset;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ChapterMapper chapterMapper;

    @Autowired
    private CharacterMapper characterMapper;

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    /**
     * 项目列表 —— 返回卡片数据（封面图 + 统计信息）
     */
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<Project> projects = projectService.listByUser(user.getId());

        List<Map<String, Object>> cards = new ArrayList<>();
        for (Project p : projects) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", p.getId());
            card.put("title", p.getTitle());
            card.put("description", p.getDescription());
            card.put("style", p.getStyle());
            card.put("outline", p.getOutline());
            card.put("status", p.getStatus());
            card.put("createTime", p.getCreateTime());
            card.put("updateTime", p.getUpdateTime());

            // 封面图：取项目第一个角色正面图
            card.put("coverUrl", resolveCoverUrl(p.getId()));

            // 统计
            List<Chapter> chapters = chapterMapper.selectList(
                    new LambdaQueryWrapper<Chapter>()
                            .eq(Chapter::getProjectId, p.getId())
                            .orderByAsc(Chapter::getChapterOrder));
            card.put("chapterCount", chapters.size());

            if (!chapters.isEmpty()) {
                List<Long> chapterIds = chapters.stream().map(Chapter::getId).toList();
                long totalScenes = storyboardSceneMapper.selectCount(
                        new LambdaQueryWrapper<StoryboardScene>().in(StoryboardScene::getChapterId, chapterIds));
                long completedVideos = storyboardSceneMapper.selectCount(
                        new LambdaQueryWrapper<StoryboardScene>()
                                .in(StoryboardScene::getChapterId, chapterIds)
                                .eq(StoryboardScene::getStatus, "COMPLETED"));
                card.put("sceneCount", totalScenes);
                card.put("completedVideos", completedVideos);
            } else {
                card.put("sceneCount", 0);
                card.put("completedVideos", 0);
            }

            // 风格中文名
            StylePreset sp = StylePreset.fromCode(p.getStyle());
            card.put("styleLabel", sp.getLabel());

            cards.add(card);
        }
        return ApiResponse.success(cards);
    }

    @PostMapping
    public ApiResponse<Project> create(@Valid @RequestBody ProjectCreateRequest request) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Project project = projectService.create(request, user.getId());
        return ApiResponse.success(project);
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        Project project = projectService.getById(id);
        List<Chapter> chapters = chapterMapper.selectList(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getProjectId, id)
                        .orderByAsc(Chapter::getChapterOrder));
        Map<String, Object> result = new HashMap<>();
        result.put("project", project);
        result.put("chapters", chapters);
        return ApiResponse.success(result);
    }

    @PutMapping("/{id}")
    public ApiResponse<Project> update(@PathVariable Long id, @RequestBody Project project) {
        project.setId(id);
        return ApiResponse.success(projectService.update(project));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return ApiResponse.success();
    }

    /** 获取项目封面图：第一个角色的正面三视图 */
    private String resolveCoverUrl(Long projectId) {
        try {
            List<StoryCharacter> chars = characterMapper.selectList(
                    new LambdaQueryWrapper<StoryCharacter>()
                            .eq(StoryCharacter::getProjectId, projectId)
                            .orderByAsc(StoryCharacter::getSortOrder));
            for (StoryCharacter ch : chars) {
                if (ch.getAvatarUrl() != null && !ch.getAvatarUrl().isBlank()) {
                    try {
                        var json = JSONUtil.parseObj(ch.getAvatarUrl());
                        String front = json.getStr("front");
                        if (front != null && !front.isBlank()) return front;
                    } catch (Exception ignored) { }
                }
            }
        } catch (Exception ignored) { }
        return null;
    }
}
