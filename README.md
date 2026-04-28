# 校园智能报修与资产管理平台

面向学校后勤的智能报修与资产管理系统，采用 Vue3 + Java Spring Boot + Python 技术栈开发。

## 项目概述

- **Vue3 前端**：负责报修提交页、维修进度页、资产台账、统计大屏、用户中心等页面
- **Java Spring Boot 后端**：处理报修单流转、派单规则、权限管理、维修评价等核心业务
- **Python AI 服务**：用于故障分类、报修关键词提取、资产损耗预测等智能功能

## 功能特性

### 核心功能
- ✅ **报修提交**：支持在线报修、图片上传、故障分类选择
- ✅ **自动派单**：基于负载均衡的智能派单策略
- ✅ **状态流转**：完整的维修状态机（待接单→已派单→维修中→已完成→已评价→已关闭）
- ✅ **转派功能**：维修人员可转派工单给其他同事
- ✅ **催单功能**：用户可对工单进行催单，自动提升优先级
- ✅ **评价体系**：维修完成后用户可进行评价（评分+标签+评论）
- ✅ **资产台账**：资产全生命周期管理
- ✅ **耗材库存**：库存管理，支持入库/出库/预警
- ✅ **故障分类推荐**：基于关键词的智能故障分类推荐
- ✅ **数据统计面板**：多维度数据可视化展示

### 权限管理
- **ROLE_STUDENT**：学生角色，可提交报修、查看自己的报修、评价
- **ROLE_TEACHER**：教师角色，功能同学生
- **ROLE_MAINTENANCE**：维修人员角色，可接收工单、处理维修、转派工单
- **ROLE_ADMIN**：管理员角色，拥有全部权限，可管理用户、资产、库存、查看统计

## 技术栈

### 前端 (Vue3)
- Vue 3.3 + TypeScript
- Vite 5
- Element Plus 2.4
- Vue Router 4
- Pinia 2
- ECharts 5
- Axios
- Day.js

### 后端 (Java Spring Boot)
- Spring Boot 3.1
- Spring Security + JWT
- Spring Data JPA
- MySQL 8
- Lombok
- JJWT

### AI 服务 (Python)
- FastAPI 0.104
- Uvicorn
- Jieba 中文分词
- Scikit-learn
- Pandas + NumPy

## 项目结构

```
Vue3-Java-SpringBoot-Python/
├── frontend/                    # Vue3 前端
│   ├── src/
│   │   ├── api/                # API 接口封装
│   │   ├── components/         # 公共组件
│   │   ├── layout/             # 布局组件
│   │   ├── router/             # 路由配置
│   │   ├── store/              # 状态管理 (Pinia)
│   │   ├── styles/             # 全局样式
│   │   └── views/              # 页面组件
│   │       ├── assets/         # 资产台账
│   │       ├── dashboard/      # 工作台
│   │       ├── inventory/      # 耗材库存
│   │       ├── login/          # 登录注册
│   │       ├── repair/         # 报修相关
│   │       ├── statistics/     # 数据统计
│   │       └── user/           # 用户中心
│   ├── package.json
│   ├── vite.config.ts
│   └── tsconfig.json
├── backend-java/                # Java Spring Boot 后端
│   ├── src/
│   │   └── main/
│   │       ├── java/com/campus/repair/
│   │       │   ├── config/     # 配置类
│   │       │   ├── controller/ # 控制器
│   │       │   ├── dto/        # 数据传输对象
│   │       │   ├── entity/     # 实体类
│   │       │   ├── repository/ # 数据访问层
│   │       │   ├── security/   # 安全配置
│   │       │   └── service/    # 业务逻辑层
│   │       └── resources/
│   │           ├── application.properties
│   │           └── init.sql    # 数据库初始化脚本
│   └── pom.xml
└── backend-python/              # Python AI 服务
    ├── routers/                # 路由
    ├── models/                 # 数据模型
    ├── services/               # 业务服务
    ├── main.py                 # 入口文件
    └── requirements.txt
```

## 快速开始

### 环境要求
- JDK 17+
- Node.js 18+
- Python 3.9+
- MySQL 8.0+
- Maven 3.8+

### 1. 数据库初始化

```bash
# 登录 MySQL
mysql -u root -p

# 执行初始化脚本
source /path/to/backend-java/src/main/resources/init.sql
```

或者在 MySQL 中手动执行 `backend-java/src/main/resources/init.sql` 脚本。

### 2. 启动 Java 后端

```bash
cd backend-java

# 修改数据库配置 (如有需要)
# 编辑 src/main/resources/application.properties
# spring.datasource.url=jdbc:mysql://localhost:3306/campus_repair
# spring.datasource.username=root
# spring.datasource.password=your_password

# 使用 Maven 启动
mvn spring-boot:run

# 或打包后运行
mvn clean package
java -jar target/repair-management-1.0.0.jar
```

Java 后端将在 `http://localhost:8080` 启动。

### 3. 启动 Python AI 服务

```bash
cd backend-python

# 创建虚拟环境 (推荐)
python -m venv venv

# Windows 激活虚拟环境
venv\Scripts\activate

# Linux/macOS 激活虚拟环境
# source venv/bin/activate

# 安装依赖
pip install -r requirements.txt

# 启动服务
uvicorn main:app --reload --port 8000
```

Python AI 服务将在 `http://localhost:8000` 启动。

### 4. 启动 Vue3 前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 构建生产版本
# npm run build
```

前端将在 `http://localhost:5173` 启动。

### 5. 访问系统

打开浏览器访问 `http://localhost:5173`

**测试账号** (密码均为 `123456`)：
- 管理员：`admin`
- 维修人员：`worker`
- 学生：`student`
- 教师：`teacher`

