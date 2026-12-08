package vn.edu.qnu.studio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.qnu.studio.entity.NotificationEmail;
import java.util.List;

public interface NotificationEmailRepository extends JpaRepository<NotificationEmail, Long> {
    List<NotificationEmail> findByTypeAndActiveTrue(Integer type);
}

