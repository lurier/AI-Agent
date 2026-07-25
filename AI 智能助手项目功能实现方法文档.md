 AI 智能助手项目功能实现方法文档

 项目概述

本项目是一个基于 Spring Boot 和 Spring AI 的智能助手应用，集成了多种实用功能，包括智能对话、天气查询、新闻推送、员工信息查询、路线规划等。系统采用双数据库架构（SQLite + MySQL），实现了用户认证、会话管理、消息持久化等核心功能。



 技术栈

   后端框架  : Spring Boot 3.2.5
   AI 框架  : Spring AI
   数据库  : SQLite (用户/会话数据) + MySQL (业务数据)
   ORM  : Spring Data JPA
   前端  : Thymeleaf + JavaScript
   构建工具  : Maven



 核心功能模块详解

 一、用户认证系统

 1.1 功能说明
提供用户注册、登录功能，支持用户名、密码、邮箱验证。

 1.2 核心类
   Controller  : `AuthController.java`
   Service  : `UserService.java`
   Repository  : `UserRepository.java`
   Entity  : `User.java`

 1.3 实现方法

 1.3.1 用户注册流程

  前端请求   (`/api/register`):
```javascript
POST /api/register
参数：username, password, email
```

  后端处理   (`UserService.register()`):
```java
public boolean register(String username, String password, String email) {
    // 1. 检查用户名是否已存在
    if (userRepository.existsByUsername(username)) {
        return false;
    }
    
    // 2. 检查邮箱是否已注册
    if (userRepository.existsByEmail(email)) {
        return false;
    }
    
    // 3. 创建用户对象
    User user = new User(username, password, email);
    
    // 4. 保存到数据库
    userRepository.save(user);
    return true;
}
```

  数据库操作   (`UserRepository`):
```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
```

 1.3.2 用户登录流程

  前端请求   (`/api/login`):
```javascript
POST /api/login
参数：username, password
```

  后端处理   (`UserService.login()`):
```java
public boolean login(String username, String password) {
    return userRepository.findByUsername(username)
            .map(user > user.getPassword().equals(password))
            .orElse(false);
}
```

  实现要点  :
 使用 Optional 链式调用避免空指针
 密码明文比对（生产环境应使用 BCrypt 加密）
 登录成功后由前端保存会话状态



 二、智能对话系统

 2.1 功能说明
基于 DeepSeek AI 模型的智能对话功能，支持上下文记忆、自动标题生成。

 2.2 核心类
   Controller  : `ChatController.java`
   Service  : `ChatService.java`, `TitleGenerationService.java`
   Memory  : `DatabaseChatMemory.java`
   Config  : `ChatClientConfig.java`

 2.3 实现方法

 2.3.1 对话处理流程

  前端请求   (`/api/chat`):
```javascript
POST /api/chat
参数：message, sessionId
```

  后端处理   (`ChatService.chat()`):
```java
public String chat(String userMessage, String sessionId) {
    // 1. 检查是否是天气查询
    String city = extractCity(userMessage);
    if (city != null) {
        return handleWeatherQuery(city, sessionId, userMessage);
    }
    
    // 2. 检查是否是员工查询
    if (isEmployeeQuery(userMessage)) {
        return handleEmployeeQuery(userMessage, sessionId);
    }
    
    // 3. 检查是否是新闻查询
    String topic = extractNewsTopic(userMessage);
    if (topic != null) {
        return handleNewsQuery(topic, sessionId, userMessage);
    }
    
    // 4. 调用 AI 模型进行对话
    return chatWithSpringAI(userMessage, sessionId);
}
```

 2.3.2 AI 对话实现

