# 数据库迁移与员工查询功能说明

## 一、数据库迁移完成

已成功将 `lsnu_project` 的数据库完整迁移到 `ai-agent-app` 项目中。

### 1. 数据库结构

**数据库名称**: `ai_agent_db`

**包含的表**:
1. **employees** - 员工信息表
2. **orders** - 订单表

### 2. 员工表（employees）字段

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | INT | 员工 ID（主键） |
| name | VARCHAR(50) | 姓名 |
| department | VARCHAR(50) | 部门 |
| position | VARCHAR(50) | 岗位 |
| hire_date | DATE | 入职日期 |
| base_salary | DECIMAL(10,2) | 基本工资 |
| allowance | DECIMAL(10,2) | 津贴 |
| bonus | DECIMAL(10,2) | 绩效奖金 |
| total_salary | DECIMAL(10,2) | 总薪资 |
| email | VARCHAR(100) | 邮箱 |
| phone | VARCHAR(20) | 电话 |
| status | VARCHAR(20) | 状态 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

### 3. 订单表（orders）字段

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | INT | 订单 ID（主键） |
| order_no | VARCHAR(50) | 订单号 |
| customer_name | VARCHAR(50) | 客户名称 |
| product_name | VARCHAR(100) | 产品名称 |
| quantity | INT | 数量 |
| unit_price | DECIMAL(10,2) | 单价 |
| total_amount | DECIMAL(10,2) | 总金额 |
| order_date | DATE | 订单日期 |
| employee_id | INT | 处理员工 ID（外键） |
| status | VARCHAR(20) | 状态 |
| create_time | DATETIME | 创建时间 |

### 4. 示例数据

- **员工数据**: 15 名员工，涵盖销售部、技术部、市场部、人事部、财务部
- **订单数据**: 15 条订单记录，关联到相应员工

---

## 二、初始化数据库

### 方法 1: 使用 MySQL 命令行

```bash
# 1. 登录 MySQL
mysql -u root -p

# 2. 执行 SQL 脚本
source F:\weekdaywork\ai-agent-app\database_init.sql
```

### 方法 2: 使用 MySQL Workbench 或其他 GUI 工具

1. 打开 MySQL Workbench
2. 连接到数据库
3. 打开 `database_init.sql` 文件
4. 执行整个脚本

### 方法 3: 使用命令行直接执行

```bash
mysql -u root -p < F:\weekdaywork\ai-agent-app\database_init.sql
```

---

## 三、AI 员工查询功能

### 1. 功能说明

现在 AI 聊天机器人可以通过自然语言查询员工信息，支持以下查询：

#### 基础查询
- "查询所有员工"
- "查询技术部的员工"
- "查询销售部的员工有哪些"
- "张三的信息"

#### 统计查询
- "每个部门有多少员工"
- "技术部有多少名员工"
- "薪资最高的前 5 个人"
- "工资最低的员工是谁"

#### 跨表查询
- "查询销售额最高的员工"
- "查询每个员工的订单数量"
- "谁的订单总金额最高"

#### 条件查询
- "查询薪资超过 20000 的员工"
- "查询 2022 年入职的员工"
- "查询技术部薪资最高的员工"

### 2. 使用方式

在 AI 聊天框中直接输入自然语言问题即可，例如：

```
用户：查询技术部有多少名员工
AI：技术部共有 5 名员工，分别是：
    1. 何伟，岗位：架构师，薪资：38500 元
    2. 张伟，岗位：技术总监，薪资：35000 元
    3. 李明，岗位：高级开发工程师，薪资：25000 元
    4. 孙鹏，岗位：前端开发工程师，薪资：19800 元
    5. 吴强，岗位：后端开发工程师，薪资：24200 元
```

### 3. 技术实现

**核心组件**:
- `EmployeeQueryService` - 员工查询服务类
- `ChatService` - 聊天服务（已集成员工查询识别）

**工作流程**:
1. 用户输入自然语言问题
2. `ChatService.isEmployeeQuery()` 识别是否为员工查询
3. 如果是，调用 `EmployeeQueryService.queryByNaturalLanguage()`
4. AI 生成 SQL 语句
5. 执行 SQL 查询数据库
6. AI 生成友好的回复

---

## 四、配置说明

### application.properties 配置

```properties
# MySQL 数据库配置
spring.datasource.mysql.url=jdbc:mysql://localhost:3306/ai_agent_db?useSSL=false&serverTimezone=UTC&characterEncoding=utf8&allowPublicKeyRetrieval=true
spring.datasource.mysql.username=root
spring.datasource.mysql.password=123456
spring.datasource.mysql.driver-class-name=com.mysql.cj.jdbc.Driver
```

**请根据实际情况修改**:
- `spring.datasource.mysql.username`: MySQL 用户名
- `spring.datasource.mysql.password`: MySQL 密码

---

## 五、测试验证

### 1. 验证数据库连接

启动应用后，查看日志是否有数据库连接错误。

### 2. 测试查询功能

访问聊天页面，输入以下测试问题：

- "查询所有员工"
- "技术部有多少人"
- "薪资最高的员工是谁"
- "查询每个部门的员工数量"

### 3. 查看日志

查询时会输出以下日志：
```
检测到员工查询请求...
生成的 SQL: SELECT * FROM employees...
查询结果数量：X
员工查询结果：...
```

---

## 六、常见问题

### Q1: 数据库连接失败
**解决**: 
- 检查 MySQL 服务是否启动
- 确认数据库名称、用户名、密码正确
- 确认端口 3306 未被占用

### Q2: 查询结果为空
**解决**:
- 确认数据库已正确初始化
- 执行 `SELECT * FROM employees;` 验证数据是否存在

### Q3: AI 生成的 SQL 错误
**解决**:
- 查看日志中生成的 SQL 语句
- 检查表结构是否与 SQL 中使用的字段一致
- 确认数据库表名和字段名正确

---

## 七、下一步优化建议

1. **增加更多查询示例**: 在 AI 系统提示中添加更多查询示例
2. **支持模糊查询**: 支持"姓张的员工"、"名字带明的员工"等查询
3. **增加图表展示**: 将统计结果以图表形式展示
4. **权限控制**: 添加查询权限控制，敏感信息（如薪资）需要授权

---

**迁移完成时间**: 2026-06-04
**数据来源**: lsnu_project
