package com.ruoyi.vlstream.pro.iot;

import cn.hutool.json.JSONObject;
import com.ruoyi.vlstream.pro.iot.entity.IotDevice;
import com.ruoyi.vlstream.pro.iot.entity.IotProduct;
import com.ruoyi.vlstream.pro.iot.entity.IotThingModel;
import com.ruoyi.vlstream.pro.iot.mapper.IotDeviceMapper;
import com.ruoyi.vlstream.pro.iot.mapper.IotDeviceShadowMapper;
import com.ruoyi.vlstream.pro.iot.mapper.IotProductMapper;
import com.ruoyi.vlstream.pro.iot.mapper.IotThingModelMapper;
import com.ruoyi.vlstream.pro.iot.mapper.IotTraitTemplateMapper;
import com.ruoyi.vlstream.pro.iot.mqtt.VlsMqttV2CompatBridge;
import com.ruoyi.vlstream.pro.iot.mqtt.VlsMqttV3Dispatcher;
import com.ruoyi.vlstream.pro.iot.service.IotCommandService;
import com.ruoyi.vlstream.pro.iot.service.IotDeviceService;
import com.ruoyi.vlstream.pro.iot.service.IotProductService;
import com.ruoyi.vlstream.pro.iot.service.IotRuleEngineService;
import com.ruoyi.vlstream.pro.iot.service.IotShadowService;
import com.ruoyi.vlstream.pro.iot.service.IotTslValidator;
import com.ruoyi.vlstream.pro.iot.store.IotTelemetryStore;
import com.ruoyi.vlstream.test.vlstream.service.DeviceStateMqttMessageHandler;
import com.ruoyi.vlstream.test.vlstream.service.MqttDeviceStateService;
import com.ruoyi.vlstream.test.vlstream.service.VlsMqttInboundDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@Tag("dev")
class VlsMqttV3AndCompatTest {

    private IotDeviceMapper deviceMapper;
    private IotDeviceService deviceService;
    private IotProductService productService;
    private IotShadowService shadowService;
    private IotTelemetryStore telemetryStore;
    private IotCommandService commandService;
    private IotRuleEngineService ruleEngineService;
    private VlsMqttV3Dispatcher v3Dispatcher;

    @BeforeEach
    void setUp() {
        deviceMapper = mock(IotDeviceMapper.class);
        deviceService = mock(IotDeviceService.class);
        productService = mock(IotProductService.class);
        shadowService = mock(IotShadowService.class);
        telemetryStore = mock(IotTelemetryStore.class);
        commandService = mock(IotCommandService.class);
        ruleEngineService = mock(IotRuleEngineService.class);

        v3Dispatcher = new VlsMqttV3Dispatcher(
                deviceMapper, deviceService, productService, new IotTslValidator(),
                shadowService, telemetryStore, commandService, ruleEngineService);
    }