```java
private String chatWithSpringAI(String userMessage, String sessionId) {
    // 1. 获取历史对话记录
    List<Message> messages = chatMemory.get(sessionId);
    
    // 2. 构建系统提示词
    String systemPrompt = "你是一个智能助手，请用简洁、友好的语言回答用户问题。";
    
    // 3. 调用 AI 模型
    String aiResponse = chatClient.prompt()
        .system(systemPrompt)
        .messages(messages)
        .user(userMessage)
        .call()
        .content();
    
    // 4. 保存对话到数据库
    if (isValidSessionId(sessionId)) {
        chatMemory.add(sessionId, new UserMessage(userMessage));
        chatMemory.add(sessionId, new AssistantMessage(aiResponse));
        
        // 5. 触发异步标题生成
        if (messages.isEmpty()) {
            titleGenerationService.generateTitleAsync(
                Long.parseLong(sessionId), 
                userMessage, 
                aiResponse
            );
        }
    }
    
    return aiResponse;
}
```

 2.3.3 消息持久化机制

  DatabaseChatMemory 组件  :
```java
@Component
public class DatabaseChatMemory {
    
    // 获取会话历史
    public List<Message> get(String conversationId) {
        Long sessionId = Long.parseLong(conversationId);
        List<com.aiagent.entity.Message> dbMessages = 
            chatHistoryService.getMessagesBySession(sessionId);
        
        // 转换为 Spring AI Message 类型
        List<Message> result = new ArrayList<>();
        for (com.aiagent.entity.Message msg : dbMessages) {
            if (msg.getIsUser()) {
                result.add(new UserMessage(msg.getContent()));
            } else {
                result.add(new AssistantMessage(msg.getContent()));
            }
        }
        return result;
    }
    
    // 添加消息到数据库
    public void add(String conversationId, Message message) {
        Long sessionId = Long.parseLong(conversationId);
        boolean isUser = message.getMessageType() == MessageType.USER;
        chatHistoryService.saveMessage(sessionId, message.getContent(), isUser);
    }
}
```



 三、天气查询功能

 3.1 功能说明
集成心知天气 API，支持城市天气实时查询。

 3.2 核心类
   Service  : `WeatherService.java`
   Config  : 通过 `@Value` 注入 API Key

 3.3 实现方法

 3.3.1 API 调用流程

```java
public String getWeather(String city) {
    // 1. 构建请求 URL
    String weatherUrl = WEATHER_URL + 
        "?location=" + city + 
        "&key=" + apiKey + 
        "&language=zhHans&unit=c";
    
    // 2. 发送 HTTP 请求
    RestTemplate restTemplate = new RestTemplate();
    String response = restTemplate.getForObject(weatherUrl, String.class);
    
    // 3. 解析响应
    if (response.contains("\"results\"")) {
        return parseWeatherResponse(response, city);
    } else if (response.contains("\"status\"")) {
        return "天气查询失败：API 状态 " + status;
    }
    
    return "未找到 \"" + city + "\" 的天气信息";
}
```

 3.3.2 响应解析

```java
private String parseWeatherResponse(String response, String city) {
    StringBuilder sb = new StringBuilder();
    sb.append("📍 ").append(city).append("天气\n\n");
    
    // 提取天气信息
    String weatherText = extractField(response, "text");
    String temperature = extractField(response, "temperature");
    String windDirection = extractField(response, "wind_direction");
    String windSpeed = extractField(response, "wind_speed");
    String humidity = extractField(response, "humidity");
    String updateTime = extractField(response, "time");
    
    sb.append("☁️ 天气：").append(weatherText).append("\n");
    sb.append("🌡️ 温度：").append(temperature).append("℃\n");
    sb.append("🧭 风向：").append(windDirection).append("\n");
    sb.append("💨 风速：").append(windSpeed).append(" km/h\n");
    sb.append("💧 湿度：").append(humidity).append("%\n");
    sb.append("🕐 更新：").append(updateTime).append("\n");
    
    return sb.toString();
}
```

 3.3.3 城市识别

```java
private String extractCity(String message) {
    // 匹配模式："XX 的天气"、"XX 天气"、"查询 XX 天气"
    String[] patterns = {
        "(. ?)的天气怎么样",
        "(. ?)天气",
        "查询 (. ?) 天气",
        "(. ?)现在多少度"
    };
    
    for (String pattern : patterns) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(message);
        if (m.find()) {
            return m.group(1);
        }
    }
    return null;
}
```



 四、新闻推送功能

 4.1 功能说明
