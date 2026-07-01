package com.demo.comicdrama.controller;

import com.demo.comicdrama.dto.ApiResponse;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.service.StoryboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/storyboard")
public class StoryboardController {

    @Autowired
    private StoryboardService storyboardService;

    @GetMapping("/chapter/{chapterId}")
    public ApiResponse<List<StoryboardScene>> listByChapter(@PathVariable Long chapterId) {
        return ApiResponse.success(storyboardService.listByChapter(chapterId));
    }

    @PostMapping("/scene")
    public ApiResponse<StoryboardScene> create(@RequestBody StoryboardScene scene) {
        return ApiResponse.success(storyboardService.create(scene));
    }

    @PutMapping("/{id}")
    public ApiResponse<StoryboardScene> update(@PathVariable Long id, @RequestBody StoryboardScene scene) {
        scene.setId(id);
        return ApiResponse.success(storyboardService.update(scene));
    }

    @DeleteMapping("/scene/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        storyboardService.delete(id);
        return ApiResponse.success();
    }

    @PutMapping("/reorder")
    public ApiResponse<Void> reorder(@RequestBody List<StoryboardScene> scenes) {
        storyboardService.reorder(scenes);
        return ApiResponse.success();
    }

    @PostMapping("/batch/{chapterId}")
    public ApiResponse<Void> batchSave(@PathVariable Long chapterId, @RequestBody List<StoryboardScene> scenes) {
        storyboardService.batchSave(chapterId, scenes);
        return ApiResponse.success();
    }
}
