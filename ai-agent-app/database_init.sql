-- ============================================
-- 数据库创建脚本
-- 数据库名称：ai_agent_db
-- ============================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS ai_agent_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2. 使用数据库
USE ai_agent_db;

-- 3. 创建员工表
CREATE TABLE IF NOT EXISTS employees (
    id INT PRIMARY KEY AUTO_INCREMENT COMMENT '员工 ID',
    name VARCHAR(50) NOT NULL COMMENT '姓名',
    department VARCHAR(50) NOT NULL COMMENT '部门',
    position VARCHAR(50) NOT NULL COMMENT '岗位',
    hire_date DATE NOT NULL COMMENT '入职日期',
    base_salary DECIMAL(10, 2) DEFAULT 0 COMMENT '基本工资',
    allowance DECIMAL(10, 2) DEFAULT 0 COMMENT '津贴',
    bonus DECIMAL(10, 2) DEFAULT 0 COMMENT '绩效奖金',
    total_salary DECIMAL(10, 2) DEFAULT 0 COMMENT '总薪资',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '电话',
    status VARCHAR(20) DEFAULT 'active' COMMENT '状态',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工信息表';

-- 4. 插入员工示例数据
INSERT INTO employees (name, department, position, hire_date, base_salary, allowance, bonus, total_salary, email, phone, status) VALUES
('罗刚', '销售部', '大客户经理', '2022-10-01', 15000.00, 6000.00, 20000.00, 41000.00, 'luogang@lsnu.edu.cn', '13800001001', 'active'),
('何伟', '技术部', '架构师', '2022-10-15', 28000.00, 1500.00, 9000.00, 38500.00, 'hewei@lsnu.edu.cn', '13800001002', 'active'),
('张伟', '技术部', '技术总监', '2021-01-01', 25000.00, 2000.00, 8000.00, 35000.00, 'zhangwei@lsnu.edu.cn', '13800001003', 'active'),
('陈静', '市场部', '市场总监', '2021-02-15', 22000.00, 3000.00, 10000.00, 35000.00, 'chenjing@lsnu.edu.cn', '13800001004', 'active'),
('黄杰', '销售部', '销售主管', '2022-06-01', 11000.00, 5000.00, 12000.00, 28000.00, 'huangjie@lsnu.edu.cn', '13800001005', 'active'),
('李明', '技术部', '高级开发工程师', '2023-03-10', 18000.00, 1000.00, 6000.00, 25000.00, 'liming@lsnu.edu.cn', '13800001006', 'active'),
('王芳', '人事部', '人事经理', '2020-08-20', 16000.00, 2000.00, 7000.00, 25000.00, 'wangfang@lsnu.edu.cn', '13800001007', 'active'),
('刘强', '财务部', '财务主管', '2021-05-15', 17000.00, 1500.00, 8000.00, 26500.00, 'liuqiang@lsnu.edu.cn', '13800001008', 'active'),
('赵丽', '市场部', '市场专员', '2023-07-01', 9000.00, 1000.00, 5000.00, 15000.00, 'zhaoli@lsnu.edu.cn', '13800001009', 'active'),
('孙鹏', '技术部', '前端开发工程师', '2023-09-15', 14000.00, 800.00, 5000.00, 19800.00, 'sunpeng@lsnu.edu.cn', '13800001010', 'active'),
('周婷', '销售部', '销售代表', '2023-11-01', 8000.00, 1500.00, 6000.00, 15500.00, 'zhouting@lsnu.edu.cn', '13800001011', 'active'),
('吴强', '技术部', '后端开发工程师', '2022-12-10', 16000.00, 1200.00, 7000.00, 24200.00, 'wuqiang@lsnu.edu.cn', '13800001012', 'active'),
('郑雪', '人事部', '招聘专员', '2023-04-20', 10000.00, 800.00, 4000.00, 14800.00, 'zhengxue@lsnu.edu.cn', '13800001013', 'active'),
('冯磊', '财务部', '会计', '2022-08-15', 12000.00, 1000.00, 5000.00, 18000.00, 'fenglei@lsnu.edu.cn', '13800001014', 'active'),
('陈浩', '技术部', '测试工程师', '2023-06-01', 13000.00, 900.00, 5500.00, 19400.00, 'chenhao@lsnu.edu.cn', '13800001015', 'active');

-- 5. 创建订单表
CREATE TABLE IF NOT EXISTS orders (
    id INT PRIMARY KEY AUTO_INCREMENT COMMENT '订单 ID',
    order_no VARCHAR(50) NOT NULL COMMENT '订单号',
    customer_name VARCHAR(50) NOT NULL COMMENT '客户名称',
    product_name VARCHAR(100) NOT NULL COMMENT '产品名称',
    quantity INT NOT NULL DEFAULT 1 COMMENT '数量',
    unit_price DECIMAL(10, 2) NOT NULL COMMENT '单价',
    total_amount DECIMAL(10, 2) NOT NULL COMMENT '总金额',
    order_date DATE NOT NULL COMMENT '订单日期',
    employee_id INT COMMENT '处理员工 ID（关联 employees 表）',
    status VARCHAR(20) DEFAULT 'pending' COMMENT '状态',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 6. 插入订单示例数据（包含员工关联）
-- 员工 ID 对应关系：1=罗刚 (销售), 2=何伟 (技术), 3=张伟 (技术), 4=陈静 (市场), 5=黄杰 (销售)
INSERT INTO orders (order_no, customer_name, product_name, quantity, unit_price, total_amount, order_date, employee_id, status) VALUES
('ORD20231001001', '张三', '笔记本电脑', 2, 5999.00, 11998.00, '2023-10-01', 1, 'completed'),
('ORD20231005002', '李四', '无线鼠标', 10, 199.00, 1990.00, '2023-10-05', 1, 'completed'),
('ORD20231010003', '王五', '机械键盘', 5, 899.00, 4495.00, '2023-10-10', 5, 'processing'),
('ORD20231015004', '赵六', '显示器', 3, 2999.00, 8997.00, '2023-10-15', 1, 'completed'),
('ORD20231020005', '钱七', '平板电脑', 1, 4999.00, 4999.00, '2023-10-20', 4, 'pending'),
('ORD20231025006', '孙八', 'U 盘', 50, 89.00, 4450.00, '2023-10-25', 1, 'completed'),
('ORD20231101007', '周九', '耳机', 20, 599.00, 11980.00, '2023-11-01', 5, 'processing'),
('ORD20231105008', '吴十', '打印机', 2, 3599.00, 7198.00, '2023-11-05', 1, 'completed'),
('ORD20231110009', '郑十一', '路由器', 15, 399.00, 5985.00, '2023-11-10', 4, 'pending'),
('ORD20231115010', '冯十二', '摄像头', 8, 299.00, 2392.00, '2023-11-15', 5, 'completed'),
('ORD20231120011', '陈十三', '服务器', 1, 15999.00, 15999.00, '2023-11-20', 2, 'completed'),
('ORD20231125012', '褚十四', '网络设备', 3, 4599.00, 13797.00, '2023-11-25', 3, 'completed'),
('ORD20231201013', '卫十五', '软件授权', 5, 1999.00, 9995.00, '2023-12-01', 2, 'processing'),
('ORD20231205014', '蒋十六', '云服务', 12, 899.00, 10788.00, '2023-12-05', 3, 'completed'),
('ORD20231210015', '沈十七', '存储设备', 2, 6999.00, 13998.00, '2023-12-10', 2, 'completed');

-- 7. 示例：查询员工及其订单统计
-- SELECT e.name, e.department, COUNT(o.id) as order_count, SUM(o.total_amount) as total_sales
-- FROM employees e
-- LEFT JOIN orders o ON e.id = o.employee_id
-- GROUP BY e.id, e.name, e.department
-- ORDER BY total_sales DESC;

-- 完成！
