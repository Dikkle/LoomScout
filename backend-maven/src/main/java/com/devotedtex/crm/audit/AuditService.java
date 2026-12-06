package com.devotedtex.crm.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository repository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void record(String module, String action, String entityType, Object entityId,
                       Object before, Object after, String reason, String operator) {
        AuditLog row = new AuditLog();
        row.setModule(limit(module, 40));
        row.setAction(limit(action, 60));
        row.setEntityType(limit(entityType, 60));
        row.setEntityId(entityId == null ? null : limit(String.valueOf(entityId), 80));
        row.setBeforeJson(json(before));
        row.setAfterJson(json(after));
        row.setReason(limit(reason, 500));
        row.setOperator(limit(operator == null || operator.isBlank() ? "system" : operator, 80));
        repository.save(row);
    }

    public void record(String module, String action, String entityType, Object entityId,
                       Object after, String operator) {
        record(module, action, entityType, entityId, null, after, null, operator);
    }

    public void record(String module, String action, String entityType, Object entityId,
                       Object after, String reason, String operator) {
        record(module, action, entityType, entityId, null, after, reason, operator);
    }

    private String json(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            return "{\"serializationError\":true}";
        }
    }

    private String limit(String value, int length) {
        if (value == null) return null;
        return value.length() <= length ? value : value.substring(0, length);
    }
}
