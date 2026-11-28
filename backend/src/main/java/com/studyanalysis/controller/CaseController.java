package com.studyanalysis.controller;

import com.studyanalysis.config.Result;
import com.studyanalysis.dto.CaseDTO;
import com.studyanalysis.service.CaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CaseController {

    private final CaseService caseService;

    /**
     * 提交教学案例
     */
    @PostMapping("/api/case/insert")
    public Result<?> insertCase(@Valid @RequestBody CaseDTO dto) {
        return caseService.insertCase(dto);
    }
}
