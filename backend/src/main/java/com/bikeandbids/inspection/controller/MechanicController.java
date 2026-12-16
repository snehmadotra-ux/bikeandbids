package com.bikeandbids.inspection.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.inspection.dto.MechanicProfileRequest;
import com.bikeandbids.inspection.dto.MechanicProfileResponse;
import com.bikeandbids.inspection.service.MechanicService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mechanics")
public class MechanicController {

    private final MechanicService mechanicService;

    public MechanicController(MechanicService mechanicService) {
        this.mechanicService = mechanicService;
    }

    @GetMapping
    public ApiResponse<List<MechanicProfileResponse>> listAvailable(
            @RequestParam(required = false) String city
    ) {
        return ApiResponse.ok(mechanicService.listAvailable(city));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('MECHANIC', 'ADMIN')")
    public ApiResponse<MechanicProfileResponse> myProfile(Authentication authentication) {
        return ApiResponse.ok(mechanicService.getMyProfile(authentication));
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('MECHANIC', 'ADMIN')")
    public ApiResponse<MechanicProfileResponse> upsertMyProfile(
            Authentication authentication,
            @Valid @RequestBody MechanicProfileRequest request
    ) {
        return ApiResponse.ok("Mechanic profile saved", mechanicService.upsertMyProfile(authentication, request));
    }
}
