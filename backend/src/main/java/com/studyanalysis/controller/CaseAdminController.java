package com.studyanalysis.controller;

import com.studyanalysis.config.Result;
import com.studyanalysis.dto.CaseAdminDTO;
import com.studyanalysis.service.CaseAdminService;
import com.studyanalysis.utils.ResultUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CaseAdminController {

    private final CaseAdminService caseAdminService;

    /**
     * 分页查询教学案例
     */
    @GetMapping("/api/admin/case")
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String questionType) {
        return caseAdminService.list(pageNum, pageSize, keyword, subject, difficulty, questionType);
    }

    /**
     * 查询案例详情
     */
    @GetMapping("/api/admin/case/{id}")
    public Result<?> getById(@PathVariable String id) {
        return caseAdminService.getById(id);
    }

    /**
     * 新增教学案例
     */
    @PostMapping("/api/admin/case")
    public Result<?> create(@Valid @RequestBody CaseAdminDTO dto) {
        return caseAdminService.create(dto);
    }

    /**
     * 更新教学案例
     */
    @PutMapping("/api/admin/case/{id}")
    public Result<?> update(@PathVariable String id, @Valid @RequestBody CaseAdminDTO dto) {
        return caseAdminService.update(id, dto);
    }

    /**
     * 删除教学案例
     */
    @DeleteMapping("/api/admin/case/{id}")
    public Result<?> delete(@PathVariable String id) {
        return caseAdminService.delete(id);
    }

    /**
     * 批量删除
     */
    @PostMapping("/api/admin/case/batch-delete")
    public Result<?> batchDelete(@RequestBody List<String> ids) {
        return caseAdminService.batchDelete(ids);
    }

    /**
     * 批量导入 Excel
     */
    @PostMapping("/api/admin/case/import")
    public Result<?> batchImport(@RequestParam("file") MultipartFile file) {
        return caseAdminService.batchImport(file);
    }

    /**
     * 批量导出 Excel
     */
    @PostMapping("/api/admin/case/export")
    public ResponseEntity<byte[]> batchExport(
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String questionType) {
        byte[] data = caseAdminService.batchExport(subject, difficulty, questionType);
        if (data == null) {
            return ResponseEntity.internalServerError().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "教学案例.xlsx");
        return ResponseEntity.ok().headers(headers).body(data);
    }
}
