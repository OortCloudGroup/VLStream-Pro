package com.ruoyi.vlstream.pro.iot.mqtt;

import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * VLS-Protocol v3.0 MQTT topic and proof helpers.
 */
public final class VlsMqttV3Protocol {

    public static final String VERSION = "3.0";
    public static final String UP_TOPIC_FILTER = "vlstream/v3.0/dev/+/up";
    public static final String ACTION_PROPERTY_REPORT = "property.report";
    public static final String ACTION_PROPERTY_SET = "property.set";
    public static final String ACTION_EVENT_POST = "event.post";
    public static final String ACTION_SERVICE_INVOKE = "service.invoke";
    public static final String ACTION_SHADOW_SYNC = "shadow.sync";
    public static final String ACTION_GATEWAY_SUBDEV_STATUS = "gateway.subdev.status";
    public static final String ACTION_GATEWAY_SUBDEV_PROXY = "gateway.subdev.proxy";

    private static final String TOPIC_PREFIX = "vlstream/v3.0/dev/";
    private static final String UP_SUFFIX = "/up";
    private static final String DOWN_SUFFIX = "/down";

    private VlsMqttV3Protocol() {
    }

    public static String deviceUpTopic(String deviceId) {
        return TOPIC_PREFIX + validateDeviceSegment(deviceId) + UP_SUFFIX;
    }

    public static String deviceDownTopic(String deviceId) {
        return TOPIC_PREFIX + validateDeviceSegment(deviceId) + DOWN_SUFFIX;
    }

    public static boolean isUpTopic(String topic) {
        return StringUtils.isNotBlank(topic) && topic.matches("vlstream/v3\\.0/dev/[^/+#]+/up");
    }

    public static boolean isDownTopic(String topic) {
        return StringUtils.isNotBlank(topic) && topic.matches("vlstream/v3\\.0/dev/[^/+#]+/down");
    }

    public static String validateDeviceSegment(String deviceId) {
        String normalized = StringUtils.trimToEmpty(deviceId);
        if (StringUtils.isBlank(normalized)
                || normalized.contains("/")
                || normalized.contains("+")
                || normalized.contains("#")) {
            throw new IllegalArgumentException("Invalid MQTT v3.0 deviceId: " + deviceId);
        }
        return normalized;
    }

    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8)
        );
    }
}
