package com.victory.thuquan.repo;

import com.victory.thuquan.domain.Setting;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface SettingRepo extends JpaRepository<Setting, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Setting> findWithLockById(String id);
}
