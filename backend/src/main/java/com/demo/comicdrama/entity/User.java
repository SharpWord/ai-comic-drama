package com.demo.comicdrama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String avatar;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String textApiKey;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String imageApiKey;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String videoApiKey;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String textProvider;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String textBaseUrl;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String textModel;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String imageProvider;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String imageModel;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String videoProvider;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String videoModel;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
