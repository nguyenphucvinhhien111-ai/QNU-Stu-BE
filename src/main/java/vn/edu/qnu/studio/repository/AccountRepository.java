package vn.edu.qnu.studio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.qnu.studio.entity.Account;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
}

