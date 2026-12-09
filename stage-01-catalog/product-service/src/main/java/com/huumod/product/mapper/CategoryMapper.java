package com.huumod.product.mapper;

import com.huumod.product.dto.request.CategoryRequest;
import com.huumod.product.dto.response.CategoryResponse;
import com.huumod.product.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    Category toCategory(CategoryRequest request);
    CategoryResponse toCategoryResponse(Category category);
}
