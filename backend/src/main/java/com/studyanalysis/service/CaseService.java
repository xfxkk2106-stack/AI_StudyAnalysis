package com.studyanalysis.service;

import com.studyanalysis.config.Result;
import com.studyanalysis.dto.CaseDTO;
import com.studyanalysis.entity.QuestionCase;
import com.studyanalysis.mapper.QuestionCaseMapper;
import com.studyanalysis.utils.ResultUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaseService {

    private final RestTemplate restTemplate;
    private final QuestionCaseMapper questionCaseMapper;

    @Value("${vector-search.url:http://localhost:8000}")
    private String vectorSearchUrl;

    /**
     * 向量检索相似教学案例
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> searchSimilarCases(String subject, String queryText,
                                                         List<String> topics, List<String> possibleErrors,
                                                         String questionType, int topK) {
        try {
            String url = vectorSearchUrl + "/api/vector/search";

            Map<String, Object> body = new HashMap<>();
            body.put("subject", subject);
            body.put("query_text", queryText);
            body.put("topics", topics != null ? topics : java.util.Collections.emptyList());
            body.put("possible_errors", possibleErrors != null ? possibleErrors : java.util.Collections.emptyList());
            body.put("question_type", questionType);
            body.put("top_k", topK);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> result = response.getBody();
                if (Integer.valueOf(200).equals(result.get("code"))) {
                    Object data = result.get("data");
                    if (data instanceof List) {
                        return (List<Map<String, Object>>) data;
                    }
                }
            }
            return java.util.Collections.emptyList();
        } catch (Exception e) {
            log.warn("向量检索失败，返回空结果: {}", e.getMessage());
            return java.util.Collections.emptyList();
        }
    }

    /**
     * 提交教学案例到向量数据库（同时写入MySQL）
     */
    @SuppressWarnings("unchecked")
    public Result<?> insertCase(CaseDTO dto) {
        try {
            String url = vectorSearchUrl + "/api/vector/insert";

            Map<String, Object> body = new HashMap<>();
            body.put("document", dto.getDocument());
            body.put("subject", dto.getSubject());
            body.put("topics", dto.getTopics());
            body.put("question_type", dto.getQuestionType());
            body.put("difficulty", dto.getDifficulty());
            body.put("possible_errors", dto.getPossibleErrors() != null ? dto.getPossibleErrors() : Collections.emptyList());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> result = response.getBody();
                if (Integer.valueOf(200).equals(result.get("code"))) {
                    String caseId = (String) result.get("id");

                    // 双写 MySQL
                    try {
                        QuestionCase entity = new QuestionCase();
                        entity.setId(caseId);
                        entity.setDocument(dto.getDocument());
                        entity.setSubject(dto.getSubject());
                        entity.setTopics(dto.getTopics());
                        entity.setQuestionType(dto.getQuestionType());
                        entity.setDifficulty(dto.getDifficulty());
                        entity.setPossibleErrors(dto.getPossibleErrors() != null ? dto.getPossibleErrors() : Collections.emptyList());
                        entity.setSource("教师标注");
                        entity.setCreatedAt(LocalDateTime.now());
                        entity.setUpdatedAt(LocalDateTime.now());
                        questionCaseMapper.insert(entity);
                    } catch (Exception e) {
                        log.warn("MySQL双写失败(caseId={}): {}", caseId, e.getMessage());
                    }

                    Map<String, Object> data = new HashMap<>();
                    data.put("id", caseId);
                    return ResultUtil.success("案例提交成功", data);
                }
            }
            return ResultUtil.error("案例提交失败");
        } catch (Exception e) {
            log.error("调用向量服务失败: {}", e.getMessage(), e);
            return ResultUtil.error("向量服务不可用: " + e.getMessage());
        }
    }
}
