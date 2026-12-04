package com.carinsurance.policy;

import com.carinsurance.common.security.SecurityConfig;
import com.carinsurance.policy.dto.PolicyRequest;
import com.carinsurance.policy.dto.PolicyResponse;
import com.carinsurance.policy.dto.PolicySummary;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Issues a policy from a quoted plan (creating its insured and vehicle) and reads policies by id or all together. */
@RestController
@RequestMapping("/api/v1/policies")
public class PolicyController {

    private final PolicyService service;

    public PolicyController(PolicyService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PolicyResponse> create(@Valid @RequestBody PolicyRequest request) {
        PolicyResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public PolicyResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/all")
    @SecurityRequirement(name = SecurityConfig.API_KEY_SCHEME)
    public List<PolicySummary> findAll() {
        return service.findAll();
    }
}
