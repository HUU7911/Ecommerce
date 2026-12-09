package com.huumod.profile.mapper;

import com.huumod.profile.dto.request.ProfileCreationRequest;
import com.huumod.profile.dto.request.ProfileUpdateRequest;
import com.huumod.profile.dto.response.ProfileResponse;
import com.huumod.profile.entity.Profile;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProfileMapper {

    Profile toProfile(ProfileCreationRequest request);
    ProfileResponse toProfileResponse(Profile profile);
    void updateProfile(@MappingTarget Profile profile, ProfileUpdateRequest request);
}
