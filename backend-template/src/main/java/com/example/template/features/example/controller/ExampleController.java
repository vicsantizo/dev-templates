package com.example.template.features.example.controller;

import com.example.template.features.example.dto.CreateExampleRequest;
import com.example.template.features.example.dto.DownloadUrlResponse;
import com.example.template.features.example.dto.ExampleResponse;
import com.example.template.features.example.service.ExampleService;
import com.example.template.shared.api.ApiResponse;
import com.example.template.shared.api.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * A sample feature showing the conventions. Delete it (and its test) once the first real feature exists.
 */
@RestController
@RequestMapping("/api/examples")
@RequiredArgsConstructor
public class ExampleController {

    private final ExampleService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ExampleResponse> create(@Valid @RequestBody CreateExampleRequest request) {
        return ApiResponse.ok(ExampleResponse.from(service.create(request)));
    }

    @GetMapping
    public ApiResponse<PageResponse<ExampleResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(PageResponse.from(service.list(page, size), ExampleResponse::from));
    }

    @GetMapping("/{id}")
    public ApiResponse<ExampleResponse> get(@PathVariable String id) {
        return ApiResponse.ok(ExampleResponse.from(service.get(id)));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }

    @PutMapping(path = "/{id}/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ExampleResponse> attach(@PathVariable String id, @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(ExampleResponse.from(service.attach(id, file)));
    }

    @GetMapping("/{id}/attachment/url")
    public ApiResponse<DownloadUrlResponse> attachmentUrl(@PathVariable String id) {
        return ApiResponse.ok(service.attachmentUrl(id));
    }
}