    @Test
    void handlesPropertyReportEventPostShadowSyncAndCommandAcks() {
        IotDevice sensor = new IotDevice();
        sensor.setDeviceId("th-01");
        sensor.setTenantId("tenant-A");
        sensor.setProductId("prod-th");
        sensor.setNodeType("DIRECT");
        sensor.setTenantBindingProof("sig-valid");

        when(deviceMapper.selectByDeviceIdUnscoped("th-01")).thenReturn(sensor);
        when(productService.resolveEffectiveTslJson("prod-th", "tenant-A"))
                .thenReturn("{\"properties\":[{\"identifier\":\"temperature\",\"dataType\":\"DOUBLE\",\"accessMode\":\"r\",\"specs\":{\"min\":-40,\"max\":125}}],\"events\":[],\"services\":[]}");
        when(shadowService.updateReported(eq("tenant-A"), eq("th-01"), any()))
                .thenReturn(Collections.<String, Object>singletonMap("reportedVersion", 3L));

        // 1. property.report
        String reportPayload = "{\"protocolVersion\":\"3.0\",\"messageId\":\"m1\",\"deviceId\":\"th-01\",\"tenantId\":\"tenant-A\",\"tenantBindingProof\":\"sig-valid\",\"action\":\"property.report\",\"data\":{\"temperature\":24.5}}";
        JSONObject reportReply = v3Dispatcher.dispatch("vlstream/v3.0/dev/th-01/up", reportPayload);
        assertEquals(200, reportReply.getInt("code"));
        assertEquals("property.report.ack", reportReply.getStr("action"));
        verify(telemetryStore).writeTelemetry(eq("tenant-A"), eq("th-01"), eq("prod-th"), any(), any());
        verify(ruleEngineService).evaluateTelemetry(eq("tenant-A"), eq("prod-th"), eq("th-01"), any(), eq(0));

        // 2. event.post
        String eventPayload = "{\"protocolVersion\":\"3.0\",\"messageId\":\"m2\",\"deviceId\":\"th-01\",\"tenantBindingProof\":\"sig-valid\",\"action\":\"event.post\",\"data\":{\"identifier\":\"high_temp_alert\",\"params\":{\"temperature\":45.2}}}";
        JSONObject eventReply = v3Dispatcher.dispatch("vlstream/v3.0/dev/th-01/up", eventPayload);
        assertEquals(200, eventReply.getInt("code"));
        verify(telemetryStore).writeEvent(eq("tenant-A"), eq("th-01"), eq("prod-th"), eq("high_temp_alert"), any(), any());

        // 3. shadow.sync returns desired & delta
        Map<String, Object> shadowView = new LinkedHashMap<String, Object>();
        shadowView.put("desired", Collections.singletonMap("report_interval_sec", 30));
        shadowView.put("delta", Collections.singletonMap("report_interval_sec", 30));
        shadowView.put("desiredVersion", 2L);
        shadowView.put("reportedVersion", 1L);
        when(shadowService.getShadow("tenant-A", "th-01")).thenReturn(shadowView);
        String syncPayload = "{\"protocolVersion\":\"3.0\",\"messageId\":\"m3\",\"deviceId\":\"th-01\",\"tenantBindingProof\":\"sig-valid\",\"action\":\"shadow.sync\",\"data\":{}}";
        JSONObject syncReply = v3Dispatcher.dispatch("vlstream/v3.0/dev/th-01/up", syncPayload);
        assertEquals(200, syncReply.getInt("code"));
        assertEquals(30, syncReply.getJSONObject("data").getJSONObject("delta").getInt("report_interval_sec"));

        // 4 & 5. property.set & service.invoke acks update command log
        String propAck = "{\"protocolVersion\":\"3.0\",\"messageId\":\"m4\",\"sourceMsgId\":\"cmd-1\",\"deviceId\":\"th-01\",\"tenantBindingProof\":\"sig-valid\",\"action\":\"property.set\",\"data\":{\"success\":true}}";
        assertNull(v3Dispatcher.dispatch("vlstream/v3.0/dev/th-01/up", propAck));
        verify(commandService).acknowledgeCommand(eq("tenant-A"), eq("th-01"), eq("cmd-1"), eq(true), any(), isNull());

        String svcAck = "{\"protocolVersion\":\"3.0\",\"messageId\":\"m5\",\"sourceMsgId\":\"cmd-2\",\"deviceId\":\"th-01\",\"tenantBindingProof\":\"sig-valid\",\"action\":\"service.invoke\",\"data\":{\"success\":true}}";
        assertNull(v3Dispatcher.dispatch("vlstream/v3.0/dev/th-01/up", svcAck));
        verify(commandService).acknowledgeCommand(eq("tenant-A"), eq("th-01"), eq("cmd-2"), eq(true), any(), isNull());
    }

