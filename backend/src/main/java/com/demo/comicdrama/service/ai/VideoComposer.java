package com.demo.comicdrama.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.GenerationTask;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class VideoComposer {

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    @Autowired
    private ChapterMapper chapterMapper;

    @Autowired
    private GenerationTaskMapper generationTaskMapper;

    @Value("${app.output-dir:./output}")
    private String outputDir;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    private final TaskUpdater taskUpdater;

    public VideoComposer(TaskUpdater taskUpdater) {
        this.taskUpdater = taskUpdater;
    }

    public void composeVideo(Long chapterId, Long taskId) {
        try {
            List<StoryboardScene> scenes = storyboardSceneMapper.selectList(
                    new LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId)
                            .eq(StoryboardScene::getStatus, StatusEnum.SCENE_AUDIO_DONE)
                            .orderByAsc(StoryboardScene::getSceneOrder));

            if (scenes.isEmpty()) {
                scenes = storyboardSceneMapper.selectList(
                        new LambdaQueryWrapper<StoryboardScene>()
                                .eq(StoryboardScene::getChapterId, chapterId)
                                .orderByAsc(StoryboardScene::getSceneOrder));
            }

            File chapterDir = new File(outputDir, "chapter_" + chapterId);
            if (!chapterDir.exists()) {
                chapterDir.mkdirs();
            }

            // 1. 始终生成 HTML 播放器
            File playerFile = new File(chapterDir, "player.html");
            generatePlayerHtml(playerFile, scenes, chapterId);

            // 2. 尝试 FFmpeg 合成 MP4（使用 PNG 图片）
            String mp4Url = null;
            boolean hasFfmpeg = checkFfmpeg();
            if (hasFfmpeg) {
                mp4Url = generateMp4WithPng(chapterDir, scenes, chapterId);
            }

            // 3. 设置章节视频URL（优先MP4，回退HTML）
            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter != null) {
                chapter.setVideoUrl(mp4Url != null ? mp4Url : "/output/chapter_" + chapterId + "/player.html");
                chapter.setStatus(StatusEnum.COMPLETED);
                chapterMapper.updateById(chapter);
            }

            // 4. 所有场景标记为完成
            for (StoryboardScene scene : scenes) {
                scene.setStatus(StatusEnum.COMPLETED);
                storyboardSceneMapper.updateById(scene);
            }

            taskUpdater.markCompleted(taskId);

            // 5. WebSocket 推送完成消息
            GenerationTask task = generationTaskMapper.selectById(taskId);
            if (task != null) {
                Map<String, Object> completeMsg = new HashMap<>();
                completeMsg.put("type", "video");
                completeMsg.put("chapterId", chapterId);
                completeMsg.put("status", StatusEnum.COMPLETED);
                completeMsg.put("videoUrl", chapter != null ? chapter.getVideoUrl() : "");
                completeMsg.put("projectId", task.getProjectId());
                completeMsg.put("progress", 100);
                completeMsg.put("completedSteps", task.getCompletedSteps());
                completeMsg.put("totalSteps", task.getTotalSteps());
                ProgressWebSocket.broadcast(String.valueOf(task.getProjectId()), completeMsg);
            }
        } catch (Exception e) {
            taskUpdater.markFailed(taskId, "视频合成失败: " + e.getMessage());
        }
    }

    /**
     * 使用 FFmpeg 将 PNG 图片序列 + WAV 音频合成为 MP4 视频。
     * 策略：先逐场景生成临时 mp4，再 concat 拼接。
     */
    private String generateMp4WithPng(File chapterDir, List<StoryboardScene> scenes, Long chapterId) throws Exception {
        List<File> tempFiles = new ArrayList<>();

        try {
            // 第一步：每个场景生成临时视频段（图片+音频→mp4）
            for (StoryboardScene scene : scenes) {
                String imgPath = new File(uploadDir, "images/scene_" + scene.getId() + ".png").getAbsolutePath();
                String audPath = new File(uploadDir, "audio/scene_" + scene.getId() + ".wav").getAbsolutePath();
                double duration = scene.getDuration() != null ? scene.getDuration() : 5.0;

                File tempFile = new File(chapterDir, "temp_" + scene.getSceneOrder() + ".mp4");
                tempFiles.add(tempFile);

                List<String> cmd = new ArrayList<>(Arrays.asList(
                        "ffmpeg", "-y",
                        "-loop", "1",
                        "-i", imgPath,
                        "-i", audPath,
                        "-c:v", "libx264",
                        "-c:a", "aac",
                        "-t", String.valueOf(duration),
                        "-pix_fmt", "yuv420p",
                        "-vf", "scale=1024:1024:force_original_aspect_ratio=decrease,pad=1024:1024:(ow-iw)/2:(oh-ih)/2",
                        "-shortest",
                        tempFile.getAbsolutePath()
                ));

                runFfmpeg(cmd);
            }

            // 第二步：写 concat 列表文件
            File concatList = new File(chapterDir, "concat_list.txt");
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(concatList), StandardCharsets.UTF_8))) {
                for (File tf : tempFiles) {
                    pw.println("file '" + tf.getAbsolutePath().replace("\\", "/") + "'");
                }
            }

            // 第三步：拼接所有临时视频
            File outputMp4 = new File(chapterDir, "chapter_" + chapterId + ".mp4");
            List<String> concatCmd = new ArrayList<>(Arrays.asList(
                    "ffmpeg", "-y",
                    "-f", "concat",
                    "-safe", "0",
                    "-i", concatList.getAbsolutePath(),
                    "-c", "copy",
                    outputMp4.getAbsolutePath()
            ));

            int exitCode = runFfmpeg(concatCmd);

            // 清理临时文件
            for (File tf : tempFiles) {
                tf.delete();
            }
            concatList.delete();

            if (exitCode == 0) {
                return "/output/chapter_" + chapterId + "/chapter_" + chapterId + ".mp4";
            }
        } catch (Exception e) {
            // FFmpeg 失败时清理临时文件
            for (File tf : tempFiles) {
                tf.delete();
            }
            throw e;
        }

        return null;
    }

    /**
     * 执行 FFmpeg 命令，返回退出码
     */
    private int runFfmpeg(List<String> cmd) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        // 读取输出防止进程阻塞
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // 静默消费输出
            }
        }

        boolean finished = process.waitFor(120, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return -1;
        }
        return process.exitValue();
    }

    private boolean checkFfmpeg() {
        try {
            ProcessBuilder pb = new ProcessBuilder("ffmpeg", "-version");
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== HTML 播放器生成（视频合成失败时的回退方案）====================

    private void generatePlayerHtml(File file, List<StoryboardScene> scenes, Long chapterId) throws Exception {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html lang=\"zh-CN\">\n<head>\n");
        html.append("<meta charset=\"UTF-8\">\n");
        html.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("<title>AI漫剧 - 第").append(scenes.isEmpty() ? "1" : scenes.get(0).getChapterId()).append("话</title>\n");
        html.append("<style>\n");
        html.append("  * { margin: 0; padding: 0; box-sizing: border-box; }\n");
        html.append("  body { background: #0a0a0a; color: #eee; font-family: 'Microsoft YaHei', sans-serif; display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 100vh; }\n");
        html.append("  .container { max-width: 1024px; width: 100%; padding: 20px; }\n");
        html.append("  .scene { display: none; text-align: center; }\n");
        html.append("  .scene.active { display: block; animation: fadeIn 0.8s ease; }\n");
        html.append("  @keyframes fadeIn { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }\n");
        html.append("  .scene img { max-width: 100%; height: auto; border-radius: 12px; box-shadow: 0 8px 32px rgba(0,0,0,0.5); }\n");
        html.append("  .info { margin-top: 24px; }\n");
        html.append("  .narration { font-size: 18px; color: #aaa; margin-bottom: 12px; font-style: italic; }\n");
        html.append("  .dialogue { font-size: 24px; color: #ffd700; margin-bottom: 8px; }\n");
        html.append("  .character { font-size: 16px; color: #888; }\n");
        html.append("  .progress-bar { width: 100%; height: 6px; background: #333; border-radius: 3px; margin: 20px 0; overflow: hidden; }\n");
        html.append("  .progress-fill { height: 100%; background: linear-gradient(90deg, #4A90D9, #9B59B6); transition: width 0.3s ease; border-radius: 3px; }\n");
        html.append("  .controls { display: flex; gap: 12px; justify-content: center; margin-top: 20px; }\n");
        html.append("  .controls button { padding: 10px 28px; font-size: 16px; border: none; border-radius: 8px; cursor: pointer; transition: all 0.3s; }\n");
        html.append("  .btn-play { background: #4A90D9; color: white; }\n");
        html.append("  .btn-play:hover { background: #357ABD; }\n");
        html.append("  .btn-pause { background: #E8734A; color: white; }\n");
        html.append("  .btn-pause:hover { background: #C9603A; }\n");
        html.append("  .btn-prev, .btn-next { background: #444; color: white; }\n");
        html.append("  .btn-prev:hover, .btn-next:hover { background: #555; }\n");
        html.append("</style>\n</head>\n<body>\n");
        html.append("<div class=\"container\">\n");
        html.append("  <h2 style=\"text-align:center; margin-bottom:20px; color:#ffd700;\">AI漫剧播放器</h2>\n");
        html.append("  <div class=\"progress-bar\"><div class=\"progress-fill\" id=\"progressFill\" style=\"width:0%\"></div></div>\n");
        html.append("  <div id=\"sceneContainer\"></div>\n");
        html.append("  <div class=\"controls\">\n");
        html.append("    <button class=\"btn-prev\" onclick=\"prevScene()\">◀ 上一幕</button>\n");
        html.append("    <button class=\"btn-play\" id=\"btnPlay\" onclick=\"togglePlay()\">▶ 播放</button>\n");
        html.append("    <button class=\"btn-next\" onclick=\"nextScene()\">下一幕 ▶</button>\n");
        html.append("  </div>\n");
        html.append("</div>\n");

        html.append("<script>\n");
        html.append("  var scenes = [];\n");
        html.append("  var currentScene = 0;\n");
        html.append("  var playing = false;\n");
        html.append("  var timer = null;\n");
        html.append("  var audioElement = null;\n");

        for (int i = 0; i < scenes.size(); i++) {
            StoryboardScene scene = scenes.get(i);
            String imgUrl = scene.getImageUrl() != null ? scene.getImageUrl() : "";
            String audioUrl = scene.getAudioUrl() != null ? scene.getAudioUrl() : "";
            html.append("  scenes.push({");
            html.append("    imageUrl: '").append(escapeJs(imgUrl)).append("',");
            html.append("    audioUrl: '").append(escapeJs(audioUrl)).append("',");
            html.append("    narration: '").append(escapeJs(scene.getNarration() != null ? scene.getNarration() : "")).append("',");
            html.append("    dialogue: '").append(escapeJs(scene.getDialogue() != null ? scene.getDialogue() : "")).append("',");
            html.append("    character: '").append(escapeJs(scene.getCharacterName() != null ? scene.getCharacterName() : "")).append("',");
            html.append("    duration: ").append(scene.getDuration() != null ? scene.getDuration() * 1000 : 5000);
            html.append("  });\n");
        }

        html.append("\n  function renderScene(index) {\n");
        html.append("    if (index < 0 || index >= scenes.length) return;\n");
        html.append("    var s = scenes[index];\n");
        html.append("    var html = '<div class=\"scene active\">';\n");
        html.append("    html += '<img src=\"' + s.imageUrl + '\" alt=\"Scene ' + (index + 1) + '\">';\n");
        html.append("    html += '<div class=\"info\">';\n");
        html.append("    html += '<div class=\"narration\">' + s.narration + '</div>';\n");
        html.append("    html += '<div class=\"dialogue\">' + s.dialogue + '</div>';\n");
        html.append("    html += '<div class=\"character\">—— ' + s.character + ' · 第' + (index + 1) + '幕</div>';\n");
        html.append("    html += '</div></div>';\n");
        html.append("    document.getElementById('sceneContainer').innerHTML = html;\n");
        html.append("    document.getElementById('progressFill').style.width = ((index + 1) / scenes.length * 100) + '%';\n");
        html.append("  }\n");
        html.append("\n  function playScene() {\n");
        html.append("    if (currentScene >= scenes.length) { stopPlay(); return; }\n");
        html.append("    renderScene(currentScene);\n");
        html.append("    var s = scenes[currentScene];\n");
        html.append("    if (s.audioUrl) {\n");
        html.append("      if (audioElement) { audioElement.pause(); }\n");
        html.append("      audioElement = new Audio(s.audioUrl);\n");
        html.append("      audioElement.play().catch(function(){});\n");
        html.append("    }\n");
        html.append("    timer = setTimeout(function() { currentScene++; playScene(); }, s.duration);\n");
        html.append("  }\n");
        html.append("\n  function stopPlay() {\n");
        html.append("    playing = false;\n");
        html.append("    if (timer) { clearTimeout(timer); timer = null; }\n");
        html.append("    if (audioElement) { audioElement.pause(); }\n");
        html.append("    document.getElementById('btnPlay').textContent = '▶ 播放';\n");
        html.append("  }\n");
        html.append("\n  function togglePlay() {\n");
        html.append("    if (playing) { stopPlay(); }\n");
        html.append("    else { playing = true; document.getElementById('btnPlay').textContent = '⏸ 暂停'; playScene(); }\n");
        html.append("  }\n");
        html.append("\n  function nextScene() {\n");
        html.append("    stopPlay();\n");
        html.append("    currentScene = Math.min(currentScene + 1, scenes.length - 1);\n");
        html.append("    renderScene(currentScene);\n");
        html.append("  }\n");
        html.append("\n  function prevScene() {\n");
        html.append("    stopPlay();\n");
        html.append("    currentScene = Math.max(currentScene - 1, 0);\n");
        html.append("    renderScene(currentScene);\n");
        html.append("  }\n");
        html.append("\n  renderScene(0);\n");
        html.append("</script>\n</body>\n</html>");

        try (OutputStream os = new FileOutputStream(file)) {
            os.write(html.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String escapeJs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

}
