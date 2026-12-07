package com.smartcafe.smart_cafe.repository;

import com.smartcafe.smart_cafe.entity.CafeTable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CafeTableRepository extends JpaRepository<CafeTable, Long> {
    List<CafeTable> findAllByOrderByTableNumberAsc();
    List<CafeTable> findByActiveTrueOrderByTableNumberAsc();
    Optional<CafeTable> findByTableNumberIgnoreCase(String tableNumber);
    Optional<CafeTable> findByQrCodeToken(String qrCodeToken);
}