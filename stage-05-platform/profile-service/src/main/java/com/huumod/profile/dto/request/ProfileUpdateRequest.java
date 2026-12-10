package com.huumod.profile.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProfileUpdateRequest {

    String username;

    String firstName;

    String lastName;

    String email;

    String avatar;

    LocalDate birthDate;

    LocalDate modifiedAt;
}
