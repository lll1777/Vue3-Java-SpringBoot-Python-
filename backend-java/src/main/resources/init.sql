-- 创建数据库
CREATE DATABASE IF NOT EXISTS campus_repair CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE campus_repair;

-- 角色表
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认角色
INSERT INTO roles (name, description) VALUES 
('ROLE_STUDENT', '学生角色'),
('ROLE_TEACHER', '教师角色'),
('ROLE_MAINTENANCE', '维修人员角色'),
('ROLE_ADMIN', '管理员角色');

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100),
    department VARCHAR(100),
    enabled BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 故障分类表
CREATE TABLE IF NOT EXISTS fault_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    parent_code VARCHAR(50),
    sort_order INT DEFAULT 0,
    description TEXT,
    keywords TEXT,
    enabled BOOLEAN DEFAULT TRUE,
    usage_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认故障分类
INSERT INTO fault_categories (code, name, sort_order, keywords, enabled) VALUES 
('ELEC', '电气设备故障', 1, '电,灯,插座,开关,电路,电线,跳闸,断电,短路', TRUE),
('PLUMB', '水暖设备故障', 2, '水,水管,漏水,水龙头,马桶,下水道,堵塞,阀门', TRUE),
('IT', 'IT设备故障', 3, '电脑,网络,打印机,投影仪,音响,麦克风,显示器', TRUE),
('FURNITURE', '家具设备故障', 4, '桌椅,柜子,门,锁,窗户,玻璃,地板,墙面', TRUE),
('HVAC', '空调通风故障', 5, '空调,制冷,制热,风扇,通风,冷气,暖气', TRUE),
('LIFT', '电梯故障', 6, '电梯,扶梯,升降,被困', TRUE),
('FIRE', '消防设备故障', 7, '消防,灭火器,烟感,喷淋,报警,消防栓', TRUE),
('OTHER', '其他故障', 99, '', TRUE);

-- 资产表
CREATE TABLE IF NOT EXISTS assets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50),
    model VARCHAR(100),
    serial_number VARCHAR(100),
    purchase_date DATE,
    purchase_price DECIMAL(10,2),
    location VARCHAR(200),
    department VARCHAR(100),
    status VARCHAR(20) DEFAULT 'NORMAL',
    responsible_person_id BIGINT,
    specifications TEXT,
    warranty_info TEXT,
    last_maintenance_date DATETIME,
    next_maintenance_date DATETIME,
    remarks TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (responsible_person_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 库存表
CREATE TABLE IF NOT EXISTS inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50),
    unit VARCHAR(20),
    specifications VARCHAR(200),
    quantity INT DEFAULT 0,
    min_stock INT DEFAULT 10,
    max_stock INT DEFAULT 100,
    unit_price DECIMAL(10,2),
    supplier VARCHAR(200),
    remarks TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 报修单表
CREATE TABLE IF NOT EXISTS repair_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(30) NOT NULL UNIQUE,
    submitter_id BIGINT NOT NULL,
    assigned_to BIGINT,
    asset_id BIGINT,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    fault_category VARCHAR(100),
    location VARCHAR(200),
    contact_info VARCHAR(100),
    status VARCHAR(20) DEFAULT 'PENDING',
    priority VARCHAR(20) DEFAULT 'NORMAL',
    image_urls TEXT,
    submitted_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    assigned_at DATETIME,
    started_at DATETIME,
    completed_at DATETIME,
    closed_at DATETIME,
    urgency_count INT DEFAULT 0,
    last_urgency_at DATETIME,
    previous_technician BIGINT,
    solution TEXT,
    materials_used TEXT,
    labor_hours DECIMAL(5,1),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (submitter_id) REFERENCES users(id),
    FOREIGN KEY (assigned_to) REFERENCES users(id),
    FOREIGN KEY (previous_technician) REFERENCES users(id),
    FOREIGN KEY (asset_id) REFERENCES assets(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 状态历史表
CREATE TABLE IF NOT EXISTS status_histories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id BIGINT NOT NULL,
    from_status VARCHAR(20),
    to_status VARCHAR(20) NOT NULL,
    operator_id BIGINT,
    remark TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id),
    FOREIGN KEY (operator_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 转派历史表
CREATE TABLE IF NOT EXISTS transfer_histories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id BIGINT NOT NULL,
    from_technician_id BIGINT NOT NULL,
    to_technician_id BIGINT NOT NULL,
    operator_id BIGINT,
    reason TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id),
    FOREIGN KEY (from_technician_id) REFERENCES users(id),
    FOREIGN KEY (to_technician_id) REFERENCES users(id),
    FOREIGN KEY (operator_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 评价表
CREATE TABLE IF NOT EXISTS evaluations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id BIGINT NOT NULL UNIQUE,
    evaluator_id BIGINT NOT NULL,
    technician_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment TEXT,
    on_time BOOLEAN DEFAULT FALSE,
    professional BOOLEAN DEFAULT FALSE,
    friendly BOOLEAN DEFAULT FALSE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id),
    FOREIGN KEY (evaluator_id) REFERENCES users(id),
    FOREIGN KEY (technician_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认测试用户（密码为 123456，已加密）
-- 注意：实际部署时请使用 Spring Security 的 BCryptPasswordEncoder 生成加密密码
-- 以下是 BCrypt 加密后的 "123456" 密码示例
INSERT INTO users (username, password, real_name, phone, email, department, enabled) VALUES 
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '管理员', '13800138000', 'admin@example.com', '后勤管理处', TRUE),
('worker', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '张维修', '13800138001', 'worker@example.com', '维修科', TRUE),
('student', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '李学生', '13800138002', 'student@example.com', '计算机学院', TRUE),
('teacher', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '王教师', '13800138003', 'teacher@example.com', '数学学院', TRUE);

