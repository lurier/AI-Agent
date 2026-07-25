package com.aiagent.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WeatherService {

    private static final Logger logger = LoggerFactory.getLogger(WeatherService.class);

    @Value("${tianqi.api.key}")
    private String apiKey;

    private static final String WEATHER_URL = "https://api.seniverse.com/v3/weather/now.json";

    public String getWeather(String city) {
        System.out.println("\n======================================");
        System.out.println("【天气查询开始】");
        System.out.println("查询城市: " + city);
        try {
            RestTemplate restTemplate = new RestTemplate();

            String weatherUrl = WEATHER_URL + "?location=" + city + "&key=" + apiKey + "&language=zh-Hans&unit=c";
            System.out.println("查询URL: " + weatherUrl);
            logger.info("查询天气 URL: {}", weatherUrl);

            String response = restTemplate.getForObject(weatherUrl, String.class);
            logger.info("天气响应：{}", response);

            if (response == null) {
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】无法获取天气数据");
                System.out.println("======================================\n");
                return "天气查询失败：无法获取天气数据";
            }

            if (response.contains("\"results\"")) {
                String result = parseWeatherResponse(response, city);
                System.out.println("【查询结果】成功");
                System.out.println("======================================\n");
                return result;
            } else if (response.contains("\"status\"")) {
                int statusStart = response.indexOf("\"status\"");
                int statusEnd = response.indexOf("\"", statusStart + 10);
                String status = response.substring(statusStart + 10, statusEnd);
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】API 返回状态: " + status);
                System.out.println("======================================\n");
                return "天气查询失败：API 状态 " + status;
            } else if (response.contains("\"error\"")) {
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】API 返回错误");
                System.out.println("======================================\n");
                return "天气查询失败：API 返回错误";
            }
        } catch (Exception e) {
            logger.error("天气查询异常", e);
            System.out.println("【查询结果】失败");
            System.out.println("【失败原因】" + e.getMessage());
            System.out.println("======================================\n");
            return "天气查询失败：" + e.getMessage();
        }

        System.out.println("【查询结果】失败");
        System.out.println("【失败原因】未找到城市天气信息");
        System.out.println("======================================\n");
        return "未找到 \"" + city + "\" 的天气信息，请检查城市名称是否正确";
    }

    private String parseWeatherResponse(String response, String city) {
        StringBuilder sb = new StringBuilder();
        sb.append("📍 ").append(city).append("天气\n\n");

        String weatherText = "";
        String temperature = "";
        String updateTime = "";

        try {
            logger.info("解析天气响应: {}", response);

            if (response.contains("\"now\"")) {
                int nowStart = response.indexOf("\"now\"");
                int braceStart = response.indexOf("{", nowStart);
                int braceEnd = findMatchingBrace(response, braceStart);
                if (braceStart != -1 && braceEnd != -1) {
                    String nowContent = response.substring(braceStart, braceEnd + 1);
                    logger.info("now 内容: {}", nowContent);

                    if (nowContent.contains("\"text\"")) {
                        int textStart = nowContent.indexOf("\"text\":\"") + 8;
                        int textEnd = nowContent.indexOf("\"", textStart);
                        if (textStart > 7 && textEnd > textStart) {
                            weatherText = nowContent.substring(textStart, textEnd);
                            sb.append("☁️ 天气：").append(weatherText).append("\n");
                        }
                    }

                    if (nowContent.contains("\"temperature\":\"")) {
                        int tempIndex = nowContent.indexOf("\"temperature\":\"") + 15;
                        int tempEnd = nowContent.indexOf("\"", tempIndex);
                        if (tempEnd > tempIndex) {
                            temperature = nowContent.substring(tempIndex, tempEnd).trim();
                            sb.append("🌡️ 温度：").append(temperature).append("℃\n");
                        }
                    }

                    if (nowContent.contains("\"wind_direction\"")) {
                        int windStart = nowContent.indexOf("\"wind_direction\":\"") + 17;
                        int windEnd = nowContent.indexOf("\"", windStart);
                        if (windStart > 16 && windEnd > windStart) {
                            String wind = nowContent.substring(windStart, windEnd);
                            sb.append("💨 风向：").append(wind).append("\n");
                        }
                    }

                    if (nowContent.contains("\"wind_speed\"")) {
                        int speedStart = nowContent.indexOf("\"wind_speed\":\"") + 14;
                        int speedEnd = nowContent.indexOf("\"", speedStart);
                        if (speedStart > 13 && speedEnd > speedStart) {
                            String speed = nowContent.substring(speedStart, speedEnd);
                            sb.append("🌬️ 风速：").append(speed).append(" km/h\n");
                        }
                    }

                    if (nowContent.contains("\"humidity\"")) {
                        int humidStart = nowContent.indexOf("\"humidity\":\"") + 11;
                        int humidEnd = nowContent.indexOf("\"", humidStart);
                        if (humidStart > 10 && humidEnd > humidStart) {
                            String humidity = nowContent.substring(humidStart, humidEnd);
                            sb.append("💧 湿度：").append(humidity).append("%\n");
                        }
                    }
                }
            }

            if (response.contains("\"last_update\"")) {
                int updateStart = response.indexOf("\"last_update\":\"") + 15;
                int updateEnd = response.indexOf("\"", updateStart);
                if (updateStart > 14 && updateEnd > updateStart) {
                    updateTime = response.substring(updateStart, updateEnd);
                    sb.append("⏰ 更新时间：").append(updateTime).append("\n");
                }
            }

            System.out.println("【天气情况】" + (weatherText.isEmpty() ? "未获取到" : weatherText));
            System.out.println("【当前温度】" + (temperature.isEmpty() ? "未获取到" : temperature + "℃"));
            System.out.println("【更新时间】" + (updateTime.isEmpty() ? "未获取到" : updateTime));

        } catch (Exception e) {
            sb.append("解析天气数据失败：").append(e.getMessage()).append("\n");
        }

        return sb.toString();
    }

    private int findMatchingBrace(String str, int openBraceIndex) {
        int count = 1;
        for (int i = openBraceIndex + 1; i < str.length(); i++) {
            if (str.charAt(i) == '{') count++;
            else if (str.charAt(i) == '}') {
                count--;
                if (count == 0) return i;
            }
        }
        return -1;
    }
}