提供多类别新闻推送，支持按话题查询和热点新闻推荐。

 4.2 核心类
   Service  : `NewsService.java`

 4.3 实现方法

 4.3.1 新闻数据结构

```java
@Service
public class NewsService {
    // 定义新闻话题类别
    public static final List<String> TOPICS = Arrays.asList(
        "科技", "财经", "体育", "娱乐", "健康",
        "教育", "国际", "国内", "汽车", "房产"
    );
    
    // 新闻数据库（模拟）
    private static final Map<String, List<String>> NEWS_DATABASE = new HashMap<>();
    
    static {
        NEWS_DATABASE.put("科技", Arrays.asList(
            "人工智能大模型技术突破，性能提升 30%",
            "全球首款量子计算机商用化，计算速度指数级增长",
            // ... 更多新闻
        ));
        // 其他类别...
    }
}
```

 4.3.2 话题新闻查询

```java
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
    
    List<String> newsList = NEWS_DATABASE.get(topic);
    sb.append("📰 ").append(topic).append("新闻\n\n");
    
    // 随机选择 3 条新闻
    List<String> selectedNews = getRandomNews(newsList, 3);
    for (String news : selectedNews) {
        sb.append("• ").append(news).append("\n");
    }
    
    return sb.toString();
}
```

 4.3.3 热点新闻推送

```java
public String getHotNews() {
    StringBuilder sb = new StringBuilder();
    sb.append("🔥 热点新闻\n\n");
    
    // 从每个类别中随机选择一条新闻
    for (String topic : TOPICS) {
        List<String> newsList = NEWS_DATABASE.get(topic);
        String hotNews = newsList.get(random.nextInt(newsList.size()));
        sb.append("【").append(topic).append("】").append(hotNews).append("\n");
    }
    
    return sb.toString();
}
```



 五、员工信息查询功能

 5.1 功能说明
基于自然语言查询 MySQL 数据库中的员工信息，支持模糊查询和多条件筛选。

 5.2 核心类
   Service  : `EmployeeQueryService.java`
   Config  : `DatabaseConfig.java` (双数据源配置)

 5.3 实现方法

 5.3.1 双数据源配置

```java
@Configuration
public class DatabaseConfig {
    
    // SQLite 数据源（主数据源，用于 JPA）
    @Primary
    @Bean(name = "sqliteDataSource")
    public DataSource sqliteDataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:sqlite:./data/example_db.sqlite");
        dataSource.setDriverClassName("org.sqlite.JDBC");
        return dataSource;
    }
    
    // MySQL 数据源（用于员工信息查询）
    @Bean(name = "mysqlDataSource")
    public DataSource mysqlDataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:mysql://localhost:3306/ai_agent_db");
        dataSource.setUsername("root");
        dataSource.setPassword("password");
        dataSource.setDriverClassName("com.mysql.cj.jdbc.Driver");
        return dataSource;
    }
}
```

 5.3.2 自然语言查询

```java
@Service
public class EmployeeQueryService {
    
    private final ChatClient chatClient;
    
    public String queryByNaturalLanguage(String userMessage) {
        // 1. 使用 AI 提取查询条件
        String prompt = String.format(
            "从以下用户问题中提取查询条件，返回 JSON 格式：\n" +
            "用户问题：%s\n\n" +
            "返回格式：{\"name\": \"姓名\", \"department\": \"部门\", \"position\": \"职位\"}\n" +
            "如果没有提到的字段留空",
            userMessage
        );
        
        String conditionsJson = chatClient.prompt()
            .user(prompt)
            .call()
            .content();
        
        // 2. 解析查询条件
        JSONObject conditions = new JSONObject(conditionsJson);
        
        // 3. 构建 SQL 查询
        StringBuilder sql = new StringBuilder(
            "SELECT id, name, department, position, salary, email, phone " +
            "FROM employees WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        
        if (conditions.has("name") && !conditions.getString("name").isEmpty()) {
            sql.append(" AND name LIKE ?");
            params.add("%" + conditions.getString("name") + "%");
        }
        if (conditions.has("department") && !conditions.getString("department").isEmpty()) {
            sql.append(" AND department = ?");
            params.add(conditions.getString("department"));
        }
        
        // 4. 执行查询
        JdbcTemplate jdbcTemplate = new JdbcTemplate(mysqlDataSource);
        List<Map<String, Object>> results = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        
        // 5. 格式化结果
        return formatEmployeeResults(results);
    }
}
```

 5.3.3 查询结果格式化

