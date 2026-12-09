package com.huumod.profile.service;

import com.huumod.contract.PageResponse;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.profile.dto.request.ProfileCreationRequest;
import com.huumod.profile.dto.request.ProfileUpdateRequest;
import com.huumod.profile.dto.response.ProfileResponse;
import com.huumod.profile.entity.Profile;
import com.huumod.profile.mapper.ProfileMapper;
import com.huumod.profile.repository.ProfileRepository;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileService {

    ProfileMapper profileMapper;
    ProfileRepository profileRepository;

    @Transactional
    public ProfileResponse createProfile(ProfileCreationRequest request) {
        if (profileRepository.existsByUserid(request.getUserId()))
            throw new AppException(ErrorCode.USER_EXISTS);

        Profile profile = profileMapper.toProfile(request);

        profile = profileRepository.save(profile);

        return profileMapper.toProfileResponse(profile);
    }

    @Transactional
    public PageResponse<ProfileResponse> getAll(int page, int size) {
        Sort sort = Sort.by("").descending();
        Pageable pageable = PageRequest.of(page-1, size, sort);
        var pageData = profileRepository.findAll(pageable);

        return PageResponse.<ProfileResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPages(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.stream()
                        .map(profileMapper::toProfileResponse)
                        .toList()
                ).build();
    }

    public ProfileResponse updateProfile(String userId, ProfileUpdateRequest request) {
        var profile = profileRepository.findByUserId(userId);

        profileMapper.updateProfile(profile, request);

        profile = profileRepository.save(profile);

        return profileMapper.toProfileResponse(profile);
    }

    public ProfileResponse getProfileByUserid(String userId) {
        var profile = profileRepository.findByUserId(userId);

        return profileMapper.toProfileResponse(profile);
    }

    public void deleteProfile(String userId) {
        profileRepository.deleteByUserid(userId);
    }
}
