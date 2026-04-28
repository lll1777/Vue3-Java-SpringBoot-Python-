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
('ROLE_ADMIN', '管理员角色')
ON DUPLICATE KEY UPDATE description=VALUES(description);

-- 技能表
CREATE TABLE IF NOT EXISTS skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    fault_categories VARCHAR(500),
    sort_order INT DEFAULT 0,
    enabled BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入技能数据
INSERT INTO skills (code, name, description, fault_categories, sort_order, enabled) VALUES 
('ELECTRIC', '电工技能', '处理电气设备故障，包括灯具、开关、插座、电路等', '电气设备故障,电路故障,照明故障', 1, TRUE),
('PLUMBING', '水暖工技能', '处理水暖和管道故障，包括漏水、堵塞、阀门等', '水暖设备故障,管道故障', 2, TRUE),
('HVAC', '空调通风技能', '处理空调和通风系统故障', '空调通风故障,制冷故障', 3, TRUE),
('IT', 'IT技术技能', '处理电脑、网络、打印机等IT设备故障', 'IT设备故障,网络故障', 4, TRUE),
('FURNITURE', '家具维修技能', '处理家具、门窗等故障', '家具设备故障,门窗故障', 5, TRUE),
('LIFT', '电梯维修技能', '处理电梯和扶梯故障', '电梯故障', 6, TRUE),
('FIRE', '消防设备技能', '处理消防设备故障', '消防设备故障', 7, TRUE),
('GENERAL', '综合维修技能', '处理各类综合维修任务', '其他故障', 99, TRUE)
ON DUPLICATE KEY UPDATE 
    name=VALUES(name), 
    description=VALUES(description),
    fault_categories=VALUES(fault_categories),
    sort_order=VALUES(sort_order);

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
    max_workload INT DEFAULT 10,
    version BIGINT DEFAULT 0,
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

