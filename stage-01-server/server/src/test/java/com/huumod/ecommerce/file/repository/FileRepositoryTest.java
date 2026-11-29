package com.huumod.ecommerce.file.repository;

import com.huumod.ecommerce.file.dto.FileInfo;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileRepositoryTest {

    private static final String BUCKET = "test-bucket";
    private static final String URL_PREFIX = "http://localhost:8888/api/v1/file/media/download/";
    // md5("hello")
    private static final String HELLO_MD5 = "5d41402abc4b2a76b9719d911017c592";

    @Mock
    private MinioClient minioClient;

    @InjectMocks
    private FileRepository fileRepository;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fileRepository, "bucket", BUCKET);
        ReflectionTestUtils.setField(fileRepository, "urlPrefix", URL_PREFIX);
    }

    // ---------- store ----------

    @Test
    void store_WithExtension_ShouldUploadToMinioAndReturnFileInfo() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", "hello".getBytes());

        FileInfo result = fileRepository.store(file);

        ArgumentCaptor<PutObjectArgs> captor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(captor.capture());
        PutObjectArgs args = captor.getValue();
        assertThat(args.bucket()).isEqualTo(BUCKET);
        assertThat(args.object()).isEqualTo("products/" + result.getName());
        assertThat(args.contentType()).isEqualTo("image/png");
        assertThat(args.objectSize()).isEqualTo(5L);

        assertThat(result.getName()).endsWith(".png");
        assertThat(result.getPath()).isEqualTo("products/" + result.getName());
        assertThat(result.getUrl()).isEqualTo(URL_PREFIX + result.getName());
        assertThat(result.getSize()).isEqualTo(5L);
        assertThat(result.getContentType()).isEqualTo("image/png");
        assertThat(result.getMd5Checksum()).isEqualTo(HELLO_MD5);
    }

    @Test
    void store_WithoutExtension_ShouldGenerateNameWithoutDot() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "README", "text/plain", "hello".getBytes());

        FileInfo result = fileRepository.store(file);

        assertThat(result.getName()).doesNotContain(".");
        assertThat(result.getPath()).isEqualTo("products/" + result.getName());
    }

    @Test
    void store_CalledTwice_ShouldGenerateDifferentNames() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", "hello".getBytes());

        FileInfo first = fileRepository.store(file);
        FileInfo second = fileRepository.store(file);

        assertThat(first.getName()).isNotEqualTo(second.getName());
    }

    @Test
    void store_WhenMinioFails_ShouldPropagateException() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", "hello".getBytes());
        when(minioClient.putObject(any(PutObjectArgs.class)))
                .thenThrow(new IOException("minio down"));

        assertThatThrownBy(() -> fileRepository.store(file))
                .isInstanceOf(IOException.class)
                .hasMessage("minio down");
    }

    // ---------- read ----------

    @Test
    void read_ShouldRequestObjectFromConfiguredBucket() throws Exception {
        GetObjectResponse response = mock(GetObjectResponse.class);
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(response);

        InputStream result = fileRepository.read("products/abc.png");

        assertThat(result).isSameAs(response);

        ArgumentCaptor<GetObjectArgs> captor = ArgumentCaptor.forClass(GetObjectArgs.class);
        verify(minioClient).getObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(captor.getValue().object()).isEqualTo("products/abc.png");
    }

    @Test
    void read_WhenMinioFails_ShouldPropagateException() throws Exception {
        when(minioClient.getObject(any(GetObjectArgs.class)))
                .thenThrow(new IOException("not found"));

        assertThatThrownBy(() -> fileRepository.read("missing.png"))
                .isInstanceOf(IOException.class)
                .hasMessage("not found");
    }
}