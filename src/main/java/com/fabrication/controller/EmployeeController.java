package com.fabrication.controller;

import com.fabrication.dto.ExtendedRequests.EmployeeTaskStatusRequest;
import com.fabrication.dto.ExtendedViews.EmployeeDashboard;
import com.fabrication.dto.ExtendedViews.TaskView;
import com.fabrication.dto.Views.UserView;
import com.fabrication.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** Employee portal endpoints: strictly scoped to the signed-in employee's tasks and team directory. */
@RestController
@RequestMapping("/api/employee")
public class EmployeeController {
    private final StaffService staff;

    public EmployeeController(StaffService staff) { this.staff = staff; }

    @GetMapping("/dashboard")
    public EmployeeDashboard dashboard(Principal p) { return staff.employeeDashboard(p.getName()); }

    @GetMapping("/tasks")
    public List<TaskView> tasks(Principal p) { return staff.myTasks(p.getName()); }

    @PutMapping("/tasks/{id}/status")
    public TaskView updateTaskStatus(Principal p, @PathVariable Long id, @Valid @RequestBody EmployeeTaskStatusRequest r) {
        return staff.updateMyTask(p.getName(), id, r);
    }

    @GetMapping("/history")
    public List<TaskView> workHistory(Principal p) { return staff.myWorkHistory(p.getName()); }

    @GetMapping("/colleagues")
    public List<UserView> colleagues() { return staff.employeeDirectory(); }
}
