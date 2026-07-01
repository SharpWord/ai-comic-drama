package com.demo.comicdrama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.entity.StoryCharacter;
import com.demo.comicdrama.mapper.CharacterMapper;
import com.demo.comicdrama.service.CharacterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CharacterServiceImpl implements CharacterService {

    private static final Logger log = LoggerFactory.getLogger(CharacterServiceImpl.class);

    private final CharacterMapper characterMapper;

    public CharacterServiceImpl(CharacterMapper characterMapper) {
        this.characterMapper = characterMapper;
    }

    @Override
    public List<StoryCharacter> listByProject(Long projectId) {
        return characterMapper.selectList(
                new LambdaQueryWrapper<StoryCharacter>()
                        .eq(StoryCharacter::getProjectId, projectId)
                        .orderByAsc(StoryCharacter::getSortOrder));
    }

    @Override
    public List<StoryCharacter> listByChapter(Long chapterId) {
        return characterMapper.selectList(
                new LambdaQueryWrapper<StoryCharacter>()
                        .eq(StoryCharacter::getChapterId, chapterId)
                        .orderByAsc(StoryCharacter::getSortOrder));
    }

    @Override
    public StoryCharacter getById(Long id) {
        StoryCharacter character = characterMapper.selectById(id);
        if (character == null) {
            throw new RuntimeException("角色不存在");
        }
        return character;
    }

    @Override
    public void deleteCharacter(Long id) {
        StoryCharacter character = getById(id);
        characterMapper.deleteById(character.getId());
        log.info("删除角色: id={} name={}", id, character.getName());
    }
}
