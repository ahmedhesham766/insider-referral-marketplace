package com.insider.referral.file;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.insider.referral.security.AuthPrincipal;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    public record FileDto(Long id, String purpose, String originalName, String mime, long size, Instant createdAt) {
        static FileDto of(StoredFile f) {
            return new FileDto(f.getId(), f.getPurpose().name(), f.getOriginalName(), f.getMime(), f.getSize(), f.getCreatedAt());
        }
    }

    private final FileService files;

    public FileController(FileService files) { this.files = files; }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileDto upload(@AuthenticationPrincipal AuthPrincipal me,
                          @RequestParam StoredFile.Purpose purpose,
                          @RequestPart("file") MultipartFile file) {
        return FileDto.of(files.upload(me.id(), purpose, file));
    }

    @GetMapping("/{id}/download-url")
    public FileService.DownloadUrl downloadUrl(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return files.downloadUrl(id, me);
    }
}
