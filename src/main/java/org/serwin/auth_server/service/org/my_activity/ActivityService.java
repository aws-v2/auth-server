package org.serwin.auth_server.service.org.my_activity;
import java.util.List;
import org.serwin.auth_server.dto.org.staff.my_activity.ActivityDto;
import org.serwin.auth_server.entities.org.my_activity.ActivityCategory;
import org.serwin.auth_server.entities.org.my_activity.ActivityEvent;
import org.serwin.auth_server.repository.org.my_activity.ActivityEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityService {
    private final ActivityEventRepository repository;

    public ActivityService(ActivityEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ActivityDto> list(String orgId, String userId) {
        return repository.findTop200ByOrganizationIdAndUserIdOrderByOccurredAtDesc(orgId, userId)
                .stream().map(ActivityDto::from).toList();
    }

    @Transactional
    public void record(String orgId, String userId, ActivityCategory category, String action,
                       String description, String status, String resourceName, String resourceId) {
        repository.save(new ActivityEvent(orgId, userId, category, action, description,
                status, resourceName, resourceId));
    }
}
