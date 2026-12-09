package com.huumod.file.dto.response;

import java.io.InputStream;

public record FileData(
        String contentType,
        InputStream resource
) {}
