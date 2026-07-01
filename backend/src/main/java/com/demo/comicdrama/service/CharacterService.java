package com.demo.comicdrama.service;

import com.demo.comicdrama.entity.StoryCharacter;

import java.util.List;

public interface CharacterService {

    List<StoryCharacter> listByProject(Long projectId);

    List<StoryCharacter> listByChapter(Long chapterId);

    StoryCharacter getById(Long id);

    void deleteCharacter(Long id);
}
