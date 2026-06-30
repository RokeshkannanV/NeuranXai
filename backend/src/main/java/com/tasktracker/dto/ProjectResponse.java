package com.tasktracker.dto;

import com.tasktracker.entity.Project;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ProjectResponse {

    private Long id;
    private String name;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProjectResponse from(Project project) {
        ProjectResponse r = new ProjectResponse();
        r.setId(project.getId());
        r.setName(project.getName());
        r.setDescription(project.getDescription());
        r.setCreatedAt(project.getCreatedAt());
        r.setUpdatedAt(project.getUpdatedAt());
        return r;
    }
}
