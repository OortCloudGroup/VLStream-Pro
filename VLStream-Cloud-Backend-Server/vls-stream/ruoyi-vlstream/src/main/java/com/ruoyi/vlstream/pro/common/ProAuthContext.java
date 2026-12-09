package com.ruoyi.vlstream.pro.common;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.helper.LoginHelper;
import com.ruoyi.common.helper.TenantContextHolder;
import com.ruoyi.common.utils.StringUtils;

/**
 * Resolves server-trusted tenant and user identity for Pro endpoints.
 * Never reads or trusts client-supplied tenantId or userId values.
 */
public final class ProAuthContext {

    public static final String SYSTEM_TEMPLATE_TENANT = "000000";
    private static final ThreadLocal<ActorSnapshot> ACTOR_OVERRIDE = new ThreadLocal<ActorSnapshot>();

    private ProAuthContext() {
    }

    public static void setTestActor(String userId, String username, boolean admin) {
        ACTOR_OVERRIDE.set(new ActorSnapshot(userId, username, admin));
    }

    public static void clearTestActor() {
        ACTOR_OVERRIDE.remove();
    }

    public static String requireTenantId() {
        String tenantId = TenantContextHolder.getTenantId();
        if (StringUtils.isNotBlank(tenantId)) {
            return tenantId.trim();
        }
        try {
            LoginUser user = LoginHelper.getLoginUser();
            if (user != null && StringUtils.isNotBlank(user.getTenantId())) {
                return user.getTenantId().trim();
            }
        } catch (Exception ignored) {
            // Fall through to fail closed.
        }
        throw new ServiceException("缺少可信租户上下文", 403);
    }

    public static String requireUserId() {
        ActorSnapshot override = ACTOR_OVERRIDE.get();
        if (override != null && StringUtils.isNotBlank(override.userId)) {
            return override.userId.trim();
        }
        String userId = LoginHelper.getUserId();
        if (StringUtils.isBlank(userId)) {
            throw new ServiceException("请先登录", 401);
        }
        return userId.trim();
    }

    public static String currentUsername() {
        ActorSnapshot override = ACTOR_OVERRIDE.get();
        if (override != null && StringUtils.isNotBlank(override.username)) {
            return override.username.trim();
        }
        try {
            String username = LoginHelper.getUsername();
            if (StringUtils.isNotBlank(username)) {
                return username.trim();
            }
        } catch (Exception ignored) {
            // Fall back to userId when username is unavailable.
        }
        return requireUserId();
    }

    public static boolean isAdmin() {
        ActorSnapshot override = ACTOR_OVERRIDE.get();
        if (override != null) {
            return override.admin;
        }
        try {
            return LoginHelper.isAdmin();
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class ActorSnapshot {
        private final String userId;
        private final String username;
        private final boolean admin;

        private ActorSnapshot(String userId, String username, boolean admin) {
            this.userId = userId;
            this.username = username;
            this.admin = admin;
        }
    }
}