```java
private String formatEmployeeResults(List<Map<String, Object>> results) {
    if (results.isEmpty()) {
        return "未找到符合条件的员工信息";
    }
    
    StringBuilder sb = new StringBuilder();
    sb.append("👥 查询到 ").append(results.size()).append(" 位员工\n\n");
    
    for (Map<String, Object> row : results) {
        sb.append("姓名：").append(row.get("name")).append("\n");
        sb.append("部门：").append(row.get("department")).append("\n");
        sb.append("职位：").append(row.get("position")).append("\n");
        sb.append("薪资：").append(row.get("salary")).append("\n");
        sb.append("邮箱：").append(row.get("email")).append("\n");
        sb.append("电话：").append(row.get("phone")).append("\n");
        sb.append("\n");
    }
    
    return sb.toString();
}
```



 六、路线规划功能

 6.1 功能说明
集成高德地图 API，提供驾车路线规划，返回距离、耗时和途经道路信息。

 6.2 核心类
   Service  : `AmapRouteService.java`
   Config  : `AmapConfig.java`

 6.3 实现方法

 6.3.1 地理编码（地址转坐标）

```java
private String getCoordinates(String address) {
    // 1. 构建地理编码请求
    String encodedAddress = URLEncoder.encode(address.trim(), "UTF8");
    String apiUrl = "/v3/geocode/geo?address=" + encodedAddress + 
                    "&key=" + amapConfig.getApiKey();
    
    // 2. 发送请求
    String response = amapWebClient.get()
        .uri(apiUrl)
        .retrieve()
        .bodyToMono(String.class)
        .block();
    
    // 3. 解析坐标
    if (response.contains("\"geocodes\"")) {
        String location = extractLocation(response);
        return location; // 格式："经度，纬度"
    }
    return null;
}
```

 6.3.2 驾车路线规划

```java
public String planDrivingRoute(String originName, String destinationName) {
    // 1. 获取起点坐标
    String originCoord = getCoordinates(originName);
    if (originCoord == null) {
        return "未能识别起点'" + originName + "'";
    }
    
    // 2. 获取终点坐标
    String destCoord = getCoordinates(destinationName);
    if (destCoord == null) {
        return "未能识别终点'" + destinationName + "'";
    }
    
    // 3. 查询驾车路线
    String apiUrl = "/v3/direction/driving?" +
            "origin=" + originCoord +
            "&destination=" + destCoord +
            "&key=" + amapConfig.getApiKey();
    
    String response = amapWebClient.get()
        .uri(apiUrl)
        .retrieve()
        .bodyToMono(String.class)
        .block();
    
    // 4. 解析路线信息
    return parseRouteResponse(response, originName, destinationName);
}
```

 6.3.3 路线响应解析

```java
private String parseRouteResponse(String response, String origin, String dest) {
    StringBuilder sb = new StringBuilder();
    sb.append("🚗 从 ").append(origin).append(" 到 ").append(dest).append("\n\n");
    
    // 提取距离
    String distance = extractField(response, "distance");
    int distanceKm = Integer.parseInt(distance) / 1000;
    sb.append("📏 距离：").append(distanceKm).append(" 公里\n");
    
    // 提取耗时
    String duration = extractField(response, "duration");
    int durationMin = Integer.parseInt(duration) / 60;
    sb.append("⏱️ 耗时：").append(durationMin).append(" 分钟\n");
    
    // 提取途经道路
    sb.append("🛣️ 途经道路：\n");
    List<String> roads = extractRoads(response);
    for (String road : roads) {
        sb.append("  • ").append(road).append("\n");
    }
    
    return sb.toString();
}
```



 七、会话管理功能

 7.1 功能说明
