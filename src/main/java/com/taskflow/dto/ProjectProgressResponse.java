package com.taskflow.dto;

/**
 * Avance de un proyecto: total de tareas, tareas terminadas y porcentaje completado.
 */
public record ProjectProgressResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long doneTasks,
        double percentDone
) {
}
