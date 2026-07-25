package com.aiagent.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.stereotype.Service;

@Service
public class NewsService {

    public static final List<String> TOPICS = Arrays.asList(
        "科技", "财经", "体育", "娱乐", "健康",
        "教育", "国际", "国内", "汽车", "房产"
    );

    private static final Map<String, List<String>> NEWS_DATABASE = new HashMap<>();
    
    static {
        NEWS_DATABASE.put("科技", Arrays.asList(
            "人工智能大模型技术突破，性能提升30%",
            "全球首款量子计算机商用化，计算速度指数级增长",
            "5G网络覆盖率突破90%，智慧城市建设加速",
            "新能源汽车销量创历史新高，市场份额持续扩大",
            "VR/AR技术在教育领域应用取得重大进展",
            "区块链技术在供应链管理中成功应用",
            "可穿戴设备监测健康数据准确度提升",
            "6G技术研发启动，预计2030年商用"
        ));
        
        NEWS_DATABASE.put("财经", Arrays.asList(
            "A股三大指数集体上涨，成交量突破万亿",
            "央行宣布降息0.25个百分点，刺激经济增长",
            "房地产市场回暖，一线城市交易量回升",
            "黄金价格创新高，避险情绪升温",
            "人民币汇率保持稳定，国际支付占比提升",
            "新兴市场投资机会增加，外资持续流入",
            "新能源产业融资规模创历史新高",
            "消费升级趋势明显，高端品牌热销"
        ));
        
        NEWS_DATABASE.put("体育", Arrays.asList(
            "世界杯预选赛中国队取得关键胜利",
            "NBA总决赛上演精彩对决，收视率创新高",
            "奥运会倒计时一周年，各项筹备工作就绪",
            "网球大满贯赛事中国选手闯入四强",
            "马拉松赛事报名人数创新高，全民健身热情高涨",
            "电子竞技正式成为亚运会比赛项目",
            "冰雪运动普及推广，冬奥会遗产持续发挥作用",
            "足球俱乐部青训体系建设取得重要进展"
        ));
        
        NEWS_DATABASE.put("娱乐", Arrays.asList(
            "春节档票房突破100亿，多部国产大片佳作云集",
            "热门综艺节目收视率破纪录，话题讨论度爆表",
            "华语音乐在国际舞台取得突破性成绩",
            "国产动漫作品获得国际大奖，文化出海加速",
            "线上演唱会观看人数创新高，互动形式多样化",
            "短视频平台用户增长迅速，内容创作持续活跃",
            "文化IP衍生产品热销，产业链不断完善",
            "新生代演员崭露头角，影视行业蓬勃发展"
        ));
        
        NEWS_DATABASE.put("健康", Arrays.asList(
            "新型疫苗研发成功，防护效果显著提升",
            "健康生活方式理念深入人心，运动健身成为风尚",
            "中医药在疾病治疗中发挥独特作用",
            "心理健康服务体系建设加速推进",
            "营养健康知识普及，居民健康素养提升",
            "远程医疗服务覆盖范围扩大，看病更便捷",
            "癌症早诊早治取得重要进展，治愈率提升",
            "老年健康服务体系不断完善"
        ));
        
        NEWS_DATABASE.put("教育", Arrays.asList(
            "双减政策实施成效显著，学生负担有效减轻",
            "在线教育平台发展迅速，优质资源共享",
            "职业教育改革深入推进，产教融合加深",
            "高校科技创新成果转化取得重要突破",
            "基础教育优质均衡发展，教育公平持续推进",
            "终身学习体系建设加快，学习型社会建设",
            "教师队伍建设加强，师资水平整体提升",
            "国际教育交流合作深化，留学选择多样化"
        ));
        
        NEWS_DATABASE.put("国际", Arrays.asList(
            "全球气候变化峰会达成重要共识",
            "区域经济一体化进程加速，贸易便利化提升",
            "全球疫苗接种持续推进，疫情防控进入新阶段",
            "国际科技合作项目取得重要进展",
            "文化交流活动丰富多彩，文明互鉴加深",
            "全球供应链重构，区域合作加强",
            "新兴经济体在国际事务中发挥更大作用",
            "国际旅游市场逐步恢复，人员往来增多"
        ));
        
        NEWS_DATABASE.put("国内", Arrays.asList(
            "十四五规划实施取得良好开局",
            "乡村振兴战略深入推进，农村面貌焕然一新",
            "高铁网络建设加速，交通更加便捷",
            "生态文明建设成效显著，绿色发展理念深入人心",
            "数字经济快速发展，赋能各行各业转型升级",
            "民生保障持续改善，人民生活品质提升",
            "科技创新能力持续增强，重大成果不断涌现",
            "区域协调发展取得新进展，发展格局优化"
        ));
        
        NEWS_DATABASE.put("汽车", Arrays.asList(
            "新能源汽车销量突破历史新高",
            "智能网联汽车技术取得重大突破",
            "自主品牌汽车市场份额持续提升",
            "汽车出口量快速增长，国际竞争力增强",
            "充电基础设施建设加速，新能源汽车使用更便利",
            "汽车产业链供应链优化升级",
            "自动驾驶技术测试范围扩大",
            "汽车以旧换新政策刺激消费增长"
        ));
        
        NEWS_DATABASE.put("房产", Arrays.asList(
            "房地产市场平稳健康发展，调控政策精准施策",
            "保障性住房建设加快，住房保障体系完善",
            "住房租赁市场规范发展，租房居住更安心",
            "城市更新改造项目有序推进",
            "绿色建筑比例提升，居住品质改善",
            "物业服务水平不断提高",
            "房地产数字化转型加速",
            "二手房交易便利化措施出台"
        ));
    }

