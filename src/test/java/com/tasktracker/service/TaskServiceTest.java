package com.tasktracker.service;

import com.tasktracker.dto.TaskRequest;
import com.tasktracker.dto.TaskResponse;
import com.tasktracker.entity.Project;
import com.tasktracker.entity.Task;
import com.tasktracker.entity.TaskStatus;
import com.tasktracker.exception.InvalidRequestException;
import com.tasktracker.exception.ResourceNotFoundException;
import com.tasktracker.repository.ProjectRepository;
import com.tasktracker.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private TaskService taskService;

    private Project project;

    @BeforeEach
    void setUp() {
        project = new Project();
        project.setId(1L);
        project.setName("Demo Project");
    }

    @Test
    void create_withValidProject_savesTask() {
        TaskRequest request = new TaskRequest();
        request.setTitle("New task");
        request.setProjectId(1L);

        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task t = invocation.getArgument(0);
            t.setId(42L);
            return t;
        });

        TaskResponse response = taskService.create(request);

        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getTitle()).isEqualTo("New task");
        assertThat(response.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void create_withUnknownProject_throwsInvalidRequest() {
        TaskRequest request = new TaskRequest();
        request.setTitle("Orphan");
        request.setProjectId(999L);

        when(projectRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.create(request))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void get_withMissingId_throwsNotFound() {
        when(taskRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.get(5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void list_withSizeTooLarge_throwsInvalidRequest() {
        assertThatThrownBy(() -> taskService.list(null, null, null, 0, 500, "dueDate", "asc"))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void list_withInvalidSortField_throwsInvalidRequest() {
        assertThatThrownBy(() -> taskService.list(null, null, null, 0, 10, "notAField", "asc"))
                .isInstanceOf(InvalidRequestException.class);
    }
}
