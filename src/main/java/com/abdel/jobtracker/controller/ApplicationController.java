package com.abdel.jobtracker.controller;

import com.abdel.jobtracker.dto.ApplicationRequest;
import com.abdel.jobtracker.dto.ApplicationResponse;
import com.abdel.jobtracker.dto.StatsResponse;
import com.abdel.jobtracker.entity.ApplicationStatus;
import com.abdel.jobtracker.service.ApplicationService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@AuthenticationPrincipal Long userId,
                                                         @Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse created = applicationService.create(userId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public PagedModel<ApplicationResponse> list(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 20, sort = {"appliedDate", "id"}, direction = Sort.Direction.DESC)
            Pageable pageable) {
        return new PagedModel<>(applicationService.list(userId, status, pageable));
    }

    @GetMapping("/stats")
    public StatsResponse getStats(@AuthenticationPrincipal Long userId) {
        return applicationService.getStats(userId);
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return applicationService.get(userId, id);
    }

    @PutMapping("/{id}")
    public ApplicationResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                         @Valid @RequestBody ApplicationRequest request) {
        return applicationService.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        applicationService.delete(userId, id);
    }
}
