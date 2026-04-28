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
('ROLE_TECHNICIAN', '维修人员角色'),
('ROLE_ADMIN', '管理员角色');

-- 工种表（派单匹配核心）
CREATE TABLE IF NOT EXISTS work_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    keywords TEXT,
    sort_order INT DEFAULT 0,
    enabled BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认工种
INSERT INTO work_types (code, name, description, keywords, sort_order, enabled) VALUES 
('ELEC', '电工', '电气设备维修', '电,灯,插座,开关,电路,电线,跳闸,断电,短路', 1, TRUE),
('PLUMB', '水暖工', '水暖设备维修', '水,水管,漏水,水龙头,马桶,下水道,堵塞,阀门', 2, TRUE),
('IT', 'IT工程师', 'IT设备维修', '电脑,网络,打印机,投影仪,音响,麦克风,显示器,系统', 3, TRUE),
('CARP', '木工', '家具设备维修', '桌椅,柜子,门,锁,窗户,玻璃,地板,墙面', 4, TRUE),
('HVAC', '空调维修', '空调通风设备维修', '空调,制冷,制热,风扇,通风,冷气,暖气,冷媒', 5, TRUE),
('LIFT', '电梯维修', '电梯设备维修', '电梯,扶梯,升降,被困,安全', 6, TRUE),
('FIRE', '消防维修', '消防设备维修', '消防,灭火器,烟感,喷淋,报警,消防栓', 7, TRUE),
('GENERAL', '综合维修', '综合维修服务', '', 99, TRUE);

