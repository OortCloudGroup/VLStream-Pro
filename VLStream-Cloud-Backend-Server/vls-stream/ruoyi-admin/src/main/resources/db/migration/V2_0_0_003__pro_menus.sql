-- Pro Workspace Service Mall & AIoT Device Model Menus (V2_0_0_003)
-- Uses menu_id range 930000-930199 and respects vls_default_member_menu_sync (no system:* grants).

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930000, '工作台', 0, 0, 'workspace', '', 1, 0, 'M', '0', '0', 'vls:menu:group:workspace', '工作台', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930000 OR perms = 'vls:menu:group:workspace');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930001, '首页', 930000, 1, '/workspace', 'Workspace', 1, 0, 'C', '0', '0', 'vls:menu:workspace', '工作台', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930001 OR perms = 'vls:menu:workspace');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930002, '服务商城', 930000, 2, 'service-mall', '', 1, 0, 'M', '0', '0', 'vls:menu:group:service-mall', '服务商城', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930002 OR perms = 'vls:menu:group:service-mall');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930010, '云存储', 930002, 1, '/service-mall/cloud-storage', 'ServiceMall/CloudStorage', 1, 0, 'C', '0', '0', 'vls:mall:cloud-storage', '云存储', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930010 OR perms = 'vls:mall:cloud-storage');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930011, '流量套餐', 930002, 2, '/service-mall/traffic-plan', 'ServiceMall/TrafficPlan', 1, 0, 'C', '0', '0', 'vls:mall:traffic', '流量套餐', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930011 OR perms = 'vls:mall:traffic');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930012, '智能服务', 930002, 3, '/service-mall/smart-services', 'ServiceMall/SmartServices', 1, 0, 'C', '0', '0', 'vls:mall:smart-service', '智能服务', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930012 OR perms = 'vls:mall:smart-service');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930013, '服务商城订购', 930002, 4, '', '', 1, 0, 'F', '0', '0', 'vls:mall:order', '', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930013 OR perms = 'vls:mall:order');

-- Device Models directly under Video Aggregation (parent_id = 920000, sibling of Device Management)
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930100, '设备模型', 920000, 21, '/device-models', 'VideoAggregation/DeviceModels', 1, 0, 'C', '0', '0', 'vls:iot:product:list', '设备模型', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930100 OR perms = 'vls:iot:product:list');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930101, '设备模型新增', 930100, 1, '', '', 1, 0, 'F', '0', '0', 'vls:iot:product:add', '', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930101 OR perms = 'vls:iot:product:add');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930102, '设备模型编辑', 930100, 2, '', '', 1, 0, 'F', '0', '0', 'vls:iot:product:edit', '', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930102 OR perms = 'vls:iot:product:edit');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930103, '设备模型删除', 930100, 3, '', '', 1, 0, 'F', '0', '0', 'vls:iot:product:delete', '', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930103 OR perms = 'vls:iot:product:delete');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930104, '统一设备查看', 930100, 4, '', '', 1, 0, 'F', '0', '0', 'vls:iot:device:view', '', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930104 OR perms = 'vls:iot:device:view');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 930105, '统一设备管理', 930100, 5, '', '', 1, 0, 'F', '0', '0', 'vls:iot:device:edit', '', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 930105 OR perms = 'vls:iot:device:edit');

-- Grant new Pro menus to active tenant-scoped roles that already hold VLStream device access
INSERT INTO sys_role_menu (role_id, tenant_id, menu_id)
SELECT DISTINCT r.role_id, r.tenant_id, m.menu_id
FROM sys_role r
JOIN sys_role_menu old_grant ON old_grant.role_id = r.role_id AND old_grant.tenant_id = r.tenant_id
JOIN sys_menu old_page ON old_page.menu_id = old_grant.menu_id AND old_page.perms = 'vls:menu:vlstream:device'
JOIN sys_menu m ON m.menu_id BETWEEN 930000 AND 930199
WHERE r.status = '0' AND r.del_flag = '0'
  AND r.tenant_id IS NOT NULL AND TRIM(r.tenant_id) <> ''
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu existing
      WHERE existing.role_id = r.role_id AND existing.menu_id = m.menu_id
  );
