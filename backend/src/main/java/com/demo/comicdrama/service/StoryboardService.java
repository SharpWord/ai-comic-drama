package com.demo.comicdrama.service;

import com.demo.comicdrama.entity.StoryboardScene;

import java.util.List;

public interface StoryboardService {
    List<StoryboardScene> listByChapter(Long chapterId);
    StoryboardScene update(StoryboardScene scene);
    StoryboardScene create(StoryboardScene scene);
    void delete(Long id);
    void reorder(List<StoryboardScene> scenes);
    void batchSave(Long chapterId, List<StoryboardScene> scenes);
}
