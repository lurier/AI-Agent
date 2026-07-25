package com.aiagent.controller;

import com.aiagent.service.DatabaseQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据库查询控制器
 * 提供纯粹的员工信息查询业务逻辑，不包含 AI 大模型交互
 */
@Slf4j
@RestController
@RequestMapping("/api/database")
public class DatabaseQueryController {

    @Autowired
    private DatabaseQueryService databaseQueryService;

    /**
     * 查询员工信息
     * GET /api/database/employees
     * 支持多种查询参数：
     * - department: 按部门查询
     * - position: 按岗位查询
     * - minSalary: 最低薪资
     * - maxSalary: 最高薪资
     * - limit: 返回结果数量限制（默认 20）
     * - orderBy: 排序字段（默认 id）
     * - order: 排序方式 asc/desc（默认 desc）
     */
    @GetMapping("/employees")
    public Map<String, Object> queryEmployees(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String position,
            @RequestParam(required = false) Double minSalary,
            @RequestParam(required = false) Double maxSalary,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "id") String orderBy,
            @RequestParam(defaultValue = "desc") String order
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("查询员工信息：department={}, position={}, minSalary={}, maxSalary={}, limit={}, orderBy={}, order={}",
                    department, position, minSalary, maxSalary, limit, orderBy, order);
            
            List<Map<String, Object>> employees = databaseQueryService.queryEmployees(
                    department, position, minSalary, maxSalary, limit, orderBy, order);
            
            result.put("code", 200);
            result.put("message", "查询成功");
            result.put("data", employees);
            result.put("count", employees.size());
            
            return result;
        } catch (Exception e) {
            log.error("查询员工信息失败：{}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "查询失败：" + e.getMessage());
            result.put("data", null);
            return result;
        }
    }

    /**
     * 获取员工详情
     * GET /api/database/employees/{id}
     */
    @GetMapping("/employees/{id}")
    public Map<String, Object> getEmployeeById(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("查询员工详情：id={}", id);
            
            Map<String, Object> employee = databaseQueryService.getEmployeeById(id);
            
            if (employee != null) {
                result.put("code", 200);
                result.put("message", "查询成功");
                result.put("data", employee);
            } else {
                result.put("code", 404);
                result.put("message", "员工不存在");
                result.put("data", null);
            }
            
            return result;
        } catch (Exception e) {
            log.error("查询员工详情失败：{}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "查询失败：" + e.getMessage());
            result.put("data", null);
            return result;
        }
    }

    /**
     * 统计员工信息
     * GET /api/database/employees/statistics
     */
    @GetMapping("/employees/statistics")
    public Map<String, Object> getEmployeeStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("统计员工信息");
            
            Map<String, Object> statistics = databaseQueryService.getEmployeeStatistics();
            
            result.put("code", 200);
            result.put("message", "统计成功");
            result.put("data", statistics);
            
            return result;
        } catch (Exception e) {
            log.error("统计员工信息失败：{}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "统计失败：" + e.getMessage());
            result.put("data", null);
            return result;
        }
    }

    /**
     * 分页查询员工信息
     * GET /api/database/employees/page?page=1&size=10
     */
    @GetMapping("/employees/page")
    public Map<String, Object> queryEmployeesByPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String position
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("分页查询员工信息：page={}, size={}, department={}, position={}", page, size, department, position);
            
            Map<String, Object> pageResult = databaseQueryService.queryEmployeesByPage(
                    page, size, department, position);
            
            result.put("code", 200);
            result.put("message", "查询成功");
            result.put("data", pageResult);
            
            return result;
        } catch (Exception e) {
            log.error("分页查询员工信息失败：{}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "查询失败：" + e.getMessage());
            result.put("data", null);
            return result;
        }
    }

    /**
     * 获取所有部门列表
     * GET /api/database/departments
     */
    @GetMapping("/departments")
    public Map<String, Object> getDepartments() {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("获取部门列表");
            
            List<String> departments = databaseQueryService.getAllDepartments();
            
            result.put("code", 200);
            result.put("message", "获取成功");
            result.put("data", departments);
            
            return result;
        } catch (Exception e) {
            log.error("获取部门列表失败：{}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "获取失败：" + e.getMessage());
            result.put("data", null);
            return result;
        }
    }

    /**
     * 获取所有岗位列表
     * GET /api/database/positions
     */
    @GetMapping("/positions")
    public Map<String, Object> getPositions() {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("获取岗位列表");
            
            List<String> positions = databaseQueryService.getAllPositions();
            
            result.put("code", 200);
            result.put("message", "获取成功");
            result.put("data", positions);
            
            return result;
        } catch (Exception e) {
            log.error("获取岗位列表失败：{}", e.getMessage(), e);
            result.put("code", 500);
            result.put("message", "获取失败：" + e.getMessage());
            result.put("data", null);
            return result;
        }
    }
}
