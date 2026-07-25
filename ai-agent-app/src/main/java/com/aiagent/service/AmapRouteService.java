package com.aiagent.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.aiagent.config.AmapConfig;

import reactor.core.publisher.Mono;

@Service
public class AmapRouteService {

    private static final Logger logger = LoggerFactory.getLogger(AmapRouteService.class);

    private final WebClient amapWebClient;
    private final AmapConfig amapConfig;

    @Autowired
    public AmapRouteService(WebClient amapWebClient, AmapConfig amapConfig) {
        this.amapWebClient = amapWebClient;
        this.amapConfig = amapConfig;
    }

    // 根据用户提供的起点和终点名称，规划驾车路线并返回距离、耗时及途经道路信息
    public String planDrivingRoute(String originName, String destinationName) {
        System.out.println("\n======================================");
        System.out.println("【驾车路线规划开始】");
        System.out.println("起点: " + originName);
        System.out.println("终点: " + destinationName);

        try {
            System.out.println("【步骤1/2】地理编码 - 获取起点坐标");
            String originCoord = getCoordinates(originName);
            if (originCoord == null) {
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】未能识别起点地址");
                System.out.println("======================================\n");
                return "未能识别起点'" + originName + "'，请提供更详细的地址";
            }
            System.out.println("【地理编码成功】起点坐标: " + originCoord);

            System.out.println("【步骤2/2】地理编码 - 获取终点坐标");
            String destCoord = getCoordinates(destinationName);
            if (destCoord == null) {
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】未能识别终点地址");
                System.out.println("======================================\n");
                return "未能识别终点'" + destinationName + "'，请提供更详细的地址";
            }
            System.out.println("【地理编码成功】终点坐标: " + destCoord);

            System.out.println("【步骤3/3】查询驾车路线");
            String apiUrl = "/v3/direction/driving?" +
                    "origin=" + originCoord +
                    "&destination=" + destCoord +
                    "&key=" + amapConfig.getApiKey();

            logger.info("驾车路线查询 URL: {}", apiUrl);

            Mono<String> responseMono = amapWebClient.get()
                    .uri(apiUrl)
                    .retrieve()
                    .bodyToMono(String.class);

            String response = responseMono.block();
            logger.info("驾车路线响应：{}", response);

            if (response == null) {
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】无法获取路线数据");
                System.out.println("======================================\n");
                return "路线查询失败：无法获取路线数据";
            }

            return parseRouteResponse(response, originName, destinationName);

        } catch (Exception e) {
            logger.error("驾车路线查询异常", e);
            System.out.println("【查询结果】失败");
            System.out.println("【失败原因】" + e.getMessage());
            System.out.println("======================================\n");
            return "路线查询失败：" + e.getMessage();
        }
    }

    private String getCoordinates(String address) {
        if (address == null || address.trim().isEmpty()) {
            logger.warn("地理编码失败：地址为空");
            return null;
        }

        try {
            String encodedAddress = java.net.URLEncoder.encode(address.trim(), "UTF-8");
            String apiUrl = "/v3/geocode/geo?address=" + encodedAddress + "&key=" + amapConfig.getApiKey();

            logger.info("地理编码查询 URL: {}", apiUrl);

            Mono<String> responseMono = amapWebClient.get()
                    .uri(apiUrl)
                    .retrieve()
                    .bodyToMono(String.class);

            String response = responseMono.block();
            logger.info("地理编码响应：{}", response);

            if (response == null) {
                logger.error("地理编码失败：无法获取响应");
                return null;
            }

            if (!response.contains("\"status\":\"1\"")) {
                String errorInfo = extractErrorInfo(response);
                logger.error("地理编码失败：{}", errorInfo);
                return null;
            }

            if (response.contains("\"geocodes\"")) {
                int geocodesStart = response.indexOf("\"geocodes\"");
                int arrayStart = response.indexOf("[", geocodesStart);
                if (arrayStart != -1) {
                    int firstBraceStart = response.indexOf("{", arrayStart);
                    if (firstBraceStart != -1) {
                        int firstBraceEnd = findMatchingBrace(response, firstBraceStart);
                        if (firstBraceEnd != -1) {
                            String firstGeocode = response.substring(firstBraceStart, firstBraceEnd + 1);
                            
                            if (firstGeocode.contains("\"location\":\"")) {
                                int locStart = firstGeocode.indexOf("\"location\":\"") + 12;
                                int locEnd = firstGeocode.indexOf("\"", locStart);
                                if (locStart > 11 && locEnd > locStart) {
                                    String location = firstGeocode.substring(locStart, locEnd);
                                    logger.info("地理编码成功：地址[{}] -> 坐标[{}]", address, location);
                                    return location;
                                }
                            }
                        }
                    }
                }
            }

            logger.error("地理编码失败：未找到坐标信息");
            return null;

        } catch (Exception e) {
            logger.error("地理编码异常：地址[{}]", address, e);
            return null;
        }
    }

