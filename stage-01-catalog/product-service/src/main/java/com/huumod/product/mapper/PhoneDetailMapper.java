package com.huumod.product.mapper;

import com.huumod.product.dto.request.PhoneDetailRequest;
import com.huumod.product.dto.request.PhoneDetailUpdateRequest;
import com.huumod.product.dto.response.PhoneDetailResponse;
import com.huumod.product.entity.PhoneDetail;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PhoneDetailMapper {
    PhoneDetail toPhoneDetail(PhoneDetailRequest request);
    PhoneDetailResponse toPhoneDetailResponse(PhoneDetail phoneDetail);
    void updatePhoneDetail(@MappingTarget PhoneDetail detail, PhoneDetailUpdateRequest request);
}