管理用户对话会话，支持创建、切换、删除会话，自动保存对话历史。

 7.2 核心类
   Service  : `ChatHistoryService.java`
   Repository  : `ChatSessionRepository.java`, `MessageRepository.java`
   Entity  : `ChatSession.java`, `Message.java`

 7.3 实现方法

 7.3.1 创建会话

```java
@Transactional
public ChatSession createSession(String username) {
    // 1. 查找用户
    User user = userRepository.findByUsername(username)
            .orElseThrow(() > new RuntimeException("用户不存在"));
    
    // 2. 创建会话对象
    ChatSession session = new ChatSession();
    session.setTitle("新对话");
    session.setUser(user);
    session.setCreatedAt(LocalDateTime.now());
    session.setUpdatedAt(LocalDateTime.now());
    
    // 3. 保存到数据库
    return chatSessionRepository.save(session);
}
```

 7.3.2 获取用户会话列表

```java
public List<ChatSession> getSessionsByUser(String username) {
    User user = userRepository.findByUsername(username)
            .orElseThrow(() > new RuntimeException("用户不存在"));
    
    // 按更新时间降序排列
    return chatSessionRepository.findByUserOrderByUpdatedAtDesc(user);
}
```

 7.3.3 保存消息

```java
@Transactional
public void saveMessage(Long sessionId, String content, boolean isUser) {
    // 1. 获取会话
    ChatSession session = getSessionById(sessionId);
    
    // 2. 创建消息对象
    Message message = new Message();
    message.setSession(session);
    message.setContent(content);
    message.setIsUser(isUser);
    message.setCreatedAt(LocalDateTime.now());
    
    // 3. 保存消息
    messageRepository.save(message);
    
    // 4. 更新会话时间戳
    if (isUser) {
        session.setUpdatedAt(LocalDateTime.now());
        chatSessionRepository.save(session);
    }
}
```

 7.3.4 获取会话消息历史

```java
public List<Message> getMessagesBySession(Long sessionId) {
    ChatSession session = getSessionById(sessionId);
    // 按创建时间升序排列
    return messageRepository.findBySessionOrderByCreatedAtAsc(session);
}
```



 八、自动标题生成功能

 8.1 功能说明
基于 AI 模型分析对话内容，自动生成会话标题，提升用户体验。

 8.2 核心类
   Service  : `TitleGenerationService.java`

 8.3 实现方法

 8.3.1 异步标题生成

```java
@Async  // 异步执行，不阻塞主线程
public void generateTitleAsync(Long sessionId, String userMessage, String aiResponse) {
    try {
        logger.info("开始为会话 {} 生成标题", sessionId);
        
        // 1. 调用 AI 生成标题
        String title = generateTitle(userMessage, aiResponse);
        
        // 2. 更新会话标题
        ChatSession session = chatSessionRepository.findById(sessionId).orElse(null);
        if (session != null && "新对话".equals(session.getTitle())) {
            session.setTitle(title);
            chatSessionRepository.save(session);
            logger.info("会话 {} 标题已更新为：{}", sessionId, title);
        }
    } catch (Exception e) {
        logger.error("生成标题失败：{}", e.getMessage(), e);
        // 降级处理
        fallbackTitle(sessionId, userMessage);
    }
}
```

 8.3.2 AI 生成标题

