package com.demo.comicdrama.common;

import java.awt.*;
import java.awt.geom.GeneralPath;
import java.util.ArrayList;
import java.util.List;

/**
 * 共享绘图工具 —— 消除 ImageGenerator 与 MockVideoGenerator 之间的重复代码。
 */
public final class GraphicsHelper {

    private GraphicsHelper() {}

    /** 8 种场景主题色（与分镜序号对应） */
    public static final Color[] SCENE_COLORS = {
            new Color(74, 144, 217),  new Color(232, 115, 74),
            new Color(80, 184, 108),  new Color(155, 89, 182),
            new Color(231, 76, 60),   new Color(26, 188, 156),
            new Color(243, 156, 18),  new Color(52, 152, 219)
    };

    /** 绘制五角星 */
    public static Shape createStar(int cx, int cy, int outerR, int innerR, int points) {
        GeneralPath path = new GeneralPath();
        double angle = -Math.PI / 2;
        double step = Math.PI / points;
        for (int i = 0; i < points * 2; i++) {
            double r = (i % 2 == 0) ? outerR : innerR;
            double x = cx + Math.cos(angle) * r;
            double y = cy + Math.sin(angle) * r;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
            angle += step;
        }
        path.closePath();
        return path;
    }

    /** 绘制心形 */
    public static Shape createHeart(int cx, int cy, int size) {
        GeneralPath path = new GeneralPath();
        double s = size / 2.0;
        path.moveTo(cx, cy + s * 0.6);
        path.curveTo(cx - s, cy - s * 0.2, cx - s * 0.6, cy - s * 0.8, cx, cy - s * 0.3);
        path.curveTo(cx + s * 0.6, cy - s * 0.8, cx + s, cy - s * 0.2, cx, cy + s * 0.6);
        path.closePath();
        return path;
    }

    /** 绘制正多边形 */
    public static Shape createRegularPolygon(int cx, int cy, int r, int sides) {
        GeneralPath path = new GeneralPath();
        double angle = -Math.PI / 2;
        double step = 2 * Math.PI / sides;
        for (int i = 0; i < sides; i++) {
            double x = cx + Math.cos(angle) * r;
            double y = cy + Math.sin(angle) * r;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
            angle += step;
        }
        path.closePath();
        return path;
    }

    /** 按分镜序号获取几何图形（0=圆, 1=圆角矩形, 2=椭圆, 3=三角形, 4=菱形, 5=五角星, 6=心形, 7=六边形） */
    public static Shape getSceneShape(int sceneOrder, int cx, int cy) {
        int idx = (sceneOrder - 1) % 8;
        switch (idx) {
            case 0: return new java.awt.geom.Ellipse2D.Double(cx - 180, cy - 180, 360, 360);
            case 1: return new java.awt.geom.RoundRectangle2D.Double(cx - 200, cy - 150, 400, 300, 40, 40);
            case 2: return new java.awt.geom.Ellipse2D.Double(cx - 220, cy - 150, 440, 300);
            case 3: return new Polygon(new int[]{cx, cx + 240, cx - 240}, new int[]{cy - 170, cy + 160, cy + 160}, 3);
            case 4: return new Polygon(new int[]{cx, cx + 170, cx, cx - 170}, new int[]{cy - 170, cy, cy + 170, cy}, 4);
            case 5: return createStar(cx, cy, 180, 70, 5);
            case 6: return createHeart(cx, cy, 180);
            default: return createRegularPolygon(cx, cy, 180, 6);
        }
    }

    /** 中文文本折行 */
    public static List<String> wrapText(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        while (text.length() > maxChars) {
            lines.add(text.substring(0, maxChars));
            text = text.substring(maxChars);
        }
        if (!text.isEmpty()) lines.add(text);
        return lines;
    }
}
