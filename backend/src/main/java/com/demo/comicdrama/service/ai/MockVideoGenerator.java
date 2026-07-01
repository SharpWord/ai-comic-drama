package com.demo.comicdrama.service.ai;

import com.demo.comicdrama.common.GraphicsHelper;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.entity.StoryboardScene;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Mock 文生视频实现 —— 无 API Key 时的本地模拟。
 * 用 Java Graphics2D 逐帧绘制动画 → FFmpeg 编码为 MP4。
 * 与真实 API 效果不同，但可用于无网络环境测试完整流程。
 */
@Service
@ConditionalOnProperty(name = "app.ai-mode", havingValue = "mock", matchIfMissing = true)
public class MockVideoGenerator implements AIVideoGenerator {

    private static final Logger log = LoggerFactory.getLogger(MockVideoGenerator.class);

    private static final AtomicLong TASK_ID_SEQ = new AtomicLong(0);

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public String submitVideoTask(StoryboardScene scene, Long chapterId) {
        String taskId = "mock-video-" + TASK_ID_SEQ.incrementAndGet();
        log.info("Mock 文生视频任务已创建: taskId={} sceneId={}", taskId, scene.getId());

        executor.submit(() -> {
            try {
                generateMockVideo(scene, chapterId, taskId);
            } catch (Exception e) {
                log.error("Mock 视频生成失败", e);
            }
        });

        return taskId;
    }

    @Override
    public String queryTaskStatus(String taskId) {
        // Mock 模式下检查视频文件是否已生成
        String videoPath = uploadDir + "/videos/" + taskId + ".mp4";
        File videoFile = new File(videoPath);
        if (videoFile.exists()) {
            return StatusEnum.API_SUCCESS;
        }
        return StatusEnum.API_PROCESSING;
    }

    @Override
    public VideoTaskResult getTaskResult(String taskId) {
        String status = queryTaskStatus(taskId);
        if (StatusEnum.API_SUCCESS.equals(status)) {
            String localPath = uploadDir + "/videos/" + taskId + ".mp4";
            return VideoTaskResult.success("file://" + new File(localPath).getAbsolutePath());
        }
        return VideoTaskResult.processing();
    }

    @Override
    public String downloadVideo(String videoUrl, String savePath) {
        // Mock 模式：视频已生成本地文件，直接复制
        if (videoUrl.startsWith("file://")) {
            String srcPath = videoUrl.substring(7);
            File srcFile = new File(srcPath);
            File dstFile = new File(savePath);
            if (srcFile.exists()) {
                try {
                    java.nio.file.Files.copy(srcFile.toPath(), dstFile.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    return savePath;
                } catch (Exception e) {
                    log.error("Mock 视频复制失败", e);
                }
            }
        }
        return null;
    }

    /**
     * 生成模拟视频：逐帧绘制带移动效果的动画，FFmpeg 编码为 MP4。
     */
    private void generateMockVideo(StoryboardScene scene, Long chapterId, String taskId) throws Exception {
        File videoDir = new File(uploadDir, "videos");
        if (!videoDir.exists()) videoDir.mkdirs();

        File framesDir = new File(videoDir, "frames_" + taskId);
        if (!framesDir.exists()) framesDir.mkdirs();

        int w = 1024, h = 1024;
        int totalFrames = 60;      // 60 帧 @ 12fps = 5 秒
        int fps = 12;

        int idx = (int) ((scene.getSceneOrder() - 1) % GraphicsHelper.SCENE_COLORS.length);
        Color color = GraphicsHelper.SCENE_COLORS[idx];

        // 绘制每一帧
        for (int frame = 0; frame < totalFrames; frame++) {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // 背景渐变
            GradientPaint bgGrad = new GradientPaint(0, 0,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 50),
                    w, h,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 15));
            g.setPaint(bgGrad);
            g.fillRect(0, 0, w, h);

            // 中心形状 —— 带位移动画
            double progress = (double) frame / totalFrames;
            double bounce = Math.sin(progress * Math.PI * 2) * 30;
            int cx = w / 2;
            int cy = 380 + (int) bounce;

            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
            switch (idx % 8) {
                case 0: g.fillOval(cx - 180, cy - 180, 360, 360); break;
                case 1: g.fillRoundRect(cx - 200, cy - 150, 400, 300, 40, 40); break;
                case 2: g.fillOval(cx - 220, cy - 150, 440, 300); break;
                case 3:
                    g.fillPolygon(new int[]{cx, cx + 240, cx - 240},
                            new int[]{cy - 170, cy + 160, cy + 160}, 3); break;
                case 4:
                    g.fillPolygon(new int[]{cx, cx + 170, cx, cx - 170},
                            new int[]{cy - 170, cy, cy + 170, cy}, 4); break;
                case 5: g.fill(GraphicsHelper.createStar(cx, cy, 180, 70, 5)); break;
                case 6: g.fill(GraphicsHelper.createHeart(cx, cy, 180)); break;
                case 7: g.fill(GraphicsHelper.createRegularPolygon(cx, cy, 180, 6)); break;
            }

            // 淡入效果：前 10 帧从透明到不透明
            float alpha = Math.min(1.0f, frame / 10.0f);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

            // 场景描述文字
            g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 22));
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 200));
            String desc = scene.getSceneDescription() != null ? scene.getSceneDescription() : "Scene " + scene.getSceneOrder();
            java.util.List<String> lines = GraphicsHelper.wrapText(desc, 36);
            FontMetrics fm = g.getFontMetrics();
            int y = 680;
            for (String line : lines) {
                int textW = fm.stringWidth(line);
                g.drawString(line, (w - textW) / 2, y);
                y += 34;
            }

            // 分镜号
            String sub = (scene.getCharacterName() != null ? scene.getCharacterName() : "")
                    + " · 第" + scene.getSceneOrder() + "幕";
            g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 18));
            g.setColor(new Color(150, 150, 150));
            g.drawString(sub, (w - fm.stringWidth(sub)) / 2, h - 110);

            g.dispose();

            // 保存帧图片
            File frameFile = new File(framesDir, String.format("frame_%04d.png", frame));
            ImageIO.write(img, "PNG", frameFile);
        }

        // FFmpeg 编码为 MP4
        File outputVideo = new File(videoDir, taskId + ".mp4");
        ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg", "-y",
                "-framerate", String.valueOf(fps),
                "-i", new File(framesDir, "frame_%04d.png").getAbsolutePath(),
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                "-vf", "pad=1024:1024:(ow-iw)/2:(oh-ih)/2",
                outputVideo.getAbsolutePath()
        );
        pb.redirectErrorStream(true);
        Process process = pb.start();
        java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getInputStream()));
        while (reader.readLine() != null) { /* consume output */ }
        boolean finished = process.waitFor(120, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
        }

        // 清理帧图片
        for (File f : framesDir.listFiles()) f.delete();
        framesDir.delete();

        log.info("Mock 视频生成完成: {} ({} bytes)", outputVideo.getAbsolutePath(), outputVideo.length());
    }

}
