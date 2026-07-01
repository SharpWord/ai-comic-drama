package com.demo.comicdrama.controller;

import com.demo.comicdrama.dto.ApiResponse;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.service.ChapterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chapters")
public class ChapterController {

    @Autowired
    private ChapterService chapterService;

    @GetMapping("/project/{projectId}")
    public ApiResponse<List<Chapter>> listByProject(@PathVariable Long projectId) {
        return ApiResponse.success(chapterService.listByProject(projectId));
    }

    @PostMapping
    public ApiResponse<Chapter> create(@RequestBody Chapter chapter) {
        return ApiResponse.success(chapterService.create(chapter));
    }

    @PutMapping("/{id}")
    public ApiResponse<Chapter> update(@PathVariable Long id, @RequestBody Chapter chapter) {
        chapter.setId(id);
        return ApiResponse.success(chapterService.update(chapter));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        chapterService.delete(id);
        return ApiResponse.success();
    }
}
