package com.huumod.ecommerce.file.controller;

import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.contract.exception.GlobalExceptionHandler;
import com.huumod.ecommerce.file.dto.response.FileData;
import com.huumod.ecommerce.file.dto.response.FileResponse;
import com.huumod.ecommerce.file.service.FileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class FileControllerTest {

    @Mock
    FileService fileService;

    @InjectMocks
    FileController fileController;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(fileController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void uploadMedia_WithValidFile_ShouldReturnSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", MediaType.IMAGE_PNG_VALUE, "image content".getBytes()
        );

        FileResponse response = FileResponse.builder()
                .originalFileName("test.png")
                .url("http://localhost:9000/shop-meal-images/test.png")
                .build();

        when(fileService.uploadFile(any())).thenReturn(response);

        mockMvc.perform(multipart("/media/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.originalFileName").value("test.png"))
                .andExpect(jsonPath("$.results.url").value(response.getUrl()));

        verify(fileService).uploadFile(any());
    }

    @Test
    void uploadMedia_WithEmptyFile_ShouldReturnBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.png", MediaType.IMAGE_PNG_VALUE, new byte[0]
        );

        when(fileService.uploadFile(any()))
                .thenThrow(new IllegalArgumentException("Empty file"));

        mockMvc.perform(multipart("/media/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Empty file"));

        verify(fileService).uploadFile(any());
    }

    @Test
    void uploadMedia_WithServiceException_ShouldReturnBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", MediaType.IMAGE_PNG_VALUE, "content".getBytes()
        );

        when(fileService.uploadFile(any()))
                .thenThrow(new RuntimeException("Upload failed"));

        mockMvc.perform(multipart("/media/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Upload failed"));

        verify(fileService).uploadFile(any());
    }

    @Test
    void uploadMedia_WithoutFile_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(multipart("/media/upload"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(fileService);
    }

    @Test
    void downloadMedia_WithValidFile_ShouldReturnFileContent() throws Exception {
        byte[] content = "This is file content".getBytes(StandardCharsets.UTF_8);

        when(fileService.download("file-123")).thenReturn(
                new FileData(MediaType.TEXT_PLAIN_VALUE, new ByteArrayInputStream(content))
        );

        mockMvc.perform(get("/media/download/file-123"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().bytes(content));

        verify(fileService).download("file-123");
    }

    @Test
    void downloadMedia_WithImage_ShouldReturnImageContentType() throws Exception {
        byte[] content = "image data".getBytes(StandardCharsets.UTF_8);

        when(fileService.download("image-123")).thenReturn(
                new FileData(MediaType.IMAGE_PNG_VALUE, new ByteArrayInputStream(content))
        );

        mockMvc.perform(get("/media/download/image-123"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(content));

        verify(fileService).download("image-123");
    }

    @Test
    void downloadMedia_WithNonExistingFile_ShouldReturnNotFound() throws Exception {
        AppException exception = new AppException(ErrorCode.FILE_NOT_FOUND);

        when(fileService.download("invalid-id")).thenThrow(exception);

        mockMvc.perform(get("/media/download/invalid-id"))
                .andExpect(status().is(ErrorCode.FILE_NOT_FOUND.getHttpStatusCode().value()))
                .andExpect(jsonPath("$.code").value(ErrorCode.FILE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.FILE_NOT_FOUND.getMessage()));

        verify(fileService).download("invalid-id");
    }

    @Test
    void downloadMedia_WithServiceException_ShouldReturnBadRequest() throws Exception {
        when(fileService.download("file-123"))
                .thenThrow(new RuntimeException("Download failed"));

        mockMvc.perform(get("/media/download/file-123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Download failed"));

        verify(fileService).download("file-123");
    }

    @Test
    void uploadMedia_WithServiceException_ShouldReturnInternalServerError() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", MediaType.IMAGE_PNG_VALUE, "content".getBytes()
        );

        when(fileService.uploadFile(any()))
                .thenThrow(new RuntimeException("Upload failed"));

        mockMvc.perform(multipart("/media/upload").file(file))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage()));

        verify(fileService).uploadFile(any());
    }

    @Test
    void downloadMedia_WithServiceException_ShouldReturnInternalServerError() throws Exception {
        when(fileService.download("file-123"))
                .thenThrow(new RuntimeException("Download failed"));

        mockMvc.perform(get("/media/download/file-123"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage()));

        verify(fileService).download("file-123");
    }
}
