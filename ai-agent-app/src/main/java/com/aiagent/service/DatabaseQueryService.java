package com.aiagent.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 数据库查询服务类
 * 提供纯粹的员工信息查询业务逻辑，不包含 AI 大模型交互
 */
@Slf4j
@Service
public class DatabaseQueryService {

    @Autowired
    @Qualifier("mysqlJdbcTemplate")
    private JdbcTemplate jdbcTemplate;

    /**
     * 查询员工信息（支持多条件筛选）
     *
     * @param department 部门
     * @param position 岗位
     * @param minSalary 最低薪资
     * @param maxSalary 最高薪资
     * @param limit 返回数量限制
     * @param orderBy 排序字段
     * @param order 排序方式
     * @return 员工列表
     */
    public List<Map<String, Object>> queryEmployees(
            String department, String position, 
            Double minSalary, Double maxSalary,
            int limit, String orderBy, String order
    ) {
        try {
            // 构建动态 SQL
            StringBuilder sql = new StringBuilder("SELECT * FROM employees WHERE 1=1");
            List<Object> params = new ArrayList<>();
            
            if (department != null && !department.trim().isEmpty()) {
                sql.append(" AND department = ?");
                params.add(department);
            }
            
            if (position != null && !position.trim().isEmpty()) {
                sql.append(" AND position = ?");
                params.add(position);
            }
            
            if (minSalary != null) {
                sql.append(" AND total_salary >= ?");
                params.add(minSalary);
            }
            
            if (maxSalary != null) {
                sql.append(" AND total_salary <= ?");
                params.add(maxSalary);
            }
            
            // 添加排序和限制
            sql.append(" ORDER BY ").append(orderBy).append(" ").append(order);
            sql.append(" LIMIT ?");
            params.add(limit);
            
            log.info("执行查询 SQL: {}, 参数：{}", sql.toString(), params);
            
            return jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
        } catch (Exception e) {
            log.error("查询员工信息失败：{}", e.getMessage(), e);
            throw new RuntimeException("查询失败：" + e.getMessage());
        }
    }

    /**
     * 根据 ID 查询员工详情
     *
     * @param id 员工 ID
     * @return 员工信息
     */
    public Map<String, Object> getEmployeeById(Long id) {
        try {
            String sql = "SELECT * FROM employees WHERE id = ?";
            log.info("查询员工详情：id={}", id);
            
            return jdbcTemplate.queryForMap(sql, id);
            
        } catch (Exception e) {
            log.error("查询员工详情失败：{}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 获取员工统计信息
     *
     * @return 统计信息
     */
    public Map<String, Object> getEmployeeStatistics() {
        try {
            Map<String, Object> stats = new HashMap<>();
            
            // 总人数
            String countSql = "SELECT COUNT(*) FROM employees";
            long totalCount = jdbcTemplate.queryForObject(countSql, Long.class);
            stats.put("totalCount", totalCount);
            
            // 平均薪资
            String avgSalarySql = "SELECT AVG(total_salary) FROM employees";
            Double avgSalary = jdbcTemplate.queryForObject(avgSalarySql, Double.class);
            stats.put("avgSalary", avgSalary != null ? avgSalary : 0);
            
            // 最高薪资
            String maxSalarySql = "SELECT MAX(total_salary) FROM employees";
            Double maxSalary = jdbcTemplate.queryForObject(maxSalarySql, Double.class);
            stats.put("maxSalary", maxSalary != null ? maxSalary : 0);
            
            // 最低薪资
            String minSalarySql = "SELECT MIN(total_salary) FROM employees";
            Double minSalary = jdbcTemplate.queryForObject(minSalarySql, Double.class);
            stats.put("minSalary", minSalary != null ? minSalary : 0);
            
            // 部门统计
            String deptCountSql = "SELECT department, COUNT(*) as count FROM employees GROUP BY department";
            List<Map<String, Object>> deptStats = jdbcTemplate.queryForList(deptCountSql);
            stats.put("departmentStats", deptStats);
            
            log.info("获取员工统计信息成功");
            
            return stats;
            
        } catch (Exception e) {
            log.error("获取员工统计信息失败：{}", e.getMessage(), e);
            throw new RuntimeException("统计失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询员工信息
     *
     * @param page 页码（从 1 开始）
     * @param size 每页大小
     * @param department 部门
     * @param position 岗位
     * @return 分页结果
     */
    public Map<String, Object> queryEmployeesByPage(
            int page, int size, 
            String department, String position
    ) {
        try {
            // 构建查询 SQL
            StringBuilder querySql = new StringBuilder("SELECT * FROM employees WHERE 1=1");
            List<Object> params = new ArrayList<>();
            
            if (department != null && !department.trim().isEmpty()) {
                querySql.append(" AND department = ?");
                params.add(department);
            }
            
            if (position != null && !position.trim().isEmpty()) {
                querySql.append(" AND position = ?");
                params.add(position);
            }
            
            // 计算总数
            StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM employees WHERE 1=1");
            List<Object> countParams = new ArrayList<>();
            
            if (department != null && !department.trim().isEmpty()) {
                countSql.append(" AND department = ?");
                countParams.add(department);
            }
            
            if (position != null && !position.trim().isEmpty()) {
                countSql.append(" AND position = ?");
                countParams.add(position);
            }
            
            long total = jdbcTemplate.queryForObject(countSql.toString(), Long.class, countParams.toArray());
            
            // 添加分页参数
            int offset = (page - 1) * size;
            querySql.append(" ORDER BY id DESC LIMIT ? OFFSET ?");
            params.add(size);
            params.add(offset);
            
            List<Map<String, Object>> employees = jdbcTemplate.queryForList(
                    querySql.toString(), params.toArray());
            
            // 构建返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("list", employees);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            result.put("totalPages", (int) Math.ceil((double) total / size));
            
            log.info("分页查询员工信息成功：page={}, size={}, total={}", page, size, total);
            
            return result;
            
        } catch (Exception e) {
            log.error("分页查询员工信息失败：{}", e.getMessage(), e);
            throw new RuntimeException("查询失败：" + e.getMessage());
        }
    }

    /**
     * 获取所有部门列表
     *
     * @return 部门列表
     */
    public List<String> getAllDepartments() {
        try {
            String sql = "SELECT DISTINCT department FROM employees ORDER BY department";
            return jdbcTemplate.queryForList(sql, String.class);
        } catch (Exception e) {
            log.error("获取部门列表失败：{}", e.getMessage(), e);
            throw new RuntimeException("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取所有岗位列表
     *
     * @return 岗位列表
     */
    public List<String> getAllPositions() {
        try {
            String sql = "SELECT DISTINCT position FROM employees ORDER BY position";
            return jdbcTemplate.queryForList(sql, String.class);
        } catch (Exception e) {
            log.error("获取岗位列表失败：{}", e.getMessage(), e);
            throw new RuntimeException("获取失败：" + e.getMessage());
        }
    }
}
