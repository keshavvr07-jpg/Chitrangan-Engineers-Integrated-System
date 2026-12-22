package com.fabrication.repository;

import com.fabrication.entity.EmployeeTask;
import com.fabrication.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmployeeTaskRepository extends JpaRepository<EmployeeTask, Long>, JpaSpecificationExecutor<EmployeeTask> {
    List<EmployeeTask> findByAssignedToIdOrderByCreatedAtDesc(Long employeeId);
    List<EmployeeTask> findByAssignedToIdAndStatusOrderByCompletedAtDescCreatedAtDesc(Long employeeId, TaskStatus status);
    Optional<EmployeeTask> findByIdAndAssignedToId(Long id, Long employeeId);
    long countByAssignedToId(Long employeeId);
    long countByAssignedToIdAndStatus(Long employeeId, TaskStatus status);
    long countByAssignedToIdAndStatusIn(Long employeeId, Collection<TaskStatus> statuses);
    long countByStatus(TaskStatus status);
}
