package com.huumod.ecommerce.file.service;

import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.file.dto.response.FileData;
import com.huumod.ecommerce.file.dto.response.FileResponse;
import com.huumod.ecommerce.file.entity.FileMgmt;          // chỉnh package nếu khác
import com.huumod.ecommerce.file.dto.FileInfo;              // chỉnh package/tên nếu khác
import com.huumod.ecommerce.file.mapper.FileMgmtMapper;
import com.huumod.ecommerce.file.repository.FileMgmtRepository;
import com.huumod.ecommerce.file.repository.FileRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    private static final String USER_ID = "user-1";
    private static final String FILE_ID = "file-1";

    @Mock private FileRepository fileRepository;
    @Mock private FileMgmtRepository fileMgmtRepository;
    @Mock private FileMgmtMapper fileMgmtMapper;

    @InjectMocks
    private FileService fileService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String userId) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(userId, null));
    }

    // ---------- uploadFile ----------

    @Test
    void uploadFile_WhenAuthenticated_ShouldStoreSetOwnerSaveAndReturnResponse() throws Exception {
        authenticateAs(USER_ID);
        MultipartFile file = mock(MultipartFile.class);
        FileInfo fileInfo = mock(FileInfo.class);
        FileMgmt fileMgmt = mock(FileMgmt.class);

        when(file.getOriginalFilename()).thenReturn("photo.png");
        when(fileInfo.getUrl()).thenReturn("http://storage/photo.png");
        when(fileRepository.store(file)).thenReturn(fileInfo);
        when(fileMgmtMapper.toFileMgmt(fileInfo)).thenReturn(fileMgmt);

        FileResponse result = fileService.uploadFile(file);

        assertThat(result.getOriginalFileName()).isEqualTo("photo.png");
        assertThat(result.getUrl()).isEqualTo("http://storage/photo.png");

        verify(fileMgmt).setOwnerId(USER_ID);

        InOrder order = inOrder(fileRepository, fileMgmtRepository);
        order.verify(fileRepository).store(file);
        order.verify(fileMgmtRepository).save(fileMgmt);
    }

    @Test
    void uploadFile_WhenStoreFails_ShouldPropagateAndNotSave() throws Exception {
        authenticateAs(USER_ID);
        MultipartFile file = mock(MultipartFile.class);
        when(fileRepository.store(file)).thenThrow(new IOException("disk full"));

        assertThatThrownBy(() -> fileService.uploadFile(file))
                .isInstanceOf(IOException.class)
                .hasMessage("disk full");

        verifyNoInteractions(fileMgmtMapper, fileMgmtRepository);
    }

    @Test
    void uploadFile_WithoutAuthentication_ShouldThrowNullPointerAndNotSave() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        FileInfo fileInfo = mock(FileInfo.class);
        FileMgmt fileMgmt = mock(FileMgmt.class);
        when(fileRepository.store(file)).thenReturn(fileInfo);
        when(fileMgmtMapper.toFileMgmt(fileInfo)).thenReturn(fileMgmt);

        assertThatThrownBy(() -> fileService.uploadFile(file))
                .isInstanceOf(NullPointerException.class);

        verify(fileMgmtRepository, never()).save(any());
    }

    // ---------- download ----------

    @Test
    void download_WhenFileExists_ShouldReturnContentTypeAndStream() throws Exception {
        FileMgmt fileMgmt = mock(FileMgmt.class);
        InputStream stream = mock(InputStream.class);

        when(fileMgmt.getPath()).thenReturn("2026/11/photo.png");
        when(fileMgmt.getContentType()).thenReturn("image/png");
        when(fileMgmtRepository.findById(FILE_ID)).thenReturn(Optional.of(fileMgmt));
        when(fileRepository.read("2026/11/photo.png")).thenReturn(stream);

        FileData result = fileService.download(FILE_ID);

        // Giả định FileData là record (contentType(), resource()). Nếu là class Lombok, đổi thành getContentType()/getResource().
        assertThat(result.contentType()).isEqualTo("image/png");
        assertThat(result.resource()).isSameAs(stream);
    }

    @Test
    void download_WhenFileNotFound_ShouldThrowFileNotFound() throws Exception {
        when(fileMgmtRepository.findById(FILE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fileService.download(FILE_ID))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_NOT_FOUND);

        verifyNoInteractions(fileRepository);
    }

    @Test
    void download_WhenReadFails_ShouldPropagateException() throws Exception {
        FileMgmt fileMgmt = mock(FileMgmt.class);
        when(fileMgmt.getPath()).thenReturn("missing.png");
        when(fileMgmtRepository.findById(FILE_ID)).thenReturn(Optional.of(fileMgmt));
        when(fileRepository.read("missing.png")).thenThrow(new IOException("not in storage"));

        assertThatThrownBy(() -> fileService.download(FILE_ID))
                .isInstanceOf(IOException.class)
                .hasMessage("not in storage");
    }
}