package com.demo.comicdrama.service;

import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * 使用 FFmpeg 将所有分镜视频合成为最终成片。
 */
@Service
public class VideoComposeService {

    private static final Logger log = LoggerFactory.getLogger(VideoComposeService.class);

    private final StoryboardSceneMapper storyboardSceneMapper;
    private final ChapterMapper chapterMapper;

    public VideoComposeService(StoryboardSceneMapper storyboardSceneMapper,
                               ChapterMapper chapterMapper) {
        this.storyboardSceneMapper = storyboardSceneMapper;
        this.chapterMapper = chapterMapper;
    }

    /**
     * 异步合成指定章节的所有分镜视频为最终视频。
     * @return 最终视频的相对路径，失败返回 null
     */
    @Async
    public void composeChapterVideo(Long chapterId) {
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            log.warn("合成失败：章节不存在 chapterId={}", chapterId);
            return;
        }

        List<StoryboardScene> scenes = storyboardSceneMapper.selectList(
                new LambdaQueryWrapper<StoryboardScene>()
                        .eq(StoryboardScene::getChapterId, chapterId)
                        .orderByAsc(StoryboardScene::getSceneOrder));

        // 过滤出有视频的分镜
        List<StoryboardScene> videoScenes = scenes.stream()
                .filter(s -> s.getVideoUrl() != null && !s.getVideoUrl().isBlank())
                .toList();

        if (videoScenes.isEmpty()) {
            log.warn("合成失败：无已生成视频 chapterId={}", chapterId);
            return;
        }

        log.info("开始合成视频 chapterId={} sceneCount={}", chapterId, videoScenes.size());

        try {
            String outputDir = "output/chapters/" + chapterId;
            Files.createDirectories(Paths.get(outputDir));
            String concatFile = outputDir + "/concat_list.txt";
            String outputVideo = outputDir + finalFilename(videoScenes);

            // 写入 FFmpeg concat 文件列表
            try (FileWriter fw = new FileWriter(concatFile)) {
                for (StoryboardScene s : videoScenes) {
                    // 路径：videoUrl 存储的是 /output/scenes/{id}/scene_{id}.mp4
                    // 转为磁盘绝对路径
                    String diskPath = "." + s.getVideoUrl();
                    fw.write("file '" + diskPath.replace("\\", "/") + "'\n");
                }
            }

            // 调用 FFmpeg 合成
            ProcessBuilder pb = new ProcessBuilder(
                    "ffmpeg", "-y",
                    "-f", "concat",
                    "-safe", "0",
                    "-i", concatFile,
                    "-c", "copy",
                    outputVideo
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String ffmpegOutput = new String(process.getInputStream().readAllBytes());
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                String relativeUrl = "/output/chapters/" + chapterId + "/" + finalFilename(videoScenes);
                chapter.setVideoUrl(relativeUrl);
                chapterMapper.updateById(chapter);
                log.info("视频合成完成 chapterId={} url={}", chapterId, relativeUrl);
            } else {
                log.error("FFmpeg 合成失败 exitCode={} output={}", exitCode,
                        ffmpegOutput.substring(0, Math.min(300, ffmpegOutput.length())));
            }

            // 清理临时文件
            try { Files.deleteIfExists(Paths.get(concatFile)); } catch (IOException ignored) {}

        } catch (Exception e) {
            log.error("视频合成异常 chapterId={}", chapterId, e);
        }
    }

    /** 检查 FFmpeg 是否可用 */
    public static boolean isFfmpegAvailable() {
        try {
            Process p = new ProcessBuilder("ffmpeg", "-version").start();
            p.waitFor();
            return p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String finalFilename(List<StoryboardScene> scenes) {
        String firstScene = scenes.get(0).getVideoUrl();
        if (firstScene == null) return "final.mp4";
        // 从第一个分镜文件名提取基名
        String name = Paths.get(firstScene).getFileName().toString();
        String base = name.contains("_") ? name.substring(0, name.lastIndexOf('_')) : "scene";
        return base + "_final.mp4";
    }
}
