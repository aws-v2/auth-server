package org.serwin.auth_server.repository.org.my_activity;
import org.serwin.auth_server.entities.org.my_activity.ActivityEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, String> {
    List<ActivityEvent> findTop200ByOrganizationIdAndUserIdOrderByOccurredAtDesc(String organizationId, String userId);
}
