package com.carinsurance.insured;

import com.carinsurance.insured.dto.InsuredResponse;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only: insureds are created by issuing a policy ({@code POST /api/v1/policies}). The list can be filtered by
 * document number, to find an existing insured and reuse it for a new policy.
 */
@RestController
@RequestMapping("/api/v1/insureds")
public class InsuredController {

    private final InsuredService service;

    public InsuredController(InsuredService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public InsuredResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping
    public PagedModel<InsuredResponse> search(
            @RequestParam(required = false) @Size(max = 50) String documentNumber,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return new PagedModel<>(service.search(documentNumber, pageable));
    }
}
