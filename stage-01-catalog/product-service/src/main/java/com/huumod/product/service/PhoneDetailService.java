package com.huumod.product.service;

import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.product.dto.request.PhoneDetailRequest;
import com.huumod.product.dto.request.PhoneDetailUpdateRequest;
import com.huumod.product.dto.response.PhoneDetailResponse;
import com.huumod.product.mapper.PhoneDetailMapper;
import com.huumod.product.repository.PhoneDetailRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PhoneDetailService {

    PhoneDetailMapper phoneDetailMapper;
    PhoneDetailRepository phoneDetailRepository;

    public PhoneDetailResponse createPhoneDetail(PhoneDetailRequest request) {
        var detail = phoneDetailMapper.toPhoneDetail(request);

        detail = phoneDetailRepository.save(detail);

        return phoneDetailMapper.toPhoneDetailResponse(detail);
    }

    public PhoneDetailResponse updatePhoneDetail(Long id, PhoneDetailUpdateRequest request) {
        var detail = phoneDetailRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.UNAUTHORIZED)
        );

        phoneDetailMapper.updatePhoneDetail(detail, request);

        detail = phoneDetailRepository.save(detail);

        return phoneDetailMapper.toPhoneDetailResponse(detail);
    }

    public void deleteDetail(Long id) {
        phoneDetailRepository.deleteById(id);
    }
}
