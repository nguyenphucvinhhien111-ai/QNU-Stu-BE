package vn.edu.qnu.studio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.qnu.studio.entity.StudioRequest;
import java.util.Optional;

public interface StudioRequestRepository extends JpaRepository<StudioRequest, Long> {
    Optional<StudioRequest> findByReviewToken(String reviewToken);
}

