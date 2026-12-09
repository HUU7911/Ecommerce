package com.huumod.profile.controller;

import com.huumod.contract.ApiResponse;
import com.huumod.contract.PageResponse;
import com.huumod.profile.dto.request.ProfileCreationRequest;
import com.huumod.profile.dto.request.ProfileUpdateRequest;
import com.huumod.profile.dto.response.ProfileResponse;
import com.huumod.profile.service.ProfileService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileController {

    ProfileService profileService;

    @PostMapping("/create")
    ApiResponse<ProfileResponse> createProfile(@RequestBody ProfileCreationRequest request) {
        return ApiResponse.<ProfileResponse>builder()
                .results(profileService.createProfile(request))
                .build();
    }

    @GetMapping
    ApiResponse<PageResponse<ProfileResponse>> getAll(
            @RequestParam(value = "page", required = false, defaultValue = "10") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size
    ) {
        return ApiResponse.<PageResponse<ProfileResponse>>builder()
                .results(profileService.getAll(page, size))
                .build();
    }

    @GetMapping("/{userId}")
    ApiResponse<ProfileResponse> getProfileByUserId(@PathVariable("userId") String userId) {
        return ApiResponse.<ProfileResponse>builder()
                .results(profileService.getProfileByUserid(userId))
                .build();
    }

    @PutMapping("/update/{userId}")
    ApiResponse<ProfileResponse> updateProfile(
            @PathVariable("userId") String userId,
            @RequestBody ProfileUpdateRequest request) {
        return ApiResponse.<ProfileResponse>builder()
                .results(profileService.updateProfile(userId, request))
                .build();
    }
}
