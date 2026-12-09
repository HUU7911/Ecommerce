package com.huumod.product.mapper.event;

import com.huumod.contract.event.CategoryEvent;
import com.huumod.product.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryEventMapper {
    CategoryEvent toCategoryEvent(Category category);
}
