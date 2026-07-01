package com.demo.comicdrama.controller;

import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

@RestController
@RequestMapping("/api/files")
public class FileController {

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @GetMapping(value = "/image/{sceneId}", produces = "image/svg+xml")
    public byte[] getImage(@PathVariable Long sceneId) throws IOException {
        StoryboardScene scene = storyboardSceneMapper.selectById(sceneId);
        if (scene == null || scene.getImageUrl() == null) {
            throw new RuntimeException("图片不存在");
        }
        String fileName = "scene_" + sceneId + ".svg";
        File file = new File(uploadDir, "images/" + fileName);
        if (!file.exists()) {
            throw new RuntimeException("图片文件不存在");
        }
        return readFileBytes(file);
    }

    @GetMapping(value = "/audio/{sceneId}", produces = "audio/wav")
    public byte[] getAudio(@PathVariable Long sceneId) throws IOException {
        StoryboardScene scene = storyboardSceneMapper.selectById(sceneId);
        if (scene == null || scene.getAudioUrl() == null) {
            throw new RuntimeException("音频不存在");
        }
        String fileName = "scene_" + sceneId + ".wav";
        File file = new File(uploadDir, "audio/" + fileName);
        if (!file.exists()) {
            throw new RuntimeException("音频文件不存在");
        }
        return readFileBytes(file);
    }

    private byte[] readFileBytes(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            int read = fis.read(data);
            if (read != data.length) {
                byte[] trimmed = new byte[read];
                System.arraycopy(data, 0, trimmed, 0, read);
                return trimmed;
            }
            return data;
        }
    }
}
