package com.forza.crm.deal;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.security.TenantAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Validated
@RestController
@RequestMapping("/api/v1/deals")
public class DealController {
    private final DealService deals;
    private final TenantAccessService tenantAccess;

    public DealController(DealService deals, TenantAccessService tenantAccess) {
        this.deals = deals;
        this.tenantAccess = tenantAccess;
    }

    public record MoveStageRequest(@NotNull DealStage stage, @Size(max = 500) String lossReason) {}

    @GetMapping
    public PageResponse<DealResponse> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) @Size(max = 160) String q,
        @RequestParam(required = false) DealStage stage,
        @RequestParam(required = false) @Size(max = 80) String pipeline,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "updatedAt") String sort,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return deals.list(tenantAccess.require(jwt), q, stage, pipeline, page, size, sort, direction);
    }

    @GetMapping("/board")
    public List<DealResponse> board(@AuthenticationPrincipal Jwt jwt) {
        return deals.listAllForBoard(tenantAccess.require(jwt));
    }

    @GetMapping("/{id}")
    public DealResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return deals.get(tenantAccess.require(jwt), id);
    }

    @PostMapping
    public ResponseEntity<DealResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DealRequest request) {
        DealResponse created = deals.create(tenantAccess.require(jwt), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public DealResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody DealRequest request) {
        return deals.update(tenantAccess.require(jwt), id, request);
    }

    @PostMapping("/{id}/stage")
    public DealResponse moveStage(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody MoveStageRequest request) {
        return deals.moveStage(tenantAccess.require(jwt), id, request.stage(), request.lossReason());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        deals.delete(tenantAccess.require(jwt), id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
