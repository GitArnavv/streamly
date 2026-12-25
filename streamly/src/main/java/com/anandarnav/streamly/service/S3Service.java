package com.anandarnav.streamly.service;

import com.anandarnav.streamly.exception.FileStorageException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class S3Service {
    private static final String LOCAL_PREFIX = "local/";
    private static final Path LOCAL_UPLOAD_ROOT = Paths.get("uploads");

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket}")
    private String bucket;

    public String upload(MultipartFile file, String folder) {
        String key = folder + "/" + UUID.randomUUID() + extensionOf(file.getOriginalFilename());
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentTypeOf(file.getOriginalFilename()))
                .build();
        try {
            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return key;
        } catch (SdkException e) {
            return storeLocally(file, key);
        } catch (IOException e) {
            throw new FileStorageException("Could not store the file");
        }
    }

    private String storeLocally(MultipartFile file, String key) {
        try {
            Path target = LOCAL_UPLOAD_ROOT.resolve(key).normalize();
            Files.createDirectories(target.getParent());
            Files.copy(file.getInputStream(), target);
            return LOCAL_PREFIX + key;
        } catch (IOException e) {
            throw new FileStorageException("Could not store the file locally");
        }
    }

    public String contentTypeOf(String fileName) {
        Optional<MediaType> mediaType = MediaTypeFactory.getMediaType(fileName);
        if (mediaType.isEmpty()) {
            return "application/octet-stream";
        }
        return mediaType.get().toString();
    }

    private String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int i = fileName.lastIndexOf(".");
        if (i == -1) {
            return "";
        }
        return fileName.substring(i);
    }

    public String getPresignedUrl(String key) {
        if (key != null && (key.startsWith("http://") || key.startsWith("https://"))) {
            return key;
        }
        if (key != null && key.startsWith(LOCAL_PREFIX)) {
            String relativePath = key.substring(LOCAL_PREFIX.length());
            try {
                return ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/api/media/")
                        .path(relativePath)
                        .toUriString();
            } catch (IllegalStateException e) {
                return "http://localhost:8081/api/media/" + relativePath;
            }
        }
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofHours(1))
                .getObjectRequest(getObjectRequest)
                .build();
        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }
}
