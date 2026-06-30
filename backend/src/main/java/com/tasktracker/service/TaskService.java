package com.tasktracker.service;

import com.tasktracker.dto.PageResponse;
import com.tasktracker.dto.TaskRequest;
import com.tasktracker.dto.TaskResponse;
import com.tasktracker.entity.Project;
import com.tasktracker.entity.Task;
import com.tasktracker.entity.TaskPriority;
import com.tasktracker.entity.TaskStatus;
import com.tasktracker.exception.InvalidRequestException;
import com.tasktracker.exception.ResourceNotFoundException;
import com.tasktracker.repository.ProjectRepository;
import com.tasktracker.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class TaskService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("dueDate", "createdAt", "priority", "title", "status");

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;

    public TaskService(TaskRepository taskRepository, ProjectRepository projectRepository) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
    }

    public PageResponse<TaskResponse> list(TaskStatus status, TaskPriority priority, Long projectId,
                                            int page, int size, String sortBy, String sortDir) {
        if (page < 0) {
            throw new InvalidRequestException("page must be >= 0");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("size must be between 1 and 100");
        }
        String sortField = (sortBy == null || sortBy.isBlank()) ? "dueDate" : sortBy;
        if (!SORTABLE_FIELDS.contains(sortField)) {
            throw new InvalidRequestException("sortBy must be one of " + SORTABLE_FIELDS);
        }
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));

        Specification<Task> spec = buildSpecification(status, priority, projectId);
        Page<Task> result = taskRepository.findAll(spec, pageable);
        Page<TaskResponse> mapped = result.map(TaskResponse::from);
        return new PageResponse<>(mapped);
    }

    private Specification<Task> buildSpecification(TaskStatus status, TaskPriority priority, Long projectId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public TaskResponse get(Long id) {
        return TaskResponse.from(findOrThrow(id));
    }

    public TaskResponse create(TaskRequest request) {
        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new InvalidRequestException("projectId " + request.getProjectId() + " does not exist"));

        Task task = new Task();
        applyRequest(task, request, project);
        Task saved = taskRepository.save(task);
        return TaskResponse.from(saved);
    }

    public TaskResponse update(Long id, TaskRequest request) {
        Task task = findOrThrow(id);
        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new InvalidRequestException("projectId " + request.getProjectId() + " does not exist"));
        applyRequest(task, request, project);
        Task saved = taskRepository.save(task);
        return TaskResponse.from(saved);
    }

    public TaskResponse updateStatus(Long id, TaskStatus status) {
        Task task = findOrThrow(id);
        if (status == null) {
            throw new InvalidRequestException("status is required");
        }
        task.setStatus(status);
        return TaskResponse.from(taskRepository.save(task));
    }

    public void delete(Long id) {
        Task task = findOrThrow(id);
        taskRepository.delete(task);
    }

    private void applyRequest(Task task, TaskRequest request, Project project) {
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setStatus(request.getStatus() != null ? request.getStatus() : TaskStatus.TODO);
        task.setPriority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM);
        task.setDueDate(request.getDueDate());
        task.setProject(project);
    }

    private Task findOrThrow(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task " + id + " not found"));
    }
}
