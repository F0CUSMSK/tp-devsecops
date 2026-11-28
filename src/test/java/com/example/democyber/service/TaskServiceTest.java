package com.example.democyber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.democyber.dto.TaskRequest;
import com.example.democyber.dto.TaskResponse;
import com.example.democyber.exception.TaskNotFoundException;
import com.example.democyber.model.Task;
import com.example.democyber.model.TaskStatus;
import com.example.democyber.repository.TaskRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository);
    }

    @Test
    void findAllReturnsMappedResponses() {
        Task first = new Task("Scan dependencies", "Run Trivy FS", TaskStatus.TODO);
        first.setId(1L);
        Task second = new Task("Harden Dockerfile", "Use non-root user", TaskStatus.DONE);
        second.setId(2L);
        when(taskRepository.findAll()).thenReturn(List.of(first, second));

        List<TaskResponse> result = taskService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).title()).isEqualTo("Scan dependencies");
        assertThat(result.get(1).status()).isEqualTo(TaskStatus.DONE);
    }

    @Test
    void findByIdReturnsTaskWhenPresent() {
        Task task = new Task("Configure ZAP", "Run baseline scan", TaskStatus.IN_PROGRESS);
        task.setId(10L);
        when(taskRepository.findById(10L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.findById(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Configure ZAP");
        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.findById(99L))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void createTrimsFieldsAndDefaultsStatusToTodo() {
        TaskRequest request = new TaskRequest("  Setup SonarCloud  ", "  Enable quality gate  ", null);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        TaskResponse response = taskService.create(request);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.title()).isEqualTo("Setup SonarCloud");
        assertThat(response.description()).isEqualTo("Enable quality gate");
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void createHandlesNullDescriptionAndExplicitStatus() {
        TaskRequest request = new TaskRequest("Generate SBOM", null, TaskStatus.IN_PROGRESS);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            saved.setId(6L);
            return saved;
        });

        TaskResponse response = taskService.create(request);

        assertThat(response.description()).isNull();
        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void updateModifiesExistingTask() {
        Task existing = new Task("Old title", "Old desc", TaskStatus.TODO);
        existing.setId(3L);
        when(taskRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(existing)).thenReturn(existing);

        TaskRequest request = new TaskRequest("  New title  ", "  New desc  ", TaskStatus.DONE);
        TaskResponse response = taskService.update(3L, request);

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.description()).isEqualTo("New desc");
        assertThat(response.status()).isEqualTo(TaskStatus.DONE);
    }

    @Test
    void updatePreservesStatusWhenRequestStatusIsNull() {
        Task existing = new Task("Task", "Desc", TaskStatus.IN_PROGRESS);
        existing.setId(4L);
        when(taskRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(existing)).thenReturn(existing);

        TaskResponse response = taskService.update(4L, new TaskRequest("Updated", null, null));

        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(response.description()).isNull();
    }

    @Test
    void updateThrowsWhenMissing() {
        when(taskRepository.findById(42L)).thenReturn(Optional.empty());
        TaskRequest request = new TaskRequest("Title", "Desc", TaskStatus.TODO);

        assertThatThrownBy(() -> taskService.update(42L, request))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void deleteRemovesTaskWhenPresent() {
        when(taskRepository.existsById(7L)).thenReturn(true);

        taskService.delete(7L);

        verify(taskRepository).deleteById(7L);
    }

    @Test
    void deleteThrowsWhenMissing() {
        when(taskRepository.existsById(8L)).thenReturn(false);

        assertThatThrownBy(() -> taskService.delete(8L))
                .isInstanceOf(TaskNotFoundException.class);
        verify(taskRepository, never()).deleteById(8L);
    }
}