    @Test
    void rejectsTopicSpoofingInvalidSignatureAndCrossTenantGatewayProxy() {
        IotDevice gw = new IotDevice();
        gw.setDeviceId("gw-01");
        gw.setTenantId("tenant-A");
        gw.setProductId("prod-gw");
        gw.setNodeType("GATEWAY");
        gw.setTenantBindingProof("sig-gw");

        IotDevice validChild = new IotDevice();
        validChild.setDeviceId("sw-01");
        validChild.setTenantId("tenant-A");
        validChild.setProductId("prod-sw");
        validChild.setNodeType("SUB_DEVICE");
        validChild.setParentGatewayDeviceId("gw-01");

        IotDevice alienChild = new IotDevice();
        alienChild.setDeviceId("sw-alien");
        alienChild.setTenantId("tenant-B");
        alienChild.setParentGatewayDeviceId("gw-01");

        when(deviceMapper.selectByDeviceIdUnscoped("gw-01")).thenReturn(gw);
        when(deviceMapper.selectByDeviceIdUnscoped("sw-01")).thenReturn(validChild);
        when(deviceMapper.selectByDeviceIdUnscoped("sw-alien")).thenReturn(alienChild);
        when(productService.resolveEffectiveTslJson("prod-sw", "tenant-A"))
                .thenReturn("{\"properties\":[{\"identifier\":\"power_switch\",\"dataType\":\"BOOL\",\"accessMode\":\"rw\",\"specs\":{}}],\"events\":[],\"services\":[]}");
        when(shadowService.updateReported(eq("tenant-A"), eq("sw-01"), any()))
                .thenReturn(Collections.<String, Object>singletonMap("reportedVersion", 1L));

        // Topic spoofing
        assertNull(v3Dispatcher.dispatch("vlstream/v3.0/dev/gw-other/up",
                "{\"protocolVersion\":\"3.0\",\"messageId\":\"x1\",\"deviceId\":\"gw-01\",\"action\":\"shadow.sync\"}"));

        // Bad tenantBindingProof
        JSONObject badSig = v3Dispatcher.dispatch("vlstream/v3.0/dev/gw-01/up",
                "{\"protocolVersion\":\"3.0\",\"messageId\":\"x2\",\"deviceId\":\"gw-01\",\"tenantBindingProof\":\"wrong\",\"action\":\"shadow.sync\"}");
        assertEquals(403, badSig.getInt("code"));

        // Gateway subdev status
        JSONObject statusReply = v3Dispatcher.dispatch("vlstream/v3.0/dev/gw-01/up",
                "{\"protocolVersion\":\"3.0\",\"messageId\":\"x3\",\"deviceId\":\"gw-01\",\"tenantBindingProof\":\"sig-gw\",\"action\":\"gateway.subdev.status\",\"data\":{\"subDevices\":[{\"subDeviceId\":\"sw-01\",\"onlineStatus\":\"ONLINE\"}]}}");
        assertEquals(200, statusReply.getInt("code"));
        assertEquals(1, statusReply.getJSONObject("data").getInt("updatedCount"));

        // Gateway proxy valid child
        JSONObject proxyOk = v3Dispatcher.dispatch("vlstream/v3.0/dev/gw-01/up",
                "{\"protocolVersion\":\"3.0\",\"messageId\":\"x4\",\"deviceId\":\"gw-01\",\"tenantBindingProof\":\"sig-gw\",\"action\":\"gateway.subdev.proxy\",\"data\":{\"subDeviceId\":\"sw-01\",\"action\":\"property.report\",\"payload\":{\"power_switch\":true}}}");
        assertEquals(200, proxyOk.getInt("code"));

        // Gateway proxy cross-tenant child rejected
        JSONObject proxyAlien = v3Dispatcher.dispatch("vlstream/v3.0/dev/gw-01/up",
                "{\"protocolVersion\":\"3.0\",\"messageId\":\"x5\",\"deviceId\":\"gw-01\",\"tenantBindingProof\":\"sig-gw\",\"action\":\"gateway.subdev.proxy\",\"data\":{\"subDeviceId\":\"sw-alien\",\"action\":\"property.report\",\"payload\":{\"power_switch\":true}}}");
        assertEquals(400, proxyAlien.getInt("code"));
    }

    @Test
    void v2InboundPreservesLegacyAckAndSyncsProShadowAndTelemetry() throws Exception {
        MqttDeviceStateService legacyStateService = mock(MqttDeviceStateService.class);
        JSONObject legacyAck = new JSONObject().set("messageId", "legacy-ack-1");
        when(legacyStateService.handle(any())).thenReturn(legacyAck);

        IotDevice cam = new IotDevice();
        cam.setDeviceId("CAM-LEGACY-1");
        cam.setTenantId("tenant-A");
        cam.setProductId("prod-ipc");
        when(deviceMapper.selectByDeviceIdUnscoped("CAM-LEGACY-1")).thenReturn(cam);

        VlsMqttV2CompatBridge bridge = new VlsMqttV2CompatBridge(deviceMapper, deviceService, shadowService, telemetryStore);
        VlsMqttInboundDispatcher dispatcher = new VlsMqttInboundDispatcher(
                Collections.singletonList(new DeviceStateMqttMessageHandler(legacyStateService)));
        Field bridgeField = VlsMqttInboundDispatcher.class.getDeclaredField("v2CompatBridge");
        bridgeField.setAccessible(true);
        bridgeField.set(dispatcher, bridge);

        String v2Payload = "{\"protocolVersion\":\"2.2\",\"messageId\":\"m-v2\",\"deviceId\":\"CAM-LEGACY-1\",\"sentAt\":\"2026-12-09T02:00:00Z\",\"msgDir\":\"dev2platform\",\"mainBizType\":\"device\",\"subBizType\":\"state\",\"payload\":{\"cpuUsage\":32.5},\"extend\":{}}";
        JSONObject result = dispatcher.dispatch("vlstream/v2.2/dev/CAM-LEGACY-1/bus", v2Payload);

        assertSame(legacyAck, result);
        verify(legacyStateService).handle(any());
        verify(deviceService).updateOnlineStatus(eq("tenant-A"), eq("CAM-LEGACY-1"), eq("ONLINE"), any());
        verify(shadowService).updateReported(eq("tenant-A"), eq("CAM-LEGACY-1"), any());
        verify(telemetryStore).writeTelemetry(eq("tenant-A"), eq("CAM-LEGACY-1"), eq("prod-ipc"), any(), any());
    }
}