-- 房间表（位置管理核心）
CREATE TABLE IF NOT EXISTS rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    building VARCHAR(100) NOT NULL COMMENT '建筑名称',
    floor VARCHAR(20) NOT NULL COMMENT '楼层',
    room_number VARCHAR(50) NOT NULL COMMENT '房间号',
    room_name VARCHAR(100) COMMENT '房间名称',
    department VARCHAR(100) COMMENT '所属部门',
    description TEXT,
    enabled BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_building_floor_room (building, floor, room_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认房间数据
INSERT INTO rooms (building, floor, room_number, room_name, department, description, enabled) VALUES 
('教学楼A座', '1层', '101', '多媒体教室', '计算机学院', '可容纳60人的多媒体教室', TRUE),
('教学楼A座', '1层', '102', '普通教室', '计算机学院', '可容纳45人的普通教室', TRUE),
('教学楼A座', '2层', '201', '计算机实验室', '计算机学院', '配备40台电脑的实验室', TRUE),
('教学楼A座', '2层', '202', '网络中心', '信息中心', '校园网核心机房', TRUE),
('教学楼A座', '3层', '301', '教师办公室', '计算机学院', '教师办公区域', TRUE),
('教学楼A座', '3层', '302', '会议室', '计算机学院', '小型会议室', TRUE),
('行政楼', '1层', '101', '接待室', '校长办公室', '接待来访宾客', TRUE),
('行政楼', '2层', '201', '财务室', '财务处', '财务办公', TRUE),
('行政楼', '2层', '205', '办公室', '后勤管理处', '行政办公区域', TRUE),
('图书馆', '1层', '101', '借阅大厅', '图书馆', '图书借阅服务', TRUE),
('图书馆', '2层', '201', '阅览室', '图书馆', '期刊杂志阅览', TRUE);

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

-- 用户-工种关联表
CREATE TABLE IF NOT EXISTS user_work_types (
    user_id BIGINT NOT NULL,
    work_type_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, work_type_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (work_type_id) REFERENCES work_types(id) ON DELETE CASCADE,
    INDEX idx_user_work_type (user_id, work_type_id)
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

-- 故障分类-工种关联表
CREATE TABLE IF NOT EXISTS fault_category_work_types (
    fault_category_id BIGINT NOT NULL,
    work_type_id BIGINT NOT NULL,
    PRIMARY KEY (fault_category_id, work_type_id),
    FOREIGN KEY (fault_category_id) REFERENCES fault_categories(id) ON DELETE CASCADE,
    FOREIGN KEY (work_type_id) REFERENCES work_types(id) ON DELETE CASCADE,
    INDEX idx_fault_category_work_type (fault_category_id, work_type_id)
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

-- 建立故障分类与工种的关联
INSERT INTO fault_category_work_types (fault_category_id, work_type_id) VALUES 
(1, 1),  -- 电气设备故障 -> 电工
(2, 2),  -- 水暖设备故障 -> 水暖工
(3, 3),  -- IT设备故障 -> IT工程师
(4, 4),  -- 家具设备故障 -> 木工
(5, 5),  -- 空调通风故障 -> 空调维修
(6, 6),  -- 电梯故障 -> 电梯维修
(7, 7);  -- 消防设备故障 -> 消防维修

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
    location VARCHAR(200) COMMENT '旧位置字段，已废弃',
    department VARCHAR(100),
    status VARCHAR(20) DEFAULT 'NORMAL',
    room_id BIGINT COMMENT '房间ID',
    work_type_id BIGINT COMMENT '工种ID',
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
    FOREIGN KEY (work_type_id) REFERENCES work_types(id),
    FOREIGN KEY (responsible_person_id) REFERENCES users(id),
    INDEX idx_asset_room (room_id),
    INDEX idx_asset_status (status),
    INDEX idx_asset_work_type (work_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 资产维修历史记录表
CREATE TABLE IF NOT EXISTS asset_maintenance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_id BIGINT NOT NULL,
    repair_order_id BIGINT,
    technician_id BIGINT,
    fault_description TEXT,
    solution TEXT,
    labor_hours DECIMAL(5,1),
    result VARCHAR(20) DEFAULT 'REPAIRED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE,
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id) ON DELETE SET NULL,
    FOREIGN KEY (technician_id) REFERENCES users(id),
    INDEX idx_maintenance_asset (asset_id),
    INDEX idx_maintenance_order (repair_order_id),
    INDEX idx_maintenance_technician (technician_id)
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

-- 维修耗材记录表
CREATE TABLE IF NOT EXISTS repair_materials (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id BIGINT NOT NULL,
    asset_id BIGINT,
    inventory_id BIGINT,
    item_name VARCHAR(100) NOT NULL,
    specifications VARCHAR(200),
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(10,2),
    total_price DECIMAL(10,2),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id) ON DELETE CASCADE,
    FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE SET NULL,
    FOREIGN KEY (inventory_id) REFERENCES inventory(id) ON DELETE SET NULL,
    INDEX idx_material_order (repair_order_id),
    INDEX idx_material_asset (asset_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 报修单表
CREATE TABLE IF NOT EXISTS repair_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(30) NOT NULL UNIQUE,
    submitter_id BIGINT NOT NULL,
    assigned_to BIGINT,
    asset_id BIGINT,
    room_id BIGINT COMMENT '房间ID',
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
    materials_used TEXT COMMENT '旧耗材字段，已废弃',
    labor_hours DECIMAL(5,1),
    version BIGINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (submitter_id) REFERENCES users(id),
    FOREIGN KEY (assigned_to) REFERENCES users(id),
    FOREIGN KEY (previous_technician) REFERENCES users(id),
    FOREIGN KEY (asset_id) REFERENCES assets(id),
    FOREIGN KEY (room_id) REFERENCES rooms(id),
    INDEX idx_order_status (status),
    INDEX idx_order_asset (asset_id),
    INDEX idx_order_room (room_id),
    INDEX idx_order_submitter (submitter_id),
    INDEX idx_order_assigned (assigned_to)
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
('tech_elec', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '张电工', '13800138001', 'zhanggong@example.com', '维修科', TRUE),
('tech_plumb', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '李水工', '13800138002', 'ligong@example.com', '维修科', TRUE),
('tech_it', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '王IT', '13800138003', 'wangit@example.com', '维修科', TRUE),
('student', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '李学生', '13800138004', 'student@example.com', '计算机学院', TRUE),
('teacher', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '赵教师', '13800138005', 'teacher@example.com', '数学学院', TRUE);

-- 分配角色
INSERT INTO user_roles (user_id, role_id) VALUES 
(1, 4),  -- admin -> ROLE_ADMIN
(2, 3),  -- tech_elec -> ROLE_TECHNICIAN
(3, 3),  -- tech_plumb -> ROLE_TECHNICIAN
(4, 3),  -- tech_it -> ROLE_TECHNICIAN
(5, 1),  -- student -> ROLE_STUDENT
(6, 2);  -- teacher -> ROLE_TEACHER

-- 分配工种给维修人员
INSERT INTO user_work_types (user_id, work_type_id) VALUES 
(2, 1),  -- 张电工 -> 电工
(2, 7),  -- 张电工 -> 消防维修（兼职）
(3, 2),  -- 李水工 -> 水暖工
(3, 5),  -- 李水工 -> 空调维修（兼职）
(4, 3),  -- 王IT -> IT工程师
(4, 8);  -- 王IT -> 综合维修

-- 插入测试资产数据
INSERT INTO assets (asset_code, name, category, model, location, department, status, room_id, work_type_id) VALUES 
('ASSET001', '戴尔台式电脑', '电子设备', 'OptiPlex 7010', '教学楼A座2层201室', '计算机学院', 'NORMAL', 3, 3),
('ASSET002', '惠普打印机', '办公设备', 'LaserJet Pro M404', '教学楼A座2层201室', '计算机学院', 'NORMAL', 3, 3),
('ASSET003', '三菱空调', '空调设备', 'MSZ-FJ12VA', '教学楼A座2层201室', '计算机学院', 'NORMAL', 3, 5),
('ASSET004', '奥的斯电梯', '电梯设备', 'Gen2', '教学楼A座', '后勤管理处', 'NORMAL', NULL, 6),
('ASSET005', '华为投影仪', '投影设备', 'EC6108V9', '教学楼A座1层101室', '数学学院', 'NORMAL', 1, 3),
('ASSET006', 'LED日光灯', '照明设备', 'T8 18W', '教学楼A座3层301室', '计算机学院', 'NORMAL', 5, 1),
('ASSET007', '马桶', '卫浴设备', 'TOTO CW854', '教学楼A座1层', '后勤管理处', 'NORMAL', NULL, 2),
('ASSET008', '台式电脑', '电子设备', '联想ThinkCentre', '教学楼A座2层202室', '信息中心', 'NORMAL', 4, 3);

-- 插入测试库存数据
INSERT INTO inventory (item_code, name, category, unit, quantity, min_stock, max_stock, unit_price, supplier) VALUES 
('ITEM001', '白炽灯泡', '电子配件', '个', 50, 20, 200, 5.00, '某某电器供应商'),
('ITEM002', '螺丝刀套装', '工具耗材', '套', 15, 5, 50, 80.00, '某某工具供应商'),
('ITEM003', '清洁消毒液', '清洁用品', '瓶', 30, 10, 100, 25.00, '某某清洁用品供应商'),
('ITEM004', '打印纸A4', '办公耗材', '包', 100, 20, 500, 20.00, '某某办公用品供应商'),
('ITEM005', '开关面板', '电子配件', '个', 25, 15, 100, 15.00, '某某电器供应商'),
('ITEM006', '空调遥控器', '配件', '个', 10, 5, 30, 35.00, '某某电器供应商'),
('ITEM007', '水龙头', '水暖配件', '个', 20, 10, 50, 45.00, '某某水暖供应商'),
('ITEM008', '网线', '网络配件', '米', 500, 100, 1000, 2.50, '某某网络供应商');

-- 插入测试报修单数据
INSERT INTO repair_orders (order_number, submitter_id, title, description, fault_category, location, contact_info, status, priority, asset_id, room_id) VALUES 
('BX20240101000001', 5, '教室电灯不亮', '教学楼A座301室，第一排的日光灯不亮，已经两天了。', '电气设备故障', '教学楼A座3层301室', '13800138004', 'PENDING', 'NORMAL', 6, 5),
('BX20240101000002', 6, '办公室空调漏水', '行政楼205室，空调漏水，滴到办公桌上了。', '空调通风故障', '行政楼2层205室', '13800138005', 'ASSIGNED', 'HIGH', NULL, 9),
('BX20240101000003', 5, '电脑无法开机', '实验室的戴尔电脑无法开机，按电源键没有反应。', 'IT设备故障', '教学楼A座2层201室', '13800138004', 'IN_PROGRESS', 'NORMAL', 1, 3),
('BX20240101000004', 6, '打印机卡纸', '打印室的惠普打印机频繁卡纸，需要维修。', 'IT设备故障', '教学楼A座2层201室', '13800138005', 'COMPLETED', 'NORMAL', 2, 3);

-- 更新第二个报修单的分配信息
UPDATE repair_orders SET assigned_to = 3, assigned_at = NOW() WHERE id = 2;

-- 更新第三个报修单的分配和开始信息
UPDATE repair_orders SET assigned_to = 4, assigned_at = NOW(), started_at = NOW() WHERE id = 3;

-- 更新第四个报修单的分配、开始和完成信息
UPDATE repair_orders SET assigned_to = 4, assigned_at = NOW(), started_at = NOW(), completed_at = NOW(), solution = '清理了打印机内部的纸张碎屑，调整了进纸器。' WHERE id = 4;
