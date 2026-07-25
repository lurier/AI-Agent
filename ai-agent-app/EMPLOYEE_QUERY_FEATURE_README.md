# 员工信息查询功能说明

## 功能概述
从原项目中提取的纯粹的员工信息查询业务逻辑，**不包含任何 AI 大模型交互代码**。

## 提取的核心文件

### 1. 后端文件

#### Controller 层
- **文件路径**: `src/main/java/com/aiagent/controller/DatabaseQueryController.java`
- **功能**: 提供 RESTful API 接口，处理员工信息查询请求
- **接口列表**:
  - `GET /api/database/employees` - 查询员工信息（支持多条件筛选）
  - `GET /api/database/employees/{id}` - 查询员工详情
  - `GET /api/database/employees/statistics` - 获取员工统计信息
  - `GET /api/database/employees/page` - 分页查询员工信息
  - `GET /api/database/departments` - 获取所有部门列表
  - `GET /api/database/positions` - 获取所有岗位列表

#### Service 层
- **文件路径**: `src/main/java/com/aiagent/service/DatabaseQueryService.java`
- **功能**: 实现具体的数据库查询业务逻辑
- **主要方法**:
  - `queryEmployees()` - 多条件查询员工
  - `getEmployeeById()` - 根据 ID 查询员工详情
  - `getEmployeeStatistics()` - 获取统计信息
  - `queryEmployeesByPage()` - 分页查询
  - `getAllDepartments()` - 获取所有部门
  - `getAllPositions()` - 获取所有岗位

#### Config 层
- **文件路径**: `src/main/java/com/aiagent/config/DatabaseConfig.java`
- **功能**: 配置 MySQL 数据源和 JdbcTemplate

### 2. 前端文件

- **文件路径**: `src/main/resources/templates/employee-query.html`
- **功能**: 员工信息查询页面
- **特性**:
  - 多条件筛选（部门、岗位、薪资范围）
  - 表格展示员工数据
  - 统计信息展示
  - 响应式设计

### 3. 配置文件

- **文件路径**: `src/main/resources/application.properties`
- **新增配置**:
  ```properties
  # MySQL 数据库配置
  spring.datasource.mysql.url=jdbc:mysql://localhost:3306/lsnu_db
  spring.datasource.mysql.username=root
  spring.datasource.mysql.password=123456
  spring.datasource.mysql.driver-class-name=com.mysql.cj.jdbc.Driver
  ```

### 4. 数据库脚本

- **文件路径**: `database_init.sql`
- **功能**: 员工信息表结构及示例数据

## 第三方依赖包

### 需要添加到 pom.xml 的依赖

```xml
<!-- MySQL Connector -->
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>8.0.32</version>
</dependency>

<!-- Spring JDBC -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>
```

### 前端依赖（CDN 引入）
- Vue.js 2.6.14
- Axios 0.21.1
- Element UI（最新版）

## 使用说明

### 1. 数据库准备
执行 `database_init.sql` 脚本创建员工信息表并插入示例数据。

### 2. 配置数据库连接
修改 `application.properties` 中的 MySQL 数据库连接配置。

### 3. 启动应用
启动 Spring Boot 应用。

### 4. 访问页面
浏览器访问：`http://localhost:8080/employee-query.html`

### 5. API 调用示例

#### 查询所有员工
```bash
GET http://localhost:8080/api/database/employees?limit=20
```

#### 按部门查询
```bash
GET http://localhost:8080/api/database/employees?department=技术部&limit=20
```

#### 按薪资范围查询
```bash
GET http://localhost:8080/api/database/employees?minSalary=10000&maxSalary=15000&limit=20
```

#### 获取统计信息
```bash
GET http://localhost:8080/api/database/employees/statistics
```

## 与原项目的区别

### 原项目（lsnu_project）
- 包含 AI 大模型交互逻辑（使用 Spring AI）
- 通过自然语言生成 SQL 查询
- 需要配置 Ollama 或其他 AI 模型

### 提取后的项目（ai-agent-app）
- **纯数据库查询业务逻辑**
- **不包含任何 AI 代码**
- 使用传统的 RESTful API 接口
- 前端通过参数传递查询条件
- 更轻量、更易维护

## 技术栈
- **后端**: Spring Boot 3.2.5 + Spring JDBC + MySQL
- **前端**: Vue.js 2.x + Element UI + Axios
- **数据库**: MySQL 8.0

## 注意事项
1. 确保 MySQL 数据库已安装并运行
2. 数据库连接配置需要修改为实际的环境配置
3. 前端页面使用 CDN 引入依赖，需要网络连接
4. 如需离线使用，可将前端依赖下载到本地
