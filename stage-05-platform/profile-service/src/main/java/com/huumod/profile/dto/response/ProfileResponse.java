package com.huumod.profile.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProfileResponse {

    String id;

    String userId;

    String username;

    String firstName;

    String lastName;

    String email;

    String avatar;

    LocalDate birthDate;

    LocalDate createdAt;

    LocalDate modifiedAt;
}
