package com.erp.online.security;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/access")
@Validated
public class RoleAssignmentController {
    private final RoleAssignmentService service;
    public RoleAssignmentController(RoleAssignmentService service) { this.service=service; }
    @GetMapping("/users") public List<RoleAssignmentService.User> users(@RequestParam(defaultValue="") String q) { return service.users(q); }
    @GetMapping("/options") public RoleAssignmentService.Options options() { return service.options(); }
    @GetMapping("/users/{userId}/assignments") public List<RoleAssignmentService.Assignment> assignments(@PathVariable @Positive long userId) {
        return service.assignments(userId);
    }
    @PostMapping("/users/{userId}/assignments") @ResponseStatus(HttpStatus.CREATED)
    public RoleAssignmentService.Assignment create(@PathVariable @Positive long userId,@Valid @RequestBody RoleAssignmentService.CreateRequest request) {
        return service.create(userId,request);
    }
    @PostMapping("/users/{userId}/assignments/{assignmentId}/revoke") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable @Positive long userId,@PathVariable @Positive long assignmentId,@Valid @RequestBody RoleAssignmentService.RevokeRequest request) {
        service.revoke(userId,assignmentId,request);
    }
}
