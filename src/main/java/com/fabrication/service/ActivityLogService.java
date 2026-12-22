package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Views.ActivityView;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.entity.ActivityLog;
import com.fabrication.repository.ActivityLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Audit trail for important actions (who did what, when). */
@Service
public class ActivityLogService {
    private final ActivityLogRepository repo;

    public ActivityLogService(ActivityLogRepository repo) { this.repo = repo; }

    @Transactional
    public void log(String actor, String action, String entityType, Long entityId, String details) {
        ActivityLog a = new ActivityLog();
        a.setActor(cut(actor == null ? "system" : actor, 150));
        a.setAction(cut(action, 60));
        a.setEntityType(cut(entityType, 60));
        a.setEntityId(entityId);
        a.setDetails(cut(details, 1000));
        repo.save(a);
    }

    @Transactional(readOnly = true)
    public List<ActivityView> recent() { return repo.findTop12ByOrderByCreatedAtDesc().stream().map(Mapper::activity).toList(); }

    @Transactional(readOnly = true)
    public PageResponse<ActivityView> page(int page, int size) {
        return PageResponse.of(repo.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))).map(Mapper::activity));
    }

    private static String cut(String s, int max) { return s == null ? null : (s.length() <= max ? s : s.substring(0, max)); }
}
