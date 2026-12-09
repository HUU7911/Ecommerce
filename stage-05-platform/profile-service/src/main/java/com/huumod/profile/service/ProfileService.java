package com.huumod.profile.service;

import com.huumod.profile.dto.request.ProfileCreationRequest;
import com.huumod.profile.dto.response.ProfileResponse;
import com.huumod.profile.entity.Profile;
import com.huumod.profile.repository.ProfileRepository;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileService {

    ProfileRepository profileRepository;

    @Transactional
    public ProfileResponse createProfile(ProfileCreationRequest request) {
        var profile = Profile.builder()
                .userId(request.getUserId())
                .username(request.getUsername())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .birthDate(request.getBirthDate())
                .build();

        profile = profileRepository.save(profile);

        return ProfileResponse.builder()
                .id(profile.getId())
                .userId(profile.getUserId())
                .username(profile.getUsername())
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .email(profile.getEmail())
                .birthDate(profile.getBirthDate())
                .build();
    }

    public void deleteProfile(String userId) {
        profileRepository.deleteByUserid(userId);
    }
}
