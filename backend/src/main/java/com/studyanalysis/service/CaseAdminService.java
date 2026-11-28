package com.studyanalysis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.studyanalysis.config.Result;
import com.studyanalysis.dto.CaseAdminDTO;
import com.studyanalysis.entity.QuestionCase;
import com.studyanalysis.mapper.QuestionCaseMapper;
import com.studyanalysis.utils.ResultUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaseAdminService {

    private final QuestionCaseMapper questionCaseMapper;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${vector-search.url:http://localhost:8000}")
    private String vectorSearchUrl;

    /**
     * 分页查询教学案例
     */
    public Result<?> list(Integer pageNum, Integer pageSize, String keyword,
                          String subject, String difficulty, String questionType) {
        Page<QuestionCase> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<QuestionCase> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(QuestionCase::getDocument, keyword);
        }
        if (subject != null && !subject.isBlank()) {
            wrapper.eq(QuestionCase::getSubject, subject);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            wrapper.eq(QuestionCase::getDifficulty, difficulty);
        }
        if (questionType != null && !questionType.isBlank()) {
            wrapper.eq(QuestionCase::getQuestionType, questionType);
        }

        wrapper.orderByDesc(QuestionCase::getCreatedAt);
        Page<QuestionCase> result = questionCaseMapper.selectPage(page, wrapper);
        return ResultUtil.success(result);
    }

    /**
     * 根据ID查询
     */
    public Result<?> getById(String id) {
        QuestionCase questionCase = questionCaseMapper.selectById(id);
        if (questionCase == null) {
            return ResultUtil.error("案例不存在");
        }
        return ResultUtil.success(questionCase);
    }

    /**
     * 新增教学案例（MySQL + Milvus 双写）
     */
    public Result<?> create(CaseAdminDTO dto) {
        String caseId = UUID.randomUUID().toString();

        // 写入 MySQL
        QuestionCase entity = new QuestionCase();
        entity.setId(caseId);
        entity.setDocument(dto.getDocument());
        entity.setSubject(dto.getSubject());
        entity.setTopics(dto.getTopics());
        entity.setQuestionType(dto.getQuestionType());
        entity.setDifficulty(dto.getDifficulty());
        entity.setPossibleErrors(dto.getPossibleErrors() != null ? dto.getPossibleErrors() : Collections.emptyList());
        entity.setSource(dto.getSource() != null ? dto.getSource() : "管理员录入");
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        questionCaseMapper.insert(entity);

        // 写入 Milvus
        insertToMilvus(caseId, dto);

        return ResultUtil.success("案例创建成功", Map.of("id", caseId));
    }

    /**
     * 更新教学案例
     */
    public Result<?> update(String id, CaseAdminDTO dto) {
        QuestionCase existing = questionCaseMapper.selectById(id);
        if (existing == null) {
            return ResultUtil.error("案例不存在");
        }

        boolean documentChanged = !existing.getDocument().equals(dto.getDocument());

        // 更新 MySQL
        existing.setDocument(dto.getDocument());
        existing.setSubject(dto.getSubject());
        existing.setTopics(dto.getTopics());
        existing.setQuestionType(dto.getQuestionType());
        existing.setDifficulty(dto.getDifficulty());
        existing.setPossibleErrors(dto.getPossibleErrors() != null ? dto.getPossibleErrors() : Collections.emptyList());
        if (dto.getSource() != null) {
            existing.setSource(dto.getSource());
        }
        existing.setUpdatedAt(LocalDateTime.now());
        questionCaseMapper.updateById(existing);

        // 如果语义文本变了，需要更新 Milvus（删除旧的 + 插入新的）
        if (documentChanged) {
            deleteFromMilvus(id);
            insertToMilvus(id, dto);
        }

        return ResultUtil.success("案例更新成功");
    }

    /**
     * 删除教学案例（MySQL + Milvus 双删）
     */
    public Result<?> delete(String id) {
        QuestionCase existing = questionCaseMapper.selectById(id);
        if (existing == null) {
            return ResultUtil.error("案例不存在");
        }

        questionCaseMapper.deleteById(id);
        deleteFromMilvus(id);

        return ResultUtil.success("案例删除成功");
    }

    /**
     * 批量删除
     */
    public Result<?> batchDelete(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResultUtil.error("请选择要删除的案例");
        }
        questionCaseMapper.deleteBatchIds(ids);
        for (String id : ids) {
            deleteFromMilvus(id);
        }
        return ResultUtil.success("批量删除成功，共删除 " + ids.size() + " 条");
    }

    /**
     * 批量导入（Excel → MySQL + Milvus）
     */
    public Result<?> batchImport(MultipartFile file) {
        try {
            List<CaseAdminDTO> cases = parseExcel(file);
            if (cases.isEmpty()) {
                return ResultUtil.error("Excel文件中没有有效数据");
            }

            int successCount = 0;
            List<String> errors = new ArrayList<>();

            for (int i = 0; i < cases.size(); i++) {
                try {
                    CaseAdminDTO dto = cases.get(i);
                    String caseId = UUID.randomUUID().toString();

                    QuestionCase entity = new QuestionCase();
                    entity.setId(caseId);
                    entity.setDocument(dto.getDocument());
                    entity.setSubject(dto.getSubject());
                    entity.setTopics(dto.getTopics());
                    entity.setQuestionType(dto.getQuestionType());
                    entity.setDifficulty(dto.getDifficulty());
                    entity.setPossibleErrors(dto.getPossibleErrors() != null ? dto.getPossibleErrors() : Collections.emptyList());
                    entity.setSource(dto.getSource() != null ? dto.getSource() : "批量导入");
                    entity.setCreatedAt(LocalDateTime.now());
                    entity.setUpdatedAt(LocalDateTime.now());
                    questionCaseMapper.insert(entity);

                    insertToMilvus(caseId, dto);
                    successCount++;
                } catch (Exception e) {
                    errors.add("第" + (i + 2) + "行: " + e.getMessage());
                }
            }

            String msg = "导入完成，成功 " + successCount + " 条";
            if (!errors.isEmpty()) {
                msg += "，失败 " + errors.size() + " 条";
            }
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", successCount);
            data.put("failCount", errors.size());
            data.put("errors", errors);
            return ResultUtil.success(msg, data);
        } catch (Exception e) {
            log.error("批量导入失败", e);
            return ResultUtil.error("导入失败: " + e.getMessage());
        }
    }

    /**
     * 批量导出 Excel
     */
    public byte[] batchExport(String subject, String difficulty, String questionType) {
        LambdaQueryWrapper<QuestionCase> wrapper = new LambdaQueryWrapper<>();
        if (subject != null && !subject.isBlank()) {
            wrapper.eq(QuestionCase::getSubject, subject);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            wrapper.eq(QuestionCase::getDifficulty, difficulty);
        }
        if (questionType != null && !questionType.isBlank()) {
            wrapper.eq(QuestionCase::getQuestionType, questionType);
        }
        wrapper.orderByDesc(QuestionCase::getCreatedAt);
        List<QuestionCase> list = questionCaseMapper.selectList(wrapper);

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("教学案例");

            // 表头
            String[] headers = {"ID", "语义文本", "学科", "知识点", "题型", "难度", "错因标签", "来源", "创建时间"};
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (int i = 0; i < list.size(); i++) {
                QuestionCase c = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(c.getId());
                row.createCell(1).setCellValue(c.getDocument());
                row.createCell(2).setCellValue(c.getSubject());
                row.createCell(3).setCellValue(c.getTopics() != null ? String.join(",", c.getTopics()) : "");
                row.createCell(4).setCellValue(c.getQuestionType());
                row.createCell(5).setCellValue(c.getDifficulty());
                row.createCell(6).setCellValue(c.getPossibleErrors() != null ? String.join(",", c.getPossibleErrors()) : "");
                row.createCell(7).setCellValue(c.getSource());
                row.createCell(8).setCellValue(c.getCreatedAt() != null ? c.getCreatedAt().format(dtf) : "");
            }

            // 自动列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("导出Excel失败", e);
            return null;
        }
    }

    /**
     * 解析 Excel 文件为案例列表
     */
    private List<CaseAdminDTO> parseExcel(MultipartFile file) throws Exception {
        List<CaseAdminDTO> cases = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() < 2) {
                return cases;
            }

            // 跳过表头行
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String document = getCellString(row.getCell(1));
                String subject = getCellString(row.getCell(2));
                String topicsStr = getCellString(row.getCell(3));
                String questionType = getCellString(row.getCell(4));
                String difficulty = getCellString(row.getCell(5));
                String errorsStr = getCellString(row.getCell(6));
                String source = getCellString(row.getCell(7));

                if (document.isBlank() || subject.isBlank()) continue;

                CaseAdminDTO dto = new CaseAdminDTO();
                dto.setDocument(document);
                dto.setSubject(subject);
                dto.setTopics(topicsStr.isBlank() ? List.of() : Arrays.asList(topicsStr.split(",")));
                dto.setQuestionType(questionType.isBlank() ? "未知" : questionType);
                dto.setDifficulty(difficulty.isBlank() ? "medium" : difficulty);
                dto.setPossibleErrors(errorsStr.isBlank() ? List.of() : Arrays.asList(errorsStr.split(",")));
                dto.setSource(source.isBlank() ? "批量导入" : source);
                cases.add(dto);
            }
        }
        return cases;
    }

    private String getCellString(Cell cell) {
        if (cell == null) return "";
        cell.setCellType(CellType.STRING);
        return cell.getStringCellValue().trim();
    }

    /**
     * 调用 Python 服务插入 Milvus
     */
    private void insertToMilvus(String caseId, CaseAdminDTO dto) {
        try {
            String url = vectorSearchUrl + "/api/vector/insert";
            Map<String, Object> body = new HashMap<>();
            body.put("id", caseId);
            body.put("document", dto.getDocument());
            body.put("subject", dto.getSubject());
            body.put("topics", dto.getTopics());
            body.put("question_type", dto.getQuestionType());
            body.put("difficulty", dto.getDifficulty());
            body.put("possible_errors", dto.getPossibleErrors() != null ? dto.getPossibleErrors() : Collections.emptyList());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.exchange(url, HttpMethod.POST, request, Map.class);
        } catch (Exception e) {
            log.warn("插入Milvus失败(caseId={}): {}", caseId, e.getMessage());
        }
    }

    /**
     * 调用 Python 服务删除 Milvus 记录
     */
    private void deleteFromMilvus(String caseId) {
        try {
            String url = vectorSearchUrl + "/api/vector/delete/" + caseId;
            restTemplate.delete(url);
        } catch (Exception e) {
            log.warn("删除Milvus记录失败(caseId={}): {}", caseId, e.getMessage());
        }
    }
}