```java
private String generateTitle(String userMessage, String aiResponse) {
    // 构建提示词
    String prompt = String.format(
        "请根据以下对话内容，用不超过 15 个中文字符提炼出一个精准的标题。\n" +
        "要求：\n" +
        "1. 只返回标题，不要任何其他内容\n" +
        "2. 不要包含标点符号\n" +
        "3. 不要包含前缀如\"标题：\"\n" +
        "4. 要能准确反映对话的核心主题\n\n" +
        "用户：%s\n" +
        "助手：%s",
        truncate(userMessage, 200),
        truncate(aiResponse, 200)
    );
    
    // 调用 AI 模型
    String response = chatClient.prompt()
        .user(prompt)
        .call()
        .content();
    
    // 清理响应
    String title = response.trim()
        .replaceAll("[，。！？、：；\"\"''【】（）《》「」『』,.!?;:'\"\\[\\](){}<>]", "")
        .replaceAll("\\s+", "");
    
    // 长度限制
    if (title.length() > 15) {
        title = title.substring(0, 15);
    }
    
    return title;
}
```

 8.3.3 降级方案

```java
private String fallbackTitle(Long sessionId, String userMessage) {
    String title;
    if (userMessage.length() > 15) {
        title = userMessage.substring(0, 15);
    } else {
        title = userMessage;
    }
    
    logger.info("使用降级标题：{}", title);
    
    // 更新会话标题
    if (sessionId != null) {
        ChatSession session = chatSessionRepository.findById(sessionId).orElse(null);
        if (session != null && "新对话".equals(session.getTitle())) {
            session.setTitle(title);
            chatSessionRepository.save(session);
        }
    }
    
    return title;
}
```



 九、数据库设计

 9.1 SQLite 数据库

 9.1.1 用户表 (users)

```sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

 9.1.2 会话表 (chat_sessions)

```sql
CREATE TABLE chat_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL DEFAULT '新对话',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
```

 9.1.3 消息表 (messages)

```sql
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_user BOOLEAN NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (session_id) REFERENCES chat_sessions(id) ON DELETE CASCADE
);
```

 9.2 MySQL 数据库

 9.2.1 员工表 (employees)

```sql
CREATE TABLE employees (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    department VARCHAR(100),
    position VARCHAR(100),
    salary DECIMAL(10,2),
    email VARCHAR(100),
    phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

 9.2.2 订单表 (orders)

```sql
CREATE TABLE orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) UNIQUE NOT NULL,
    customer_name VARCHAR(100),
    amount DECIMAL(10,2),
    status VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```



 十、前端实现

 10.1 聊天界面

 10.1.1 消息发送

```javascript
async function sendMessage() {
    const message = document.getElementById('messageInput').value;
    const sessionId = currentSessionId;
    
    // 1. 显示用户消息
    appendMessage('user', message);
    
    // 2. 发送请求
    const response = await fetch('/api/chat', {
        method: 'POST',
        headers: {
            'ContentType': 'application/xwwwformurlencoded'
        },
        body: `message=${encodeURIComponent(message)}&sessionId=${sessionId}`
    });
    
    // 3. 获取 AI 回复
    const aiResponse = await response.text();
    appendMessage('assistant', aiResponse);
    
    // 4. 清空输入框
    document.getElementById('messageInput').value = '';
    
    // 5. 刷新会话列表（如果有新会话）
    if (!sessionId) {
        loadSessionList();
    }
}
```

 10.1.2 会话切换

```javascript
async function switchSession(sessionId) {
    currentSessionId = sessionId;
    
    // 1. 加载会话历史
    const response = await fetch(`/api/chat/history/${sessionId}`);
    const messages = await response.json();
    
    // 2. 清空聊天窗口
    document.getElementById('chatMessages').innerHTML = '';
    
    // 3. 显示历史消息
    messages.forEach(msg => {
        appendMessage(msg.isUser ? 'user' : 'assistant', msg.content);
    });
    
    // 4. 更新 UI 选中状态
    updateSessionUI(sessionId);
}
```



 十一、配置说明

 11.1 application.properties

```properties
 DeepSeek AI 配置
deepseek.api.key=your_api_key
spring.ai.openai.apikey=${deepseek.api.key}
spring.ai.openai.baseurl=https://api.deepseek.com
spring.ai.openai.chat.options.model=deepseekchat

 天气 API 配置
tianqi.api.key=your_weather_api_key

 高德地图 API 配置
amap.api.key=your_amap_api_key

 SQLite 数据库配置
spring.datasource.url=jdbc:sqlite:./data/example_db.sqlite
spring.datasource.driverclassname=org.sqlite.JDBC

 MySQL 数据库配置
mysql.datasource.url=jdbc:mysql://localhost:3306/ai_agent_db
mysql.datasource.username=root
mysql.datasource.password=your_password
mysql.datasource.driverclassname=com.mysql.cj.jdbc.Driver

 JPA 配置
spring.jpa.hibernate.ddlauto=update
spring.jpa.showsql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.community.dialect.SQLiteDialect

 文件上传配置
spring.servlet.multipart.maxfilesize=10MB
spring.servlet.multipart.maxrequestsize=10MB

 服务器配置
server.port=8080
```



 十二、项目亮点

 12.1 技术亮点

1.   双数据库架构  : SQLite 处理轻量级用户数据，MySQL 处理业务数据，职责分离
2.   AI 集成  : 基于 Spring AI 框架，轻松切换不同 AI 模型
3.   异步处理  : 标题生成等耗时操作使用异步执行，提升响应速度
4.   消息持久化  : 所有对话自动保存到数据库，支持历史回溯

 12.2 功能亮点

1.   智能识别  : 自动识别用户意图（天气、新闻、员工查询等）
2.   上下文记忆  : 支持多轮对话，AI 能记住之前的对话内容
3.   自动标题  : 基于 AI 自动生成会话标题，提升用户体验
4.   多模态查询  : 支持自然语言查询员工信息，降低使用门槛

 12.3 性能优化

1.   连接池  : 使用 HikariCP 数据库连接池，提升数据库访问性能
2.   懒加载  : JPA 实体关系采用懒加载，减少不必要的数据库查询
3.   索引优化  : 关键查询字段建立索引，提升查询速度



 十三、演示准备

 13.1 演示账号

 用户名：`test`
 密码：`123456`

 13.2 演示场景

 场景 1: 智能对话
```
用户：你好，介绍一下你自己
AI: 我是一个智能助手...
```

 场景 2: 天气查询
```
用户：北京的天气怎么样？
AI: 📍 北京天气
    ☁️ 天气：晴
    🌡️ 温度：25℃
    ...
```

 场景 3: 员工查询
```
用户：查询技术部的员工
AI: 👥 查询到 3 位员工
    姓名：张三
    部门：技术部
    职位：工程师
    ...
```

 场景 4: 新闻推送
```
用户：我想看科技新闻
AI: 📰 科技新闻
    • 人工智能大模型技术突破...
    • 5G 网络覆盖率突破 90%...
```

 场景 5: 路线规划
```
用户：从北京故宫到天安门怎么走
AI: 🚗 从北京故宫到天安门
    📏 距离：2 公里
    ⏱️ 耗时：8 分钟
    🛣️ 途经道路：长安街...
```



 总结

本项目是一个功能完善的 AI 智能助手系统，集成了多种实用功能。通过 Spring Boot + Spring AI 的技术组合，实现了智能对话、信息查询、路线规划等多种功能。系统采用模块化设计，代码结构清晰，易于扩展和维护。

  核心技术  :
 Spring Boot 3.2.5
 Spring AI
 Spring Data JPA
 双数据库架构

  主要功能  :
 智能对话（DeepSeek AI）
 天气查询（心知天气 API）
 新闻推送（模拟数据）
 员工查询（MySQL + AI 自然语言处理）
 路线规划（高德地图 API）
 会话管理（自动保存、标题生成）

  项目特色  :
 自然语言理解
 上下文记忆
 自动标题生成
 消息持久化
 双数据库支持



  文档生成时间  : 20260604  
  项目版本  : 1.0SNAPSHOT  
  作者  : AI Agent 开发团队
