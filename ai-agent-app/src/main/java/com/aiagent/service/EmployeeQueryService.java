package com.aiagent.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 员工信息查询服务
 * 支持通过自然语言查询员工信息
 */
@Slf4j
@Service
public class EmployeeQueryService {

    @Autowired
    @Qualifier("mysqlJdbcTemplate")
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ChatClient chatClient;

    /**
     * 通过自然语言查询员工信息
     * @param naturalLanguage 用户的自然语言查询
     * @return 查询结果
     */
    public String queryByNaturalLanguage(String naturalLanguage) {
        try {
            // 生成 SQL
            String sql = generateSQL(naturalLanguage);
            log.info("生成的 SQL: {}", sql);
            
            // 验证 SQL 安全性
            if (!isSafeSQL(sql)) {
                return "抱歉，SQL 语句不安全，无法执行查询。";
            }
            
            // 执行查询
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);
            log.info("查询结果数量：{}", results.size());
            
            // 使用 AI 生成友好回复
            String response = generateResponse(naturalLanguage, results);
            return response;
            
        } catch (Exception e) {
            log.error("查询失败：{}", e.getMessage(), e);
            return "查询失败：" + e.getMessage();
        }
    }

    /**
     * 使用 AI 生成 SQL 语句
     */
    private String generateSQL(String naturalLanguage) {
        // 获取数据库表结构
        String tableInfo = getDatabaseTableInfo();
        
        String systemPrompt = """
                        你是一个专业的 SQL 专家，负责将用户的自然语言查询转换为 SQL 语句。
                                        
                        数据库表结构信息：
                        %s
                                        
                        规则：
                        1. 只返回 SQL 语句，不要任何解释
                        2. SQL 必须以 SELECT 开头
                        3. 使用标准 MySQL 语法
                        4. 必须使用上面提供的真实字段名，不要造字段名
                        5. 不要包含```sql```这样的标记，只返回纯 SQL 语句
                        6. 如果用户要求"前 N 个"，必须加 LIMIT N
                        7. 只允许查询 employees 和 orders 表
                        8. 不要执行 UPDATE、DELETE、INSERT、DROP 等修改操作
                                        
                        示例：
                        用户：查询所有员工
                        SQL：SELECT * FROM employees
                                        
                        用户：查询薪资最高的前 5 个人
                        SQL：SELECT * FROM employees ORDER BY total_salary DESC LIMIT 5
                                        
                        用户：查询技术部有多少名员工
                        SQL：SELECT COUNT(*) FROM employees WHERE department = '技术部'
                                        
                        用户：查询销售额最高的员工
                        SQL：SELECT e.name, SUM(o.total_amount) AS total_sales FROM employees e JOIN orders o ON e.id = o.employee_id GROUP BY e.id, e.name ORDER BY total_sales DESC LIMIT 1
                                        
                        用户：查询每个部门的员工数量
                        SQL：SELECT department, COUNT(*) as count FROM employees GROUP BY department
                        """.formatted(tableInfo);
        
        String sql = chatClient.prompt()
                .system(systemPrompt)
                .user(naturalLanguage)
                .call()
                .content();
        
        // 清理 SQL
        sql = sql.trim();
        if (sql.startsWith("```sql")) {
            sql = sql.substring(6);
        }
        if (sql.endsWith("```")) {
            sql = sql.substring(0, sql.length() - 3);
        }
        
        return sql.trim();
    }

    /**
     * 使用 AI 生成友好的回复
     */
    private String generateResponse(String question, List<Map<String, Object>> results) {
        try {
            String resultsJson = results.toString();
            
            String systemPrompt = """
                            你是一个友好的助手，负责根据数据库查询结果回答用户问题。
                                            
                            要求：
                            1. 根据用户的原始问题和 SQL 查询结果，生成一个友好的总结
                            2. 如果结果数量不多，可以逐条列出关键信息
                            3. 使用编号列表格式，清晰展示每条记录
                            4. 保持专业但亲切的语气
                            5. 如果查询结果为空，礼貌地告知用户
                            6. 格式要美观，每条记录用数字编号开头，字段用中文标注
                                            
                            示例格式：
                            根据查询结果，XXX 的信息如下：
                                            
                            1. 姓名：张三，部门：技术部，岗位：高级工程师，薪资：15000 元
                            2. 姓名：李四，部门：市场部，岗位：市场经理，薪资：12000 元
                                            
                            注意：
                            - 字段名要转换为易读的中文（如 name→姓名，department→部门）
                            - 数值要添加合适的单位（如元、个等）
                            - 每条记录简洁明了，突出关键信息
                            """;
            
            String prompt = "用户问题：" + question + "\n\n查询结果：" + resultsJson;
            return chatClient.prompt()
                    .system(systemPrompt)
                    .user(prompt)
                    .call()
                    .content();
            
        } catch (Exception e) {
            log.error("生成回复失败：{}", e.getMessage(), e);
            return formatResultsManually(results);
        }
    }

    /**
     * 手动格式化结果（当 AI 生成失败时使用）
     */
    private String formatResultsManually(List<Map<String, Object>> results) {
        if (results.isEmpty()) {
            return "抱歉，没有查询到符合条件的记录。";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("查询成功，共找到 ").append(results.size()).append(" 条记录：\n\n");
        
        for (int i = 0; i < results.size(); i++) {
            Map<String, Object> row = results.get(i);
            sb.append(i + 1).append(". ");
            
            // 提取关键字段
            if (row.containsKey("name")) {
                sb.append("姓名：").append(row.get("name"));
            }
            if (row.containsKey("department")) {
                sb.append("，部门：").append(row.get("department"));
            }
            if (row.containsKey("position")) {
                sb.append("，岗位：").append(row.get("position"));
            }
            if (row.containsKey("total_salary")) {
                sb.append("，薪资：").append(row.get("total_salary")).append("元");
            }
            if (row.containsKey("email")) {
                sb.append("，邮箱：").append(row.get("email"));
            }
            if (row.containsKey("phone")) {
                sb.append("，电话：").append(row.get("phone"));
            }
            
            sb.append("\n");
        }
        
        return sb.toString();
    }

    /**
     * 验证 SQL 安全性
     */
    private boolean isSafeSQL(String sql) {
        String upperSQL = sql.trim().toUpperCase();
        // 只允许 SELECT 语句
        if (!upperSQL.startsWith("SELECT")) {
            return false;
        }
        // 禁止危险操作
        if (upperSQL.contains("DROP") || upperSQL.contains("DELETE") || 
            upperSQL.contains("UPDATE") || upperSQL.contains("INSERT") ||
            upperSQL.contains("ALTER") || upperSQL.contains("CREATE") ||
            upperSQL.contains("TRUNCATE")) {
            return false;
        }
        return true;
    }

    /**
     * 获取数据库表结构信息
     */
    private String getDatabaseTableInfo() {
        StringBuilder sb = new StringBuilder();
        try {
            // 获取所有表名
            List<String> tables = jdbcTemplate.queryForList("SHOW TABLES", String.class);
            
            sb.append("数据库中共有 ").append(tables.size()).append(" 个表\n\n");
            
            for (String tableName : tables) {
                sb.append("【表名】 ").append(tableName).append("\n");
                // 获取表结构
                List<Map<String, Object>> columns = jdbcTemplate
                        .queryForList("DESCRIBE " + tableName);
                
                sb.append("字段列表：\n");
                for (Map<String, Object> col : columns) {
                    sb.append("  - ").append(col.get("Field"))
                            .append(" [类型：").append(col.get("Type")).append("]");
                    if (col.get("Key") != null && !col.get("Key").toString().isEmpty()) {
                        sb.append(" [").append(col.get("Key")).append("键]");
                    }
                    if (col.get("Null") != null && col.get("Null").toString().equals("NO")) {
                        sb.append(" [必填]");
                    }
                    if (col.get("Comment") != null && !col.get("Comment").toString().isEmpty()) {
                        sb.append(" 注释：").append(col.get("Comment"));
                    }
                    sb.append("\n");
                }
                
                // 获取表的注释
                List<Map<String, Object>> tableComment = jdbcTemplate.queryForList(
                        "SELECT TABLE_COMMENT FROM information_schema.TABLES WHERE TABLE_NAME = ?", 
                        tableName);
                if (!tableComment.isEmpty() && tableComment.get(0).get("TABLE_COMMENT") != null) {
                    sb.append("表注释：").append(tableComment.get(0).get("TABLE_COMMENT")).append("\n");
                }
                
                sb.append("\n");
            }
        } catch (Exception e) {
            sb.append("无法获取表结构：").append(e.getMessage());
        }
        return sb.toString();
    }

    /**
     * 查询所有员工
     */
    public List<Map<String, Object>> getAllEmployees() {
        try {
            String sql = "SELECT * FROM employees ORDER BY id";
            return jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("查询所有员工失败：{}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 根据部门查询员工
     */
    public List<Map<String, Object>> getEmployeesByDepartment(String department) {
        try {
            String sql = "SELECT * FROM employees WHERE department = ? ORDER BY id";
            return jdbcTemplate.queryForList(sql, department);
        } catch (Exception e) {
            log.error("按部门查询失败：{}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 根据姓名查询员工
     */
    public Map<String, Object> getEmployeeByName(String name) {
        try {
            String sql = "SELECT * FROM employees WHERE name = ? LIMIT 1";
            return jdbcTemplate.queryForMap(sql, name);
        } catch (Exception e) {
            log.error("按姓名查询失败：{}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 统计各部门员工数量
     */
    public List<Map<String, Object>> getDepartmentStats() {
        try {
            String sql = "SELECT department, COUNT(*) as count FROM employees GROUP BY department ORDER BY count DESC";
            return jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("统计部门员工数失败：{}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 查询员工及其订单统计
     */
    public List<Map<String, Object>> getEmployeeOrderStats() {
        try {
            String sql = """
                    SELECT e.name, e.department, 
                           COUNT(o.id) as order_count, 
                           COALESCE(SUM(o.total_amount), 0) as total_sales
                    FROM employees e
                    LEFT JOIN orders o ON e.id = o.employee_id
                    GROUP BY e.id, e.name, e.department
                    ORDER BY total_sales DESC
                    """;
            return jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("查询员工订单统计失败：{}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }
}
