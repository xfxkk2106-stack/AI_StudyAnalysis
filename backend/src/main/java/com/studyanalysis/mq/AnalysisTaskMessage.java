package com.studyanalysis.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisTaskMessage implements Serializable {
    private String taskId;
    private LocalDateTime timestamp;
}
