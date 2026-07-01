package com.demo.comicdrama.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ScriptGenerator {

    @Autowired
    private StoryboardSceneMapper storyboardSceneMapper;

    public List<StoryboardScene> generateScript(String outline, String style, Long chapterId) {
        List<StoryboardScene> scenes = new ArrayList<>();

        String[][] sceneData = {
            {"云雾缭绕的仙山，一位白衣少年站在山门前，眼中闪烁着坚定的光芒",
             "林尘",
             "这里就是太虚门的山门吗？我终于来了！",
             "少年林尘历经千辛万苦，终于来到了传说中的修仙圣地——太虚门。",
             "A misty immortal mountain, a young man in white robes stands before the grand mountain gate, eyes shining with determination, Chinese ink wash painting style",
             "A misty immortal mountain shrouded in clouds, white-robed young cultivator standing before an ancient towering gate, sunrise lighting, cinematic composition, ethereal atmosphere"},

            {"少年盘坐在灵石上修炼，周身灵气如漩涡般涌动，天地灵气不断涌入体内",
             "林尘",
             "（闭目凝神，心中默念口诀）天地灵气，汇聚吾身！",
             "来到太虚门后，林尘废寝忘食地修炼，展现出惊人的天赋。",
             "A young cultivator sitting cross-legged on a spirit stone, spiritual energy swirling around him like a vortex, mystical blue aura, cinematic lighting",
             "Young cultivator meditating on a glowing spirit stone, swirling spiritual energy vortex in blue and gold, dynamic energy flow, mystical atmosphere"},

            {"一位白发苍苍的老者出现在林尘面前，手中拿着一卷古朴的玉简",
             "玄清真人",
             "林尘，我看你根骨奇佳，今日便传你《太虚剑诀》，望你勤加修炼，莫负师恩。",
             "太虚门掌门玄清真人看中了林尘的资质，决定亲自传授仙法。",
             "An elderly immortal master with white hair and beard, holding a glowing jade scroll, imparting wisdom to a young disciple, majestic atmosphere",
             "Wise elderly immortal master with flowing white beard, presenting a luminous jade scroll to a kneeling young disciple, ancient temple interior, ray of divine light"},

            {"瀑布如银河倾泻而下，少年在瀑布下的巨石上挥舞长剑，剑光与水花交织",
             "林尘",
             "太虚剑诀第一式——破云！",
             "林尘日夜苦练太虚剑诀，在瀑布的冲刷下磨炼剑意。",
             "A young swordsman practicing sword under a majestic waterfall, water splashing, sword gleam cutting through mist, dramatic lighting",
             "Young cultivator swinging a gleaming sword under a massive waterfall, water droplets frozen in air, sword energy visible as blue light trails, powerful and dynamic"},

            {"密林中突然窜出一只巨大的妖兽，通体漆黑，眼中闪烁着血红色的光芒",
             "林尘",
             "这是……三阶妖兽黑风狼！",
             "林尘外出历练时遭遇妖兽袭击，一场生死之战即将展开。",
             "A giant demon wolf with black fur and glowing red eyes emerging from a dark forest, menacing atmosphere, cinematic horror style",
             "Massive demonic black wolf with crimson glowing eyes bursting from shadowy forest, cracked ground, dark energy aura, intense confrontation scene"},

            {"林尘纵身跃起，手中长剑绽放出耀眼的金色剑芒，一剑斩向妖兽",
             "林尘",
             "太虚剑诀——斩妖！",
             "危机关头，林尘激发全部潜力，施展出太虚剑诀中的必杀技。",
             "A young cultivator leaping into the air, golden sword energy bursting from his blade, slashing down at a demon beast, epic battle scene",
             "Young cultivator airborne, massive golden sword energy beam descending, demon beast being struck, explosion of light particles, epic battle cinematography"},

            {"妖兽倒下后，地上出现一个散发五彩光芒的古老宝盒",
             "林尘",
             "这是……上古神器——太虚镜！",
             "击败妖兽后，林尘意外获得了失落已久的太虚镜，命运的齿轮开始转动。",
             "A glowing ancient treasure box radiating five-colored divine light on the ground, magical artifact emerging, mystical atmosphere",
             "Ancient ornate treasure box on the ground radiating prismatic five-colored light, a mystical mirror artifact floating above it, divine energy particles, wondrous discovery"},

            {"林尘脚踏飞剑，衣袂飘飘，迎着朝阳飞向远方，身后是连绵的仙山",
             "林尘",
             "修仙之路漫漫，这才是开始！",
             "获得神器的林尘，踏上了更加广阔的修仙之旅，前方有无限的可能。",
             "A young cultivator riding a flying sword through the clouds at sunrise, robe flowing in the wind, majestic mountain scenery below, hopeful atmosphere",
             "Young cultivator standing on a flying sword soaring through golden clouds at sunrise, robes billowing, majestic mountain range below, birds flying alongside, hopeful and epic journey ahead"}
        };

        for (int i = 0; i < sceneData.length; i++) {
            StoryboardScene scene = new StoryboardScene();
            scene.setChapterId(chapterId);
            scene.setSceneOrder(i + 1);
            scene.setSceneDescription(sceneData[i][0]);
            scene.setCharacterName(sceneData[i][1]);
            scene.setDialogue(sceneData[i][2]);
            scene.setNarration(sceneData[i][3]);
            scene.setImagePrompt(sceneData[i][4]);
            scene.setDuration(5.0);
            scene.setStatus("PENDING");
            storyboardSceneMapper.insert(scene);
            scenes.add(scene);
        }

        return scenes;
    }
}
