package com.campuspulse.campuspulse.repository;

import com.campuspulse.campuspulse.entity.PlacementDrive;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlacementDriveRepository extends JpaRepository<PlacementDrive, Long> {

    List<PlacementDrive> findByCompanyId(Long companyId);

    long countByCompanyId(Long companyId);
}
