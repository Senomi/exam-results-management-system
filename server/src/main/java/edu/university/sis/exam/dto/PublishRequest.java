package edu.university.sis.exam.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PublishRequest {
    private boolean immediate;
    private LocalDateTime scheduledPublishAt;
}