    private String parseRouteResponse(String response, String originName, String destinationName) {
        String distance = "";
        String duration = "";
        java.util.List<String> roads = new java.util.ArrayList<>();

        try {
            logger.info("解析路线响应: {}", response);

            if (!response.contains("\"status\":\"1\"")) {
                String errorInfo = extractErrorInfo(response);
                System.out.println("【查询结果】失败");
                System.out.println("【失败原因】" + errorInfo);
                System.out.println("======================================\n");
                return "路线查询失败：" + errorInfo;
            }

            if (response.contains("\"route\"")) {
                int routeStart = response.indexOf("\"route\"");
                int braceStart = response.indexOf("{", routeStart);
                int braceEnd = findMatchingBrace(response, braceStart);
                if (braceStart != -1 && braceEnd != -1) {
                    String routeContent = response.substring(braceStart, braceEnd + 1);
                    logger.info("route 内容: {}", routeContent);

                    if (routeContent.contains("\"distance\"")) {
                        int distStart = routeContent.indexOf("\"distance\":\"") + 13;
                        int distEnd = routeContent.indexOf("\"", distStart);
                        if (distStart > 12 && distEnd > distStart) {
                            distance = formatDistance(routeContent.substring(distStart, distEnd));
                        }
                    }

                    if (routeContent.contains("\"duration\"")) {
                        int durStart = routeContent.indexOf("\"duration\":\"") + 13;
                        int durEnd = routeContent.indexOf("\"", durStart);
                        if (durStart > 12 && durEnd > durStart) {
                            duration = formatDuration(routeContent.substring(durStart, durEnd));
                        }
                    }

                    if (routeContent.contains("\"path\"")) {
                        int pathStart = routeContent.indexOf("\"path\"");
                        int pathBraceStart = routeContent.indexOf("{", pathStart);
                        int pathBraceEnd = findMatchingBrace(routeContent, pathBraceStart);
                        if (pathBraceStart != -1 && pathBraceEnd != -1) {
                            String pathContent = routeContent.substring(pathBraceStart, pathBraceEnd + 1);
                            
                            if (pathContent.contains("\"steps\"")) {
                                int stepsStart = pathContent.indexOf("\"steps\"");
                                int arrayStart = pathContent.indexOf("[", stepsStart);
                                int arrayEnd = findMatchingBracket(pathContent, arrayStart);
                                if (arrayStart != -1 && arrayEnd != -1) {
                                    String stepsArray = pathContent.substring(arrayStart, arrayEnd + 1);
                                    String[] steps = stepsArray.split("\\},\\{");
                                    for (String step : steps) {
                                        String roadName = extractRoadName(step);
                                        if (!roadName.isEmpty() && !roads.contains(roadName)) {
                                            roads.add(roadName);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            System.out.println("【查询结果】成功");
            System.out.println("【距离】" + (distance.isEmpty() ? "未获取到" : distance));
            System.out.println("【耗时】" + (duration.isEmpty() ? "未获取到" : duration));
            System.out.println("【途经道路】" + (roads.isEmpty() ? "未获取到" : String.join("、", roads)));
            System.out.println("======================================\n");

        } catch (Exception e) {
            logger.error("解析路线数据失败", e);
            return "路线数据解析失败：" + e.getMessage();
        }

        StringBuilder result = new StringBuilder();
        result.append("从").append(originName).append("到").append(destinationName).append("驾车路线规划成功。");
        
        if (!distance.isEmpty()) {
            result.append("总距离约为").append(distance.replace(" ", "")).append("，");
        }
        
        if (!duration.isEmpty()) {
            result.append("预计耗时").append(duration.replace(" ", "")).append("。");
        }
        
        if (!roads.isEmpty()) {
            int maxRoads = Math.min(roads.size(), 5);
            String roadList = String.join("、", roads.subList(0, maxRoads));
            if (roads.size() > 5) {
                roadList += "等";
            }
            result.append("主要途经道路包括：").append(roadList).append("。");
        }

        return result.toString();
    }

    private String extractErrorInfo(String response) {
        if (response.contains("\"info\"")) {
            int infoStart = response.indexOf("\"info\":\"") + 8;
            int infoEnd = response.indexOf("\"", infoStart);
            if (infoStart > 7 && infoEnd > infoStart) {
                return response.substring(infoStart, infoEnd);
            }
        }
        if (response.contains("\"errmsg\"")) {
            int msgStart = response.indexOf("\"errmsg\":\"") + 10;
            int msgEnd = response.indexOf("\"", msgStart);
            if (msgStart > 9 && msgEnd > msgStart) {
                return response.substring(msgStart, msgEnd);
            }
        }
        return "未知错误";
    }

    private String formatDistance(String meters) {
        try {
            double distance = Double.parseDouble(meters);
            if (distance >= 1000) {
                return String.format("%.2f 公里", distance / 1000);
            } else {
                return meters + " 米";
            }
        } catch (NumberFormatException e) {
            return meters + " 米";
        }
    }

    private String formatDuration(String seconds) {
        try {
            int secs = Integer.parseInt(seconds);
            int hours = secs / 3600;
            int minutes = (secs % 3600) / 60;
            if (hours > 0) {
                return hours + " 小时 " + minutes + " 分钟";
            } else {
                return minutes + " 分钟";
            }
        } catch (NumberFormatException e) {
            return seconds + " 秒";
        }
    }

    private String extractRoadName(String step) {
        if (step.contains("\"road\":\"")) {
            int roadStart = step.indexOf("\"road\":\"") + 8;
            int roadEnd = step.indexOf("\"", roadStart);
            if (roadStart > 7 && roadEnd > roadStart) {
                String road = step.substring(roadStart, roadEnd);
                if (!"无名道路".equals(road) && !road.isEmpty()) {
                    return road;
                }
            }
        }
        if (step.contains("\"instruction\":\"")) {
            int instrStart = step.indexOf("\"instruction\":\"") + 15;
            int instrEnd = step.indexOf("\"", instrStart);
            if (instrStart > 14 && instrEnd > instrStart) {
                String instruction = step.substring(instrStart, instrEnd);
                return instruction;
            }
        }
        return "";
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

    private int findMatchingBracket(String str, int openBracketIndex) {
        int count = 1;
        for (int i = openBracketIndex + 1; i < str.length(); i++) {
            if (str.charAt(i) == '[') count++;
            else if (str.charAt(i) == ']') {
                count--;
                if (count == 0) return i;
            }
        }
        return -1;
    }
}