-- 用户技能关联表
CREATE TABLE IF NOT EXISTS user_skills (
    user_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, skill_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 房间表
CREATE TABLE IF NOT EXISTS rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    building VARCHAR(100) NOT NULL,
    floor VARCHAR(50) NOT NULL,
    room_number VARCHAR(50) NOT NULL,
    department VARCHAR(100),
    description VARCHAR(500),
    capacity INT,
    room_type VARCHAR(50),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_room_unique (building, floor, room_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入房间数据
INSERT INTO rooms (building, floor, room_number, department, description, room_type) VALUES 
('教学楼A座', '1层', '101室', '计算机学院', '多媒体教室', '教室'),
('教学楼A座', '1层', '102室', '计算机学院', '普通教室', '教室'),
('教学楼A座', '2层', '201室', '计算机学院', '实验室', '实验室'),
('教学楼A座', '2层', '202室', '计算机学院', '机房', '机房'),
('教学楼A座', '3层', '301室', '计算机学院', '多媒体教室', '教室'),
('教学楼A座', '3层', '302室', '数学学院', '普通教室', '教室'),
('行政楼', '1层', '101室', '后勤管理处', '办公室', '办公室'),
('行政楼', '2层', '201室', '教务处', '办公室', '办公室'),
('行政楼', '2层', '205室', '院长办公室', '办公室', '办公室'),
('实验楼', '1层', '101室', '物理学院', '物理实验室', '实验室'),
('实验楼', '2层', '201室', '化学学院', '化学实验室', '实验室')
ON DUPLICATE KEY UPDATE 
    department=VALUES(department),
    description=VALUES(description),
    room_type=VALUES(room_type);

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
('OTHER', '其他故障', 99, '', TRUE)
ON DUPLICATE KEY UPDATE 
    name=VALUES(name), 
    sort_order=VALUES(sort_order),
    keywords=VALUES(keywords);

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
    room_id BIGINT,
    location VARCHAR(200),
    department VARCHAR(100),
    status VARCHAR(20) DEFAULT 'NORMAL',
    responsible_person_id BIGINT,
    specifications TEXT,
    warranty_info TEXT,
    last_maintenance_date DATETIME,
    next_maintenance_date DATETIME,
    remarks TEXT,
    version BIGINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (room_id) REFERENCES rooms(id),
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
    room_id BIGINT,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    fault_category VARCHAR(100),
    required_skill_code VARCHAR(50),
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
    version BIGINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (submitter_id) REFERENCES users(id),
    FOREIGN KEY (assigned_to) REFERENCES users(id),
    FOREIGN KEY (previous_technician) REFERENCES users(id),
    FOREIGN KEY (asset_id) REFERENCES assets(id),
    FOREIGN KEY (room_id) REFERENCES rooms(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 派单锁表
CREATE TABLE IF NOT EXISTS dispatch_locks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id BIGINT NOT NULL,
    lock_key VARCHAR(100) NOT NULL,
    technician_id BIGINT NOT NULL,
    acquired_at DATETIME NOT NULL,
    expired_at DATETIME,
    released BOOLEAN DEFAULT FALSE,
    released_at DATETIME,
    version BIGINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dispatch_lock (repair_order_id, lock_key),
    INDEX idx_repair_order (repair_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 资产维修历史表
CREATE TABLE IF NOT EXISTS asset_maintenance_histories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_id BIGINT NOT NULL,
    repair_order_id BIGINT,
    type VARCHAR(50) NOT NULL,
    description TEXT,
    solution TEXT,
    technician_id BIGINT,
    labor_hours DECIMAL(5,1) DEFAULT 0.0,
    cost DECIMAL(10,2) DEFAULT 0.0,
    start_time DATETIME,
    end_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (asset_id) REFERENCES assets(id),
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id),
    FOREIGN KEY (technician_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 维修耗材使用记录表
CREATE TABLE IF NOT EXISTS repair_material_usages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id BIGINT NOT NULL,
    asset_id BIGINT,
    inventory_item_id BIGINT,
    item_name VARCHAR(100) NOT NULL,
    item_code VARCHAR(50),
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(10,2) DEFAULT 0.0,
    total_price DECIMAL(10,2) DEFAULT 0.0,
    unit VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id),
    FOREIGN KEY (asset_id) REFERENCES assets(id),
    FOREIGN KEY (inventory_item_id) REFERENCES inventory(id)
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

-- 插入默认测试用户（密码为 123456，已用 BCrypt 加密）
INSERT INTO users (username, password, real_name, phone, email, department, enabled, max_workload) VALUES 
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '管理员', '13800138000', 'admin@example.com', '后勤管理处', TRUE, 15),
('worker', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '张维修', '13800138001', 'worker@example.com', '维修科', TRUE, 10),
('worker2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '李电工', '13800138010', 'worker2@example.com', '维修科', TRUE, 10),
('worker3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '王水暖', '13800138011', 'worker3@example.com', '维修科', TRUE, 10),
('student', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '李学生', '13800138002', 'student@example.com', '计算机学院', TRUE, 10),
('teacher', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '王教师', '13800138003', 'teacher@example.com', '数学学院', TRUE, 10)
ON DUPLICATE KEY UPDATE 
    password=VALUES(password),
    real_name=VALUES(real_name),
    phone=VALUES(phone),
    email=VALUES(email),
    department=VALUES(department),
    max_workload=VALUES(max_workload);

-- 分配角色
INSERT INTO user_roles (user_id, role_id) VALUES 
(1, 4),  -- admin -> ROLE_ADMIN
(2, 3),  -- worker -> ROLE_MAINTENANCE
(3, 3),  -- worker2 -> ROLE_MAINTENANCE
(4, 3),  -- worker3 -> ROLE_MAINTENANCE
(5, 1),  -- student -> ROLE_STUDENT
(6, 2)   -- teacher -> ROLE_TEACHER
ON DUPLICATE KEY UPDATE user_id=user_id;

-- 分配技能给维修人员
-- worker (张维修) - 综合维修 + IT技能
INSERT INTO user_skills (user_id, skill_id) VALUES 
(2, 8),  -- GENERAL
(2, 4)   -- IT
ON DUPLICATE KEY UPDATE user_id=user_id;

-- worker2 (李电工) - 电工技能 + 空调技能
INSERT INTO user_skills (user_id, skill_id) VALUES 
(3, 1),  -- ELECTRIC
(3, 3)   -- HVAC
ON DUPLICATE KEY UPDATE user_id=user_id;

-- worker3 (王水暖) - 水暖工技能 + 家具维修技能
INSERT INTO user_skills (user_id, skill_id) VALUES 
(4, 2),  -- PLUMBING
(4, 5)   -- FURNITURE
ON DUPLICATE KEY UPDATE user_id=user_id;

-- 插入测试资产数据
INSERT INTO assets (asset_code, name, category, model, room_id, location, department, status) VALUES 
('ASSET001', '戴尔台式电脑', '电子设备', 'OptiPlex 7010', 5, '教学楼A座301室', '计算机学院', 'NORMAL'),
('ASSET002', '惠普打印机', '办公设备', 'LaserJet Pro M404', 5, '教学楼A座301室', '计算机学院', 'NORMAL'),
('ASSET003', '三菱空调', '空调设备', 'MSZ-FJ12VA', 5, '教学楼A座301室', '计算机学院', 'NORMAL'),
('ASSET004', '奥的斯电梯', '电梯设备', 'Gen2', NULL, '教学楼A座', '后勤管理处', 'NORMAL'),
('ASSET005', '华为投影仪', '投影设备', 'EC6108V9', 6, '教学楼A座302室', '数学学院', 'NORMAL'),
('ASSET006', '联想台式电脑', '电子设备', 'ThinkCentre M920t', 3, '教学楼A座201室', '计算机学院', 'NORMAL'),
('ASSET007', '格力空调', '空调设备', 'KFR-35GW', 6, '教学楼A座302室', '数学学院', 'NORMAL')
ON DUPLICATE KEY UPDATE 
    name=VALUES(name),
    category=VALUES(category),
    model=VALUES(model),
    room_id=VALUES(room_id),
    location=VALUES(location),
    department=VALUES(department),
    status=VALUES(status);

-- 插入测试库存数据
INSERT INTO inventory (item_code, name, category, unit, quantity, min_stock, max_stock, unit_price, supplier) VALUES 
('ITEM001', '白炽灯泡', '电子配件', '个', 50, 20, 200, 5.00, '某某电器供应商'),
('ITEM002', '螺丝刀套装', '工具耗材', '套', 15, 5, 50, 80.00, '某某工具供应商'),
('ITEM003', '清洁消毒液', '清洁用品', '瓶', 30, 10, 100, 25.00, '某某清洁用品供应商'),
('ITEM004', '打印纸A4', '办公耗材', '包', 100, 20, 500, 20.00, '某某办公用品供应商'),
('ITEM005', '开关面板', '电子配件', '个', 25, 15, 100, 15.00, '某某电器供应商')
ON DUPLICATE KEY UPDATE 
    name=VALUES(name),
    category=VALUES(category),
    quantity=VALUES(quantity),
    unit_price=VALUES(unit_price);
