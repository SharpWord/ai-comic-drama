package com.demo.comicdrama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.service.StoryboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StoryboardServiceImpl implements StoryboardService {

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    @Override
    public List<StoryboardScene> listByChapter(Long chapterId) {
        LambdaQueryWrapper<StoryboardScene> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoryboardScene::getChapterId, chapterId)
                .orderByAsc(StoryboardScene::getSceneOrder);
        return storyboardSceneMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public StoryboardScene create(StoryboardScene scene) {
        storyboardSceneMapper.insert(scene);
        return scene;
    }

    @Override
    @Transactional
    public StoryboardScene update(StoryboardScene scene) {
        StoryboardScene existing = storyboardSceneMapper.selectById(scene.getId());
        if (existing == null) {
            throw new RuntimeException("分镜不存在");
        }
        storyboardSceneMapper.updateById(scene);
        return storyboardSceneMapper.selectById(scene.getId());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        storyboardSceneMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void reorder(List<StoryboardScene> scenes) {
        for (StoryboardScene scene : scenes) {
            StoryboardScene existing = storyboardSceneMapper.selectById(scene.getId());
            if (existing != null) {
                existing.setSceneOrder(scene.getSceneOrder());
                storyboardSceneMapper.updateById(existing);
            }
        }
    }

    @Override
    @Transactional
    public void batchSave(Long chapterId, List<StoryboardScene> scenes) {
        // 获取已有分镜的ID集合
        LambdaQueryWrapper<StoryboardScene> existingWrapper = new LambdaQueryWrapper<>();
        existingWrapper.eq(StoryboardScene::getChapterId, chapterId);
        List<StoryboardScene> existingScenes = storyboardSceneMapper.selectList(existingWrapper);
        java.util.Set<Long> existingIds = existingScenes.stream()
                .map(StoryboardScene::getId)
                .collect(java.util.stream.Collectors.toSet());

        java.util.Set<Long> submittedIds = new java.util.HashSet<>();

        for (int i = 0; i < scenes.size(); i++) {
            StoryboardScene scene = scenes.get(i);
            scene.setChapterId(chapterId);
            // 确保 sceneOrder 递增
            if (scene.getSceneOrder() == null) {
                scene.setSceneOrder(i + 1);
            }
            if (scene.getId() != null && existingIds.contains(scene.getId())) {
                // 更新已存在的分镜（保留已有视频/图片URL）
                StoryboardScene existing = storyboardSceneMapper.selectById(scene.getId());
                existing.setSceneOrder(scene.getSceneOrder());
                existing.setCharacterName(scene.getCharacterName());
                existing.setDialogue(scene.getDialogue());
                existing.setNarration(scene.getNarration());
                existing.setSceneDescription(scene.getSceneDescription());
                existing.setImagePrompt(scene.getImagePrompt());
                existing.setDuration(scene.getDuration());
                existing.setStatus(scene.getStatus() != null ? scene.getStatus() : existing.getStatus());
                storyboardSceneMapper.updateById(existing);
                submittedIds.add(scene.getId());
            } else {
                // 新增分镜
                scene.setId(null);
                if (scene.getStatus() == null) scene.setStatus("PENDING");
                storyboardSceneMapper.insert(scene);
                submittedIds.add(scene.getId());
            }
        }

        // 删除用户已移除的分镜
        for (Long id : existingIds) {
            if (!submittedIds.contains(id)) {
                storyboardSceneMapper.deleteById(id);
            }
        }
    }
}
