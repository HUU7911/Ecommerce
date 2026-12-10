package com.huumod.profile.dto.request;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProfileCreationRequest {

    String id;

    String userId;

    String username;

    String firstName;

    String lastName;

    String email;

    String avatar;

    LocalDate birthDate;

    LocalDate createdAt;
}
