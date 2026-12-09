-- Pro Service Mall Schema & SKU Catalog Seeds (V2_0_0_002)

-- 1. Global Service Catalog (no tenant_id; shared product shelf)
CREATE TABLE IF NOT EXISTS vls_service_catalog (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    sku_code VARCHAR(64) NOT NULL,
    category VARCHAR(32) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512) NOT NULL,
    icon_key VARCHAR(64) NULL,
    price_cents BIGINT NOT NULL DEFAULT 0,
    billing_cycle VARCHAR(24) NOT NULL DEFAULT 'MONTHLY',
    trial_days INT NOT NULL DEFAULT 0,
    spec_json TEXT NULL,
    route_mode VARCHAR(32) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    sort_order INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_mall_sku_code (sku_code),
    KEY idx_mall_category_status (category, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Subscription Orders (idempotent via billing_business_id)
CREATE TABLE IF NOT EXISTS vls_subscription_order (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    billing_business_id VARCHAR(128) NOT NULL,
    sku_code VARCHAR(64) NOT NULL,
    category VARCHAR(32) NOT NULL,
    grant_mode VARCHAR(32) NOT NULL DEFAULT 'FREE_TRIAL',
    quantity INT NOT NULL DEFAULT 1,
    duration_days INT NOT NULL DEFAULT 30,
    amount_cents BIGINT NOT NULL DEFAULT 0,
    payer_platform_user_id VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'COMPLETED',
    remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_mall_order_no (order_no),
    UNIQUE KEY uk_mall_billing_biz (billing_business_id),
    KEY idx_mall_order_tenant (tenant_id, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Device Entitlements / Licenses
CREATE TABLE IF NOT EXISTS vls_device_entitlement (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    license_code VARCHAR(64) NOT NULL,
    order_id VARCHAR(36) NOT NULL,
    sku_code VARCHAR(64) NOT NULL,
    category VARCHAR(32) NOT NULL,
    device_id VARCHAR(64) NULL,
    device_name VARCHAR(128) NULL,
    region_name VARCHAR(128) NULL,
    plan_label VARCHAR(128) NULL,
    retention_days INT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    effective_at DATETIME NOT NULL,
    expires_at DATETIME NOT NULL,
    revision INT NOT NULL DEFAULT 1,
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_mall_license_code (license_code),
    KEY idx_mall_ent_tenant_cat (tenant_id, category, status),
    KEY idx_mall_ent_device (tenant_id, device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 4G IoT SIM Card Ledger & Usage Logs
CREATE TABLE IF NOT EXISTS vls_sim_card (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    iccid VARCHAR(32) NOT NULL,
    carrier VARCHAR(32) NOT NULL,
    device_id VARCHAR(64) NULL,
    device_name VARCHAR(128) NULL,
    region_name VARCHAR(128) NULL,
    entitlement_id VARCHAR(36) NULL,
    license_code VARCHAR(64) NULL,
    plan_label VARCHAR(128) NULL,
    monthly_quota_mb BIGINT NOT NULL DEFAULT 0,
    used_mb BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    expires_at DATETIME NULL,
    last_synced_at DATETIME NULL,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_mall_sim_iccid (iccid),
    KEY idx_mall_sim_tenant (tenant_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS vls_sim_usage_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    sim_card_id VARCHAR(36) NOT NULL,
    iccid VARCHAR(32) NOT NULL,
    used_mb BIGINT NOT NULL,
    quota_mb BIGINT NOT NULL,
    provider_code VARCHAR(64) NOT NULL,
    recorded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_mall_sim_log (sim_card_id, recorded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. Smart Service Device Bindings (with ROI polygons & execution route)
CREATE TABLE IF NOT EXISTS vls_smart_service_binding (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    entitlement_id VARCHAR(36) NOT NULL,
    sku_code VARCHAR(64) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    device_name VARCHAR(128) NULL,
    route_mode VARCHAR(32) NOT NULL,
    roi_polygons_json LONGTEXT NULL,
    dispatch_status VARCHAR(24) NOT NULL DEFAULT 'BOUND',
    dispatch_detail VARCHAR(512) NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    revision INT NOT NULL DEFAULT 1,
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_mall_smart_bind (tenant_id, sku_code, device_id),
    KEY idx_mall_smart_ent (entitlement_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed Cloud Storage SKUs (3 plans)
INSERT IGNORE INTO vls_service_catalog (id, sku_code, category, name, description, icon_key, price_cents, billing_cycle, trial_days, spec_json, route_mode, status, sort_order) VALUES
('sku-cs-7d', 'CS-7D-1080P', 'CLOUD_STORAGE', '7天循环云存储（1080P全天录像）', '支持单路摄像机 7 天循环录像云端加密存储与毫秒级回放检索', 'cloud-storage', 1900, 'MONTHLY', 7, '{"retentionDays":7,"resolution":"1080P","mode":"CONTINUOUS"}', NULL, 'ACTIVE', 10),
('sku-cs-30d', 'CS-30D-1080P', 'CLOUD_STORAGE', '30天循环云存储（1080P全天录像）', '支持单路摄像机 30 天循环录像云端持久化存储与自动过期清理', 'cloud-storage', 4900, 'MONTHLY', 0, '{"retentionDays":30,"resolution":"1080P","mode":"CONTINUOUS"}', NULL, 'ACTIVE', 20),
('sku-cs-90d', 'CS-90D-1080P', 'CLOUD_STORAGE', '90天循环云存储（1080P全天录像）', '满足重点安防与合规留存需求，提供 90 天云端长周期录像保存', 'cloud-storage', 11900, 'MONTHLY', 0, '{"retentionDays":90,"resolution":"1080P","mode":"CONTINUOUS"}', NULL, 'ACTIVE', 30);

-- Seed 4G Traffic Plan SKUs (3 plans)
INSERT IGNORE INTO vls_service_catalog (id, sku_code, category, name, description, icon_key, price_cents, billing_cycle, trial_days, spec_json, route_mode, status, sort_order) VALUES
('sku-tp-10g', 'TP-4G-10G', 'TRAFFIC_PLAN', '10GB 月包（4G通用流量）', '适用于低频事件抓拍与传感遥测设备，含 10GB 运营商定向/通用流量', 'traffic-plan', 1500, 'MONTHLY', 0, '{"quotaMb":10240,"network":"4G"}', NULL, 'ACTIVE', 40),
('sku-tp-50g', 'TP-4G-50G', 'TRAFFIC_PLAN', '50GB 月包（4G通用流量）', '适用于常规 4G IPC 高清按需拉流与告警视频回传，含 50GB 月度流量', 'traffic-plan', 3900, 'MONTHLY', 0, '{"quotaMb":51200,"network":"4G"}', NULL, 'ACTIVE', 50),
('sku-tp-100g', 'TP-4G-100G', 'TRAFFIC_PLAN', '100GB 月包（4G通用流量）', '适用于高频视频监控与多路边缘网关聚合上传，含 100GB 大容量流量', 'traffic-plan', 6900, 'MONTHLY', 0, '{"quotaMb":102400,"network":"4G"}', NULL, 'ACTIVE', 60);

-- Seed Smart Service SKUs: 11 ACTIVE + 4 COMING_SOON (each with distinct accurate copy)
INSERT IGNORE INTO vls_service_catalog (id, sku_code, category, name, description, icon_key, price_cents, billing_cycle, trial_days, spec_json, route_mode, status, sort_order) VALUES
('sku-ss-human', 'SS-HUMAN-DETECT', 'SMART_SERVICE', '人形侦测', '精准识别画面中的人形目标，过滤树叶晃动与光影变化误报并实时提醒', 'human-detect', 0, 'MONTHLY', 30, '{"requiresRoi":true}', 'EDGE_EVENT', 'ACTIVE', 100),
('sku-ss-motion', 'SS-MOTION-DETECT', 'SMART_SERVICE', '运动侦测', '实时监测画面区域内的异常运动物体变化，自动截取关键帧并生成告警事件', 'motion-detect', 0, 'MONTHLY', 30, '{"requiresRoi":true}', 'EDGE_EVENT', 'ACTIVE', 110),
('sku-ss-face', 'SS-FACE-RECOG', 'SMART_SERVICE', '人脸识别服务', '支持端侧抓拍与重点人员库比对，出现黑/白名单人员时即时触发告警', 'face-recog', 2900, 'MONTHLY', 0, '{"requiresRoi":false}', 'EDGE_OM', 'ACTIVE', 120),
('sku-ss-person-reid', 'SS-PERSON-REID', 'SMART_SERVICE', '人物识别服务', '提取人员衣着与体态特征，支持跨摄像机多点位轨迹检索与身份关联', 'person-reid', 3900, 'MONTHLY', 0, '{"requiresRoi":false}', 'CLOUD_AI', 'ACTIVE', 130),
('sku-ss-bird', 'SS-BIRD-DETECT', 'SMART_SERVICE', '鸟类识别服务', '识别变电站、农林及园区周界常见鸟类活动并记录驱鸟或生态观测台账', 'bird-detect', 1900, 'MONTHLY', 0, '{"requiresRoi":true}', 'CLOUD_AI', 'ACTIVE', 140),
('sku-ss-intrusion', 'SS-ZONE-INTRUSION', 'SMART_SERVICE', '区域闯入服务', '在选定电子围栏 ROI 区域内检测到人员或车辆越界进入时立即告警', 'zone-intrusion', 2500, 'MONTHLY', 0, '{"requiresRoi":true}', 'EDGE_OM', 'ACTIVE', 150),
('sku-ss-exit', 'SS-ZONE-EXIT', 'SMART_SERVICE', '区域离开服务', '监测值守岗位或看护区域目标离开设定范围超过阈值时推送异常提醒', 'zone-exit', 2500, 'MONTHLY', 0, '{"requiresRoi":true}', 'EDGE_OM', 'ACTIVE', 160),
('sku-ss-loitering', 'SS-LOITERING', 'SMART_SERVICE', '逗留提醒服务', '识别重点出入口或周界区域人员长时间徘徊逗留行为并自动留存视频证据', 'loitering', 2900, 'MONTHLY', 0, '{"requiresRoi":true}', 'CLOUD_AI', 'ACTIVE', 170),
('sku-ss-schedule', 'SS-SCHEDULE-ALERT', 'SMART_SERVICE', '定时提醒服务', '按设定时段自动执行语音播报、巡检截图或离岗核验任务并推送通知', 'schedule-alert', 1200, 'MONTHLY', 0, '{"requiresRoi":false}', 'EDGE_EVENT', 'ACTIVE', 180),
('sku-ss-crowd', 'SS-CROWD-COUNT', 'SMART_SERVICE', '人流统计服务', '基于虚拟过线与 ROI 区域统计进出人数、实时在场密度及高峰时段报表', 'crowd-count', 4900, 'MONTHLY', 0, '{"requiresRoi":true}', 'CLOUD_AI', 'ACTIVE', 190),
('sku-ss-rodent', 'SS-RODENT-DETECT', 'SMART_SERVICE', '鼠患检测服务', '针对后厨、仓库夜间低照度场景自动识别鼠类活动并生成卫生风险工单', 'rodent-detect', 2900, 'MONTHLY', 0, '{"requiresRoi":true}', 'CLOUD_AI', 'ACTIVE', 200),
('sku-ss-pet', 'SS-PET-DETECT', 'SMART_SERVICE', '宠物识别服务', '识别画面中的猫、狗等常见宠物目标并自动归档活动事件与抓拍快照', 'pet-detect', 0, 'MONTHLY', 0, '{"requiresRoi":false}', 'CLOUD_AI', 'COMING_SOON', 210),
('sku-ss-cry', 'SS-CRY-DETECT', 'SMART_SERVICE', '哭声检测服务', '实时监听摄像机音频流中的婴幼儿哭声特征并第一时间向监护端推送提醒', 'cry-detect', 0, 'MONTHLY', 0, '{"requiresRoi":false}', 'CLOUD_AI', 'COMING_SOON', 220),
('sku-ss-fire', 'SS-FIRE-DETECT', 'SMART_SERVICE', '火焰检测服务', '全天候分析视频画面中的明火与初期烟雾特征，快速联动消防告警处置', 'fire-detect', 0, 'MONTHLY', 0, '{"requiresRoi":true}', 'EDGE_OM', 'COMING_SOON', 230),
('sku-ss-vehicle', 'SS-VEHICLE-DETECT', 'SMART_SERVICE', '车辆检测服务', '识别出入口及园区道路车辆车型、号牌与违停占道行为并形成通行记录', 'vehicle-detect', 0, 'MONTHLY', 0, '{"requiresRoi":true}', 'EDGE_OM', 'COMING_SOON', 240);
