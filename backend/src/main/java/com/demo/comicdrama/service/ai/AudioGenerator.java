package com.demo.comicdrama.service.ai;

import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.entity.GenerationTask;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AudioGenerator {

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    @Autowired
    private GenerationTaskMapper generationTaskMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${mock.ai.tts-delay:800}")
    private long ttsDelay;

    private static final int SAMPLE_RATE = 22050;
    private static final double DURATION_SECONDS = 2.5;

    private final TaskUpdater taskUpdater;

    public AudioGenerator(TaskUpdater taskUpdater) {
        this.taskUpdater = taskUpdater;
    }

    @Async
    public void generateAudio(Long chapterId, Long taskId) {
        try {
            List<StoryboardScene> scenes = storyboardSceneMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId)
                            .eq(StoryboardScene::getStatus, StatusEnum.SCENE_IMAGE_DONE)
                            .orderByAsc(StoryboardScene::getSceneOrder));

            File dir = new File(uploadDir, "audio");
            if (!dir.exists()) {
                dir.mkdirs();
            }

            for (StoryboardScene scene : scenes) {
                scene.setStatus(StatusEnum.SCENE_GENERATING_AUDIO);
                storyboardSceneMapper.updateById(scene);

                Thread.sleep(ttsDelay);

                String fileName = "scene_" + scene.getId() + ".wav";
                File audioFile = new File(dir, fileName);
                generateSimpleWav(audioFile, scene.getSceneOrder());

                scene.setAudioUrl("/uploads/audio/" + fileName);
                scene.setStatus(StatusEnum.SCENE_AUDIO_DONE);
                storyboardSceneMapper.updateById(scene);

                GenerationTask task = generationTaskMapper.selectById(taskId);
                if (task != null) {
                    taskUpdater.updateProgress(taskId, task.getCompletedSteps() + 1, task.getTotalSteps(), "audio");
                }

                Map<String, Object> progressMsg = new HashMap<>();
                progressMsg.put("type", "audio");
                progressMsg.put("chapterId", chapterId);
                progressMsg.put("sceneId", scene.getId());
                progressMsg.put("status", StatusEnum.SCENE_AUDIO_DONE);
                progressMsg.put("sceneOrder", scene.getSceneOrder());
                if (task != null) {
                    progressMsg.put("projectId", task.getProjectId());
                    progressMsg.put("progress", task.getProgress());
                    progressMsg.put("completedSteps", task.getCompletedSteps());
                    progressMsg.put("totalSteps", task.getTotalSteps());
                    ProgressWebSocket.broadcast(String.valueOf(task.getProjectId()), progressMsg);
                }
            }
        } catch (Exception e) {
            taskUpdater.markFailed(taskId, "音频生成失败: " + e.getMessage());
        }
    }

    private void generateSimpleWav(File file, int sceneOrder) throws Exception {
        double freq = 220.0 + sceneOrder * 40.0;
        int numSamples = (int) (SAMPLE_RATE * DURATION_SECONDS);
        byte[] audioData = new byte[numSamples * 2];

        for (int i = 0; i < numSamples; i++) {
            double angle = 2.0 * Math.PI * i / (SAMPLE_RATE / freq);
            double envelope = 1.0;
            double attack = 0.05 * SAMPLE_RATE;
            double release = DURATION_SECONDS * SAMPLE_RATE - 0.1 * SAMPLE_RATE;
            if (i < attack) {
                envelope = i / attack;
            } else if (i > release) {
                envelope = (numSamples - i) / (numSamples - release);
            }
            short val = (short) (envelope * Short.MAX_VALUE * 0.5 * Math.sin(angle));
            audioData[i * 2] = (byte) (val & 0xFF);
            audioData[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }

        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        ByteArrayInputStream bais = new ByteArrayInputStream(audioData);
        AudioInputStream ais = new AudioInputStream(bais, format, numSamples);
        AudioSystem.write(ais, AudioFileFormat.Type.WAVE, file);
        ais.close();
    }

}
