package com.demo.comicdrama.service.ai;

import com.demo.comicdrama.common.GraphicsHelper;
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

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ImageGenerator {

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    @Autowired
    private GenerationTaskMapper generationTaskMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${mock.ai.image-delay:1500}")
    private long imageDelay;

    private final TaskUpdater taskUpdater;

    public ImageGenerator(TaskUpdater taskUpdater) {
        this.taskUpdater = taskUpdater;
    }

    @Async
    public void generateImages(Long chapterId, Long taskId) {
        try {
            List<StoryboardScene> scenes = storyboardSceneMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId)
                            .eq(StoryboardScene::getStatus, StatusEnum.PENDING)
                            .orderByAsc(StoryboardScene::getSceneOrder));

            File dir = new File(uploadDir, "images");
            if (!dir.exists()) {
                dir.mkdirs();
            }

            for (StoryboardScene scene : scenes) {
                scene.setStatus(StatusEnum.SCENE_GENERATING_IMAGE);
                storyboardSceneMapper.updateById(scene);

                Thread.sleep(imageDelay);

                String fileName = "scene_" + scene.getId() + ".png";
                File imageFile = new File(dir, fileName);
                generatePlaceholderPng(scene, imageFile);

                scene.setImageUrl("/uploads/images/" + fileName);
                scene.setStatus(StatusEnum.SCENE_IMAGE_DONE);
                storyboardSceneMapper.updateById(scene);

                GenerationTask task = generationTaskMapper.selectById(taskId);
                if (task != null) {
                    taskUpdater.updateProgress(taskId, task.getCompletedSteps() + 1, task.getTotalSteps(), "image");
                }

                Map<String, Object> progressMsg = new HashMap<>();
                progressMsg.put("type", "image");
                progressMsg.put("chapterId", chapterId);
                progressMsg.put("sceneId", scene.getId());
                progressMsg.put("status", StatusEnum.SCENE_IMAGE_DONE);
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
            taskUpdater.markFailed(taskId, "图片生成失败: " + e.getMessage());
        }
    }

    private void generatePlaceholderPng(StoryboardScene scene, File file) throws Exception {
        int w = 1024, h = 1024;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        // 抗锯齿
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int idx = (int) ((scene.getSceneOrder() - 1) % GraphicsHelper.SCENE_COLORS.length);
        Color color = GraphicsHelper.SCENE_COLORS[idx];

        // 背景渐变
        GradientPaint bgGrad = new GradientPaint(0, 0,
                new Color(color.getRed(), color.getGreen(), color.getBlue(), 50),
                w, h,
                new Color(color.getRed(), color.getGreen(), color.getBlue(), 15));
        g.setPaint(bgGrad);
        g.fillRect(0, 0, w, h);

        // 虚线边框
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 100));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{10, 5}, 0));
        g.drawRoundRect(50, 50, w - 100, h - 100, 16, 16);

        // 中心形状 - 根据索引画不同形状
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
        int cx = w / 2, cy = 380;
        switch (idx % 8) {
            case 0: // 圆形
                g.fillOval(cx - 180, cy - 180, 360, 360);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(3));
                g.drawOval(cx - 140, cy - 140, 280, 280);
                break;
            case 1: // 圆角矩形
                g.fillRoundRect(cx - 200, cy - 150, 400, 300, 40, 40);
                break;
            case 2: // 椭圆
                g.fillOval(cx - 220, cy - 150, 440, 300);
                break;
            case 3: // 三角形
                g.fillPolygon(new int[]{cx, cx + 240, cx - 240}, new int[]{cy - 170, cy + 160, cy + 160}, 3);
                break;
            case 4: // 菱形
                g.fillPolygon(new int[]{cx, cx + 170, cx, cx - 170}, new int[]{cy - 170, cy, cy + 170, cy}, 4);
                break;
            case 5: // 五角星
                    g.fill(GraphicsHelper.createStar(cx, cy, 180, 70, 5));
                    break;
                case 6: // 心形
                    g.fill(GraphicsHelper.createHeart(cx, cy, 180));
                    break;
                case 7: // 六边形
                    g.fill(GraphicsHelper.createRegularPolygon(cx, cy, 180, 6));
                    break;
        }

        // 场景描述文字
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 22));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 200));
        String desc = scene.getSceneDescription() != null ? scene.getSceneDescription() : "Scene " + scene.getSceneOrder();
        List<String> lines = GraphicsHelper.wrapText(desc, 36);
        FontMetrics fm = g.getFontMetrics();
        int y = 680;
        for (String line : lines) {
            int textW = fm.stringWidth(line);
            g.drawString(line, (w - textW) / 2, y);
            y += 34;
        }

        // 人物名 + 分镜号
        String sub = (scene.getCharacterName() != null ? scene.getCharacterName() : "")
                + " · 第" + scene.getSceneOrder() + "幕";
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 18));
        g.setColor(new Color(150, 150, 150));
        fm = g.getFontMetrics();
        int subW = fm.stringWidth(sub);
        g.drawString(sub, (w - subW) / 2, h - 110);

        g.dispose();

        ImageIO.write(img, "PNG", file);
    }

}
