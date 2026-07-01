package com.demo.comicdrama.service;

import com.demo.comicdrama.entity.Chapter;

import java.util.List;

public interface ChapterService {
    List<Chapter> listByProject(Long projectId);
    Chapter create(Chapter chapter);
    Chapter update(Chapter chapter);
    void delete(Long id);
    Chapter getById(Long id);
}