    private final Random random = new Random();

    public List<String> getAvailableTopics() {
        return new ArrayList<>(TOPICS);
    }

    public String getNews(String topic) {
        StringBuilder sb = new StringBuilder();
        
        if (!NEWS_DATABASE.containsKey(topic)) {
            sb.append("📰 话题 \"").append(topic).append("\" 暂未收录\n\n");
            sb.append("您可以尝试以下热门话题：\n");
            for (String t : TOPICS) {
                sb.append("• ").append(t).append("\n");
            }
            return sb.toString();
        }
        
        List<String> topicNews = NEWS_DATABASE.get(topic);
        int newsCount = Math.min(5, topicNews.size());
        
        sb.append("📰 ").append(topic).append(" 热点新闻\n");
        sb.append("═══════════════════════════\n\n");
        
        for (int i = 0; i < newsCount; i++) {
            String news = topicNews.get(i);
            sb.append(i + 1).append(". ").append(news).append("\n\n");
            
            String summary = generateSummary(news);
            String keywords = extractKeywords(news);
            
            sb.append("   摘要：").append(summary).append("\n");
            sb.append("   关键词：").append(keywords).append("\n\n");
        }
        
        sb.append("📅 发布时间：").append(getCurrentTime()).append("\n");
        sb.append("💡 提示：您可以继续询问其他话题的新闻哦！");
        
        return sb.toString();
    }

    public String getHotNews() {
        StringBuilder sb = new StringBuilder();
        sb.append("🔥 今日热点新闻\n");
        sb.append("═══════════════════════════\n\n");
        
        List<String> hotTopics = new ArrayList<>(TOPICS);
        java.util.Collections.shuffle(hotTopics);
        hotTopics = hotTopics.subList(0, 3);
        
        for (String topic : hotTopics) {
            List<String> topicNews = NEWS_DATABASE.get(topic);
            if (topicNews != null && !topicNews.isEmpty()) {
                String news = topicNews.get(random.nextInt(topicNews.size()));
                sb.append("【").append(topic).append("】").append(news).append("\n\n");
            }
        }
        
        sb.append("📅 发布时间：").append(getCurrentTime()).append("\n");
        sb.append("💡 提示：想了解更多新闻，请告诉我您感兴趣的话题！");
        
        return sb.toString();
    }

    public String extractKeywords(String news) {
        List<String> keywords = new ArrayList<>();
        
        if (news.contains("科技") || news.contains("技术") || news.contains("互联网")) {
            keywords.add("科技创新");
        }
        if (news.contains("经济") || news.contains("市场") || news.contains("投资")) {
            keywords.add("财经资讯");
        }
        if (news.contains("体育") || news.contains("运动") || news.contains("比赛")) {
            keywords.add("体育赛事");
        }
        if (news.contains("娱乐") || news.contains("音乐") || news.contains("电影")) {
            keywords.add("娱乐八卦");
        }
        if (news.contains("健康") || news.contains("医疗") || news.contains("医药")) {
            keywords.add("健康生活");
        }
        if (news.contains("教育") || news.contains("学习") || news.contains("学校")) {
            keywords.add("教育新闻");
        }
        if (news.contains("汽车") || news.contains("新能源")) {
            keywords.add("汽车产业");
        }
        if (news.contains("房产") || news.contains("房子")) {
            keywords.add("房产动态");
        }
        
        if (keywords.isEmpty()) {
            keywords.add("热点新闻");
            keywords.add("实时资讯");
        }
        
        return String.join("、", keywords);
    }

    private String generateSummary(String news) {
        if (news.length() <= 30) {
            return news;
        }
        
        String summary = news.substring(0, Math.min(40, news.length()));
        if (!summary.endsWith("。") && !summary.endsWith("！") && !summary.endsWith("？")) {
            summary += "...";
        }
        return summary;
    }

    private String getCurrentTime() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm");
        return LocalDateTime.now().format(formatter);
    }
}
