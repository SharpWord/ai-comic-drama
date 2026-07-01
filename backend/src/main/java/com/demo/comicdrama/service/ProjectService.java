package com.demo.comicdrama.service;

import com.demo.comicdrama.dto.ProjectCreateRequest;
import com.demo.comicdrama.entity.Project;

import java.util.List;

public interface ProjectService {
    Project create(ProjectCreateRequest request, Long userId);
    List<Project> listByUser(Long userId);
    Project getById(Long id);
    void delete(Long id);
    Project update(Project project);
}
