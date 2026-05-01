package com.example.leave.service;

import com.example.leave.config.LeaveStorageProperties;
import com.example.leave.dto.InboundAttachmentDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StorageService {

    private final LeaveStorageProperties properties;

    public StoredFile saveAttachment(String requestRef, InboundAttachmentDto attachment) {
        try {
            byte[] bytes = Base64.getDecoder().decode(attachment.base64());
            Path root = Paths.get(properties.root()).toAbsolutePath().normalize();
            Files.createDirectories(root);
            String storedName = UUID.randomUUID() + "-" + attachment.fileName().replace(" ", "_");
            Path folder = root.resolve(requestRef);
            Files.createDirectories(folder);
            Path target = folder.resolve(storedName);
            Files.write(target, bytes);
            return new StoredFile(target.toString(), (long) bytes.length, sha256(bytes), bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store attachment", e);
        }
    }

    public String readAsBase64(String storageKey) {
        try {
            byte[] bytes = Files.readAllBytes(Path.of(storageKey));
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read stored attachment", e);
        }
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public record StoredFile(String storageKey, Long size, String sha256Hash, byte[] bytes) {
    }
}
