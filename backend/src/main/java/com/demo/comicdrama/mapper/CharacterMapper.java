package com.demo.comicdrama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.comicdrama.entity.StoryCharacter;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CharacterMapper extends BaseMapper<StoryCharacter> {
}