## API 文档

### Java 后端 API (端口 8080)

#### 认证接口
- `POST /api/auth/login` - 用户登录
- `POST /api/auth/register` - 用户注册
- `GET /api/auth/me` - 获取当前用户信息

#### 报修单接口
- `POST /api/repair-orders` - 创建报修单
- `GET /api/repair-orders/my-submitted` - 获取我提交的报修单
- `GET /api/repair-orders/my-assigned` - 获取我负责的工单
- `GET /api/repair-orders/{id}` - 获取报修单详情
- `POST /api/repair-orders/{id}/auto-assign` - 自动派单
- `POST /api/repair-orders/{id}/manual-assign` - 手动派单
- `POST /api/repair-orders/{id}/start` - 开始维修
- `POST /api/repair-orders/{id}/complete` - 完成维修
- `POST /api/repair-orders/{id}/transfer` - 转派工单
- `POST /api/repair-orders/{id}/urge` - 催单
- `POST /api/repair-orders/{id}/cancel` - 取消报修
- `POST /api/repair-orders/{id}/close` - 关闭报修单

#### 评价接口
- `POST /api/evaluations` - 创建评价
- `GET /api/evaluations/order/{orderId}` - 获取报修单评价
- `GET /api/evaluations/my` - 获取我的评价

#### 资产接口
- `GET /api/assets` - 获取全部资产
- `GET /api/assets/{id}` - 获取资产详情
- `POST /api/assets` - 创建资产 (管理员)
- `PUT /api/assets/{id}` - 更新资产 (管理员)
- `DELETE /api/assets/{id}` - 删除资产 (管理员)

#### 库存接口
- `GET /api/inventory` - 获取全部库存
- `GET /api/inventory/low-stock` - 获取库存预警
- `POST /api/inventory` - 创建库存 (管理员)
- `PUT /api/inventory/{id}` - 更新库存 (管理员)
- `PUT /api/inventory/{id}/stock` - 更新库存数量
- `DELETE /api/inventory/{id}` - 删除库存 (管理员)

#### 统计接口
- `GET /api/statistics/dashboard` - 获取工作台统计
- `GET /api/statistics/fault-categories` - 故障分类统计
- `GET /api/statistics/asset-categories` - 资产分类统计
- `GET /api/statistics/inventory-categories` - 库存分类统计

### Python AI 服务 API (端口 8000)

#### 故障分类
- `POST /api/fault/classify` - 故障分类
- `GET /api/fault/categories` - 获取故障分类列表
- `GET /api/fault/recommend` - 推荐故障分类

#### 关键词提取
- `POST /api/keyword/extract` - 提取关键词
- `POST /api/keyword/analyze` - 分析故障描述

#### 资产预测
- `POST /api/asset/predict` - 预测资产故障
- `POST /api/asset/predict-batch` - 批量预测
- `POST /api/asset/risk-distribution` - 获取风险分布

## 状态机说明

报修单状态流转：

```
┌─────────────┐
│  PENDING    │  待接单
└──────┬──────┘
       │ 派单
       ▼
┌─────────────┐
│  ASSIGNED   │  已派单
└──────┬──────┘
       │ 开始维修
       ▼
┌─────────────┐
│IN_PROGRESS  │  维修中
└──────┬──────┘
       │ 完成维修
       ▼
┌─────────────┐
│  COMPLETED  │  已完成
└──────┬──────┘
       │ 评价
       ▼
┌─────────────┐
│ EVALUATED   │  已评价
└──────┬──────┘
       │ 关闭
       ▼
┌─────────────┐
│   CLOSED    │  已关闭
└─────────────┘

取消状态：
PENDING/ASSIGNED ──► CANCELLED (已取消)
```

## 派单策略

系统采用基于负载均衡的智能派单策略：

1. **自动派单**：系统自动选择当前待处理工单最少的维修人员
2. **手动派单**：管理员可手动指派给指定维修人员
3. **转派**：维修人员可将工单转派给其他同事（需说明原因）

## 优先级规则

- **正常 (NORMAL)**：普通报修，按顺序处理
- **高 (HIGH)**：2 次催单后自动升级
- **紧急 (URGENT)**：3 次催单后自动升级，优先处理

## 开发说明

### 前端开发

```bash
cd frontend

# 安装依赖
npm install

# 开发模式 (热更新)
npm run dev

# 类型检查
vue-tsc --noEmit

# 构建生产版本
npm run build

# 预览生产版本
npm run preview
```

### 后端开发

```bash
cd backend-java

# 编译
mvn compile

# 测试
mvn test

# 打包
mvn clean package

# 运行
mvn spring-boot:run
```

### Python 开发

```bash
cd backend-python

# 安装依赖
pip install -r requirements.txt

# 开发模式 (热重载)
uvicorn main:app --reload --port 8000

# 生产模式
# uvicorn main:app --host 0.0.0.0 --port 8000 --workers 4
```

## 配置说明

### 前端配置

编辑 `frontend/vite.config.ts` 中的代理配置：

```typescript
proxy: {
  '/api': {
    target: 'http://localhost:8080',  // Java 后端地址
    changeOrigin: true
  },
  '/ai-api': {
    target: 'http://localhost:8000',   // Python AI 服务地址
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/ai-api/, '/api')
  }
}
```

### Java 后端配置

编辑 `backend-java/src/main/resources/application.properties`：

```properties
# 数据库
spring.datasource.url=jdbc:mysql://localhost:3306/campus_repair
spring.datasource.username=root
spring.datasource.password=password

# JWT
jwt.secret=your_secret_key_here
jwt.expiration=86400000

# 服务端口
server.port=8080
```

## 许可证

MIT License
