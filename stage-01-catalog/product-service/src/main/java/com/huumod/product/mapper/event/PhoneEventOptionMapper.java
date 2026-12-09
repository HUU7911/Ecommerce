package com.huumod.product.mapper.event;

import com.huumod.contract.event.PhoneEventOption;
import com.huumod.product.entity.PhoneOption;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PhoneEventOptionMapper {
    PhoneEventOption toPhoneEventOption(PhoneOption option);
}
