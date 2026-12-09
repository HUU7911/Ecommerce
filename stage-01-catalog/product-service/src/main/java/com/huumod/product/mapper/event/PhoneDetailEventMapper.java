package com.huumod.product.mapper.event;

import com.huumod.contract.event.PhoneEventDetail;
import com.huumod.product.entity.PhoneDetail;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PhoneDetailEventMapper {
    PhoneEventDetail toPhoneEventDetail(PhoneDetail detail);
}
