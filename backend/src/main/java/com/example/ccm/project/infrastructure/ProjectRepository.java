package com.example.ccm.project.infrastructure;

import com.example.ccm.project.domain.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    boolean existsByCode(String code);

    @Query("select p from Project p where exists "
        + "(select 1 from ProjectMember m where m.projectId = p.id and m.userId = :userId)")
    Page<Project> findAccessibleTo(@Param("userId") Long userId, Pageable pageable);
}
