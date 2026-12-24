package com.farmermanagement.audit.service;

import com.farmermanagement.audit.dto.AuditDtos.*;
import com.farmermanagement.audit.entity.AuditLog;
import com.farmermanagement.audit.repository.AuditLogRepository;
import com.farmermanagement.security.SecurityUtils;
import com.farmermanagement.user.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final SecurityUtils securityUtils;

    public void log(String action, String entityName, UUID entityId,
                    Map<String, Object> oldValues, Map<String, Object> newValues) {
        User actor = null;
        try {
            actor = securityUtils.currentUser();
        } catch (Exception ignored) {
        }
        auditLogRepository.save(AuditLog.builder()
                .user(actor)
                .action(action)
                .entityName(entityName)
                .entityId(entityId)
                .oldValues(oldValues)
                .newValues(newValues)
                .ipAddress(resolveClientIp())
                .build());
    }

    private String resolveClientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return null;
    }
}