-- 分配角色
INSERT INTO user_roles (user_id, role_id) VALUES 
(1, 4),  -- admin -> ROLE_ADMIN
(2, 3),  -- worker -> ROLE_MAINTENANCE
(3, 1),  -- student -> ROLE_STUDENT
(4, 2);  -- teacher -> ROLE_TEACHER

-- 插入测试资产数据
INSERT INTO assets (asset_code, name, category, model, location, department, status) VALUES 
('ASSET001', '戴尔台式电脑', '电子设备', 'OptiPlex 7010', '教学楼A座301室', '计算机学院', 'NORMAL'),
('ASSET002', '惠普打印机', '办公设备', 'LaserJet Pro M404', '教学楼A座301室', '计算机学院', 'NORMAL'),
('ASSET003', '三菱空调', '空调设备', 'MSZ-FJ12VA', '教学楼A座301室', '计算机学院', 'NORMAL'),
('ASSET004', '奥的斯电梯', '电梯设备', 'Gen2', '教学楼A座', '后勤管理处', 'NORMAL'),
('ASSET005', '华为投影仪', '投影设备', 'EC6108V9', '教学楼A座302室', '数学学院', 'NORMAL');

-- 插入测试库存数据
INSERT INTO inventory (item_code, name, category, unit, quantity, min_stock, max_stock, unit_price, supplier) VALUES 
('ITEM001', '白炽灯泡', '电子配件', '个', 50, 20, 200, 5.00, '某某电器供应商'),
('ITEM002', '螺丝刀套装', '工具耗材', '套', 15, 5, 50, 80.00, '某某工具供应商'),
('ITEM003', '清洁消毒液', '清洁用品', '瓶', 30, 10, 100, 25.00, '某某清洁用品供应商'),
('ITEM004', '打印纸A4', '办公耗材', '包', 100, 20, 500, 20.00, '某某办公用品供应商'),
('ITEM005', '开关面板', '电子配件', '个', 25, 15, 100, 15.00, '某某电器供应商');

-- 插入测试报修单数据
INSERT INTO repair_orders (order_number, submitter_id, title, description, fault_category, location, contact_info, status, priority) VALUES 
('BX20240101000001', 3, '教室电灯不亮', '教学楼A座301室，第一排的日光灯不亮，已经两天了。', '电气设备故障', '教学楼A座301室', '13800138002', 'PENDING', 'NORMAL'),
('BX20240101000002', 4, '办公室空调漏水', '行政楼205室，空调漏水，滴到办公桌上了。', '空调通风故障', '行政楼205室', '13800138003', 'ASSIGNED', 'HIGH'),
('BX20240101000003', 3, '电脑无法开机', '实验室的戴尔电脑无法开机，按电源键没有反应。', 'IT设备故障', '计算机学院实验室', '13800138002', 'IN_PROGRESS', 'NORMAL'),
('BX20240101000004', 4, '打印机卡纸', '打印室的惠普打印机频繁卡纸，需要维修。', 'IT设备故障', '行政楼打印室', '13800138003', 'COMPLETED', 'NORMAL');

-- 更新第二个报修单的分配信息
UPDATE repair_orders SET assigned_to = 2, assigned_at = NOW() WHERE id = 2;

-- 更新第三个报修单的分配和开始信息
UPDATE repair_orders SET assigned_to = 2, assigned_at = NOW(), started_at = NOW() WHERE id = 3;

-- 更新第四个报修单的分配、开始和完成信息
UPDATE repair_orders SET assigned_to = 2, assigned_at = NOW(), started_at = NOW(), completed_at = NOW(), solution = '清理了打印机内部的纸张碎屑，调整了进纸器。' WHERE id = 4;
