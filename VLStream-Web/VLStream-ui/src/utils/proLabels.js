export const PROTOCOL_OPTIONS = [
  { label: 'VLStream MQTT', value: 'VLS_MQTT_V3' },
  { label: 'GB/T 28181 国标', value: 'GB28181' },
  { label: 'RTSP', value: 'RTSP' },
  { label: 'HTTP', value: 'HTTP_JSON' },
  { label: 'TCP', value: 'TCP_RAW' }
]

export function normalizeProtocolValue(code) {
  if (!code || code === 'VLS_MQTT_V2') return 'VLS_MQTT_V3'
  return code
}

export function formatProtocol(code) {
  return {
    VLS_MQTT_V3: 'VLStream MQTT',
    VLS_MQTT_V2: 'VLStream MQTT',
    GB28181: 'GB/T 28181 国标',
    RTSP: 'RTSP',
    ONVIF: 'ONVIF',
    HTTP_JSON: 'HTTP',
    TCP_RAW: 'TCP',
    MODBUS: 'Modbus'
  }[code] || (code || '-')
}

export function formatNodeType(code) {
  return {
    DIRECT: '直连设备',
    GATEWAY: '网关设备',
    SUB_DEVICE: '子设备'
  }[code] || (code || '-')
}

export function formatOnlineStatus(code) {
  return {
    ONLINE: '在线',
    OFFLINE: '离线',
    UNKNOWN: '未知'
  }[code] || '未知'
}

export function formatDataType(code) {
  return {
    DOUBLE: '数值',
    FLOAT: '数值',
    NUMERIC: '数值',
    INT: '整数',
    BOOL: '开关',
    STRING: '文本',
    ENUM: '枚举',
    JSON: '对象'
  }[String(code || '').toUpperCase()] || (code || '-')
}

export function formatAccessMode(code) {
  return code === 'rw' ? '可读写' : '只读'
}

export function formatCallType(code) {
  return code === 'async' ? '异步调用' : '同步调用'
}

export function formatCycleType(code) {
  return {
    DAILY: '每天',
    WEEKLY: '每周',
    MONTHLY: '每月'
  }[code] || (code || '-')
}

export function formatCondition(op) {
  return {
    GT: '高于',
    LT: '低于',
    EQ: '等于',
    OUT_OF_RANGE: '超出区间'
  }[op] || (op || '-')
}

export function formatCodecType(code) {
  return {
    JSONPATH: '字段映射',
    SANDBOX_SCRIPT: '脚本解析'
  }[code] || (code || '-')
}

export function formatCodecDirection(code) {
  return {
    BOTH: '双向',
    UP: '上行',
    DOWN: '下行'
  }[code] || (code || '-')
}

export function formatDispatchStatus(code) {
  return {
    DISPATCHED: '已下发',
    SUCCESS: '执行成功',
    ACKED: '执行成功',
    ACTIVE: '执行成功',
    SYNCED: '已同步',
    PENDING: '执行中',
    FAILED: '执行失败',
    TIMEOUT: '执行超时'
  }[code] || (code || '-')
}

export function formatCommandType(code) {
  return {
    SERVICE_INVOKE: '远程指令',
    PROPERTY_SET: '属性设置',
    SHADOW_DELTA: '状态同步'
  }[code] || (code || '-')
}

export function formatSmartRouteMode(code) {
  return {
    EDGE_OM: '端侧设备推理',
    EDGE_EVENT: '端侧事件联动',
    CLOUD_AI: '云端 AI 分析'
  }[code] || (code || '-')
}

export function formatTraitLabel(code) {
  return {
    basic_hardware: '基础硬件',
    video_stream: '音视频流',
    ptz_control: '云台控制',
    recording: '录像存储',
    edge_ai: '端侧 AI',
    ota: '远程升级'
  }[code] || code
}

export function extractRouteTarget(configJson) {
  if (!configJson) return '-'
  try {
    const obj = typeof configJson === 'string' ? JSON.parse(configJson) : configJson
    if (obj?.url) return obj.url
    if (obj?.pathSuffix) return `平台存储 / ${obj.pathSuffix}`
    return '-'
  } catch {
    return String(configJson)
  }
}
