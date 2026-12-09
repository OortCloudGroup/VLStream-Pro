-- Pro AIoT Core Schema & Official Sample Products (V2_0_0_001)

-- 1. Global Trait Capability Templates (no tenant_id; shared across all tenants)
CREATE TABLE IF NOT EXISTS iot_trait_template (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    trait_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512) NULL,
    properties_json LONGTEXT NULL,
    events_json LONGTEXT NULL,
    services_json LONGTEXT NULL,
    is_system TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_iot_trait_code (trait_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Product / Device Model Catalog
CREATE TABLE IF NOT EXISTS iot_product (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_key VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    vendor VARCHAR(128) NULL,
    node_type VARCHAR(24) NOT NULL DEFAULT 'DIRECT',
    protocol_type VARCHAR(32) NOT NULL DEFAULT 'VLS_MQTT_V3',
    data_format VARCHAR(24) NOT NULL DEFAULT 'TSL_JSON',
    trait_codes_json TEXT NULL,
    icon_url VARCHAR(512) NULL,
    cover_images_json TEXT NULL,
    description VARCHAR(1000) NULL,
    detail_html LONGTEXT NULL,
    is_template TINYINT NOT NULL DEFAULT 0,
    source_template_id VARCHAR(36) NULL,
    published_version INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_iot_product_key (product_key),
    KEY idx_iot_product_tenant (tenant_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Versioned Thing Model (TSL: properties / events / services)
CREATE TABLE IF NOT EXISTS iot_thing_model (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    version INT NOT NULL,
    state VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    tsl_json LONGTEXT NOT NULL,
    published_at DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_iot_tm_product_version (product_id, version),
    KEY idx_iot_tm_tenant_product (tenant_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Unified Authoritative Device Registry
CREATE TABLE IF NOT EXISTS iot_device (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    product_key VARCHAR(64) NOT NULL,
    model_version INT NOT NULL DEFAULT 1,
    device_name VARCHAR(128) NOT NULL,
    node_type VARCHAR(24) NOT NULL DEFAULT 'DIRECT',
    parent_gateway_device_id VARCHAR(64) NULL,
    online_status VARCHAR(24) NOT NULL DEFAULT 'UNKNOWN',
    last_heartbeat_at DATETIME NULL,
    tenant_binding_proof VARCHAR(128) NULL,
    device_secret_enc VARCHAR(256) NULL,
    external_adapter_ref_json TEXT NULL,
    longitude DOUBLE NULL,
    latitude DOUBLE NULL,
    address VARCHAR(255) NULL,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_iot_device_id (device_id),
    KEY idx_iot_device_tenant (tenant_id, del_flag),
    KEY idx_iot_device_parent (parent_gateway_device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. Device Digital Shadow (Reported vs Desired)
CREATE TABLE IF NOT EXISTS iot_device_shadow (
    device_id VARCHAR(64) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    reported_json LONGTEXT NULL,
    desired_json LONGTEXT NULL,
    metadata_json LONGTEXT NULL,
    reported_version BIGINT NOT NULL DEFAULT 0,
    desired_version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_iot_shadow_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. Idempotent Device Command & Service Invocation Log
CREATE TABLE IF NOT EXISTS iot_device_command_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    message_id VARCHAR(64) NOT NULL,
    command_type VARCHAR(32) NOT NULL,
    identifier VARCHAR(128) NOT NULL,
    request_payload_json LONGTEXT NULL,
    response_payload_json LONGTEXT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    error_message VARCHAR(512) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    acked_at DATETIME NULL,
    UNIQUE KEY uk_iot_cmd_message_id (message_id),
    KEY idx_iot_cmd_tenant_dev (tenant_id, device_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. V1 Telemetry & Event Index Table (abstracted behind IotTelemetryStore)
CREATE TABLE IF NOT EXISTS iot_telemetry_record (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    identifier VARCHAR(128) NOT NULL,
    value_num DOUBLE NULL,
    value_str VARCHAR(512) NULL,
    payload_json TEXT NULL,
    reported_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_telemetry_query (tenant_id, device_id, identifier, reported_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. Protocol Codec Rules (JSONPath / Sandbox Script only; native .so/.dll prohibited)
CREATE TABLE IF NOT EXISTS iot_protocol_codec (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    name VARCHAR(128) NOT NULL,
    codec_type VARCHAR(32) NOT NULL DEFAULT 'JSONPATH',
    direction VARCHAR(16) NOT NULL DEFAULT 'BOTH',
    script_content LONGTEXT NULL,
    mapping_json LONGTEXT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_iot_codec_prod (tenant_id, product_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 9. Rule Engine Triggers & Alarm Logs
CREATE TABLE IF NOT EXISTS iot_rule_trigger (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    name VARCHAR(128) NOT NULL,
    identifier VARCHAR(128) NOT NULL,
    condition_op VARCHAR(32) NOT NULL,
    threshold_x DOUBLE NULL,
    threshold_y DOUBLE NULL,
    duration_minutes INT NOT NULL DEFAULT 0,
    cooldown_seconds INT NOT NULL DEFAULT 60,
    alarm_template VARCHAR(512) NULL,
    notify_channels_json VARCHAR(512) NULL,
    notify_contacts_json TEXT NULL,
    linkage_enabled TINYINT NOT NULL DEFAULT 0,
    linkage_target_device_id VARCHAR(64) NULL,
    linkage_service_identifier VARCHAR(128) NULL,
    linkage_params_json TEXT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    last_triggered_at DATETIME NULL,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_iot_trigger_prod (tenant_id, product_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS iot_rule_alarm_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    trigger_id VARCHAR(36) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    identifier VARCHAR(128) NOT NULL,
    trigger_value VARCHAR(255) NULL,
    alarm_message VARCHAR(1000) NULL,
    send_status VARCHAR(24) NOT NULL DEFAULT 'SENT',
    error_message VARCHAR(512) NULL,
    triggered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_iot_alarm_prod (tenant_id, product_id, triggered_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 10. Scheduled Command Dispatch Tasks & Logs
CREATE TABLE IF NOT EXISTS iot_schedule_task (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    name VARCHAR(128) NOT NULL,
    exec_mode VARCHAR(24) NOT NULL DEFAULT 'RECURRING',
    cycle_type VARCHAR(24) NOT NULL DEFAULT 'DAILY',
    interval_days INT NOT NULL DEFAULT 1,
    trigger_time VARCHAR(32) NULL,
    start_time DATETIME NULL,
    end_time DATETIME NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai',
    target_device_scope VARCHAR(32) NOT NULL DEFAULT 'ALL_PRODUCT_DEVICES',
    target_device_ids_json TEXT NULL,
    service_identifier VARCHAR(128) NOT NULL,
    command_payload_json LONGTEXT NULL,
    description VARCHAR(500) NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    last_run_at DATETIME NULL,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_iot_sched_prod (tenant_id, product_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS iot_schedule_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    task_id VARCHAR(36) NOT NULL,
    device_id VARCHAR(64) NOT NULL,
    command_message_id VARCHAR(64) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DISPATCHED',
    error_message VARCHAR(512) NULL,
    executed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_iot_sched_log_task (tenant_id, task_id, executed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 11. Northbound / External Route Rules (SSRF-guarded Webhook / OSS / M2M)
CREATE TABLE IF NOT EXISTS iot_route_rule (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    name VARCHAR(128) NOT NULL,
    route_type VARCHAR(32) NOT NULL,
    config_json LONGTEXT NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_iot_route_prod (tenant_id, product_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 12. Video Trait Multi-Output Restream Tasks
CREATE TABLE IF NOT EXISTS iot_video_restream_task (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    device_id VARCHAR(64) NULL,
    name VARCHAR(128) NOT NULL,
    target_rtmp_url VARCHAR(512) NOT NULL,
    stream_key_enc VARCHAR(256) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'STOPPED',
    enabled TINYINT NOT NULL DEFAULT 1,
    revision INT NOT NULL DEFAULT 1,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_iot_restream_prod (tenant_id, product_id, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed 6 System Trait Templates
INSERT IGNORE INTO iot_trait_template (id, trait_code, name, description, properties_json, events_json, services_json, is_system) VALUES
('trait-basic-hardware', 'basic_hardware', '基础硬件信息', '设备固件版本、CPU/内存占用、运行时长与信号强度等基础运行状态',
 '[{"identifier":"firmware_version","name":"固件版本","dataType":"STRING","accessMode":"r","specs":{"maxLength":64}},{"identifier":"cpu_usage","name":"CPU使用率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}},{"identifier":"mem_usage","name":"内存使用率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}},{"identifier":"uptime_sec","name":"运行时长","dataType":"INT","accessMode":"r","specs":{"min":0,"unit":"s"}},{"identifier":"signal_strength","name":"信号强度","dataType":"INT","accessMode":"r","specs":{"min":-120,"max":0,"unit":"dBm"}}]',
 '[]',
 '[{"identifier":"reboot","name":"设备重启","callType":"async","inputParams":[],"outputParams":[{"identifier":"accepted","name":"是否受理","dataType":"BOOL"}]}]',
 1),
('trait-video-stream', 'video_stream', '音视频流媒体', '主/辅码流地址、分辨率、码率、帧率与在线流状态，对接 WVP/ZLM 媒体面',
 '[{"identifier":"main_stream_url","name":"主码流地址","dataType":"STRING","accessMode":"r","specs":{"maxLength":512}},{"identifier":"sub_stream_url","name":"子码流地址","dataType":"STRING","accessMode":"r","specs":{"maxLength":512}},{"identifier":"resolution","name":"分辨率","dataType":"STRING","accessMode":"rw","specs":{"enumMap":{"1920x1080":"1080P","2560x1440":"2K","3840x2160":"4K"}}},{"identifier":"bitrate_kbps","name":"视频码率","dataType":"INT","accessMode":"rw","specs":{"min":128,"max":16384,"unit":"kbps"}},{"identifier":"fps","name":"帧率","dataType":"INT","accessMode":"rw","specs":{"min":1,"max":60,"unit":"fps"}},{"identifier":"stream_online","name":"推流在线","dataType":"BOOL","accessMode":"r","specs":{}}]',
 '[]',
 '[{"identifier":"start_stream","name":"开启实时推流","callType":"sync","inputParams":[{"identifier":"channelId","name":"通道号","dataType":"STRING"}],"outputParams":[]},{"identifier":"stop_stream","name":"停止实时推流","callType":"sync","inputParams":[{"identifier":"channelId","name":"通道号","dataType":"STRING"}],"outputParams":[]},{"identifier":"snapshot","name":"即时抓拍","callType":"sync","inputParams":[],"outputParams":[{"identifier":"imageKey","name":"抓拍对象键","dataType":"STRING"}]}]',
 1),
('trait-ptz-control', 'ptz_control', '云台 PTZ 控制', '云台水平/垂直角度、变倍及预置位控制能力',
 '[{"identifier":"pan_angle","name":"水平角度","dataType":"DOUBLE","accessMode":"rw","specs":{"min":0,"max":360,"unit":"°"}},{"identifier":"tilt_angle","name":"垂直角度","dataType":"DOUBLE","accessMode":"rw","specs":{"min":-90,"max":90,"unit":"°"}},{"identifier":"zoom_level","name":"变倍倍率","dataType":"DOUBLE","accessMode":"rw","specs":{"min":1,"max":40,"unit":"x"}},{"identifier":"preset_index","name":"当前预置位","dataType":"INT","accessMode":"rw","specs":{"min":1,"max":255}}]',
 '[]',
 '[{"identifier":"ptz_move","name":"云台移动","callType":"sync","inputParams":[{"identifier":"direction","name":"方向","dataType":"STRING"},{"identifier":"speed","name":"速度","dataType":"INT"}],"outputParams":[]},{"identifier":"ptz_stop","name":"停止云台","callType":"sync","inputParams":[],"outputParams":[]},{"identifier":"goto_preset","name":"调用预置位","callType":"sync","inputParams":[{"identifier":"presetIndex","name":"预置位编号","dataType":"INT"}],"outputParams":[]}]',
 1),
('trait-recording', 'recording', '平台/本地录像', '录像计划状态、保留天数与存储占用计量',
 '[{"identifier":"record_status","name":"录像状态","dataType":"STRING","accessMode":"r","specs":{"enumMap":{"IDLE":"未录制","RECORDING":"正在录制","STOPPING":"停止中"}}},{"identifier":"retention_days","name":"保留天数","dataType":"INT","accessMode":"rw","specs":{"min":1,"max":365,"unit":"天"}},{"identifier":"storage_used_mb","name":"录像占用空间","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"unit":"MB"}}]',
 '[]',
 '[{"identifier":"start_record","name":"启动录像","callType":"sync","inputParams":[],"outputParams":[]},{"identifier":"stop_record","name":"停止录像","callType":"sync","inputParams":[],"outputParams":[]}]',
 1),
('trait-edge-ai', 'edge_ai', '端侧 AI 视觉推理', '端侧已部署模型清单、推理帧率、智能检测事件与模型下发',
 '[{"identifier":"deployed_models","name":"已部署模型","dataType":"JSON","accessMode":"r","specs":{}},{"identifier":"inference_fps","name":"推理帧率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":120,"unit":"fps"}},{"identifier":"ai_enabled","name":"启用端侧AI","dataType":"BOOL","accessMode":"rw","specs":{}}]',
 '[{"identifier":"ai_detection_alert","name":"AI检测告警","level":"alert","outputParams":[{"identifier":"label","name":"目标类别","dataType":"STRING"},{"identifier":"confidence","name":"置信度","dataType":"DOUBLE"},{"identifier":"imageKey","name":"抓拍图键","dataType":"STRING"}]},{"identifier":"face_recognition_event","name":"人脸识别事件","level":"info","outputParams":[{"identifier":"personId","name":"人员ID","dataType":"STRING"},{"identifier":"score","name":"相似度","dataType":"DOUBLE"}]}]',
 '[{"identifier":"toggle_ai","name":"开关端侧推理","callType":"sync","inputParams":[{"identifier":"enabled","name":"是否启用","dataType":"BOOL"}],"outputParams":[]},{"identifier":"deploy_model","name":"下发模型包","callType":"async","inputParams":[{"identifier":"modelId","name":"模型ID","dataType":"STRING"},{"identifier":"downloadUrl","name":"签名地址","dataType":"STRING"}],"outputParams":[]}]',
 1),
('trait-ota', 'ota', 'OTA 远程升级', '固件升级状态、下载进度与目标版本号',
 '[{"identifier":"ota_status","name":"升级状态","dataType":"STRING","accessMode":"r","specs":{"enumMap":{"IDLE":"空闲","DOWNLOADING":"下载中","FLASHING":"烧录中","SUCCESS":"升级成功","FAILED":"升级失败"}}},{"identifier":"ota_progress","name":"升级进度","dataType":"INT","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}},{"identifier":"target_version","name":"目标版本","dataType":"STRING","accessMode":"r","specs":{"maxLength":64}}]',
 '[{"identifier":"ota_completed","name":"OTA升级完成","level":"info","outputParams":[{"identifier":"version","name":"当前版本","dataType":"STRING"},{"identifier":"success","name":"是否成功","dataType":"BOOL"}]}]',
 '[{"identifier":"trigger_ota","name":"触发OTA升级","callType":"async","inputParams":[{"identifier":"version","name":"目标版本","dataType":"STRING"},{"identifier":"packageUrl","name":"固件签名地址","dataType":"STRING"},{"identifier":"sha256","name":"文件摘要","dataType":"STRING"}],"outputParams":[]}]',
 1);

-- Seed 3 Official Sample Template Products (+ SMART-SWITCH paired sub-device) under system tenant 000000
INSERT IGNORE INTO iot_product (
    id, tenant_id, product_key, name, vendor, node_type, protocol_type, data_format,
    trait_codes_json, icon_url, cover_images_json, description, detail_html,
    is_template, source_template_id, published_version, status, revision, del_flag, create_by
) VALUES
('prod-tpl-vls-ai-ipc', '000000', 'VLS-AI-IPC', 'AI 智能视觉摄像机（官方样板）', 'OortCloud / VLStream', 'DIRECT', 'VLS_MQTT_V3', 'TSL_JSON',
 '["basic_hardware","video_stream","ptz_control","recording","edge_ai","ota"]',
 'video-camera', '[]',
 '内置官方全能力 AI 摄像机产品模型：挂载基础硬件、音视频流、云台 PTZ、录像、端侧 AI 与 OTA 共 6 大 Trait，100% 兼容 VLS-Protocol v2.2/v3.0。',
 '<p>支持 GB28181 / RTSP / ONVIF / VLStream MQTT 协议接入，设备详情页自动呈现实时视频播放与 PTZ 云台。</p>',
 1, NULL, 1, 'PUBLISHED', 1, '0', 'system'),
('prod-tpl-env-th-sensor', '000000', 'ENV-TH-SENSOR', '温湿度环境传感器（官方样板）', 'OortCloud IoT', 'DIRECT', 'VLS_MQTT_V3', 'TSL_JSON',
 '["basic_hardware"]',
 'odometer', '[]',
 '内置官方环境监测传感器模型：支持温度(-40~125℃)、湿度(0~100%)、电量(%)遥测采集与高温告警事件。',
 '<p>适用于机房、冷链仓库与园区环境监测，通过 MQTT v3.0 上报属性并支持阈值触发联动。</p>',
 1, NULL, 1, 'PUBLISHED', 1, '0', 'system'),
('prod-tpl-edge-gw-switch', '000000', 'EDGE-GW-SWITCH', '边缘网关与智能开关（官方样板）', 'OortCloud Edge', 'GATEWAY', 'VLS_MQTT_V3', 'TSL_JSON',
 '["basic_hardware"]',
 'cpu', '[]',
 '内置官方边缘物联网关模型：代理下挂智能开关等子设备，支持子设备在离线状态同步与代理上下行控制。',
 '<p>配合 SMART-SWITCH 子设备模型使用，支持边缘侧多协议聚合接入与设备影子 Delta 同步。</p>',
 1, NULL, 1, 'PUBLISHED', 1, '0', 'system'),
('prod-tpl-smart-switch', '000000', 'SMART-SWITCH', '智能开关子设备（网关配套样板）', 'OortCloud Edge', 'SUB_DEVICE', 'VLS_MQTT_V3', 'TSL_JSON',
 '["basic_hardware"]',
 'switch-button', '[]',
 '配合边缘网关使用的智能继电器开关子设备模型：支持读写属性 power_switch、实时功率监测与继电器切换指令。',
 '<p>通过父网关 gateway.subdev.proxy 报文完成开关读写控制与状态回传。</p>',
 1, NULL, 1, 'PUBLISHED', 1, '0', 'system');

-- Seed Published TSL v1 for Official Sample Templates
INSERT IGNORE INTO iot_thing_model (id, tenant_id, product_id, version, state, tsl_json, published_at) VALUES
('tm-tpl-vls-ai-ipc-v1', '000000', 'prod-tpl-vls-ai-ipc', 1, 'PUBLISHED',
 '{"properties":[{"identifier":"firmware_version","name":"固件版本","dataType":"STRING","accessMode":"r","specs":{"maxLength":64}},{"identifier":"cpu_usage","name":"CPU使用率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}},{"identifier":"stream_online","name":"推流在线","dataType":"BOOL","accessMode":"r","specs":{}},{"identifier":"resolution","name":"分辨率","dataType":"STRING","accessMode":"rw","specs":{"enumMap":{"1920x1080":"1080P","2560x1440":"2K","3840x2160":"4K"}}},{"identifier":"pan_angle","name":"水平角度","dataType":"DOUBLE","accessMode":"rw","specs":{"min":0,"max":360,"unit":"°"}},{"identifier":"record_status","name":"录像状态","dataType":"STRING","accessMode":"r","specs":{"enumMap":{"IDLE":"未录制","RECORDING":"正在录制"}}},{"identifier":"ai_enabled","name":"启用端侧AI","dataType":"BOOL","accessMode":"rw","specs":{}},{"identifier":"inference_fps","name":"推理帧率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":120,"unit":"fps"}},{"identifier":"ota_progress","name":"升级进度","dataType":"INT","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}}],"events":[{"identifier":"ai_detection_alert","name":"AI检测告警","level":"alert","outputParams":[{"identifier":"label","name":"目标类别","dataType":"STRING"},{"identifier":"confidence","name":"置信度","dataType":"DOUBLE"}]},{"identifier":"face_recognition_event","name":"人脸识别事件","level":"info","outputParams":[{"identifier":"personId","name":"人员ID","dataType":"STRING"},{"identifier":"score","name":"相似度","dataType":"DOUBLE"}]}],"services":[{"identifier":"reboot","name":"设备重启","callType":"async","inputParams":[],"outputParams":[]},{"identifier":"ptz_move","name":"云台移动","callType":"sync","inputParams":[{"identifier":"direction","name":"方向","dataType":"STRING"},{"identifier":"speed","name":"速度","dataType":"INT"}],"outputParams":[]},{"identifier":"snapshot","name":"即时抓拍","callType":"sync","inputParams":[],"outputParams":[]},{"identifier":"toggle_ai","name":"开关端侧推理","callType":"sync","inputParams":[{"identifier":"enabled","name":"是否启用","dataType":"BOOL"}],"outputParams":[]}]}',
 NOW()),
('tm-tpl-env-th-sensor-v1', '000000', 'prod-tpl-env-th-sensor', 1, 'PUBLISHED',
 '{"properties":[{"identifier":"temperature","name":"环境温度","dataType":"DOUBLE","accessMode":"r","specs":{"min":-40,"max":125,"step":0.1,"unit":"℃"}},{"identifier":"humidity","name":"环境湿度","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":100,"step":0.5,"unit":"%"}},{"identifier":"battery","name":"电池电量","dataType":"INT","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}},{"identifier":"report_interval_sec","name":"采样周期","dataType":"INT","accessMode":"rw","specs":{"min":5,"max":3600,"unit":"s"}}],"events":[{"identifier":"high_temp_alert","name":"高温预警事件","level":"alert","outputParams":[{"identifier":"temperature","name":"当前温度","dataType":"DOUBLE"},{"identifier":"threshold","name":"阈值","dataType":"DOUBLE"}]}],"services":[{"identifier":"reboot","name":"重启传感器","callType":"async","inputParams":[],"outputParams":[]}]}',
 NOW()),
('tm-tpl-edge-gw-switch-v1', '000000', 'prod-tpl-edge-gw-switch', 1, 'PUBLISHED',
 '{"properties":[{"identifier":"firmware_version","name":"网关固件版本","dataType":"STRING","accessMode":"r","specs":{"maxLength":64}},{"identifier":"cpu_usage","name":"CPU使用率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":100,"unit":"%"}},{"identifier":"subdev_online_count","name":"在线子设备数","dataType":"INT","accessMode":"r","specs":{"min":0,"max":1024}}],"events":[{"identifier":"gateway_subdev_offline","name":"子设备离线告警","level":"alert","outputParams":[{"identifier":"subDeviceId","name":"子设备ID","dataType":"STRING"}]}],"services":[{"identifier":"scan_subdevices","name":"扫描子设备","callType":"async","inputParams":[],"outputParams":[]},{"identifier":"reboot","name":"重启网关","callType":"async","inputParams":[],"outputParams":[]}]}',
 NOW()),
('tm-tpl-smart-switch-v1', '000000', 'prod-tpl-smart-switch', 1, 'PUBLISHED',
 '{"properties":[{"identifier":"power_switch","name":"电源开关","dataType":"BOOL","accessMode":"rw","specs":{"enumMap":{"0":"关闭","1":"开启"}}},{"identifier":"current_watts","name":"实时功率","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":10000,"unit":"W"}},{"identifier":"voltage_v","name":"当前电压","dataType":"DOUBLE","accessMode":"r","specs":{"min":0,"max":380,"unit":"V"}}],"events":[{"identifier":"overload_alert","name":"过载保护告警","level":"alert","outputParams":[{"identifier":"watts","name":"当前功率","dataType":"DOUBLE"}]}],"services":[{"identifier":"toggle_relay","name":"切换继电器状态","callType":"sync","inputParams":[{"identifier":"state","name":"目标状态","dataType":"BOOL"}],"outputParams":[{"identifier":"power_switch","name":"当前开关状态","dataType":"BOOL"}]}]}',
 NOW());
